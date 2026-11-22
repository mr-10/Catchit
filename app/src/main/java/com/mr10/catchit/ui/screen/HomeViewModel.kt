package com.mr10.catchit.ui.screen

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.os.Build
import android.os.IBinder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mr10.catchit.data.model.ActiveTransfer
import com.mr10.catchit.data.model.CatchItFile
import com.mr10.catchit.network.NetworkUtils
import com.mr10.catchit.network.QRGenerator
import com.mr10.catchit.service.TransferService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val _isServerRunning = MutableStateFlow(false)
    val isServerRunning: StateFlow<Boolean> = _isServerRunning.asStateFlow()

    private val _webServerPort = MutableStateFlow(8080)
    val webServerPort: StateFlow<Int> = _webServerPort.asStateFlow()

    private val _ipAddress = MutableStateFlow<String?>(null)
    val ipAddress: StateFlow<String?> = _ipAddress.asStateFlow()

    private val _qrCode = MutableStateFlow<Bitmap?>(null)
    val qrCode: StateFlow<Bitmap?> = _qrCode.asStateFlow()

    private val _serverPassword = MutableStateFlow<String?>(null)
    val serverPassword: StateFlow<String?> = _serverPassword.asStateFlow()

    private val _assistantMessage = MutableStateFlow("LinkCore: Waiting to start...")
    val assistantMessage: StateFlow<String> = _assistantMessage.asStateFlow()

    private val _connectionPin = MutableStateFlow("")
    val connectionPin: StateFlow<String> = _connectionPin.asStateFlow()

    private val _pendingRequest = MutableStateFlow<String?>(null)
    val pendingRequest: StateFlow<String?> = _pendingRequest.asStateFlow()

    private val _activeTransfers = MutableStateFlow<Map<String, ActiveTransfer>>(emptyMap())
    val activeTransfers: StateFlow<Map<String, ActiveTransfer>> = _activeTransfers.asStateFlow()

    private var transferService: TransferService? = null
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as TransferService.LocalBinder
            transferService = binder.getService()
            viewModelScope.launch {
                transferService?.serverStatus?.collect { running ->
                    _isServerRunning.value = running
                    if (running) {
                        updateConnectionInfo()
                    }
                }
            }
            viewModelScope.launch {
                transferService?.webServerPort?.collect { port ->
                    _webServerPort.value = port
                    updateConnectionInfo()
                }
            }
            viewModelScope.launch {
                transferService?.serverPassword?.collect { password ->
                    _serverPassword.value = password
                }
            }
            viewModelScope.launch {
                transferService?.handshakeRequest?.collect { device ->
                    if (device != null) {
                        notifyRequest(device)
                        transferService?.clearHandshake()
                    }
                }
            }
            viewModelScope.launch {
                transferService?.getActiveTransfers()?.collect { transfers ->
                    _activeTransfers.value = transfers
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            transferService = null
        }
    }

    init {
        val intent = Intent(application, TransferService::class.java)
        application.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    fun toggleServer(password: String? = null) {
        val context = getApplication<Application>()
        val intent = Intent(context, TransferService::class.java)
        if (_isServerRunning.value) {
            intent.action = TransferService.ACTION_STOP
            context.startService(intent)
            _assistantMessage.value = "LinkCore: Server stopped."
        } else {
            intent.action = TransferService.ACTION_START
            intent.putExtra(TransferService.EXTRA_PASSWORD, password)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            startLinkCoreSession(password)
        }
    }

    private fun startLinkCoreSession(password: String? = null) {
        val pin = (1000..9999).random().toString()
        _connectionPin.value = pin
        val baseMsg = if (password != null) "Web Sharing active with password protection." else "LinkCore Active."
        _assistantMessage.value = "$baseMsg Use PIN $pin or scan the QR code to establish a secure link."
    }

    fun notifyRequest(deviceName: String) {
        _pendingRequest.value = deviceName
        _assistantMessage.value = "LinkCore: Incoming request from $deviceName."
    }

    fun acceptConnection() {
        _assistantMessage.value = "Link established. Preparing for high-speed transfer..."
        _pendingRequest.value = null
    }

    fun updateSharedFiles(files: List<CatchItFile>) {
        transferService?.updateSharedFiles(files)
    }

    fun rejectConnection() {
        _assistantMessage.value = "Connection rejected. Waiting for a trusted device."
        _pendingRequest.value = null
    }

    private fun updateConnectionInfo() {
        val ip = NetworkUtils.getLocalIpAddress()
        val port = _webServerPort.value
        _ipAddress.value = ip
        if (ip != null) {
            val url = "http://$ip:$port"
            _qrCode.value = QRGenerator.generateQRCode(url)
        }
    }

    override fun onCleared() {
        super.onCleared()
        getApplication<Application>().unbindService(serviceConnection)
    }
}
