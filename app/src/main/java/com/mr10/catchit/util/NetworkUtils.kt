package com.mr10.catchit.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Locale

object NetworkUtils {

    fun getLocalIpAddress(context: Context): String {
        // Try all network interfaces first (most reliable for Hotspot)
        val interfaceIp = getIpFromInterfaces()
        if (interfaceIp != "0.0.0.0") return interfaceIp

        return getLocalIpFallback(context).takeIf { it != "0.0.0.0" }
            ?: getLocalIpBackup(context)
    }

    private fun getIpFromInterfaces(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                if (networkInterface.isLoopback || !networkInterface.isUp) continue
                
                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (address is Inet4Address && !address.isLoopbackAddress) {
                        val ip = address.hostAddress ?: continue
                        // Priority: Hotspot interface (usually starts with 192.168.43 or similar)
                        if (ip.startsWith("192.168.")) return ip
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return "0.0.0.0"
    }

    private fun getLocalIpFallback(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork
        val lp = cm.getLinkProperties(activeNetwork) ?: return "0.0.0.0"
        return lp.linkAddresses
            .firstOrNull { it.address is Inet4Address }
            ?.address?.hostAddress ?: "0.0.0.0"
    }

    private fun getLocalIpBackup(context: Context): String {
        return try {
            val wifiManager = context.applicationContext
                .getSystemService(Context.WIFI_SERVICE) as WifiManager
            val dhcp = wifiManager.dhcpInfo
            val ipInt = dhcp.ipAddress
            if (ipInt == 0) return "0.0.0.0"
            // DhcpInfo returns little-endian int, convert correctly
            String.format(
                Locale.US,
                "%d.%d.%d.%d",
                ipInt and 0xff,
                ipInt shr 8 and 0xff,
                ipInt shr 16 and 0xff,
                ipInt shr 24 and 0xff
            )
        } catch (e: Exception) {
            "0.0.0.0"
        }
    }
}
