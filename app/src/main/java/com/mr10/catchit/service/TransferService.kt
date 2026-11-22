package com.mr10.catchit.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.content.pm.ServiceInfo
import android.media.MediaScannerConnection
import android.util.Log
import androidx.core.app.NotificationCompat
import com.mr10.catchit.R
import com.mr10.catchit.data.model.ActiveTransfer
import com.mr10.catchit.data.model.CatchItFile
import com.mr10.catchit.network.NetworkUtils
import com.mr10.catchit.network.discovery.DiscoveredDevice
import com.mr10.catchit.network.discovery.P2PDiscoveryManager
import com.mr10.catchit.network.server.CatchItServer
import com.mr10.catchit.network.server.WebShareServer
import com.mr10.catchit.network.transfer.P2PTransferManager
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class TransferService : Service() {

    private var server: CatchItServer? = null
    private var webServer: WebShareServer? = null
    private var p2pDiscoveryManager: P2PDiscoveryManager? = null
    private var p2pTransferManager: P2PTransferManager? = null

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _discoveredDevices.asStateFlow()
    private val _serverStatus = MutableStateFlow(false)
    val serverStatus: StateFlow<Boolean> = _serverStatus

    private val _webServerPort = MutableStateFlow(8080)
    val webServerPort: StateFlow<Int> = _webServerPort.asStateFlow()

    private val _serverPassword = MutableStateFlow<String?>(null)
    val serverPassword: StateFlow<String?> = _serverPassword.asStateFlow()

    private val _handshakeRequest = MutableStateFlow<String?>(null)
    val handshakeRequest: StateFlow<String?> = _handshakeRequest.asStateFlow()

    fun clearHandshake() {
        _handshakeRequest.value = null
    }

    fun updateSharedFiles(files: List<CatchItFile>) {
        server?.setSharedFiles(files)
        webServer?.setSharedFiles(files)
    }

    fun getActiveTransfers(): StateFlow<Map<String, ActiveTransfer>> {
        return webServer?.activeTransfers ?: MutableStateFlow<Map<String, ActiveTransfer>>(emptyMap()).asStateFlow()
    }

    private val binder = LocalBinder()

    inner class LocalBinder : Binder() {
        fun getService(): TransferService = this@TransferService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        p2pDiscoveryManager = P2PDiscoveryManager(this)
        p2pTransferManager = P2PTransferManager()
        
        MainScope().launch {
            p2pDiscoveryManager?.discoveredDevices?.collect {
                _discoveredDevices.value = it
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val password = intent?.getStringExtra(EXTRA_PASSWORD)
        when (action) {
            ACTION_START -> startServer(password)
            ACTION_STOP -> stopServer()
        }
        return START_STICKY
    }

    private fun startServer(password: String? = null) {
        if (server == null && webServer == null) {
            _serverPassword.value = password
            server = CatchItServer(this, port = 8088, password = password) { device ->
                _handshakeRequest.value = device
            }
            
            val downloadDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "CatchIt")
            if (!downloadDir.exists()) downloadDir.mkdirs()

            webServer = WebShareServer(this, initialPort = 8080, rootDir = downloadDir.absolutePath)
            
            val localIp = NetworkUtils.getLocalIpAddress() ?: "127.0.0.1"
            p2pDiscoveryManager?.start(Build.MODEL, localIp, 50000)
            
            p2pTransferManager?.startServer(downloadDir) { file ->
                Log.d("TransferService", "P2P File received: ${file.absolutePath}")
                MediaScannerConnection.scanFile(this, arrayOf(file.absolutePath), null, null)
            }

            try {
                try {
                    server?.start()
                } catch (e: Exception) {
                    Log.w("TransferService", "CatchItServer start warning: ${e.message}")
                }

                val webStarted = webServer?.startServer(password) == true
                if (webServer != null) {
                    _webServerPort.value = webServer!!.boundPort
                }

                _serverStatus.value = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        createNotification(),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                } else {
                    startForeground(NOTIFICATION_ID, createNotification())
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _serverStatus.value = false
            }
        }
    }

    private fun stopServer() {
        server?.stop()
        server = null
        webServer?.stopServer()
        webServer = null
        p2pDiscoveryManager?.stop()
        p2pTransferManager?.stopServer()
        _serverStatus.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotification(): Notification {
        val ip = NetworkUtils.getLocalIpAddress() ?: "Unknown IP"
        val port = webServer?.boundPort ?: 8080
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("CatchIt Server Running")
            .setContentText("Share files at http://$ip:$port")
            .setSmallIcon(R.drawable.logo_catchit_fg_v1)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "CatchIt File Transfer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Status of file sharing server"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopServer()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.mr10.catchit.ACTION_START"
        const val ACTION_STOP = "com.mr10.catchit.ACTION_STOP"
        const val EXTRA_PASSWORD = "com.mr10.catchit.EXTRA_PASSWORD"
        private const val CHANNEL_ID = "transfer_channel"
        private const val NOTIFICATION_ID = 1
    }
}
