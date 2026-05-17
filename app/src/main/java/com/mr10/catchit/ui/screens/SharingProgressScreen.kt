package com.mr10.catchit.ui.screens

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.mr10.catchit.data.remote.FileServer
import com.mr10.catchit.data.remote.TransferProgress
import com.mr10.catchit.ui.viewmodel.SendViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharingProgressScreen(
    fileServer: FileServer,
    viewModel: SendViewModel,
    onStopSharing: () -> Unit
) {
    val progressMap by fileServer.transferProgress.collectAsState()
    val clipboardManager = LocalClipboardManager.current
    val ipAddress = viewModel.getLocalIp()
    val port = FileServer.PORT
    val qrText = "http://$ipAddress:$port"
    val qrBitmap = remember(qrText) { generateQrCode(qrText) }

    Scaffold(
        topBar = { 
            TopAppBar(
                title = { Text("Sending Dashboard", fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(onClick = { viewModel.stopSharing(); onStopSharing() }) {
                        Text("Stop", color = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.padding(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(bitmap = qrBitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.size(180.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Scan or open link on PC/iPhone", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    Surface(
                        modifier = Modifier.padding(top = 8.dp),
                        onClick = { clipboardManager.setText(AnnotatedString(qrText)) },
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Language, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(qrText, style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            Text("Live Transfers", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp).align(Alignment.Start))

            if (progressMap.isEmpty()) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text("Waiting for connection...", color = MaterialTheme.colorScheme.outline)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    items(progressMap.toList()) { (fileName, progress) ->
                        TransferItemWithTimer(fileName, progress)
                    }
                }
            }
        }
    }
}

@Composable
fun TransferItemWithTimer(fileName: String, progress: TransferProgress) {
    val percentage = if (progress.totalBytes > 0) progress.bytesServed.toFloat() / progress.totalBytes else 0f
    val remainingBytes = progress.totalBytes - progress.bytesServed
    val timeRemaining = if (progress.speedMbps > 0) {
        val speedBytesPerSec = (progress.speedMbps * 1024 * 1024) / 8.0
        (remainingBytes / speedBytesPerSec).toInt()
    } else -1

    ListItem(
        headlineContent = { Text(fileName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Column {
                LinearProgressIndicator(progress = { percentage }, modifier = Modifier.fillMaxWidth().height(6.dp).padding(vertical = 4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${(percentage * 100).toInt()}% • ${String.format(Locale.US, "%.1f", progress.speedMbps)} Mbps")
                    if (timeRemaining >= 0) {
                        Text(formatTime(timeRemaining), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    )
}

private fun formatTime(seconds: Int): String {
    return when {
        seconds < 60 -> "${seconds}s"
        else -> "${seconds / 60}m ${seconds % 60}s"
    }
}

private fun generateQrCode(text: String): Bitmap {
    val writer = QRCodeWriter()
    val bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, 512, 512)
    val width = bitMatrix.width
    val height = bitMatrix.height
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
    for (x in 0 until width) {
        for (y in 0 until height) {
            bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE)
        }
    }
    return bitmap
}
