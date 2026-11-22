package com.mr10.catchit.ui.screen

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mr10.catchit.data.model.CatchItFile
import com.mr10.catchit.data.model.FileCategory
import com.mr10.catchit.data.util.MediaStoreHelper
import com.mr10.catchit.data.util.ThumbnailProvider
import com.mr10.catchit.ui.component.MediaPreviewDialog
import com.mr10.catchit.ui.theme.ShareMeOrange
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileBrowserScreen(
    viewModel: FileBrowserViewModel = viewModel(),
    transferViewModel: TransferViewModel = viewModel(),
    onFilesSent: () -> Unit,
    onBack: () -> Unit
) {
    val files by viewModel.files.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val selectedFiles by viewModel.selectedFiles.collectAsState()
    val selectedSort by viewModel.selectedSort.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }

    val categories = listOf(
        FileCategory.IMAGES,
        FileCategory.VIDEOS,
        FileCategory.MUSIC,
        FileCategory.APPS,
        FileCategory.DOCUMENTS,
        FileCategory.OTHERS
    )

    val displayedFiles = remember(files, searchQuery) {
        if (searchQuery.isBlank()) {
            files
        } else {
            files.filter { it.name.contains(searchQuery, ignoreCase = true) }
        }
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(Color.White)) {
                // Top App Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color(0xFF171923))
                    }
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            text = "Send files",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Color(0xFF171923)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(Color(0xFF4CAF50), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Ready to share",
                                color = Color(0xFF4CAF50),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Clean Search Bar (Light Gray Fill, No Thick Border)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .height(48.dp)
                        .background(Color(0xFFF3F4F6), RoundedCornerShape(24.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Color(0xFF686B73),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    "Search files and apps",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 14.sp
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                textStyle = TextStyle(
                                    color = Color(0xFF171923),
                                    fontSize = 14.sp
                                ),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    tint = Color(0xFF686B73),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Horizontally Scrollable Category Navigation with Icons
                ScrollableTabRow(
                    selectedTabIndex = categories.indexOf(selectedCategory).coerceAtLeast(0),
                    containerColor = Color.White,
                    contentColor = ShareMeOrange,
                    edgePadding = 12.dp,
                    indicator = { tabPositions ->
                        val index = categories.indexOf(selectedCategory).coerceAtLeast(0)
                        if (index < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[index]),
                                color = ShareMeOrange,
                                height = 3.dp
                            )
                        }
                    },
                    divider = { HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 1.dp) }
                ) {
                    categories.forEach { category ->
                        val isSelected = selectedCategory == category
                        Tab(
                            selected = isSelected,
                            onClick = { viewModel.selectCategory(category) },
                            selectedContentColor = ShareMeOrange,
                            unselectedContentColor = Color(0xFF686B73)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    getCategoryIcon(category),
                                    contentDescription = null,
                                    tint = if (isSelected) ShareMeOrange else Color(0xFF686B73),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = getCategoryName(category),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = if (isSelected) ShareMeOrange else Color(0xFF686B73)
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (selectedFiles.isNotEmpty()) {
                Surface(
                    shadowElevation = 16.dp,
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .navigationBarsPadding(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = ShareMeOrange,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedFiles.size} file${if (selectedFiles.size > 1) "s" else ""} selected",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color(0xFF171923)
                            )
                            Text(
                                text = formatFileSize(selectedFiles.sumOf { it.size }),
                                fontSize = 12.sp,
                                color = Color(0xFF686B73)
                            )
                        }
                        Button(
                            onClick = {
                                viewModel.shareSelectedFiles()
                                transferViewModel.setFiles(selectedFiles.toList())
                                onFilesSent()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ShareMeOrange),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                        ) {
                            Text("Next", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(Color(0xFFFAFAFA))
        ) {
            // Filter and Sort Bar + Category Item Count
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Filter Pill
                    Box {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFF3F4F6),
                            modifier = Modifier.clickable { showFilterMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (selectedFilter == "All") "All ${getCategoryName(selectedCategory).lowercase()}" else selectedFilter,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF374151)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    Icons.Rounded.ArrowDropDown,
                                    contentDescription = null,
                                    tint = Color(0xFF686B73),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showFilterMenu,
                            onDismissRequest = { showFilterMenu = false }
                        ) {
                            getFilterOptions(selectedCategory).forEach { filterOpt ->
                                DropdownMenuItem(
                                    text = { Text(filterOpt) },
                                    onClick = {
                                        viewModel.selectFilter(filterOpt)
                                        showFilterMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Sort Pill
                    Box {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFF3F4F6),
                            modifier = Modifier.clickable { showSortMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedSort.displayName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF374151)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    Icons.Rounded.ArrowDropDown,
                                    contentDescription = null,
                                    tint = Color(0xFF686B73),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            FileSortOption.values().forEach { sortOpt ->
                                DropdownMenuItem(
                                    text = { Text(sortOpt.displayName) },
                                    onClick = {
                                        viewModel.selectSort(sortOpt)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Heading with Current Count
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${getCategoryName(selectedCategory)} (${displayedFiles.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color(0xFF171923)
                    )
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort",
                            tint = Color(0xFF686B73),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 1.dp)

            // File Content List
            Box(modifier = Modifier.fillMaxSize()) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = ShareMeOrange
                    )
                } else if (displayedFiles.isEmpty()) {
                    EmptyFilesPlaceholder()
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(displayedFiles, key = { it.id }) { file ->
                            FileRowItem(
                                file = file,
                                isSelected = selectedFiles.contains(file),
                                onClick = { viewModel.toggleFileSelection(file) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FileRowItem(
    file: CatchItFile,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (isSelected) Color(0xFFFFF1E6) else Color.White
    var showPreview by remember { mutableStateOf(false) }

    if (showPreview) {
        MediaPreviewDialog(
            file = file,
            onDismiss = { showPreview = false }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Thumbnail / Icon (Click to Preview)
        Box(
            modifier = Modifier
                .width(if (file.category == FileCategory.VIDEOS) 88.dp else 52.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFF3F4F6))
                .clickable { showPreview = true },
            contentAlignment = Alignment.Center
        ) {
            FileThumbnailImage(file = file, modifier = Modifier.fillMaxSize())

            if (file.category == FileCategory.VIDEOS && file.duration != null && file.duration > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = formatDuration(file.duration),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Text details
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.name,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = Color(0xFF171923),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatFileSize(file.size),
                    fontSize = 12.sp,
                    color = Color(0xFF686B73)
                )
                if (file.dateModified > 0) {
                    Text(
                        text = " · ${formatDate(file.dateModified)}",
                        fontSize = 12.sp,
                        color = Color(0xFF686B73)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Extract APK option for Installed Apps
        if (file.category == FileCategory.APPS && !file.packageName.isNullOrEmpty()) {
            val context = LocalContext.current
            val coroutineScope = rememberCoroutineScope()
            var isExtracting by remember { mutableStateOf(false) }

            IconButton(
                onClick = {
                    isExtracting = true
                    coroutineScope.launch {
                        val mediaStoreHelper = MediaStoreHelper(context)
                        val extracted = mediaStoreHelper.extractApkToDownloads(file)
                        isExtracting = false
                        if (extracted != null) {
                            Toast.makeText(
                                context,
                                "APK extracted to Downloads/CatchIt/${extracted.name}",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                "Failed to extract APK",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                modifier = Modifier.size(32.dp)
            ) {
                if (isExtracting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ShareMeOrange, strokeWidth = 2.dp)
                } else {
                    Icon(
                        Icons.Rounded.SaveAlt,
                        contentDescription = "Extract APK",
                        tint = ShareMeOrange,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        // Checkbox Control
        if (isSelected) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = "Selected",
                tint = ShareMeOrange,
                modifier = Modifier.size(24.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .border(1.5.dp, Color(0xFFD4D5D9), CircleShape)
            )
        }
    }
}

@Composable
fun FileThumbnailImage(
    file: CatchItFile,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cacheKey = "${file.category}_${file.id}_${file.dateModified}_${file.packageName ?: ""}"
    var bitmap by remember(file) { mutableStateOf<Bitmap?>(ThumbnailProvider.getFromCache(cacheKey)) }

    LaunchedEffect(file) {
        if (bitmap == null) {
            bitmap = ThumbnailProvider.loadThumbnail(context, file)
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier.background(Color(0xFFF3F4F6)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                getCategoryIcon(file.category),
                contentDescription = null,
                tint = Color(0xFF9CA3AF),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun EmptyFilesPlaceholder() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Rounded.FolderOpen,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = Color(0xFFD1D5DB)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "No files found",
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFF686B73),
            fontWeight = FontWeight.Medium
        )
    }
}

fun getCategoryIcon(category: FileCategory): ImageVector {
    return when (category) {
        FileCategory.IMAGES -> Icons.Rounded.Image
        FileCategory.VIDEOS -> Icons.Rounded.Videocam
        FileCategory.MUSIC -> Icons.Rounded.MusicNote
        FileCategory.APPS -> Icons.Rounded.GridView
        FileCategory.DOCUMENTS -> Icons.Rounded.Description
        FileCategory.OTHERS -> Icons.Rounded.MoreHoriz
        FileCategory.FILES -> Icons.Rounded.Folder
    }
}

fun getCategoryName(category: FileCategory): String {
    return when (category) {
        FileCategory.IMAGES -> "Images"
        FileCategory.VIDEOS -> "Videos"
        FileCategory.MUSIC -> "Music"
        FileCategory.APPS -> "Apps"
        FileCategory.DOCUMENTS -> "Documents"
        FileCategory.OTHERS -> "Others"
        FileCategory.FILES -> "Files"
    }
}

fun getFilterOptions(category: FileCategory): List<String> {
    return when (category) {
        FileCategory.VIDEOS -> listOf("All", "Large (>100MB)", "Short (<2m)")
        FileCategory.APPS -> listOf("All", "Installed apps", "APK files")
        FileCategory.DOCUMENTS -> listOf("All", "PDF", "Word", "Excel", "Text")
        else -> listOf("All")
    }
}

fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val hours = minutes / 60
    return if (hours > 0) {
        val remMin = minutes % 60
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, remMin, seconds)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
}

fun formatDate(seconds: Long): String {
    val date = Date(seconds * 1000)
    val formatter = SimpleDateFormat("dd MMM", Locale.getDefault())
    return formatter.format(date)
}

fun formatFileSize(size: Long): String {
    if (size <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
    val clampedGroup = digitGroups.coerceIn(0, units.size - 1)
    return String.format(Locale.getDefault(), "%.1f %s", size / Math.pow(1024.0, clampedGroup.toDouble()), units[clampedGroup])
}
