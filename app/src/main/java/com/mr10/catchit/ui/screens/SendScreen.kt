package com.mr10.catchit.ui.screens

import android.os.Environment
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.mr10.catchit.domain.model.DeviceFile
import com.mr10.catchit.domain.model.FileItem
import com.mr10.catchit.domain.model.FileType
import com.mr10.catchit.ui.components.ConnectionPrepDialog
import com.mr10.catchit.ui.components.EmptyState
import com.mr10.catchit.ui.viewmodel.SendViewModel
import com.mr10.catchit.util.FileUtils
import com.mr10.catchit.util.NetworkUtils
import java.io.File

enum class SortMode { NEWEST, OLDEST }
enum class ViewMode { GRID, FOLDER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendScreen(
    viewModel: SendViewModel,
    onStartSharing: () -> Unit
) {
    val context = LocalContext.current
    val selectedFiles by viewModel.selectedFiles.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Images", "Videos", "Audio", "Docs", "Apps")

    var currentList by remember { mutableStateOf<List<DeviceFile>>(emptyList()) }
    var sortMode by remember { mutableStateOf(SortMode.NEWEST) }
    var viewMode by remember { mutableStateOf(ViewMode.GRID) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    
    var currentDirPath by remember { mutableStateOf(Environment.getExternalStorageDirectory().absolutePath) }
    
    var showPrepDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab, currentDirPath, installedApps) {
        currentList = when (selectedTab) {
            0 -> FileUtils.getImages(context)
            1 -> FileUtils.getVideos(context)
            2 -> FileUtils.getAudio(context)
            3 -> FileUtils.listFiles(File(currentDirPath))
            4 -> installedApps
            else -> emptyList()
        }
    }

    val filteredList = remember(currentList, selectedFolder, selectedTab) {
        if (selectedFolder != null && selectedTab != 3 && selectedTab != 4) {
            currentList.filter { it.bucketName == selectedFolder }
        } else currentList
    }

    val sortedList = remember(filteredList, sortMode) {
        when (sortMode) {
            SortMode.NEWEST -> filteredList.sortedByDescending { it.dateModified }
            SortMode.OLDEST -> filteredList.sortedBy { it.dateModified }
        }
    }

    val folders = remember(currentList, selectedTab) {
        if (selectedTab == 3 || selectedTab == 4) emptyList()
        else currentList.groupBy { it.bucketName }.keys.toList().sorted()
    }

    if (showPrepDialog) {
        ConnectionPrepDialog(
            isSender = true,
            onOpenSettings = { viewModel.openHotspotSettings() },
            onCheckReady = {
                val ip = NetworkUtils.getLocalIpAddress(context)
                if (ip != "0.0.0.0") {
                    showPrepDialog = false
                    onStartSharing()
                }
            },
            onDismiss = { showPrepDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Send Files (${selectedFiles.size})", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort")
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Newest First") },
                                onClick = { sortMode = SortMode.NEWEST; showSortMenu = false },
                                leadingIcon = { if (sortMode == SortMode.NEWEST) Icon(Icons.Rounded.Check, null) }
                            )
                            DropdownMenuItem(
                                text = { Text("Oldest First") },
                                onClick = { sortMode = SortMode.OLDEST; showSortMenu = false },
                                leadingIcon = { if (sortMode == SortMode.OLDEST) Icon(Icons.Rounded.Check, null) }
                            )
                        }
                    }
                    if (selectedFiles.isNotEmpty()) {
                        IconButton(onClick = { viewModel.clearAll() }) {
                            Icon(Icons.Rounded.ClearAll, contentDescription = "Clear All")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedFiles.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = {
                        val ip = NetworkUtils.getLocalIpAddress(context)
                        if (ip == "0.0.0.0") {
                            showPrepDialog = true
                        } else {
                            onStartSharing()
                        }
                    },
                    icon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                    text = { Text("Start Sharing") }
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            SecondaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            if (selectedTab == 3) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (currentDirPath != Environment.getExternalStorageDirectory().absolutePath) {
                            IconButton(onClick = { currentDirPath = File(currentDirPath).parent ?: currentDirPath }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(20.dp))
                            }
                        }
                        Text(
                            text = currentDirPath.replace(Environment.getExternalStorageDirectory().absolutePath, "Storage"),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            } else if (selectedTab != 4) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Surface(
                        onClick = { if (selectedFolder != null) selectedFolder = null else viewMode = if (viewMode == ViewMode.GRID) ViewMode.FOLDER else ViewMode.GRID },
                        color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = if (selectedFolder != null) Icons.Rounded.ArrowBackIosNew else if (viewMode == ViewMode.GRID) Icons.Rounded.GridView else Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (selectedFolder == null) "All Folders" else selectedFolder!!, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (currentList.isEmpty()) {
                EmptyState(icon = Icons.Outlined.FolderOff, title = "Empty", description = "No files found")
            } else if (viewMode == ViewMode.FOLDER && selectedFolder == null && selectedTab != 3 && selectedTab != 4) {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(folders) { folder ->
                        val count = currentList.count { it.bucketName == folder }
                        ListItem(
                            headlineContent = { Text(folder) },
                            supportingContent = { Text("$count items") },
                            leadingContent = { Icon(Icons.Rounded.Folder, null, tint = MaterialTheme.colorScheme.primary) },
                            modifier = Modifier.clickable { selectedFolder = folder }
                        )
                    }
                }
            } else {
                if (selectedTab == 0 || selectedTab == 1 || selectedTab == 4) {
                    LazyVerticalGrid(columns = GridCells.Fixed(3), contentPadding = PaddingValues(4.dp), modifier = Modifier.weight(1f)) {
                        items(sortedList, key = { it.id }) { deviceFile ->
                            val isSelected = selectedFiles.any { it.path == deviceFile.path }
                            MediaGridItem(
                                deviceFile = deviceFile, isSelected = isSelected,
                                onToggle = {
                                    viewModel.toggleSelection(FileItem(deviceFile.name, deviceFile.size, deviceFile.path, deviceFile.uri.toString(), deviceFile.mimeType))
                                }
                            )
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(sortedList, key = { it.id }) { deviceFile ->
                            val isSelected = selectedFiles.any { it.path == deviceFile.path }
                            ListItem(
                                headlineContent = { Text(deviceFile.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = if (deviceFile.mimeType == "inode/directory") FontWeight.Bold else FontWeight.Normal) },
                                supportingContent = { if (deviceFile.mimeType != "inode/directory") Text("${deviceFile.size / 1024} KB") else Text("Folder") },
                                leadingContent = {
                                    Icon(
                                        imageVector = when {
                                            deviceFile.mimeType == "inode/directory" -> Icons.Rounded.Folder
                                            selectedTab == 2 -> Icons.Rounded.MusicNote
                                            else -> Icons.Rounded.Description
                                        },
                                        contentDescription = null,
                                        tint = if (deviceFile.mimeType == "inode/directory") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                },
                                trailingContent = {
                                    if (deviceFile.mimeType != "inode/directory") {
                                        Checkbox(checked = isSelected, onCheckedChange = { viewModel.toggleSelection(FileItem(deviceFile.name, deviceFile.size, deviceFile.path, deviceFile.uri.toString(), deviceFile.mimeType)) })
                                    }
                                },
                                modifier = Modifier.clickable {
                                    if (deviceFile.mimeType == "inode/directory") currentDirPath = deviceFile.path
                                    else viewModel.toggleSelection(FileItem(deviceFile.name, deviceFile.size, deviceFile.path, deviceFile.uri.toString(), deviceFile.mimeType))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MediaGridItem(
    deviceFile: DeviceFile,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.padding(4.dp).clip(RoundedCornerShape(12.dp)).clickable { onToggle() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                .then(if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier)
        ) {
            val model = if (deviceFile.type == FileType.APK) {
                try { context.packageManager.getApplicationIcon(deviceFile.uri.toString().removePrefix("package:")) } catch (e: Exception) { deviceFile.uri }
            } else deviceFile.uri

            AsyncImage(
                model = ImageRequest.Builder(context).data(model).size(300).crossfade(true).build(),
                contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
            )

            if (deviceFile.type == FileType.VIDEO) {
                Box(modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = 0.4f), CircleShape).padding(8.dp)) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }

            if (isSelected) {
                Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)), contentAlignment = Alignment.TopEnd) {
                    Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(4.dp))
                }
            }
        }
        Text(
            text = if (deviceFile.type == FileType.APK) deviceFile.name.removeSuffix(".apk") else deviceFile.name,
            style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp), textAlign = TextAlign.Center, fontSize = 10.sp
        )
    }
}
