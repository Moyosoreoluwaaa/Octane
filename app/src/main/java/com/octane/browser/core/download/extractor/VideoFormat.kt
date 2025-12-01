package com.octane.browser.core.download.extractor

/**
 * Represents a downloadable video/audio format.
 */
data class VideoFormat(
    val formatId: String,
    val url: String,
    val quality: String, // "540p", "720p", "1080p", "audio-only"
    val ext: String, // "mp4", "webm", "m4a"
    val fileSize: Long?, // null if unknown
    val isAudioOnly: Boolean,
    val codec: String? = null
) {
    val displayName: String
        get() = if (isAudioOnly) {
            "Audio Only ($ext)"
        } else {
            "$quality - $ext${fileSize?.let { " (${formatFileSize(it)})" } ?: ""}"
        }

    private fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1_073_741_824 -> "%.2f GB".format(bytes / 1_073_741_824.0)
            bytes >= 1_048_576 -> "%.2f MB".format(bytes / 1_048_576.0)
            else -> "%.2f KB".format(bytes / 1_024.0)
        }
    }
}
