package com.mr10.catchit.network.pairing

import android.content.Context
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log

class HotspotManager(private val context: Context) {

    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private var localOnlyHotspotReservation: WifiManager.LocalOnlyHotspotReservation? = null

    /**
     * Starts a hotspot with specific SSID and Password if possible.
     * On Android 10+, this might fall back to LocalOnlyHotspot.
     */
    fun startHotspot(ssid: String, password: String, onStarted: (String, String) -> Unit, onError: (Exception) -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                wifiManager.startLocalOnlyHotspot(object : WifiManager.LocalOnlyHotspotCallback() {
                    override fun onStarted(reservation: WifiManager.LocalOnlyHotspotReservation?) {
                        super.onStarted(reservation)
                        localOnlyHotspotReservation = reservation
                        val config = reservation?.wifiConfiguration
                        if (config != null) {
                            onStarted(config.SSID, config.preSharedKey)
                        }
                    }

                    override fun onFailed(reason: Int) {
                        super.onFailed(reason)
                        onError(Exception("Failed to start hotspot: $reason"))
                    }

                    override fun onStopped() {
                        super.onStopped()
                        localOnlyHotspotReservation = null
                    }
                }, Handler(Looper.getMainLooper()))
            } catch (e: Exception) {
                onError(e)
            }
        } else {
            // Reflection for older versions to set specific SSID
            try {
                val method = wifiManager.javaClass.getMethod("setWifiApEnabled", WifiConfiguration::class.java, Boolean::class.javaPrimitiveType)
                val config = WifiConfiguration().apply {
                    SSID = ssid
                    preSharedKey = password
                    allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_PSK)
                }
                method.invoke(wifiManager, config, true)
                onStarted(ssid, password)
            } catch (e: Exception) {
                onError(e)
            }
        }
    }

    fun stopHotspot() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            localOnlyHotspotReservation?.close()
            localOnlyHotspotReservation = null
        } else {
            try {
                val method = wifiManager.javaClass.getMethod("setWifiApEnabled", WifiConfiguration::class.java, Boolean::class.javaPrimitiveType)
                method.invoke(wifiManager, null, false)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
