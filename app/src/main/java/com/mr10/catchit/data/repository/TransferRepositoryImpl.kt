package com.mr10.catchit.data.repository

import com.mr10.catchit.data.local.TransferDao
import com.mr10.catchit.data.local.TransferEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransferRepositoryImpl @Inject constructor(
    private val transferDao: TransferDao
) {
    fun getAllTransfers(): Flow<List<TransferEntity>> = transferDao.getAllTransfers()

    suspend fun insertTransfer(transfer: TransferEntity) = transferDao.insertTransfer(transfer)

    suspend fun deleteTransfer(transfer: TransferEntity) = transferDao.deleteTransfer(transfer)

    suspend fun clearHistory() = transferDao.clearHistory()
}
