package com.octane.browser.domain.repository

import com.octane.browser.core.download.extractor.VideoFormat
import com.octane.browser.core.download.model.MediaType
import com.octane.browser.domain.models.Download
import kotlinx.coroutines.flow.Flow

interface DownloadRepository {

    fun observeDownloads(): Flow<List<Download>>

    fun observeDownload(id: String): Flow<Download?>

    fun observeActiveDownloads(): Flow<List<Download>>

    suspend fun getAvailableQualities(url: String): Result<List<VideoFormat>>

    suspend fun createDownload(
        url: String,
        format: VideoFormat,
        type: MediaType
    ): Result<String>

    suspend fun updateProgress(
        id: String,
        downloadedBytes: Long,
        totalBytes: Long
    ): Result<Unit>

    suspend fun markCompleted(id: String): Result<Unit>

    suspend fun markFailed(id: String, error: String): Result<Unit>

    suspend fun pauseDownload(id: String): Result<Unit>

    suspend fun resumeDownload(id: String): Result<Unit>

    suspend fun cancelDownload(id: String): Result<Unit>

    suspend fun deleteDownload(id: String): Result<Unit>

    suspend fun retryDownload(id: String): Result<Unit>
}