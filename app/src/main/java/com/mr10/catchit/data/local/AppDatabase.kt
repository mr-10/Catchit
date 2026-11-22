package com.mr10.catchit.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.mr10.catchit.data.local.dao.TransferHistoryDao
import com.mr10.catchit.data.local.entity.TransferHistoryEntity

@Database(entities = [TransferHistoryEntity::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transferHistoryDao(): TransferHistoryDao

    companion object {
        const val DATABASE_NAME = "catchit_db"
    }
}
