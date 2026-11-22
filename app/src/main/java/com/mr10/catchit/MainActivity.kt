package com.mr10.catchit

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.IntentCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.mr10.catchit.data.model.CatchItFile
import com.mr10.catchit.data.model.FileCategory
import com.mr10.catchit.data.util.MediaStoreHelper
import com.mr10.catchit.ui.navigation.AppNavKey
import com.mr10.catchit.ui.screen.*
import com.mr10.catchit.ui.theme.CatchItTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var currentIntent: Intent? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        currentIntent = intent
        setContent {
            CatchItTheme {
                MainContent(intent = currentIntent)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentIntent = intent
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MainContent(intent: Intent?) {
    val context = LocalContext.current
    val permissionsToRequest = mutableListOf<String>().apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.READ_MEDIA_IMAGES)
            add(Manifest.permission.READ_MEDIA_VIDEO)
            add(Manifest.permission.READ_MEDIA_AUDIO)
            add(Manifest.permission.POST_NOTIFICATIONS)
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
            add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        add(Manifest.permission.CHANGE_WIFI_MULTICAST_STATE)
    }

    val permissionState = rememberMultiplePermissionsState(permissionsToRequest)

    LaunchedEffect(Unit) {
        if (!permissionState.allPermissionsGranted) {
            permissionState.launchMultiplePermissionRequest()
        }
    }

    val backStack: NavBackStack<AppNavKey> = rememberNavBackStack(AppNavKey.Home) as NavBackStack<AppNavKey>
    val transferViewModel: TransferViewModel = viewModel()

    // Handle incoming Share Intent or Quick Share Tile Intent
    LaunchedEffect(intent) {
        if (intent == null) return@LaunchedEffect

        val action = intent.action
        val mediaStoreHelper = MediaStoreHelper(context)

        if (intent.getBooleanExtra("ACTION_QUICK_SHARE", false)) {
            backStack.add(AppNavKey.ReceiveMode)
        } else if (Intent.ACTION_SEND == action) {
            val uri: Uri? = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            val textExtra = intent.getStringExtra(Intent.EXTRA_TEXT)

            val sharedFiles = mutableListOf<CatchItFile>()
            if (uri != null) {
                mediaStoreHelper.getFileFromUri(uri)?.let { sharedFiles.add(it) }
            } else if (!textExtra.isNullOrEmpty()) {
                // Shared text snippet
                sharedFiles.add(
                    CatchItFile(
                        id = textExtra.hashCode().toLong(),
                        name = "Shared_Text.txt",
                        path = textExtra,
                        uri = Uri.EMPTY,
                        size = textExtra.toByteArray().size.toLong(),
                        mimeType = "text/plain",
                        category = FileCategory.DOCUMENTS,
                        dateModified = System.currentTimeMillis() / 1000
                    )
                )
            }

            if (sharedFiles.isNotEmpty()) {
                transferViewModel.setFiles(sharedFiles)
                backStack.add(AppNavKey.DeviceDiscovery)
            }
        } else if (Intent.ACTION_SEND_MULTIPLE == action) {
            val uris: ArrayList<Uri>? = IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            if (!uris.isNullOrEmpty()) {
                val sharedFiles = mutableListOf<CatchItFile>()
                withContext(Dispatchers.IO) {
                    uris.forEach { u ->
                        mediaStoreHelper.getFileFromUri(u)?.let { sharedFiles.add(it) }
                    }
                }
                if (sharedFiles.isNotEmpty()) {
                    transferViewModel.setFiles(sharedFiles)
                    backStack.add(AppNavKey.DeviceDiscovery)
                }
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        NavDisplay(
            backStack = backStack,
            onBack = { 
                if (backStack.size > 1) {
                    backStack.removeAt(backStack.size - 1)
                }
            },
            entryProvider = { key ->
                when (key) {
                    is AppNavKey.Onboarding -> NavEntry(key) {
                        LaunchedEffect(Unit) {
                            backStack.clear()
                            backStack.add(AppNavKey.Home)
                        }
                        Box(Modifier.fillMaxSize())
                    }
                    is AppNavKey.Home -> NavEntry(key) {
                        HomeScreen(
                            onSendClick = { backStack.add(AppNavKey.SendFilePicker) },
                            onReceiveClick = { backStack.add(AppNavKey.ReceiveMode) },
                            onWebSharingClick = { backStack.add(AppNavKey.WebSharing) },
                            onHistoryClick = { backStack.add(AppNavKey.History) },
                            onScanClick = { backStack.add(AppNavKey.QRScanner) },
                            onExploreClick = { backStack.add(AppNavKey.Explore) }
                        )
                    }
                    is AppNavKey.QRScanner -> NavEntry(key) {
                        QRScannerScreen(
                            onResult = { result ->
                                transferViewModel.startAutomatedTransfer(result)
                                backStack.removeAt(backStack.size - 1)
                                backStack.add(AppNavKey.TransferSession)
                            },
                            onBack = { backStack.removeAt(backStack.size - 1) }
                        )
                    }
                    is AppNavKey.SendFilePicker -> NavEntry(key) {
                        FileBrowserScreen(
                            transferViewModel = transferViewModel,
                            onFilesSent = { 
                                backStack.add(AppNavKey.DeviceDiscovery) 
                            },
                            onBack = { backStack.removeAt(backStack.size - 1) }
                        )
                    }
                    is AppNavKey.DeviceDiscovery -> NavEntry(key) {
                        DeviceDiscoveryScreen(
                            viewModel = transferViewModel,
                            onDeviceSelected = { device ->
                                transferViewModel.startP2PTransfer(device.ip)
                                backStack.add(AppNavKey.TransferSession)
                            },
                            onScanQRClick = { backStack.add(AppNavKey.QRScanner) },
                            onBack = { backStack.removeAt(backStack.size - 1) }
                        )
                    }
                    is AppNavKey.ReceiveMode -> NavEntry(key) {
                        ReceiveModeScreen(onBack = { backStack.removeAt(backStack.size - 1) })
                    }
                    is AppNavKey.WebSharing -> NavEntry(key) {
                        WebSharingScreen(onBack = { backStack.removeAt(backStack.size - 1) })
                    }
                    is AppNavKey.WebReceiving -> NavEntry(key) {
                        LaunchedEffect(Unit) {
                            if (backStack.size > 1) backStack.removeAt(backStack.size - 1)
                        }
                        Box(Modifier.fillMaxSize())
                    }
                    is AppNavKey.TransferSession -> NavEntry(key) {
                        TransferSessionScreen(
                            viewModel = transferViewModel,
                            onDone = {
                                backStack.clear()
                                backStack.add(AppNavKey.Home)
                            }
                        )
                    }
                    is AppNavKey.History -> NavEntry(key) {
                        HistoryScreen()
                    }
                    is AppNavKey.Explore -> NavEntry(key) {
                        ExploreScreen(onBack = { backStack.removeAt(backStack.size - 1) })
                    }
                }
            }
        )
    }
}
