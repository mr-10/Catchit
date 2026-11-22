package com.mr10.catchit.network

import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Collections

object NetworkUtils {
    fun getLocalIpAddress(): String? {
        try {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            var fallbackIp: String? = null

            for (intf in interfaces) {
                if (intf.isLoopback || !intf.isUp) continue
                val name = intf.name.lowercase()
                val addrs = Collections.list(intf.inetAddresses)

                for (addr in addrs) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val host = addr.hostAddress ?: continue
                        if (name.contains("wlan") || name.contains("ap") || name.contains("p2p") || name.contains("swlan")) {
                            return host
                        }
                        if (fallbackIp == null && !name.contains("rmnet") && !name.contains("dummy")) {
                            fallbackIp = host
                        }
                    }
                }
            }
            return fallbackIp
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        return null
    }
}
