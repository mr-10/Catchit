package com.mr10.catchit.network.server

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.mr10.catchit.data.local.AppDatabase
import com.mr10.catchit.data.local.entity.TransferDirection
import com.mr10.catchit.data.local.entity.TransferHistoryEntity
import com.mr10.catchit.data.local.entity.TransferStatus
import com.mr10.catchit.data.model.CatchItFile
import com.mr10.catchit.data.model.FileCategory
import androidx.room.Room
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import fi.iki.elonen.NanoHTTPD
import java.io.*

class CatchItServer(
    private val context: Context,
    private val port: Int = 8088,
    private val password: String? = null,
    private val onHandshakeRequest: (String) -> Unit = {}
) : NanoHTTPD(port) {

    private var sharedFiles: List<CatchItFile> = emptyList()
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    
    private val db = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        AppDatabase.DATABASE_NAME
    ).build()
    private val historyDao = db.transferHistoryDao()

    fun setSharedFiles(files: List<CatchItFile>) {
        this.sharedFiles = files
    }

    override fun serve(session: IHTTPSession): Response {
        // WebShareEngine: Password Guard
        if (password != null && !isAuthorized(session)) {
            val response = newFixedLengthResponse(Response.Status.UNAUTHORIZED, "text/plain", "Unauthorized")
            response.addHeader("WWW-Authenticate", "Basic realm=\"CatchIt Web Share\"")
            return response
        }

        val uri = session.uri
        val method = session.method

        return when {
            // Serve static web assets
            uri == "/" -> serveAsset("web/index.html", "text/html")
            uri == "/style.css" -> serveAsset("web/style.css", "text/css")
            uri == "/app.js" -> serveAsset("web/app.js", "application/javascript")

            // API Endpoints
            method == Method.GET && uri == "/api/files" -> {
                val webFiles = sharedFiles.map {
                    mapOf(
                        "id" to it.id,
                        "name" to it.name,
                        "size" to it.size,
                        "category" to it.category.name
                    )
                }
                newFixedLengthResponse(Response.Status.OK, "application/json", moshi.adapter(List::class.java).toJson(webFiles))
            }

            method == Method.GET && uri.startsWith("/api/download/") -> {
                val id = uri.substringAfterLast("/").toLongOrNull()
                val file = sharedFiles.find { it.id == id }
                if (file != null) {
                    serveFile(file)
                } else {
                    newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File not found")
                }
            }

            method == Method.POST && uri == "/api/upload" -> {
                handleFileUpload(session)
            }

            method == Method.POST && uri == "/api/handshake" -> {
                val device = session.parameters["device"]?.firstOrNull() ?: "Unknown Device"
                onHandshakeRequest(device)
                newFixedLengthResponse(Response.Status.OK, "text/plain", "PENDING")
            }

            else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not Found")
        }
    }

    private fun serveAsset(path: String, mimeType: String): Response {
        return try {
            val inputStream = context.assets.open(path)
            newChunkedResponse(Response.Status.OK, mimeType, inputStream)
        } catch (e: IOException) {
            newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Asset not found")
        }
    }

    private fun serveFile(file: CatchItFile): Response {
        return try {
            val inputStream = context.contentResolver.openInputStream(file.uri)
            if (inputStream != null) {
                val response = newChunkedResponse(Response.Status.OK, file.mimeType ?: "application/octet-stream", inputStream)
                response.addHeader("Content-Disposition", "attachment; filename=\"${file.name}\"")
                response.addHeader("Content-Length", file.size.toString())
                response
            } else {
                newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Could not open file")
            }
        } catch (e: Exception) {
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Error: ${e.message}")
        }
    }

    private fun handleFileUpload(session: IHTTPSession): Response {
        val files = HashMap<String, String>()
        return try {
            session.parseBody(files)
            val tempPath = files["file"] ?: return newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "No file uploaded")
            
            val fileName = session.parameters["file"]?.firstOrNull() ?: "uploaded_${System.currentTimeMillis()}"
            // WebShareEngine: Path Traversal Prevention
            val sanitizedName = File(fileName).name

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveFileScopedStorage(tempPath, sanitizedName)
            } else {
                saveFileLegacy(tempPath, sanitizedName)
            }
            
            // Record in history
            recordInHistory(sanitizedName, File(tempPath).length())

            File(tempPath).delete()
            newFixedLengthResponse(Response.Status.OK, "text/plain", "Upload Successful")
        } catch (e: Exception) {
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Upload Failed: ${e.message}")
        }
    }

    private fun isAuthorized(session: IHTTPSession): Boolean {
        val authHeader = session.headers["authorization"] ?: return false
        if (!authHeader.startsWith("Basic ")) return false
        
        return try {
            val base64Credentials = authHeader.substring(6)
            val credentials = String(android.util.Base64.decode(base64Credentials, android.util.Base64.DEFAULT))
            val parts = credentials.split(":", limit = 2)
            parts.size == 2 && parts[1] == password
        } catch (e: Exception) { false }
    }

    private fun saveFileScopedStorage(tempPath: String, fileName: String) {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/CatchIt")
            }
        }

        // Use MediaStore.Downloads.EXTERNAL_CONTENT_URI only on API 29+
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Downloads.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Files.getContentUri("external")
        }

        val uri = resolver.insert(collection, contentValues)
        if (uri != null) {
            resolver.openOutputStream(uri)?.use { output ->
                FileInputStream(tempPath).use { input ->
                    input.copyTo(output)
                }
            }
        } else {
            throw IOException("Failed to create MediaStore entry")
        }
    }

    private fun saveFileLegacy(tempPath: String, fileName: String) {
        val downloadDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "CatchIt")
        if (!downloadDir.exists()) downloadDir.mkdirs()

        val targetFile = File(downloadDir, fileName)
        FileInputStream(tempPath).use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output)
            }
        }
    }

    private fun recordInHistory(fileName: String, fileSize: Long) {
        val entity = TransferHistoryEntity(
            fileName = fileName,
            fileSize = fileSize,
            fileType = null,
            category = FileCategory.OTHERS, // Simple heuristic, could be refined
            direction = TransferDirection.RECEIVE,
            peerName = "Web Client",
            peerAddress = "Unknown",
            status = TransferStatus.COMPLETED
        )
        // Note: Running blocking I/O on NanoHTTPD thread is okay for simple records
        // but in a production app, use a dedicated scope.
        kotlinx.coroutines.runBlocking {
            historyDao.insert(entity)
        }
    }
}
