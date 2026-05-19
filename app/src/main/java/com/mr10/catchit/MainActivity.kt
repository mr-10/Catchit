package com.mr10.catchit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.runtime.entryProvider
import com.mr10.catchit.ui.navigation.NavRoute
import com.mr10.catchit.ui.theme.CatchitTheme
import com.mr10.catchit.ui.screens.*
import com.mr10.catchit.ui.splash.SplashScreen
import com.mr10.catchit.ui.onboarding.OnboardingScreen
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

    // Control visibility of navigation elements
    val isMainFlow = currentRoute in listOf(NavRoute.Home, NavRoute.History, NavRoute.Files, NavRoute.Profile)

    val sendViewModel: SendViewModel = viewModel()
    val receiveViewModel: ReceiveViewModel = viewModel()

    Scaffold(
        bottomBar = {
            AnimatedVisibility(
                visible = isMainFlow,
                enter = slideInVertically { it },
                exit = slideOutVertically { it }
            ) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    tonalElevation = 16.dp
                ) {
                    NavigationBarItem(
                        selected = currentRoute == NavRoute.Home,
                        onClick = { backStack.clear(); backStack.add(NavRoute.Home) },
                        icon = { Icon(Icons.Rounded.Dashboard, null, Modifier.size(26.dp)) },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == NavRoute.History,
                        onClick = { backStack.clear(); backStack.add(NavRoute.History) },
                        icon = { Icon(Icons.Rounded.History, null, Modifier.size(26.dp)) },
                        label = { Text("History") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == NavRoute.Files,
                        onClick = { backStack.clear(); backStack.add(NavRoute.Files) },
                        icon = { Icon(Icons.Rounded.FolderCopy, null, Modifier.size(26.dp)) },
                        label = { Text("Files") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == NavRoute.Profile,
                        onClick = { backStack.clear(); backStack.add(NavRoute.Profile) },
                        icon = { Icon(Icons.Rounded.AccountCircle, null, Modifier.size(26.dp)) },
                        label = { Text("Me") }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.padding(if (isMainFlow) innerPadding else PaddingValues(0.dp)),
            onBack = { backStack.removeLastOrNull() },
            entryProvider = entryProvider {
                entry<NavRoute.Splash> {
                    SplashScreen(onTimeout = {
                        backStack.clear()
                        backStack.add(NavRoute.Onboarding)
                    })
                }
                entry<NavRoute.Onboarding> {
                    OnboardingScreen(onFinish = {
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
                entry<NavRoute.Files> { FilesScreen() }
                entry<NavRoute.Profile> { ProfileScreen(onSettingsClick = { backStack.add(NavRoute.Settings) }) }
                entry<NavRoute.Settings> { SettingsScreen(settingsManager) }
            }
        )
    }
}
