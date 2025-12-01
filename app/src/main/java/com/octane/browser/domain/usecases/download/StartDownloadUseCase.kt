package com.octane.browser.domain.usecases.download

import com.octane.browser.core.download.extractor.VideoFormat
import com.octane.browser.core.download.model.MediaType
import com.octane.browser.domain.managers.DownloadManager
import com.octane.browser.domain.repository.DownloadRepository
import kotlinx.coroutines.flow.first

class StartDownloadUseCase(
    private val repository: DownloadRepository,
    private val downloadManager: DownloadManager
) {
    suspend operator fun invoke(
        url: String,
        format: VideoFormat,
        type: MediaType
    ): Result<String> {
        // Create download record
        val createResult = repository.createDownload(url, format, type)
        val downloadId = createResult.getOrElse { return Result.failure(it) }

        // ✅ FIX: Get actual file path
        val download = repository.observeDownload(downloadId).first()
            ?: return Result.failure(Exception("Download not found"))

        // Start download with Fetch2
        downloadManager.startDownload(
            id = downloadId,
            url = format.url,
            filePath = download.filePath
        ).onFailure { return Result.failure(it) }

        return Result.success(downloadId)
    }
}