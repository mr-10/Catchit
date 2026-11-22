package com.mr10.catchit.data.local.dao

import androidx.room.*
import com.mr10.catchit.data.local.entity.TransferHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransferHistoryDao {
    @Query("SELECT * FROM transfer_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<TransferHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TransferHistoryEntity): Long

    @Update
    suspend fun update(entity: TransferHistoryEntity)

    @Delete
    suspend fun delete(entity: TransferHistoryEntity)

    @Query("DELETE FROM transfer_history")
    suspend fun clearAll()
}
