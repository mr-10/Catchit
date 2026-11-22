package com.mr10.catchit.ui.screen

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mr10.catchit.data.local.entity.TransferDirection
import com.mr10.catchit.data.local.entity.TransferHistoryEntity
import com.mr10.catchit.data.local.entity.TransferStatus
import com.mr10.catchit.data.model.ActiveTransfer
import com.mr10.catchit.data.model.CatchItFile
import com.mr10.catchit.network.QRGenerator
import com.mr10.catchit.network.pairing.HotspotManager
import com.mr10.catchit.ui.theme.ShareMeOrange
import java.text.SimpleDateFormat
import java.util.*

enum class WebShareStep { SELECT_FILES, HOTSPOT_SETUP, WEB_SERVER }

@Composable
fun WebSharingWorkflow(
    homeViewModel: HomeViewModel = viewModel(),
    fileBrowserViewModel: FileBrowserViewModel = viewModel(),
    onBack: () -> Unit
) {
    var currentStep by remember { mutableStateOf(WebShareStep.SELECT_FILES) }
    val selectedFiles by fileBrowserViewModel.selectedFiles.collectAsState()

    when (currentStep) {
        WebShareStep.SELECT_FILES -> {
            FileBrowserScreen(
                viewModel = fileBrowserViewModel,
                onFilesSent = {
                    currentStep = WebShareStep.HOTSPOT_SETUP
                },
                onBack = onBack
            )
        }
        WebShareStep.HOTSPOT_SETUP -> {
            HotspotSetupScreen(
                onNext = { currentStep = WebShareStep.WEB_SERVER },
                onBack = { currentStep = WebShareStep.SELECT_FILES }
            )
        }
        WebShareStep.WEB_SERVER -> {
            WebSharingServerScreen(
                selectedFiles = selectedFiles.toList(),
                homeViewModel = homeViewModel,
                onBack = onBack
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HotspotSetupScreen(
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val hotspotManager = remember { HotspotManager(context) }
    var hotspotInfo by remember { mutableStateOf<Pair<String, String>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var hasPermission by remember { mutableStateOf(false) }

    val permissionsToRequest = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.NEARBY_WIFI_DEVICES,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        } else {
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms.values.all { it }
        hasPermission = granted
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val wifiPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.NEARBY_WIFI_DEVICES)
            hasPermission = wifiPerm == PackageManager.PERMISSION_GRANTED
        } else {
            hasPermission = true
        }

        if (hasPermission) {
            try {
                hotspotManager.startHotspot(
                    ssid = "CatchIt_${(1000..9999).random()}",
                    password = "catchit${(1000..9999).random()}",
                    onStarted = { s, p ->
                        hotspotInfo = Pair(s, p)
                    },
                    onError = { e ->
                        error = e.message ?: "Failed to start Hotspot"
                    }
                )
            } catch (e: Exception) {
                error = e.message ?: "Failed to start Hotspot"
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Step 1: Network Setup", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .background(Color(0xFFE6F4EA), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFF10B981), CircleShape)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Ready to share", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF047857))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.size(96.dp),
                shape = CircleShape,
                color = Color(0xFFFFF1E6)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(52.dp), tint = ShareMeOrange)
                }
            }

            Spacer(Modifier.height(20.dp))
            Text("Connect Receiver to Network", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Connect the other phone or PC to the same Wi-Fi network or Hotspot.",
                textAlign = TextAlign.Center,
                fontSize = 14.sp,
                color = Color(0xFF686B73)
            )

            Spacer(Modifier.height(28.dp))

            val ssidText = hotspotInfo?.first ?: "CatchIt_Hotspot"
            val passText = hotspotInfo?.second ?: "catchit1234"

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1E6)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Hotspot Credentials", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ShareMeOrange)
                    Spacer(Modifier.height(14.dp))

                    // SSID Row with Copy Icon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("SSID", fontSize = 12.sp, color = Color(0xFF686B73))
                            Text(ssidText, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF111827))
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Hotspot SSID", ssidText))
                                Toast.makeText(context, "SSID copied!", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy SSID", tint = ShareMeOrange)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = Color(0xFFFFD0B3), thickness = 0.5.dp)

                    // Password Row with Copy Icon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Password", fontSize = 12.sp, color = Color(0xFF686B73))
                            Text(passText, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF111827))
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Hotspot Password", passText))
                                Toast.makeText(context, "Password copied!", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Password", tint = ShareMeOrange)
                        }
                    }
                }
            }

            if (error != null && !hasPermission) {
                Spacer(Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEE2E2))
                ) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(error ?: "", color = Color(0xFFDC2626), fontSize = 13.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { launcher.launch(permissionsToRequest) },
                            colors = ButtonDefaults.buttonColors(containerColor = ShareMeOrange)
                        ) {
                            Text("Grant Permission")
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ShareMeOrange),
                shape = RoundedCornerShape(27.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Next: Share URL", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebSharingServerScreen(
    selectedFiles: List<CatchItFile>,
    homeViewModel: HomeViewModel,
    historyViewModel: HistoryViewModel = viewModel(),
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isRunning by homeViewModel.isServerRunning.collectAsState()
    val ipAddress by homeViewModel.ipAddress.collectAsState()
    val webServerPort by homeViewModel.webServerPort.collectAsState()
    val activeTransfersMap by homeViewModel.activeTransfers.collectAsState()
    val historyList by historyViewModel.history.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Web Link", "Incoming Files", "Completed")

    LaunchedEffect(Unit) {
        if (!isRunning) {
            homeViewModel.toggleServer()
        }
        homeViewModel.updateSharedFiles(selectedFiles)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Step 2: Connect & Share", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = Color.White,
                contentColor = ShareMeOrange
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = { Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                    )
                }
            }

            when (selectedTabIndex) {
                0 -> WebLinkConnectTab(
                    ipAddress = ipAddress,
                    webServerPort = webServerPort,
                    isRunning = isRunning,
                    context = context,
                    onBack = onBack
                )
                1 -> IncomingFilesTab(
                    activeTransfersMap = activeTransfersMap,
                    ipAddress = ipAddress
                )
                2 -> CompletedTransfersTab(
                    historyList = historyList
                )
            }
        }
    }
}

