package com.octane.browser.core.download.model

/**
 * Download progress data.
 */
data class DownloadProgress(
    val downloadId: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val status: DownloadStatus,
    val progress: Int, // 0-100
    val speedBytesPerSecond: Long = 0L
) {
    val progressPercent: String
        get() = "$progress%"

    val downloadedFormatted: String
        get() = formatBytes(downloadedBytes)

    val totalFormatted: String
        get() = formatBytes(totalBytes)

    val speedFormatted: String
        get() = "${formatBytes(speedBytesPerSecond)}/s"

    private fun formatBytes(bytes: Long): String {
        return when {
            bytes >= 1_073_741_824 -> "%.2f GB".format(bytes / 1_073_741_824.0)
            bytes >= 1_048_576 -> "%.2f MB".format(bytes / 1_048_576.0)
            bytes >= 1_024 -> "%.2f KB".format(bytes / 1_024.0)
            else -> "$bytes B"
        }
    }
}