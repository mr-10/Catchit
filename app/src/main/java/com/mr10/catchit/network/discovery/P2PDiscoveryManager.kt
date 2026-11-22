package com.mr10.catchit.network.discovery

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap

data class DiscoveredDevice(
    val id: String,
    val name: String,
    val ip: String,
    val port: Int,
    val lastSeen: Long = System.currentTimeMillis()
)

class P2PDiscoveryManager(private val context: Context) {
    private val TAG = "P2PDiscovery"
    private val MULTICAST_GROUP = "239.255.255.250" // Standard SSDP-like group
    private val DISCOVERY_PORT = 8888
    private val BEACON_INTERVAL = 2000L
    private val DEVICE_TIMEOUT = 10000L

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var broadcastJob: Job? = null
    private var listenJob: Job? = null

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val discoveredDevices = _discoveredDevices.asStateFlow()

    private val devicesMap = ConcurrentHashMap<String, DiscoveredDevice>()

    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val multicastLock: WifiManager.MulticastLock = 
        wifiManager.createMulticastLock("CatchItDiscoveryLock").apply { setReferenceCounted(true) }

    fun start(deviceName: String, localIp: String, tcpPort: Int) {
        if (!multicastLock.isHeld) multicastLock.acquire()
        
        startBroadcasting(deviceName, localIp, tcpPort)
        startListening()
        startTimeoutCleaner()
    }

    fun stop() {
        broadcastJob?.cancel()
        listenJob?.cancel()
        scope.cancel()
        if (multicastLock.isHeld) multicastLock.release()
    }

    private fun startBroadcasting(name: String, ip: String, port: Int) {
        broadcastJob = scope.launch {
            val socket = DatagramSocket()
            val group = InetAddress.getByName(MULTICAST_GROUP)
            val payload = JSONObject().apply {
                put("id", android.os.Build.SERIAL.takeIf { it != android.os.Build.UNKNOWN } ?: android.os.Build.ID)
                put("name", name)
                put("ip", ip)
                put("port", port)
            }.toString().toByteArray()

            while (isActive) {
                try {
                    val packet = DatagramPacket(payload, payload.size, group, DISCOVERY_PORT)
                    socket.send(packet)
                } catch (e: Exception) {
                    Log.e(TAG, "Broadcast error: ${e.message}")
                }
                delay(BEACON_INTERVAL)
            }
            socket.close()
        }
    }

    private fun startListening() {
        listenJob = scope.launch {
            val buffer = ByteArray(2048)
            val socket = DatagramSocket(DISCOVERY_PORT)
            socket.reuseAddress = true
            
            Log.d(TAG, "Discovery listener started on port $DISCOVERY_PORT")

            while (isActive) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    
                    val data = String(packet.data, 0, packet.length)
                    val json = JSONObject(data)
                    
                    val device = DiscoveredDevice(
                        id = json.getString("id"),
                        name = json.getString("name"),
                        ip = json.getString("ip"),
                        port = json.getInt("port"),
                        lastSeen = System.currentTimeMillis()
                    )
                    
                    // Don't discover self
                    if (device.ip != NetworkUtils.getLocalIpAddress()) {
                        devicesMap[device.id] = device
                        _discoveredDevices.value = devicesMap.values.toList()
                    }
                } catch (e: Exception) {
                    if (isActive) Log.e(TAG, "Listen error: ${e.message}")
                }
            }
            socket.close()
        }
    }

    private fun startTimeoutCleaner() {
        scope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val removed = devicesMap.entries.removeIf { now - it.value.lastSeen > DEVICE_TIMEOUT }
                if (removed) {
                    _discoveredDevices.value = devicesMap.values.toList()
                }
                delay(5000)
            }
        }
    }
}

// Inline NetworkUtils if not accessible or to avoid dependency issues for this snippet
object NetworkUtils {
    fun getLocalIpAddress(): String? {
        // Implementation already exists in project, but adding here as a helper if needed
        return com.mr10.catchit.network.NetworkUtils.getLocalIpAddress()
    }
}
