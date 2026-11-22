package com.mr10.catchit.ui.screen

import android.os.Environment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class FileExplorerViewModel : ViewModel() {

    private val _currentPath = MutableStateFlow(Environment.getExternalStorageDirectory())
    val currentPath: StateFlow<File> = _currentPath.asStateFlow()

    private val _files = MutableStateFlow<List<File>>(emptyList())
    val files: StateFlow<List<File>> = _files.asStateFlow()

    private val _selectedFiles = MutableStateFlow<Set<File>>(emptySet())
    val selectedFiles: StateFlow<Set<File>> = _selectedFiles.asStateFlow()

    init {
        refresh()
    }

    fun navigateTo(file: File) {
        if (file.isDirectory) {
            _currentPath.value = file
            refresh()
        }
    }

    fun navigateUp(): Boolean {
        val parent = _currentPath.value.parentFile
        return if (parent != null && parent.absolutePath.startsWith(Environment.getExternalStorageDirectory().absolutePath)) {
            _currentPath.value = parent
            refresh()
            true
        } else {
            false
        }
    }

    fun toggleSelection(file: File) {
        val current = _selectedFiles.value.toMutableSet()
        if (current.contains(file)) {
            current.remove(file)
        } else {
            current.add(file)
        }
        _selectedFiles.value = current
    }

    fun clearSelection() {
        _selectedFiles.value = emptySet()
    }

    private fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val list = _currentPath.value.listFiles()
                    ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
                _files.value = list ?: emptyList()
            } catch (e: Exception) {
                _files.value = emptyList()
            }
        }
    }
}
