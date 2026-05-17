package com.mr10.catchit.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [TransferEntity::class, DeviceEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transferDao(): TransferDao
    abstract fun deviceDao(): DeviceDao
}
