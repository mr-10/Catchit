package com.mr10.catchit.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mr10.catchit.data.local.DeviceEntity
import com.mr10.catchit.data.local.TransferEntity
import com.mr10.catchit.data.repository.DeviceRepository
import com.mr10.catchit.data.repository.TransferRepositoryImpl
import com.mr10.catchit.ui.components.EmptyState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    transferRepository: TransferRepositoryImpl,
    deviceRepository: DeviceRepository
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Transfers", "Devices")

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("History") })
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            when (selectedTab) {
                0 -> TransferHistoryTab(transferRepository)
                1 -> DeviceHistoryTab(deviceRepository)
            }
        }
    }
}

@Composable
fun TransferHistoryTab(repository: TransferRepositoryImpl) {
    val transfers by repository.getAllTransfers().collectAsState(initial = emptyList())

    if (transfers.isEmpty()) {
        EmptyState(
            icon = Icons.Outlined.History,
            title = "No transfers",
            description = "Your file transfer history will appear here"
        )
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(transfers) { transfer ->
                TransferItem(transfer)
            }
        }
    }
}

@Composable
fun DeviceHistoryTab(repository: DeviceRepository) {
    val devices by repository.getAllDevices().collectAsState(initial = emptyList())

    if (devices.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.Devices,
            title = "No devices",
            description = "Devices you've connected to will appear here"
        )
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(devices) { device ->
                DeviceCard(device)
            }
        }
    }
}

@Composable
fun TransferItem(transfer: TransferEntity) {
    ListItem(
        headlineContent = { Text(transfer.fileName) },
        supportingContent = { Text("${(transfer.fileSize / 1024 / 1024)} MB") },
        leadingContent = {
            Icon(
                imageVector = if (transfer.direction == "SEND") Icons.Rounded.FileUpload else Icons.AutoMirrored.Rounded.CallReceived,
                contentDescription = null
            )
        },
        trailingContent = {
            Text(
                text = transfer.status,
                color = if (transfer.status == "SUCCESS") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    )
}

@Composable
fun DeviceCard(device: DeviceEntity) {
    val date = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(device.lastConnected))
    ListItem(
        headlineContent = { Text(device.id) },
        supportingContent = { Text("IP: ${device.ipAddress} • $date") },
        leadingContent = { Icon(Icons.Rounded.Devices, contentDescription = null) },
        trailingContent = {
            Button(onClick = { /* Reconnect logic */ }) {
                Text("Connect")
            }
        }
    )
}
