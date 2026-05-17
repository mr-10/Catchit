package com.mr10.catchit.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey val id: String, // Device UUID or Name
    val ipAddress: String,
    val lastConnected: Long = System.currentTimeMillis(),
    val filesTransferred: Int = 0
)
