package com.mr10.catchit.data.model

import android.net.Uri

data class CatchItFile(
    val id: Long,
    val name: String,
    val path: String?,
    val uri: Uri,
    val size: Long,
    val mimeType: String?,
    val category: FileCategory,
    val dateModified: Long,
    val duration: Long? = null, // For videos and music
    val artist: String? = null, // For music
    val album: String? = null,  // For music
    val packageName: String? = null // For apps
)
