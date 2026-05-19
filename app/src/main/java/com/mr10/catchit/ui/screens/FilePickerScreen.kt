package com.mr10.catchit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.mr10.catchit.domain.model.DeviceFile
import com.mr10.catchit.domain.model.FileItem
import com.mr10.catchit.ui.components.PremiumSurface
import com.mr10.catchit.ui.viewmodel.SendViewModel
import com.mr10.catchit.util.FileUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilePickerScreen(
    viewModel: SendViewModel,
    categoryName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val selectedFiles by viewModel.selectedFiles.collectAsState()
    var isGridView by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    
    var currentList by remember { mutableStateOf(listOf<DeviceFile>()) }

    LaunchedEffect(categoryName) {
        currentList = when(categoryName) {
            "Photos" -> FileUtils.getImages(context)
            "Videos" -> FileUtils.getVideos(context)
            "Music" -> FileUtils.getAudio(context)
            // Add more categories as needed
            else -> emptyList()
        }
    }

    val filteredList = remember(currentList, searchQuery) {
        currentList.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(categoryName, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, null)
                    }
                },
                actions = {
                    IconButton(onClick = { isGridView = !isGridView }) {
                        Icon(if (isGridView) Icons.Rounded.List else Icons.Rounded.GridView, null)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                placeholder = { Text("Search files...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                shape = RoundedCornerShape(16.dp)
            )

            if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(110.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredList) { file ->
                        val isSelected = selectedFiles.any { it.path == file.path }
                        GridFileItem(file, isSelected) {
                            viewModel.toggleSelection(
                                FileItem(file.name, file.size, file.path, file.uri.toString(), file.mimeType)
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredList) { file ->
                        val isSelected = selectedFiles.any { it.path == file.path }
                        ListFileItem(file, isSelected) {
                            viewModel.toggleSelection(
                                FileItem(file.name, file.size, file.path, file.uri.toString(), file.mimeType)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GridFileItem(file: DeviceFile, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        AsyncImage(
            model = file.uri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (isSelected) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
        }
    }
}

@Composable
fun ListFileItem(file: DeviceFile, isSelected: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text("${file.size / 1024} KB") },
        leadingContent = {
            AsyncImage(
                model = file.uri,
                contentDescription = null,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
        },
        trailingContent = {
            Checkbox(checked = isSelected, onCheckedChange = { onClick() })
        },
        modifier = Modifier.clickable { onClick() }
    )
}
