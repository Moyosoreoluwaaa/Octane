package com.octane.browser.core.download.model

data class VideoMetadata(
    val title: String,
    val thumbnailUrl: String?,
    val duration: Long? = null, // seconds
    val uploader: String? = null
)
