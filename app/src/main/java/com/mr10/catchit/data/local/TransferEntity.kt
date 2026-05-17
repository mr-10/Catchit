package com.mr10.catchit.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transfers")
data class TransferEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val fileSize: Long,
    val filePath: String,
    val direction: String, // "SEND" or "RECEIVE"
    val status: String, // "SUCCESS", "FAILED", "PENDING"
    val timestamp: Long = System.currentTimeMillis()
)
