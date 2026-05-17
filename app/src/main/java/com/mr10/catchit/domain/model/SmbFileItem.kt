package com.mr10.catchit.domain.model

data class SmbFileItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long = 0
)
