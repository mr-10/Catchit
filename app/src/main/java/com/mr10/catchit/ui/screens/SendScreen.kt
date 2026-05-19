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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mr10.catchit.domain.model.FileItem
import com.mr10.catchit.ui.components.GlassCard
import com.mr10.catchit.ui.components.HeroButton
import com.mr10.catchit.ui.components.PremiumSurface
import com.mr10.catchit.ui.theme.ElectricBlue
import com.mr10.catchit.ui.theme.EmeraldGreen
import com.mr10.catchit.ui.viewmodel.SendViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendScreen(
    viewModel: SendViewModel,
    onStartSharing: () -> Unit
) {
    val selectedFiles by viewModel.selectedFiles.collectAsState()
    
    PremiumSurface {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            // Title
            Text(
                text = "Send Files",
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Select what you want to share",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.outline
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Central Send Hero
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                HeroButton(
                    icon = Icons.Rounded.FileUpload,
                    label = "TAP TO SEND",
                    primaryColor = ElectricBlue,
                    onClick = onStartSharing
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Quick Share Categories
            Text(
                text = "Quick Share",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            val categories = listOf(
                CategoryItem("Photos", Icons.Rounded.Image, Color(0xFF2563FF)),
                CategoryItem("Videos", Icons.Rounded.VideoLibrary, Color(0xFF00C853)),
                CategoryItem("Music", Icons.Rounded.MusicNote, Color(0xFFFF4081)),
                CategoryItem("APKs", Icons.Rounded.Android, Color(0xFFFB8C00)),
                CategoryItem("Docs", Icons.Rounded.Description, Color(0xFF7E57C2)),
                CategoryItem("Files", Icons.Rounded.Folder, Color(0xFF546E7A))
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(categories) { category ->
                    CategoryCard(category) {
                        // TODO: Navigate to FilePickerScreen with category filter
                    }
                }
            }

            // Selection Floating Bar
            if (selectedFiles.isNotEmpty()) {
                SelectionBar(selectedFiles.size, onStartSharing)
            }
        }
    }
}

data class CategoryItem(val name: String, val icon: ImageVector, val color: Color)

@Composable
fun CategoryCard(item: CategoryItem, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(item.color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(item.icon, null, tint = item.color, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SelectionBar(count: Int, onSend: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(bottom = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = ElectricBlue,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$count Files selected",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            Button(
                onClick = onSend,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("SEND", color = ElectricBlue, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
