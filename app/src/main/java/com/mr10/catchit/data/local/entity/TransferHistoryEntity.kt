package com.mr10.catchit.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.mr10.catchit.data.model.FileCategory

@Entity(tableName = "transfer_history")
data class TransferHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fileName: String,
    val fileSize: Long,
    val fileType: String?,
    val category: FileCategory,
    val direction: TransferDirection,
    val peerName: String,
    val peerAddress: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: TransferStatus
)

enum class TransferDirection {
    SEND, RECEIVE
}

enum class TransferStatus {
    PENDING, ONGOING, COMPLETED, FAILED, CANCELLED
}
