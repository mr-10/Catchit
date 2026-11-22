package com.mr10.catchit.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppNavKey : NavKey {
    @Serializable
    data object Onboarding : AppNavKey
    @Serializable
    data object Home : AppNavKey
    @Serializable
    data object SendFilePicker : AppNavKey
    @Serializable
    data object ReceiveMode : AppNavKey
    @Serializable
    data object WebSharing : AppNavKey
    @Serializable
    data object WebReceiving : AppNavKey
    @Serializable
    data object TransferSession : AppNavKey
    @Serializable
    data object History : AppNavKey
    @Serializable
    data object QRScanner : AppNavKey
    @Serializable
    data object DeviceDiscovery : AppNavKey
    @Serializable
    data object Explore : AppNavKey
}
