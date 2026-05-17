package com.mr10.catchit.ui.screens

import android.os.Environment
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mr10.catchit.data.remote.DownloadState
import com.mr10.catchit.data.remote.FileDownloader
import com.mr10.catchit.ui.components.EmptyState
import com.mr10.catchit.ui.receive.ReceiveUiState
import com.mr10.catchit.ui.receive.ReceiveViewModel
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileListScreen(
    viewModel: ReceiveViewModel,
    fileDownloader: FileDownloader,
    ip: String,
    port: Int
) {
    val uiState by viewModel.uiState.collectAsState()
    val downloadState by fileDownloader.downloadState.collectAsState()
    val currentDownloadingFile by fileDownloader.currentFileName.collectAsState()

    LaunchedEffect(ip, port) {
        viewModel.connect(ip, port)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Available Files") }) }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val state = uiState) {
                is ReceiveUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is ReceiveUiState.Empty -> {
                    EmptyState(
                        icon = Icons.Outlined.FolderOff,
                        title = "No files available",
                        description = "The sender hasn't shared any files yet."
                    )
                }
                is ReceiveUiState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = state.message, color = MaterialTheme.colorScheme.error)
                        if (state.canRetry) {
                            Button(onClick = { viewModel.connect(ip, port) }, modifier = Modifier.padding(top = 16.dp)) {
                                Text("Retry")
                            }
                        }
                    }
                }
                is ReceiveUiState.Success -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(state.files) { file ->
                            val isDownloading = currentDownloadingFile == file.name && downloadState is DownloadState.Progress
                            
                            ListItem(
                                headlineContent = { Text(file.name) },
                                supportingContent = {
                                    Column {
                                        Text("${file.size / 1024 / 1024} MB")
                                        if (isDownloading) {
                                            val pState = downloadState as DownloadState.Progress
                                            LinearProgressIndicator(
                                                progress = { pState.percentage / 100f },
                                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                            )
                                            Text("${pState.percentage}% • ${String.format(Locale.US, "%.1f", pState.speedMbps)} Mbps")
                                        }
                                    }
                                },
                                trailingContent = {
                                    IconButton(
                                        onClick = { 
                                            val downloadsDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "CatchIt")
                                            if (!downloadsDir.exists()) downloadsDir.mkdirs()
                                            viewModel.downloadFile(file, downloadsDir)
                                        },
                                        enabled = !isDownloading
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = "Download")
                                    }
                                }
                            )
                        }
                    }
                }
                else -> {}
            }
        }
    }
}
