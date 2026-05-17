package com.mr10.catchit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.*
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.runtime.entryProvider
import com.mr10.catchit.ui.navigation.NavRoute
import com.mr10.catchit.ui.theme.CatchitTheme
import com.mr10.catchit.ui.screens.*
import com.mr10.catchit.ui.splash.SplashScreen
import com.mr10.catchit.ui.settings.SettingsScreen
import com.mr10.catchit.data.repository.TransferRepositoryImpl
import com.mr10.catchit.data.repository.DeviceRepository
import com.mr10.catchit.data.remote.SmbRepository
import com.mr10.catchit.data.remote.FileDownloader
import com.mr10.catchit.data.remote.FileServer
import com.mr10.catchit.data.local.SettingsManager
import com.mr10.catchit.ui.viewmodel.SendViewModel
import com.mr10.catchit.ui.receive.ReceiveViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import androidx.lifecycle.viewmodel.compose.viewModel

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    @Inject lateinit var transferRepository: TransferRepositoryImpl
    @Inject lateinit var deviceRepository: DeviceRepository
    @Inject lateinit var smbRepository: SmbRepository
    @Inject lateinit var fileDownloader: FileDownloader
    @Inject lateinit var fileServer: FileServer
    @Inject lateinit var settingsManager: SettingsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isDarkMode by settingsManager.isDarkMode.collectAsState(initial = false)
            CatchitTheme(darkTheme = isDarkMode) {
                MainApp(transferRepository, deviceRepository, smbRepository, fileDownloader, fileServer, settingsManager)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(
    transferRepository: TransferRepositoryImpl,
    deviceRepository: DeviceRepository,
    smbRepository: SmbRepository,
    fileDownloader: FileDownloader,
    fileServer: FileServer,
    settingsManager: SettingsManager
) {
    val backStack = rememberNavBackStack(NavRoute.Splash as NavKey)
    val currentRoute = backStack.lastOrNull()

    val showNavigation = currentRoute != NavRoute.Splash && currentRoute != NavRoute.SharingProgress

    val sendViewModel: SendViewModel = viewModel()
    val receiveViewModel: ReceiveViewModel = viewModel()

    if (showNavigation) {
        NavigationSuiteScaffold(
            navigationSuiteItems = {
                item(
                    selected = currentRoute == NavRoute.Home || currentRoute == NavRoute.Send || currentRoute == NavRoute.Receive || currentRoute is NavRoute.FileList,
                    onClick = { 
                        backStack.clear()
                        backStack.add(NavRoute.Home)
                    },
                    icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                item(
                    selected = currentRoute == NavRoute.SMB,
                    onClick = { backStack.add(NavRoute.SMB) },
                    icon = { Icon(Icons.Rounded.NetworkWifi, contentDescription = "SMB") },
                    label = { Text("SMB") }
                )
                item(
                    selected = currentRoute == NavRoute.History,
                    onClick = { backStack.add(NavRoute.History) },
                    icon = { Icon(Icons.Rounded.History, contentDescription = "History") },
                    label = { Text("History") }
                )
                item(
                    selected = currentRoute == NavRoute.Settings,
                    onClick = { backStack.add(NavRoute.Settings) },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
                )
            }
        ) {
            AppNavigation(backStack, transferRepository, deviceRepository, smbRepository, fileDownloader, fileServer, settingsManager, sendViewModel, receiveViewModel)
        }
    } else {
        AppNavigation(backStack, transferRepository, deviceRepository, smbRepository, fileDownloader, fileServer, settingsManager, sendViewModel, receiveViewModel)
    }
}

@Composable
fun AppNavigation(
    backStack: androidx.navigation3.runtime.NavBackStack<NavKey>,
    transferRepository: TransferRepositoryImpl,
    deviceRepository: DeviceRepository,
    smbRepository: SmbRepository,
    fileDownloader: FileDownloader,
    fileServer: FileServer,
    settingsManager: SettingsManager,
    sendViewModel: SendViewModel,
    receiveViewModel: ReceiveViewModel
) {
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<NavRoute.Splash> {
                SplashScreen(onTimeout = {
                    backStack.clear()
                    backStack.add(NavRoute.Home)
                })
            }
            entry<NavRoute.Home> {
                HomeScreen(
                    onSendClick = { backStack.add(NavRoute.Send) },
                    onReceiveClick = { backStack.add(NavRoute.Receive) }
                )
            }
            entry<NavRoute.Send> {
                SendScreen(
                    viewModel = sendViewModel,
                    onStartSharing = { 
                        sendViewModel.startSharing()
                        backStack.add(NavRoute.SharingProgress) 
                    }
                )
            }
            entry<NavRoute.Receive> {
                ReceiveScreen(
                    viewModel = receiveViewModel,
                    onIpScanned = { ip, port ->
                        backStack.add(NavRoute.FileList(ip, port))
                    }
                )
            }
            entry<NavRoute.FileList> { key ->
                FileListScreen(receiveViewModel, fileDownloader, key.ip, key.port)
            }
            entry<NavRoute.SharingProgress> {
                SharingProgressScreen(
                    fileServer = fileServer,
                    viewModel = sendViewModel,
                    onStopSharing = { backStack.removeLastOrNull() }
                )
            }
            entry<NavRoute.SMB> { SmbScreen(smbRepository) }
            entry<NavRoute.History> { HistoryScreen(transferRepository, deviceRepository) }
            entry<NavRoute.Settings> { SettingsScreen(settingsManager) }
        }
    )
}
