package com.mr10.catchit.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mr10.catchit.ui.theme.ShareMeOrange
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    viewModel: FileExplorerViewModel = viewModel(),
    onBack: () -> Unit
) {
    val currentPath by viewModel.currentPath.collectAsState()
    val files by viewModel.files.collectAsState()
    val selectedFiles by viewModel.selectedFiles.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("Explore Storage", fontWeight = FontWeight.Bold)
                        Text(
                            text = currentPath.absolutePath.replace("/storage/emulated/0", "Internal"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Gray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (!viewModel.navigateUp()) onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            items(files) { file ->
                FileListItem(
                    file = file,
                    isSelected = selectedFiles.contains(file),
                    onToggleSelect = { viewModel.toggleSelection(file) },
                    onClick = {
                        if (file.isDirectory) {
                            viewModel.navigateTo(file)
                        } else {
                            viewModel.toggleSelection(file)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun FileListItem(
    file: File,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { 
            if (!file.isDirectory) {
                Text("${formatFileSize(file.length())} • ${file.extension.uppercase()}", color = Color.Gray)
            }
        },
        leadingContent = {
            Icon(
                if (file.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                contentDescription = null,
                tint = if (file.isDirectory) Color(0xFFFFC107) else ShareMeOrange,
                modifier = Modifier.size(32.dp)
            )
        },
        trailingContent = {
            if (!file.isDirectory) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() },
                    colors = CheckboxDefaults.colors(checkedColor = ShareMeOrange)
                )
            }
        },
        modifier = Modifier.clickable { onClick() }
    )
}
