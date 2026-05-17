package com.mr10.catchit.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.util.Size
import com.google.gson.Gson
import com.mr10.catchit.data.local.TransferEntity
import com.mr10.catchit.data.repository.TransferRepositoryImpl
import com.mr10.catchit.domain.model.FileItem
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.net.URLConnection

data class TransferProgress(
    val bytesServed: Long,
    val totalBytes: Long,
    val speedMbps: Double
)

class FileServer(
    private val context: Context,
    private val repository: TransferRepositoryImpl,
    private var selectedFiles: List<FileItem> = emptyList(),
    port: Int = PORT
) : NanoHTTPD(port) {

    companion object {
        const val PORT = 8080
        // NITRO SPEED: Increased buffer to 64KB for 200+ Mbps throughput
        private const val NITRO_BUFFER_SIZE = 65536 
        // Throttle UI updates to 250ms to save CPU power for data transfer
        private const val UI_UPDATE_THROTTLE_MS = 250L
    }

    private val _transferProgress = MutableStateFlow<Map<String, TransferProgress>>(emptyMap())
    val transferProgress: StateFlow<Map<String, TransferProgress>> = _transferProgress.asStateFlow()

    private val serverScope = CoroutineScope(Dispatchers.IO)

    fun isServerRunning(): Boolean = isAlive

    fun setFiles(files: List<FileItem>) {
        this.selectedFiles = files
    }

    override fun serve(session: IHTTPSession): Response {
        val uri = session.uri
        val method = session.method

        return when {
            uri == "/" && method == Method.GET -> {
                val html = WebTemplate.getHtml(selectedFiles)
                newFixedLengthResponse(Response.Status.OK, "text/html", html)
            }

            uri == "/files" && method == Method.GET -> {
                val json = Gson().toJson(selectedFiles)
                newFixedLengthResponse(Response.Status.OK, "application/json", json)
            }

            uri == "/logo" && method == Method.GET -> {
                try {
                    val drawable = context.packageManager.getApplicationIcon(context.packageName)
                    val bitmap = if (drawable is BitmapDrawable) {
                        drawable.bitmap
                    } else {
                        val b = Bitmap.createBitmap(drawable.intrinsicWidth, drawable.intrinsicHeight, Bitmap.Config.ARGB_8888)
                        val c = Canvas(b)
                        drawable.setBounds(0, 0, c.width, c.height)
                        drawable.draw(c)
                        b
                    }
                    val bos = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, bos)
                    newFixedLengthResponse(Response.Status.OK, "image/png", ByteArrayInputStream(bos.toByteArray()), bos.size().toLong())
                } catch (e: Exception) {
                    newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Error loading logo")
                }
            }

            uri == "/download/catchit" && method == Method.GET -> {
                try {
                    val appPath = context.packageManager.getApplicationInfo(context.packageName, 0).publicSourceDir
                    val file = File(appPath)
                    val fis = BufferedInputStream(FileInputStream(file), NITRO_BUFFER_SIZE)
                    val response = newFixedLengthResponse(Response.Status.OK, "application/vnd.android.package-archive", fis, file.length())
                    response.addHeader("Content-Disposition", "attachment; filename=\"CatchIt.apk\"")
                    response
                } catch (e: Exception) {
                    newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Error downloading app")
                }
            }

            uri == "/thumbnail" && method == Method.GET -> {
                val path = session.parameters["path"]?.firstOrNull()
                    ?: return newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "Missing path")
                val item = selectedFiles.find { it.path == path }
                    ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found")
                
                try {
                    val contentUri = Uri.parse(item.uriString)
                    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && item.uriString.startsWith("content://")) {
                         context.contentResolver.loadThumbnail(contentUri, Size(128, 128), null)
                    } else if (item.path.endsWith(".apk")) {
                        val pm = context.packageManager
                        val pi = pm.getPackageArchiveInfo(item.path, 0)
                        pi?.applicationInfo?.sourceDir = item.path
                        pi?.applicationInfo?.publicSourceDir = item.path
                        val drawable = pi?.applicationInfo?.loadIcon(pm)
                        if (drawable is BitmapDrawable) drawable.bitmap else null
                    } else {
                        if (item.mimeType.startsWith("video/")) {
                            android.media.ThumbnailUtils.createVideoThumbnail(item.path, android.provider.MediaStore.Video.Thumbnails.MINI_KIND)
                        } else {
                            android.media.ThumbnailUtils.extractThumbnail(android.graphics.BitmapFactory.decodeFile(item.path), 128, 128)
                        }
                    }
                    
                    if (bitmap != null) {
                        val bos = ByteArrayOutputStream()
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, bos)
                        newFixedLengthResponse(Response.Status.OK, "image/jpeg", ByteArrayInputStream(bos.toByteArray()), bos.size().toLong())
                    } else {
                        newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Thumbnail not available")
                    }
                } catch (e: Exception) {
                    newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Error loading thumbnail")
                }
            }

            uri.startsWith("/download") && method == Method.GET -> {
                val encodedPath = session.parameters["path"]?.firstOrNull()
                    ?: return newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "Missing path")
                val path = Uri.decode(encodedPath)
                
                val item = selectedFiles.find { it.path == path }
                    ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File not found")

                try {
                    val inputStream = if (item.uriString.startsWith("content://")) {
                        context.contentResolver.openInputStream(Uri.parse(item.uriString))
                            ?: throw Exception("Could not open content stream")
                    } else {
                        val file = File(item.path)
                        if (!file.exists()) throw Exception("File not found on disk")
                        FileInputStream(file)
                    }

                    // NITRO SPEED: High-speed buffered stream
                    val bufferedStream = BufferedInputStream(inputStream, NITRO_BUFFER_SIZE)

                    val progressStream = ProgressInputStream(bufferedStream, item.size) { bytesRead, total, speed ->
                        val currentMap = _transferProgress.value.toMutableMap()
                        currentMap[item.name] = TransferProgress(bytesRead, total, speed)
                        _transferProgress.value = currentMap
                        
                        if (bytesRead >= total) {
                            serverScope.launch {
                                repository.insertTransfer(
                                    TransferEntity(
                                        fileName = item.name,
                                        fileSize = item.size,
                                        filePath = item.path,
                                        direction = "SEND",
                                        status = "SUCCESS"
                                    )
                                )
                            }
                        }
                    }
                    
                    val response = newFixedLengthResponse(Response.Status.OK, item.mimeType, progressStream, item.size)
                    response.addHeader("Content-Disposition", "attachment; filename=\"${item.name}\"")
                    response
                } catch (e: Exception) {
                    e.printStackTrace()
                    newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "SERVER INTERNAL ERROR: ${e.message}")
                }
            }
            else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found")
        }
    }

    private class ProgressInputStream(
        private val inputStream: InputStream,
        private val total: Long,
        private val onProgress: (Long, Long, Double) -> Unit
    ) : InputStream() {
        private var bytesRead = 0L
        private var startTime = System.currentTimeMillis()
        private var lastUpdateTime = 0L

        override fun read(): Int {
            val byte = inputStream.read()
            if (byte != -1) {
                bytesRead++
                updateProgress()
            }
            return byte
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val read = inputStream.read(b, off, len)
            if (read != -1) {
                bytesRead += read
                updateProgress()
            }
            return read
        }

        private fun updateProgress() {
            val now = System.currentTimeMillis()
            // NITRO SPEED: Only update UI every 250ms to save CPU cycles for data throughput
            if (now - lastUpdateTime >= UI_UPDATE_THROTTLE_MS || bytesRead >= total) {
                val durationSec = (now - startTime) / 1000.0
                val speed = if (durationSec > 0) (bytesRead * 8.0 / (1024 * 1024)) / durationSec else 0.0
                onProgress(bytesRead, total, speed)
                lastUpdateTime = now
            }
        }

        override fun close() {
            inputStream.close()
        }
    }
}
