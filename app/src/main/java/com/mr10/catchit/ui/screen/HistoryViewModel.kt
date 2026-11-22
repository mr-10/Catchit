package com.mr10.catchit.ui.screen

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.mr10.catchit.data.local.AppDatabase
import com.mr10.catchit.data.local.entity.TransferHistoryEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val db = Room.databaseBuilder(
        application,
        AppDatabase::class.java,
        AppDatabase.DATABASE_NAME
    ).build()

    val history: StateFlow<List<TransferHistoryEntity>> = db.transferHistoryDao()
        .getAllHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun deleteHistoryItem(entity: TransferHistoryEntity) {
        viewModelScope.launch {
            db.transferHistoryDao().delete(entity)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            db.transferHistoryDao().clearAll()
        }
    }
}
