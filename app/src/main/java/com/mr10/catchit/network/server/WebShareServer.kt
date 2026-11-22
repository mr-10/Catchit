package com.mr10.catchit.network.server

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.util.Base64
import android.util.Log
import androidx.room.Room
import com.mr10.catchit.data.local.AppDatabase
import com.mr10.catchit.data.local.entity.TransferDirection
import com.mr10.catchit.data.local.entity.TransferHistoryEntity
import com.mr10.catchit.data.local.entity.TransferStatus
import com.mr10.catchit.data.model.ActiveTransfer
import com.mr10.catchit.data.model.CatchItFile
import com.mr10.catchit.data.model.FileCategory
import com.mr10.catchit.data.util.StorageEngine
import com.mr10.catchit.data.util.ThumbnailProvider
import com.mr10.catchit.network.NetworkUtils
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.*
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class WebShareServer(
    private val context: Context,
    private var initialPort: Int = 8080,
    private val rootDir: String
) : NanoHTTPD(initialPort) {

    private var sharedFiles: List<CatchItFile> = emptyList()
    private var password: String? = null
    var isRunning = false
        private set
    var boundPort: Int = initialPort
        private set

    private val db by lazy {
        Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        ).build()
    }

    private val _activeTransfersMap = MutableStateFlow<Map<String, ActiveTransfer>>(emptyMap())
    val activeTransfers: StateFlow<Map<String, ActiveTransfer>> = _activeTransfersMap.asStateFlow()

    fun setSharedFiles(files: List<CatchItFile>) {
        this.sharedFiles = files
    }

    fun startServer(pwd: String? = null): Boolean {
        this.password = pwd
        if (isRunning) return true

        val portsToTry = listOf(initialPort, 8080, 8081, 8082, 8088, 8089)
        for (p in portsToTry.distinct()) {
            try {
                val field = NanoHTTPD::class.java.getDeclaredField("myPort")
                field.isAccessible = true
                field.setInt(this, p)

                start(SOCKET_READ_TIMEOUT, false)
                isRunning = true
                boundPort = p
                Log.i("WebShare", "WebShareServer successfully started at http://${NetworkUtils.getLocalIpAddress()}:$p")
                return true
            } catch (e: Exception) {
                Log.w("WebShare", "Port $p unavailable, trying next port...", e)
            }
        }
        Log.e("WebShare", "Failed to bind WebShareServer on any port")
        return false
    }

    fun stopServer() {
        if (isRunning) {
            try {
                stop()
            } catch (e: Exception) {
                Log.e("WebShare", "Error stopping server", e)
            }
            isRunning = false
            Log.i("WebShare", "WebShareServer stopped")
        }
    }

    override fun serve(session: IHTTPSession): Response {
        val uri = session.uri
        val method = session.method

        // Password Authentication Guard
        if (password != null && !isAuthorized(session)) {
            val response = newFixedLengthResponse(
                Response.Status.UNAUTHORIZED,
                "text/html",
                "<html><body><h1>401 Unauthorized</h1><p>Password required to access CatchIt Web Share.</p></body></html>"
            )
            response.addHeader("WWW-Authenticate", "Basic realm=\"CatchIt Web Share\"")
            return response
        }

        val response = when {
            // Asset Routes
            uri == "/" || uri == "/index.html" -> serveAsset("web/index.html", "text/html")
            uri == "/style.css" -> serveAsset("web/style.css", "text/css")
            uri == "/app.js" -> serveAsset("web/app.js", "application/javascript")
            uri == "/download-app" -> serveCatchItApk()

            // API: Session Info
            uri == "/api/session" -> {
                val json = """
                    {
                        "ready": true,
                        "deviceName": "${escapeJson(Build.MODEL)}",
                        "ip": "${NetworkUtils.getLocalIpAddress() ?: ""}",
                        "port": $boundPort
                    }
                """.trimIndent()
                newFixedLengthResponse(Response.Status.OK, "application/json", json)
            }

            // API: Shared Files Manifest
            uri == "/api/files" || uri == "/api/shared-files" -> {
                newFixedLengthResponse(Response.Status.OK, "application/json", generateFilesJson())
            }

            // API: Thumbnail
            uri.startsWith("/thumb/") -> {
                val id = uri.substringAfterLast("/").toLongOrNull()
                val file = sharedFiles.find { it.id == id }
                if (file != null) {
                    serveThumbnail(file)
                } else {
                    newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not Found")
                }
            }

            // API: Single File Download
            uri.startsWith("/api/download/") || uri.startsWith("/download/") -> {
                val id = uri.substringAfterLast("/").toLongOrNull()
                val file = sharedFiles.find { it.id == id }
                if (file != null) {
                    serveFile(file, session)
                } else {
                    newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File not found")
                }
            }

            // API: Batch Files Download (ZIP)
            uri == "/api/download-batch" -> {
                val idsParam = session.parameters["ids"]?.firstOrNull() ?: ""
                val ids = idsParam.split(",").mapNotNull { it.trim().toLongOrNull() }
                val targetFiles = sharedFiles.filter { ids.contains(it.id) }
                if (targetFiles.isNotEmpty()) {
                    serveBatchZip(targetFiles)
                } else {
                    newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "No valid file IDs provided")
                }
            }

            // API: File Upload to Phone
            (method == Method.POST || method == Method.PUT) && (uri == "/upload" || uri == "/api/upload") -> {
                handleUpload(session)
            }

            // API: Transfer Status List
            uri == "/api/transfers" -> {
                newFixedLengthResponse(Response.Status.OK, "application/json", generateTransfersJson())
            }

            else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "404 Not Found")
        }

        // Add CORS Headers for network clients
        response.addHeader("Access-Control-Allow-Origin", "*")
        response.addHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        response.addHeader("Access-Control-Allow-Headers", "Content-Type, Authorization")
        return response
    }

    private fun isAuthorized(session: IHTTPSession): Boolean {
        val authHeader = session.headers["authorization"] ?: return false
        if (!authHeader.startsWith("Basic ")) return false
        return try {
            val base64Credentials = authHeader.substring(6)
            val credentials = String(Base64.decode(base64Credentials, Base64.DEFAULT))
            val parts = credentials.split(":", limit = 2)
            parts.size == 2 && parts[1] == password
        } catch (e: Exception) {
            false
        }
    }

    private fun serveAsset(assetPath: String, mimeType: String): Response {
        return try {
            val inputStream = context.assets.open(assetPath)
            newChunkedResponse(Response.Status.OK, mimeType, inputStream)
        } catch (e: Exception) {
            Log.e("WebShareServer", "Error serving asset $assetPath: ${e.message}")
            newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Asset Not Found: $assetPath")
        }
    }

    private fun serveCatchItApk(): Response {
        return try {
            val apkPath = context.applicationInfo.sourceDir
            val apkFile = File(apkPath)
            if (apkFile.exists()) {
                val inputStream = FileInputStream(apkFile)
                val response = newChunkedResponse(Response.Status.OK, "application/vnd.android.package-archive", inputStream)
                response.addHeader("Content-Disposition", "attachment; filename=\"CatchIt_v3.1.apk\"")
                response.addHeader("Content-Length", apkFile.length().toString())
                response
            } else {
                newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "CatchIt APK not found")
            }
        } catch (e: Exception) {
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Error serving APK: ${e.message}")
        }
    }

    private fun serveThumbnail(file: CatchItFile): Response {
        return runBlocking {
            try {
                val filePath = file.path ?: ""
                val bitmap = if (filePath.isNotEmpty() && File(filePath).exists()) {
                    ThumbnailProvider.getThumbnail(context, File(filePath))
                } else {
                    null
                }

                if (bitmap != null) {
                    val bos = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 75, bos)
                    val data = bos.toByteArray()
                    newFixedLengthResponse(Response.Status.OK, "image/jpeg", ByteArrayInputStream(data), data.size.toLong())
                } else {
                    newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "No Thumbnail")
                }
            } catch (e: Exception) {
                newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Thumbnail Error: ${e.message}")
            }
        }
    }

    private fun serveFile(file: CatchItFile, session: IHTTPSession): Response {
        return try {
            val inputStream = context.contentResolver.openInputStream(file.uri)
            if (inputStream != null) {
                val transferId = "send_${file.id}_${System.currentTimeMillis()}"
                updateActiveTransfer(
                    ActiveTransfer(
                        id = transferId,
                        fileName = file.name,
                        fileSize = file.size,
                        bytesTransferred = 0,
                        progress = 0f,
                        direction = TransferDirection.SEND,
                        status = TransferStatus.ONGOING,
                        peerAddress = session.remoteIpAddress ?: "Web Receiver"
                    )
                )

                val trackingStream = ProgressTrackingInputStream(inputStream, file.size) { bytesRead ->
                    val progressPercent = ((bytesRead.toFloat() / file.size.coerceAtLeast(1)) * 100f).coerceIn(0f, 100f)
                    val isDone = bytesRead >= file.size
                    val status = if (isDone) TransferStatus.COMPLETED else TransferStatus.ONGOING
                    updateActiveTransfer(
                        ActiveTransfer(
                            id = transferId,
                            fileName = file.name,
                            fileSize = file.size,
                            bytesTransferred = bytesRead,
                            progress = progressPercent,
                            direction = TransferDirection.SEND,
                            status = status,
                            peerAddress = session.remoteIpAddress ?: "Web Receiver"
                        )
                    )

                    if (isDone) {
                        recordHistoryInDb(
                            fileName = file.name,
                            fileSize = file.size,
                            fileType = file.mimeType,
                            category = file.category,
                            direction = TransferDirection.SEND,
                            peerName = "Web Receiver",
                            peerAddress = session.remoteIpAddress ?: "Web Client",
                            status = TransferStatus.COMPLETED
                        )
                    }
                }

                val response = newChunkedResponse(Response.Status.OK, file.mimeType ?: "application/octet-stream", trackingStream)
                response.addHeader("Content-Disposition", "attachment; filename=\"${sanitizeFilename(file.name)}\"")
                response.addHeader("Content-Length", file.size.toString())
                response
            } else {
                newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Could not open file URI")
            }
        } catch (e: Exception) {
            Log.e("WebShareServer", "Error serving file ${file.name}: ${e.message}")
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Error serving file: ${e.message}")
        }
    }

    private fun serveBatchZip(files: List<CatchItFile>): Response {
        val pipeIn = PipedInputStream()
        val pipeOut = PipedOutputStream(pipeIn)

        GlobalScope.launch(Dispatchers.IO) {
            ZipOutputStream(BufferedOutputStream(pipeOut)).use { zos ->
                val buffer = ByteArray(8192)
                for (file in files) {
                    try {
                        context.contentResolver.openInputStream(file.uri)?.use { fis ->
                            val entryName = sanitizeFilename(file.name)
                            zos.putNextEntry(ZipEntry(entryName))
                            var read: Int
                            while (fis.read(buffer).also { read = it } != -1) {
                                zos.write(buffer, 0, read)
                            }
                            zos.closeEntry()
                        }
                    } catch (e: Exception) {
                        Log.e("WebShareServer", "Error adding file ${file.name} to ZIP", e)
                    }
                }
            }
        }

        val response = newChunkedResponse(Response.Status.OK, "application/zip", pipeIn)
        response.addHeader("Content-Disposition", "attachment; filename=\"CatchIt_Shared_Files.zip\"")
        return response
    }

    private fun handleUpload(session: IHTTPSession): Response {
        val files = HashMap<String, String>()
        return try {
            session.parseBody(files)
            val tempPath = files["file"] ?: files.values.firstOrNull() ?: return newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "No file uploaded")
            
            val queryFileName = session.parameters["file"]?.firstOrNull()
            val tempFile = File(tempPath)
            val fileName = queryFileName ?: tempFile.name
            val sanitizedName = sanitizeFilename(fileName)

            val targetDir = File(rootDir)
            if (!targetDir.exists()) targetDir.mkdirs()

            val transferId = "receive_${System.currentTimeMillis()}"
            val fileSize = tempFile.length()

            updateActiveTransfer(
                ActiveTransfer(
                    id = transferId,
                    fileName = sanitizedName,
                    fileSize = fileSize,
                    bytesTransferred = fileSize,
                    progress = 100f,
                    direction = TransferDirection.RECEIVE,
                    status = TransferStatus.ONGOING,
                    peerAddress = session.remoteIpAddress ?: "Web Client"
                )
            )

            runBlocking {
                StorageEngine.saveFile(
                    context = context,
                    sourceFile = tempFile,
                    targetDir = targetDir,
                    targetName = sanitizedName,
                    overwrite = true
                )
            }

            updateActiveTransfer(
                ActiveTransfer(
                    id = transferId,
                    fileName = sanitizedName,
                    fileSize = fileSize,
                    bytesTransferred = fileSize,
                    progress = 100f,
                    direction = TransferDirection.RECEIVE,
                    status = TransferStatus.COMPLETED,
                    peerAddress = session.remoteIpAddress ?: "Web Client"
                )
            )

            recordHistoryInDb(
                fileName = sanitizedName,
                fileSize = fileSize,
                fileType = null,
                category = determineCategory(sanitizedName),
                direction = TransferDirection.RECEIVE,
                peerName = "Web Client",
                peerAddress = session.remoteIpAddress ?: "Web Client",
                status = TransferStatus.COMPLETED
            )

            newFixedLengthResponse(Response.Status.OK, "text/plain", "Upload Successful")
        } catch (e: Exception) {
            Log.e("WebShareServer", "Upload error: ${e.message}", e)
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Upload Failed: ${e.message}")
        }
    }

    private fun updateActiveTransfer(transfer: ActiveTransfer) {
        val current = _activeTransfersMap.value.toMutableMap()
        current[transfer.id] = transfer
        _activeTransfersMap.value = current
    }

    private fun recordHistoryInDb(
        fileName: String,
        fileSize: Long,
        fileType: String?,
        category: FileCategory,
        direction: TransferDirection,
        peerName: String,
        peerAddress: String,
        status: TransferStatus
    ) {
        GlobalScope.launch(Dispatchers.IO) {
            try {
                val entity = TransferHistoryEntity(
                    fileName = fileName,
                    fileSize = fileSize,
                    fileType = fileType,
                    category = category,
                    direction = direction,
                    peerName = peerName,
                    peerAddress = peerAddress,
                    timestamp = System.currentTimeMillis(),
                    status = status
                )
                db.transferHistoryDao().insert(entity)
            } catch (e: Exception) {
                Log.e("WebShareServer", "Failed to record transfer in history DB", e)
            }
        }
    }

    private fun generateFilesJson(): String {
        val sb = StringBuilder("[")
        sharedFiles.forEachIndexed { index, file ->
            sb.append("{")
            sb.append("\"id\":${file.id},")
            sb.append("\"name\":\"${escapeJson(file.name)}\",")
            sb.append("\"size\":${file.size},")
            sb.append("\"category\":\"${file.category.name}\",")
            sb.append("\"mimeType\":\"${escapeJson(file.mimeType ?: "application/octet-stream")}\",")
            sb.append("\"dateModified\":${file.dateModified}")
            sb.append("}")
            if (index < sharedFiles.size - 1) sb.append(",")
        }
        sb.append("]")
        return sb.toString()
    }

    private fun generateTransfersJson(): String {
        val activeList = _activeTransfersMap.value.values.sortedByDescending { it.timestamp }
        val sb = StringBuilder("[")
        activeList.forEachIndexed { index, t ->
            sb.append("{")
            sb.append("\"id\":\"${escapeJson(t.id)}\",")
            sb.append("\"fileName\":\"${escapeJson(t.fileName)}\",")
            sb.append("\"fileSize\":${t.fileSize},")
            sb.append("\"bytesTransferred\":${t.bytesTransferred},")
            sb.append("\"progress\":${t.progress},")
            sb.append("\"direction\":\"${t.direction.name}\",")
            sb.append("\"status\":\"${t.status.name}\",")
            sb.append("\"timestamp\":${t.timestamp}")
            sb.append("}")
            if (index < activeList.size - 1) sb.append(",")
        }
        sb.append("]")
        return sb.toString()
    }

    private fun sanitizeFilename(name: String): String {
        val cleanName = File(name).name
        return cleanName.replace("\"", "").replace("'", "").replace(";", "")
    }

    private fun escapeJson(str: String): String {
        return str.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\b", "\\b")
            .replace("\u000C", "\\f")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
    }

    private fun determineCategory(fileName: String): FileCategory {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic" -> FileCategory.IMAGES
            "mp4", "mkv", "avi", "mov", "webm", "3gp" -> FileCategory.VIDEOS
            "mp3", "wav", "aac", "flac", "ogg", "m4a" -> FileCategory.MUSIC
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt" -> FileCategory.DOCUMENTS
            "apk" -> FileCategory.APPS
            else -> FileCategory.OTHERS
        }
    }
}

class ProgressTrackingInputStream(
    private val delegate: InputStream,
    private val totalSize: Long,
    private val onProgress: (Long) -> Unit
) : InputStream() {
    private var totalRead: Long = 0

    override fun read(): Int {
        val b = delegate.read()
        if (b != -1) {
            totalRead++
            onProgress(totalRead)
        }
        return b
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        val bytesRead = delegate.read(b, off, len)
        if (bytesRead != -1) {
            totalRead += bytesRead
            onProgress(totalRead)
        }
        return bytesRead
    }

    override fun close() {
        delegate.close()
    }
}
