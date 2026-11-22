package com.mr10.catchit.ui.screen

import coil.compose.AsyncImage
import com.mr10.catchit.ui.component.SpeedGraph
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferSessionScreen(
    viewModel: TransferViewModel = viewModel(),
    onDone: () -> Unit
) {
    val items = viewModel.transferItems
    val speed by viewModel.currentSpeed.collectAsState()
    val timeRemaining by viewModel.timeRemaining.collectAsState()
    val speedHistory = viewModel.speedHistory

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Live Transfer") },
                actions = {
                    TextButton(onClick = onDone) {
                        Text("Finish")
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
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(text = "Current Speed", style = MaterialTheme.typography.labelMedium)
                            Text(text = speed, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text(text = timeRemaining, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    SpeedGraph(
                        speeds = speedHistory.toList(),
                        modifier = Modifier.fillMaxWidth().height(80.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items) { item ->
                    TransferFileItem(item)
                }
            }
        }
    }
}

@Composable
fun TransferFileItem(item: TransferItem) {
    ListItem(
        headlineContent = { 
            Text(item.file.name, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) 
        },
        supportingContent = {
            Column {
                LinearProgressIndicator(
                    progress = { item.progress },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = formatFileSize(item.file.size), style = MaterialTheme.typography.labelSmall)
                    Text(text = "${(item.progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        leadingContent = {
            AsyncImage(
                model = item.file.uri,
                contentDescription = null,
                modifier = Modifier.size(48.dp).clip(MaterialTheme.shapes.small),
                contentScale = ContentScale.Crop
            )
        },
        trailingContent = {
            Text(text = item.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.clip(MaterialTheme.shapes.medium)
    )
}
