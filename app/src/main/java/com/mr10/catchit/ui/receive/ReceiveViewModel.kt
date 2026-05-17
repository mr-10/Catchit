package com.mr10.catchit.ui.receive

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mr10.catchit.data.remote.DownloadState
import com.mr10.catchit.data.remote.FileDownloader
import com.mr10.catchit.data.remote.FileServer
import com.mr10.catchit.domain.model.FileItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject

sealed class ReceiveUiState {
    data object Idle : ReceiveUiState()
    data object Loading : ReceiveUiState()
    data object Empty : ReceiveUiState()
    data class Success(val files: List<FileItem>) : ReceiveUiState()
    data class Error(val message: String, val canRetry: Boolean) : ReceiveUiState()
}

@HiltViewModel
class ReceiveViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileDownloader: FileDownloader,
    okHttpClient: OkHttpClient
) : ViewModel() {

    private val _uiState = MutableStateFlow<ReceiveUiState>(ReceiveUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val _ip = MutableStateFlow("")
    val ip = _ip.asStateFlow()

    private val clientWithTimeout = okHttpClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun openWifiSettings() {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun connect(ip: String, port: Int = FileServer.PORT) {
        _ip.value = ip
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = ReceiveUiState.Loading
            try {
                val url = "http://$ip:$port/files"
                val request = Request.Builder().url(url).build()
                clientWithTimeout.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string()
                        if (body != null) {
                            val type = object : TypeToken<List<FileItem>>() {}.type
                            val fileList: List<FileItem> = Gson().fromJson(body, type)

                            if (fileList.isEmpty()) {
                                _uiState.value = ReceiveUiState.Empty
                            } else {
                                _uiState.value = ReceiveUiState.Success(fileList)
                            }
                        } else {
                            _uiState.value = ReceiveUiState.Error("Empty response from sender", true)
                        }
                    } else {
                        _uiState.value = ReceiveUiState.Error("Server returned ${response.code}", true)
                    }
                }
            } catch (e: Exception) {
                _uiState.value = ReceiveUiState.Error("Could not connect to sender: ${e.message}", true)
            }
        }
    }

    fun downloadFile(fileItem: FileItem, destinationDir: File) {
        viewModelScope.launch {
            val dest = File(destinationDir, fileItem.name)
            fileDownloader.downloadFile(
                url = "http://${_ip.value}:${FileServer.PORT}/download?path=${fileItem.path}",
                destinationFile = dest,
                fileName = fileItem.name,
                fileSize = fileItem.size
            )
        }
    }
}
