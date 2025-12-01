package com.octane.browser.domain.usecases.download

/**
 * Download events for UI observation.
 */

sealed interface DownloadEvent {
    val id: String

    data class Queued(override val id: String) : DownloadEvent
    data class Started(override val id: String) : DownloadEvent
    data class Progress(
        override val id: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val speedBytesPerSecond: Long
    ) : DownloadEvent
    data class Completed(override val id: String) : DownloadEvent
    data class Failed(override val id: String, val error: String) : DownloadEvent
    data class Paused(override val id: String) : DownloadEvent
    data class Resumed(override val id: String) : DownloadEvent
    data class Cancelled(override val id: String) : DownloadEvent
    data class WaitingNetwork(override val id: String) : DownloadEvent
}