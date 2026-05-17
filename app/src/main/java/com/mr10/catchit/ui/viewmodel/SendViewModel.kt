package com.mr10.catchit.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mr10.catchit.data.remote.FileServer
import com.mr10.catchit.domain.model.DeviceFile
import com.mr10.catchit.domain.model.FileItem
import com.mr10.catchit.domain.model.FileType
import com.mr10.catchit.service.CatchItTransferService
import com.mr10.catchit.util.FileUtils
import com.mr10.catchit.util.NetworkUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SendViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileServer: FileServer
) : ViewModel() {
    private val _selectedFiles = MutableStateFlow<Set<FileItem>>(emptySet())
    val selectedFiles = _selectedFiles.asStateFlow()

    private val _isHotspotReady = MutableStateFlow(false)
    val isHotspotReady = _isHotspotReady.asStateFlow()

    private val _installedApps = MutableStateFlow<List<DeviceFile>>(emptyList())
    val installedApps = _installedApps.asStateFlow()

    init {
        loadApps()
    }

    private fun loadApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = FileUtils.getApps(context)
        }
    }

    fun toggleSelection(file: FileItem) {
        val current = _selectedFiles.value.toMutableSet()
        if (current.any { it.path == file.path }) {
            current.removeIf { it.path == file.path }
        } else {
            current.add(file)
        }
        _selectedFiles.value = current
    }

    fun clearAll() {
        _selectedFiles.value = emptySet()
    }

    fun openHotspotSettings() {
        val intent = Intent().apply {
            action = Settings.ACTION_WIRELESS_SETTINGS
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val tetherIntent = Intent().apply {
            setClassName("com.android.settings", "com.android.settings.TetherSettings")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(tetherIntent)
        } catch (e: Exception) {
            context.startActivity(intent)
        }
    }

    fun checkHotspotReady() {
        val ip = NetworkUtils.getLocalIpAddress(context)
        _isHotspotReady.value = ip != "0.0.0.0"
    }

    fun startSharing() {
        fileServer.setFiles(_selectedFiles.value.toList())
        if (!fileServer.isServerRunning()) {
            try {
                fileServer.start()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        val intent = Intent(context, CatchItTransferService::class.java)
        context.startForegroundService(intent)
    }

    fun stopSharing() {
        fileServer.stop()
        context.stopService(Intent(context, CatchItTransferService::class.java))
    }
    
    fun getLocalIp(): String {
        return NetworkUtils.getLocalIpAddress(context)
    }
}
