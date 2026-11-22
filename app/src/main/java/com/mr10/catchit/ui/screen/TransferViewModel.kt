package com.mr10.catchit.ui.screen

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mr10.catchit.data.model.CatchItFile
import com.mr10.catchit.network.discovery.DiscoveredDevice
import com.mr10.catchit.network.pairing.WifiPairingManager
import com.mr10.catchit.network.transfer.P2PTransferManager
import com.mr10.catchit.service.TransferService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import okio.source
import org.json.JSONObject
import java.io.File
import java.io.IOException

data class TransferItem(
    val file: CatchItFile,
    val progress: Float = 0f,
    val speed: String = "0 B/s",
    val status: String = "Waiting..."
)

class TransferViewModel(application: Application) : AndroidViewModel(application) {
    private val wifiPairingManager = WifiPairingManager(application)
    private val p2pTransferManager = P2PTransferManager()
    private val client = OkHttpClient()

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _discoveredDevices.asStateFlow()

    private var transferService: TransferService? = null
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as TransferService.LocalBinder
            transferService = binder.getService()
            
            // Collect discovered devices from service
            viewModelScope.launch {
                transferService?.discoveredDevices?.collectLatest { devices ->
                    _discoveredDevices.value = devices
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            transferService = null
        }
    }

    init {
        // Bind to TransferService to handle background tasks and discovery
        val intent = Intent(application, TransferService::class.java)
        application.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    override fun onCleared() {
        super.onCleared()
        getApplication<Application>().unbindService(serviceConnection)
    }

    val transferItems = mutableStateListOf<TransferItem>()

    private val _isTransferring = MutableStateFlow(false)
    val isTransferring: StateFlow<Boolean> = _isTransferring.asStateFlow()

    private val _totalProgress = MutableStateFlow(0f)
    val totalProgress: StateFlow<Float> = _totalProgress.asStateFlow()

    private val _currentSpeed = MutableStateFlow("0 B/s")
    val currentSpeed: StateFlow<String> = _currentSpeed.asStateFlow()

    private val _timeRemaining = MutableStateFlow("Calculating...")
    val timeRemaining: StateFlow<String> = _timeRemaining.asStateFlow()

    val speedHistory = mutableStateListOf<Float>()

    fun setFiles(files: List<CatchItFile>) {
        transferItems.clear()
        files.forEach { file ->
            transferItems.add(TransferItem(file))
        }
    }

    fun startAutomatedTransfer(qrResult: String) {
        viewModelScope.launch {
            try {
                val json = JSONObject(qrResult)
                val ip = json.getString("ip")
                startP2PTransfer(ip)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun startP2PTransfer(ip: String) {
        _isTransferring.value = true
        // TODO: Implement actual multi-file transfer logic in P2PTransferManager
        viewModelScope.launch(Dispatchers.IO) {
            // Placeholder loop to simulate progress until P2PTransferManager is updated
            transferItems.forEachIndexed { index, item ->
                for (i in 1..10) {
                    kotlinx.coroutines.delay(200)
                    viewModelScope.launch(Dispatchers.Main) {
                        transferItems[index] = transferItems[index].copy(
                            progress = i / 10f,
                            status = "Transferring..."
                        )
                    }
                }
                viewModelScope.launch(Dispatchers.Main) {
                    transferItems[index] = transferItems[index].copy(status = "Completed")
                }
            }
            _isTransferring.value = false
        }
    }
}