@Composable
fun WebLinkConnectTab(
    ipAddress: String?,
    webServerPort: Int,
    isRunning: Boolean,
    context: Context,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            "Open this URL on your PC or receiver browser to share files",
            textAlign = TextAlign.Center,
            fontSize = 15.sp,
            color = Color(0xFF4B5563)
        )

        Spacer(Modifier.height(24.dp))

        if (isRunning && ipAddress != null) {
            val url = "http://$ipAddress:$webServerPort"
            val qrBitmap = remember(url) { QRGenerator.generateQRCode(url) }

            qrBitmap?.let {
                Surface(
                    modifier = Modifier
                        .size(200.dp)
                        .clip(RoundedCornerShape(24.dp)),
                    color = Color(0xFFF3F4F6)
                ) {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "URL QR",
                        modifier = Modifier.fillMaxSize().padding(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Card(
                modifier = Modifier.clickable {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("CatchIt Web URL", url))
                    Toast.makeText(context, "URL copied to clipboard!", Toast.LENGTH_SHORT).show()
                },
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1E6)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = url,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ShareMeOrange
                    )
                    Spacer(Modifier.width(12.dp))
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy URL", tint = ShareMeOrange, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(14.dp))

            TextButton(
                onClick = {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        Toast.makeText(context, "Could not open browser", Toast.LENGTH_SHORT).show()
                    }
                }
            ) {
                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Test URL in Phone Browser")
            }
        } else {
            CircularProgressIndicator(color = ShareMeOrange)
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ShareMeOrange),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text("Finish Session", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
        }
    }
}

@Composable
fun IncomingFilesTab(
    activeTransfersMap: Map<String, ActiveTransfer>,
    ipAddress: String?
) {
    val incomingList = activeTransfersMap.values
        .filter { it.direction == TransferDirection.RECEIVE }
        .sortedByDescending { it.timestamp }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1E6)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = ShareMeOrange
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Receiving from Receiver", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF111827))
                    Text(ipAddress ?: "192.168.1.12", fontSize = 13.sp, color = Color(0xFF6B7280))
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (incomingList.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(48.dp), tint = Color.LightGray)
                    Spacer(Modifier.height(8.dp))
                    Text("No incoming files yet", color = Color.Gray, fontSize = 14.sp)
                    Text("Select files on browser to upload to phone", color = Color.Gray, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(incomingList) { item ->
                    IncomingFileItem(item)
                }
            }
        }
    }
}

@Composable
fun IncomingFileItem(item: ActiveTransfer) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Description, contentDescription = null, tint = ShareMeOrange, modifier = Modifier.size(36.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.fileName, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    formatBytes(item.fileSize) + " • " + if (item.status == TransferStatus.COMPLETED) "Completed" else "${item.progress.toInt()}%",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                if (item.status == TransferStatus.ONGOING) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { item.progress / 100f },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = ShareMeOrange,
                        trackColor = Color(0xFFFFE0CC)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (item.status == TransferStatus.COMPLETED) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = Color(0xFF10B981))
            }
        }
    }
}

@Composable
fun CompletedTransfersTab(
    historyList: List<TransferHistoryEntity>
) {
    var selectedFilter by remember { mutableStateOf("Received") }

    val filteredList = remember(historyList, selectedFilter) {
        if (selectedFilter == "Received") {
            historyList.filter { it.direction == TransferDirection.RECEIVE }
        } else {
            historyList.filter { it.direction == TransferDirection.SEND }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            FilterChip(
                selected = selectedFilter == "Received",
                onClick = { selectedFilter = "Received" },
                label = { Text("Received") }
            )
            Spacer(Modifier.width(12.dp))
            FilterChip(
                selected = selectedFilter == "Sent",
                onClick = { selectedFilter = "Sent" },
                label = { Text("Sent") }
            )
        }

        Spacer(Modifier.height(12.dp))

        if (filteredList.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No $selectedFilter transfers history", color = Color.Gray)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(filteredList) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        ListItem(
                            headlineContent = { Text(item.fileName, fontWeight = FontWeight.Bold, maxLines = 1) },
                            supportingContent = {
                                Text(
                                    formatBytes(item.fileSize) + " • " + (item.fileType ?: "File") + "\n" +
                                            SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(item.timestamp)),
                                    fontSize = 12.sp
                                )
                            },
                            leadingContent = {
                                Icon(
                                    if (item.direction == TransferDirection.RECEIVE) Icons.Rounded.Download else Icons.Rounded.Upload,
                                    contentDescription = null,
                                    tint = ShareMeOrange
                                )
                            },
                            trailingContent = {
                                Text("Completed", color = Color(0xFF10B981), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        )
                    }
                }
            }
        }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val k = 1024
    val sizes = arrayOf("B", "KB", "MB", "GB", "TB")
    val i = Math.floor(Math.log(bytes.toDouble()) / Math.log(k.toDouble())).toInt()
    return String.format(Locale.getDefault(), "%.1f %s", bytes / Math.pow(k.toDouble(), i.toDouble()), sizes[i])
}

@Composable
fun WebSharingScreen(homeViewModel: HomeViewModel = viewModel(), onBack: () -> Unit) {
    WebSharingWorkflow(homeViewModel = homeViewModel, onBack = onBack)
}
