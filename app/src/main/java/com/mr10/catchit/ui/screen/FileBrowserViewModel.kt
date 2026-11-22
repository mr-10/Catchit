package com.mr10.catchit.ui.screen

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.IBinder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mr10.catchit.data.model.CatchItFile
import com.mr10.catchit.data.model.FileCategory
import com.mr10.catchit.data.util.MediaStoreHelper
import com.mr10.catchit.service.TransferService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class FileSortOption(val displayName: String) {
    LARGE_FIRST("Large first"),
    SMALL_FIRST("Small first"),
    NEWEST_FIRST("Newest first"),
    OLDEST_FIRST("Oldest first"),
    NAME_AZ("Name A–Z")
}

class FileBrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val mediaStoreHelper = MediaStoreHelper(application)

    private var transferService: TransferService? = null
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as TransferService.LocalBinder
            transferService = binder.getService()
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            transferService = null
        }
    }

    init {
        val intent = Intent(application, TransferService::class.java)
        application.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    private val _rawFiles = MutableStateFlow<List<CatchItFile>>(emptyList())

    private val _selectedCategory = MutableStateFlow(FileCategory.IMAGES)
    val selectedCategory: StateFlow<FileCategory> = _selectedCategory.asStateFlow()

    private val _selectedFiles = MutableStateFlow<Set<CatchItFile>>(emptySet())
    val selectedFiles: StateFlow<Set<CatchItFile>> = _selectedFiles.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedSort = MutableStateFlow(FileSortOption.LARGE_FIRST)
    val selectedSort: StateFlow<FileSortOption> = _selectedSort.asStateFlow()

    private val _selectedFilter = MutableStateFlow("All")
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    val files: StateFlow<List<CatchItFile>> = combine(
        _rawFiles,
        _selectedSort,
        _selectedFilter
    ) { fileList, sort, filter ->
        var filtered = fileList

        if (filter != "All" && filter.isNotBlank()) {
            filtered = when (filter) {
                "Large (>100MB)" -> filtered.filter { it.size > 100 * 1024 * 1024 }
                "Short (<2m)" -> filtered.filter { (it.duration ?: 0) < 120_000 }
                "Installed apps" -> filtered.filter { !it.packageName.isNullOrEmpty() }
                "APK files" -> filtered.filter { it.packageName.isNullOrEmpty() }
                "PDF" -> filtered.filter { it.name.endsWith(".pdf", ignoreCase = true) || it.mimeType?.contains("pdf", ignoreCase = true) == true }
                "Word" -> filtered.filter { it.name.endsWith(".doc", ignoreCase = true) || it.name.endsWith(".docx", ignoreCase = true) }
                "Excel" -> filtered.filter { it.name.endsWith(".xls", ignoreCase = true) || it.name.endsWith(".xlsx", ignoreCase = true) }
                "Text" -> filtered.filter { it.name.endsWith(".txt", ignoreCase = true) }
                else -> filtered
            }
        }

        when (sort) {
            FileSortOption.LARGE_FIRST -> filtered.sortedByDescending { it.size }
            FileSortOption.SMALL_FIRST -> filtered.sortedBy { it.size }
            FileSortOption.NEWEST_FIRST -> filtered.sortedByDescending { it.dateModified }
            FileSortOption.OLDEST_FIRST -> filtered.sortedBy { it.dateModified }
            FileSortOption.NAME_AZ -> filtered.sortedBy { it.name.lowercase() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadFiles(FileCategory.IMAGES)
    }

    fun shareSelectedFiles() {
        transferService?.updateSharedFiles(_selectedFiles.value.toList())
    }

    fun selectCategory(category: FileCategory) {
        _selectedCategory.value = category
        _selectedFilter.value = "All"
        loadFiles(category)
    }

    fun selectSort(sort: FileSortOption) {
        _selectedSort.value = sort
    }

    fun selectFilter(filter: String) {
        _selectedFilter.value = filter
    }

    private fun loadFiles(category: FileCategory) {
        if (category == FileCategory.FILES) return
        viewModelScope.launch {
            _isLoading.value = true
            _rawFiles.value = mediaStoreHelper.getFilesByCategory(category)
            _isLoading.value = false
        }
    }

    fun toggleFileSelection(file: CatchItFile) {
        val currentSelected = _selectedFiles.value.toMutableSet()
        if (currentSelected.contains(file)) {
            currentSelected.remove(file)
        } else {
            currentSelected.add(file)
        }
        _selectedFiles.value = currentSelected
        shareSelectedFiles()
    }

    fun clearSelection() {
        _selectedFiles.value = emptySet()
        shareSelectedFiles()
    }

    fun handleSystemPickedFiles(uris: List<Uri>) {
        val selectedFiles = uris.map { uri ->
            CatchItFile(
                id = uri.hashCode().toLong(),
                name = uri.lastPathSegment ?: "Shared File",
                path = null,
                uri = uri,
                size = 0,
                mimeType = null,
                category = FileCategory.FILES,
                dateModified = System.currentTimeMillis() / 1000
            )
        }
        _selectedFiles.value = _selectedFiles.value + selectedFiles
        shareSelectedFiles()
    }

    override fun onCleared() {
        super.onCleared()
        getApplication<Application>().unbindService(serviceConnection)
    }
}
