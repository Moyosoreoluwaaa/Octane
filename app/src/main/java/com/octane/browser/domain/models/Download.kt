package com.octane.browser.domain.models

import com.octane.browser.core.download.model.DownloadStatus
import com.octane.browser.core.download.model.MediaType

/**
 * Domain model for a download.
 */
data class Download(
    val id: String,
    val url: String,
    val title: String,
    val fileName: String,
    val filePath: String,
    val fileSize: Long,
    val downloadedBytes: Long,
    val status: DownloadStatus,
    val type: MediaType,
    val quality: String,
    val extension: String,
    val thumbnailUrl: String?,
    val isResumable: Boolean,
    val createdAt: Long,
    val completedAt: Long?,
    val errorMessage: String?
) {
    val progress: Int
        get() = if (fileSize > 0) {
            ((downloadedBytes.toDouble() / fileSize) * 100).toInt()
        } else 0

    val isActive: Boolean
        get() = status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED

    val canRetry: Boolean
        get() = status == DownloadStatus.FAILED

    val canPause: Boolean
        get() = status == DownloadStatus.DOWNLOADING

    val canResume: Boolean
        get() = status == DownloadStatus.PAUSED

    val canCancel: Boolean
        get() = status == DownloadStatus.DOWNLOADING ||
                status == DownloadStatus.QUEUED ||
                status == DownloadStatus.PAUSED
}