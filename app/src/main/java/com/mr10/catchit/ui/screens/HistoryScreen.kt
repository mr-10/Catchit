package com.mr10.catchit.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mr10.catchit.data.local.TransferEntity
import com.mr10.catchit.data.repository.DeviceRepository
import com.mr10.catchit.data.repository.TransferRepositoryImpl
import com.mr10.catchit.ui.components.EmptyState
import com.mr10.catchit.ui.components.PremiumSurface
import com.mr10.catchit.ui.theme.ElectricBlue
import com.mr10.catchit.ui.theme.EmeraldGreen
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(
    transferRepository: TransferRepositoryImpl,
    deviceRepository: DeviceRepository
) {
    val transfers by transferRepository.getAllTransfers().collectAsState(initial = emptyList())
    var selectedTab by remember { mutableIntStateOf(0) }
    
    PremiumSurface {
        Column(modifier = Modifier.fillMaxSize()) {
            CenterAlignedTopAppBar(
                title = { Text("Transfer History", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
            )

            // Custom Tab Selector
            Row(
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TabButton("Transfers", selectedTab == 0, modifier = Modifier.weight(1f)) { selectedTab = 0 }
                TabButton("Devices", selectedTab == 1, modifier = Modifier.weight(1f)) { selectedTab = 1 }
            }

            if (selectedTab == 0) {
                if (transfers.isEmpty()) {
                    EmptyState(Icons.Rounded.History, "No transfers yet", "Shared files will appear here")
                } else {
                    val grouped = remember(transfers) { groupTransfers(transfers) }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(24.dp)
                    ) {
                        grouped.forEach { (header, items) ->
                            stickyHeader {
                                Text(
                                    text = header,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                            }
                            items(items) { transfer ->
                                PremiumTransferItem(transfer)
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }
            } else {
                // TODO: Device Tab
                EmptyState(Icons.Rounded.Devices, "No devices paired", "Previously connected peers show here")
            }
        }
    }
}

@Composable
fun TabButton(label: String, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.outline
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
fun PremiumTransferItem(transfer: TransferEntity) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (transfer.direction == "SEND") ElectricBlue.copy(alpha = 0.1f) else EmeraldGreen.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (transfer.direction == "SEND") Icons.Rounded.ArrowOutward else Icons.Rounded.ArrowDownward,
                    contentDescription = null,
                    tint = if (transfer.direction == "SEND") ElectricBlue else EmeraldGreen
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(transfer.fileName, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(
                    text = "${formatFileSize(transfer.fileSize)} • ${transfer.status}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

private fun groupTransfers(transfers: List<TransferEntity>): Map<String, List<TransferEntity>> {
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DATE, -1) }
    val sdf = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    val todayStr = sdf.format(today.time)
    val yesterdayStr = sdf.format(yesterday.time)

    return transfers.groupBy {
        val itemDate = sdf.format(Date(it.timestamp))
        when (itemDate) {
            todayStr -> "TODAY"
            yesterdayStr -> "YESTERDAY"
            else -> SimpleDateFormat("MMMM dd", Locale.getDefault()).format(Date(it.timestamp)).uppercase()
        }
    }
}

private fun formatFileSize(size: Long): String {
    if (size <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    val i = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
    return String.format(Locale.US, "%.1f %s", size / Math.pow(1024.0, i.toDouble()), units[i])
}
