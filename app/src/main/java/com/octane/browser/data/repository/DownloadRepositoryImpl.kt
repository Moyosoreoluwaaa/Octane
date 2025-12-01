package com.octane.browser.data.repository

import android.content.Context
import com.octane.browser.core.download.extractor.VideoExtractor
import com.octane.browser.core.download.extractor.VideoFormat
import com.octane.browser.core.download.model.DownloadStatus
import com.octane.browser.core.download.model.MediaType
import com.octane.browser.core.download.validator.MediaValidator
import com.octane.browser.core.download.validator.VideoExtractionResult
import com.octane.browser.data.local.db.dao.DownloadDao
import com.octane.browser.data.local.db.entities.DownloadEntity
import com.octane.browser.domain.models.Download
import com.octane.browser.domain.repository.DownloadRepository
import com.octane.wallet.core.network.NetworkMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class DownloadRepositoryImpl(
    private val context: Context,
    private val networkMonitor: NetworkMonitor,
    private val dao: DownloadDao,
    private val extractor: VideoExtractor
) : DownloadRepository {

    private val downloadDir = File(context.getExternalFilesDir(null), "Downloads").apply {
        if (!exists()) mkdirs()
    }

    override fun observeDownloads(): Flow<List<Download>> {
        return dao.observeAllDownloads().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeDownload(id: String): Flow<Download?> {
        return dao.observeById(id).map { it?.toDomain() }
    }

    override fun observeActiveDownloads(): Flow<List<Download>> {
        return dao.observeByStatus(DownloadStatus.DOWNLOADING).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getAvailableQualities(url: String): Result<List<VideoFormat>> {
        if (!networkMonitor.isConnected.value) {
            return Result.failure(Exception("No internet connection"))
        }

        return withContext(Dispatchers.IO) {
            when (val result = extractor.extractFormats(url)) {
                is VideoExtractionResult.Success -> Result.success(result.formats)
                is VideoExtractionResult.Error -> Result.failure(Exception(result.message))
            }
        }
    }

    override suspend fun createDownload(
        url: String,
        format: VideoFormat,
        type: MediaType
    ): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val downloadId = UUID.randomUUID().toString()

                // Extract metadata
                val metadata = extractor.extractMetadata(url)
                val title = metadata?.title ?: MediaValidator.extractFileName(format.url)
                val thumbnailUrl = metadata?.thumbnailUrl

                // Generate filename
                val fileName = sanitizeFileName(title) + ".${format.ext}"
                val filePath = File(downloadDir, fileName).absolutePath

                val entity = DownloadEntity(
                    id = downloadId,
                    url = format.url,
                    originalUrl = url,
                    title = title,
                    fileName = fileName,
                    filePath = filePath,
                    fileSize = format.fileSize ?: 0L,
                    downloadedBytes = 0L,
                    status = DownloadStatus.QUEUED,
                    type = type,
                    quality = format.quality,
                    extension = format.ext,
                    thumbnailUrl = thumbnailUrl,
                    isResumable = true, // Will be verified during download
                    createdAt = System.currentTimeMillis(),
                    completedAt = null,
                    errorMessage = null
                )

                dao.insert(entity)
                Result.success(downloadId)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    override suspend fun updateProgress(
        id: String,
        downloadedBytes: Long,
        totalBytes: Long
    ): Result<Unit> {
        return try {
            dao.updateProgress(id, downloadedBytes, DownloadStatus.DOWNLOADING)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun markCompleted(id: String): Result<Unit> {
        return try {
            dao.markCompleted(
                id = id,
                status = DownloadStatus.COMPLETED,
                completedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun markFailed(id: String, error: String): Result<Unit> {
        return try {
            dao.updateStatus(id, DownloadStatus.FAILED, error)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun pauseDownload(id: String): Result<Unit> {
        return try {
            dao.updateStatus(id, DownloadStatus.PAUSED)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun resumeDownload(id: String): Result<Unit> {
        return try {
            dao.updateStatus(id, DownloadStatus.QUEUED)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun cancelDownload(id: String): Result<Unit> {
        return try {
            val entity = dao.getById(id) ?: return Result.failure(Exception("Download not found"))

            // Delete file if exists
            val file = File(entity.filePath)
            if (file.exists()) file.delete()

            dao.updateStatus(id, DownloadStatus.CANCELLED)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteDownload(id: String): Result<Unit> {
        return try {
            val entity = dao.getById(id) ?: return Result.failure(Exception("Download not found"))

            // Delete file if exists
            val file = File(entity.filePath)
            if (file.exists()) file.delete()

            dao.delete(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun retryDownload(id: String): Result<Unit> {
        return try {
            val entity = dao.getById(id) ?: return Result.failure(Exception("Download not found"))

            // Re-extract format if URL expired
            val formats = when (val result = extractor.extractFormats(entity.originalUrl)) {
                is VideoExtractionResult.Success -> result.formats
                is VideoExtractionResult.Error -> {
                    return Result.failure(Exception(result.message))
                }
            }

            // Find matching quality
            val format = formats.find {
                it.quality == entity.quality && it.ext == entity.extension
            } ?: return Result.failure(Exception("Quality no longer available"))

            // Update URL and reset status
            val updated = entity.copy(
                url = format.url,
                status = DownloadStatus.QUEUED,
                downloadedBytes = 0L,
                errorMessage = null
            )
            dao.update(updated)

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun sanitizeFileName(name: String): String {
        return name
            .replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
            .take(100) // Limit length
    }

    private fun DownloadEntity.toDomain(): Download {
        return Download(
            id = id,
            url = url,
            title = title,
            fileName = fileName,
            filePath = filePath,
            fileSize = fileSize,
            downloadedBytes = downloadedBytes,
            status = status,
            type = type,
            quality = quality,
            extension = extension,
            thumbnailUrl = thumbnailUrl,
            isResumable = isResumable,
            createdAt = createdAt,
            completedAt = completedAt,
            errorMessage = errorMessage
        )
    }
}