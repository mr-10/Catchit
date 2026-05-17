package com.mr10.catchit.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class FileItem(
    val name: String,
    val size: Long,
    val path: String,
    val uriString: String,
    val mimeType: String,
    val isDirectory: Boolean = false
)
