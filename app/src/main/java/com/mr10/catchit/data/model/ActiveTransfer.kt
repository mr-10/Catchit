package com.mr10.catchit.data.model

import com.mr10.catchit.data.local.entity.TransferDirection
import com.mr10.catchit.data.local.entity.TransferStatus

data class ActiveTransfer(
    val id: String,
    val fileName: String,
    val fileSize: Long,
    val bytesTransferred: Long = 0,
    val progress: Float = 0f,
    val direction: TransferDirection,
    val status: TransferStatus,
    val speed: String = "0 B/s",
    val peerName: String = "Web Client",
    val peerAddress: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val errorMessage: String? = null
)
