package com.mr10.catchit.data.repository

import com.mr10.catchit.data.local.DeviceDao
import com.mr10.catchit.data.local.DeviceEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceRepository @Inject constructor(
    private val deviceDao: DeviceDao
) {
    fun getAllDevices(): Flow<List<DeviceEntity>> = deviceDao.getAllDevices()

    suspend fun insertDevice(device: DeviceEntity) = deviceDao.insertDevice(device)

    suspend fun updateDevice(device: DeviceEntity) = deviceDao.updateDevice(device)

    suspend fun deleteDevice(device: DeviceEntity) = deviceDao.deleteDevice(device)
}
