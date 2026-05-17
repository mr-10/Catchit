package com.mr10.catchit.domain.model

import android.net.Uri

data class DeviceFile(
    val id: Long,
    val name: String,
    val size: Long,
    val path: String,
    val uri: Uri,
    val type: FileType,
    val mimeType: String,
    val dateModified: Long,
    val bucketName: String // Folder name
)

enum class FileType {
    IMAGE, VIDEO, AUDIO, DOCUMENT, APK
}
