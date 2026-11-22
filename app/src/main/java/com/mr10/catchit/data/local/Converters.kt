package com.mr10.catchit.data.local

import androidx.room.TypeConverter
import com.mr10.catchit.data.local.entity.TransferDirection
import com.mr10.catchit.data.local.entity.TransferStatus
import com.mr10.catchit.data.model.FileCategory

class Converters {
    @TypeConverter
    fun fromFileCategory(value: FileCategory): String = value.name

    @TypeConverter
    fun toFileCategory(value: String): FileCategory = FileCategory.valueOf(value)

    @TypeConverter
    fun fromTransferDirection(value: TransferDirection): String = value.name

    @TypeConverter
    fun toTransferDirection(value: String): TransferDirection = TransferDirection.valueOf(value)

    @TypeConverter
    fun fromTransferStatus(value: TransferStatus): String = value.name

    @TypeConverter
    fun toTransferStatus(value: String): TransferStatus = TransferStatus.valueOf(value)
}
