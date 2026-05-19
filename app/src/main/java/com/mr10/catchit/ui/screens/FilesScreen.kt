package com.mr10.catchit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mr10.catchit.ui.components.PremiumSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesScreen() {
    PremiumSurface {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            Text("File Manager", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(24.dp))
            
            // Large Categories Grid
            val fileCategories = listOf(
                FileCategory("Images", Icons.Rounded.Image, Color(0xFF2563FF), "1.2k"),
                FileCategory("Videos", Icons.Rounded.VideoLibrary, Color(0xFF00C853), "342"),
                FileCategory("Audio", Icons.Rounded.MusicNote, Color(0xFFFF4081), "156"),
                FileCategory("Docs", Icons.Rounded.Description, Color(0xFF7E57C2), "89"),
                FileCategory("Apps", Icons.Rounded.Android, Color(0xFFFB8C00), "24"),
                FileCategory("ZIPs", Icons.Rounded.FolderZip, Color(0xFF546E7A), "12")
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(fileCategories) { category ->
                    LargeCategoryCard(category)
                }
            }
        }
    }
}

data class FileCategory(val name: String, val icon: ImageVector, val color: Color, val count: String)

@Composable
fun LargeCategoryCard(cat: FileCategory) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(140.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(cat.color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(cat.icon, null, tint = cat.color, modifier = Modifier.size(26.dp))
            }
            Column {
                Text(cat.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("${cat.count} Items", color = MaterialTheme.colorScheme.outline, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
