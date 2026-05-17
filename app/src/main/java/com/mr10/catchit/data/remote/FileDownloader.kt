package com.mr10.catchit.data.remote

import android.content.Context
import com.mr10.catchit.data.local.TransferEntity
import com.mr10.catchit.data.repository.TransferRepositoryImpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile

sealed class DownloadState {
    data object Idle : DownloadState()
    data class Progress(val percentage: Int, val speedMbps: Float) : DownloadState()
    data class Done(val localPath: String) : DownloadState()
    data class Error(val message: String) : DownloadState()
}

class FileDownloader(
    private val client: OkHttpClient,
    private val repository: TransferRepositoryImpl
) {

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

    private val _currentFileName = MutableStateFlow("")
    val currentFileName: StateFlow<String> = _currentFileName.asStateFlow()

    suspend fun downloadFile(
        url: String,
        destinationFile: File,
        fileName: String,
        fileSize: Long,
        resume: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        _currentFileName.value = fileName
        
        val startByte = if (resume && destinationFile.exists()) destinationFile.length() else 0L
        
        val requestBuilder = Request.Builder().url(url)
        if (startByte > 0) {
            requestBuilder.header("Range", "bytes=$startByte-")
        }
        
        val request = requestBuilder.build()
        
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful && response.code != 206) {
                    _downloadState.value = DownloadState.Error("Server returned ${response.code}")
                    return@withContext false
                }
                
                val body = response.body ?: return@withContext false
                val totalBytes = (body.contentLength().takeIf { it != -1L } ?: 0L) + startByte
                var bytesDownloaded = startByte
                val startTime = System.currentTimeMillis()
                
                body.byteStream().use { inputStream ->
                    val raf = RandomAccessFile(destinationFile, "rw")
                    raf.seek(startByte)
                    
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        raf.write(buffer, 0, bytesRead)
                        bytesDownloaded += bytesRead
                        
                        val now = System.currentTimeMillis()
                        val durationSec = (now - startTime) / 1000f
                        val speedMbps = if (durationSec > 0) ((bytesDownloaded - startByte) / 1024f / 1024f) / durationSec else 0f
                        
                        val percentage = if (totalBytes > 0) (bytesDownloaded * 100 / totalBytes).toInt() else 0
                        _downloadState.value = DownloadState.Progress(percentage, speedMbps)
                    }
                    raf.close()
                }
                
                // Save to history on success
                repository.insertTransfer(
                    TransferEntity(
                        fileName = fileName,
                        fileSize = fileSize,
                        filePath = destinationFile.absolutePath,
                        direction = "RECEIVE",
                        status = "SUCCESS"
                    )
                )

                _downloadState.value = DownloadState.Done(destinationFile.absolutePath)
                true
            }
        } catch (e: Exception) {
            _downloadState.value = DownloadState.Error(e.message ?: "Unknown error")
            false
        }
    }
}
