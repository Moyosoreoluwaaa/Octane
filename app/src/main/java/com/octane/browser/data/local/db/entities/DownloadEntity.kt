package com.octane.browser.data.local.db.entities


import androidx.room.Entity
import androidx.room.PrimaryKey
import com.octane.browser.core.download.model.DownloadStatus
import com.octane.browser.core.download.model.MediaType

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val url: String,
    val originalUrl: String, // Page URL (for re-extraction if direct URL expires)
    val title: String,
    val fileName: String,
    val filePath: String,
    val fileSize: Long,
    val downloadedBytes: Long,
    val status: DownloadStatus,
    val type: MediaType,
    val quality: String, // "540p", "720p", "1080p", "audio-only"
    val extension: String, // "mp4", "webm", "m4a"
    val thumbnailUrl: String?,
    val isResumable: Boolean, // Supports Range requests
    val createdAt: Long,
    val completedAt: Long?,
    val errorMessage: String?
)
