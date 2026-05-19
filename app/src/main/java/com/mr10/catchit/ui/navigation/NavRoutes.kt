package com.mr10.catchit.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface NavRoute : NavKey {
    @Serializable
    data object Splash : NavRoute

    @Serializable
    data object Onboarding : NavRoute

    @Serializable
    data object Home : NavRoute

    @Serializable
    data object Send : NavRoute

    @Serializable
    data object Receive : NavRoute

    @Serializable
    data object SMB : NavRoute

    @Serializable
    data object History : NavRoute

    @Serializable
    data object Files : NavRoute

    @Serializable
    data object Profile : NavRoute

    @Serializable
    data object Settings : NavRoute

    @Serializable
    data class FileList(val ip: String, val port: Int) : NavRoute

    @Serializable
    data object SharingProgress : NavRoute
}
