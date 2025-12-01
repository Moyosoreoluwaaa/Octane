package com.octane.browser.core.download.validator

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Validates if media is real downloadable content (not placeholders/segments).
 */
object MediaValidator {

    private const val MIN_FILE_SIZE = 100_000L // 100KB

    // Streaming protocols that need extractors, not direct download
    private val STREAMING_PROTOCOLS = listOf(
        ".m3u8", ".mpd", "/manifest", "dash", "hls"
    )

    // Valid direct download extensions
    private val VALID_EXTENSIONS = listOf(
        "mp4", "webm", "mkv", "avi", "mov", "flv", "wmv",
        "mp3", "m4a", "aac", "opus", "ogg", "wav"
    )

    /**
     * Check if URL points to real downloadable media.
     *
     * @param url Media URL
     * @param contentLength Size from Content-Length header (0 if unknown)
     * @param contentType MIME type from Content-Type header
     * @return true if valid downloadable media
     */
    fun isValidDownloadableMedia(
        url: String,
        contentLength: Long = 0,
        contentType: String? = null
    ): Boolean {
        // Reject tiny files (thumbnails/placeholders)
        if (contentLength in 1 until MIN_FILE_SIZE) {
            return false
        }

        // Reject streaming protocols
        val urlLower = url.lowercase()
        if (STREAMING_PROTOCOLS.any { urlLower.contains(it) }) {
            return false
        }

        // Check file extension
        val hasValidExtension = VALID_EXTENSIONS.any { ext ->
            urlLower.matches(Regex(".*\\.$ext(\\?.*)?$"))
        }

        // Check MIME type if available
        val hasValidMimeType = contentType?.let { mime ->
            mime.startsWith("video/") || mime.startsWith("audio/")
        } ?: true // Allow if no MIME type provided

        return hasValidExtension && hasValidMimeType
    }

    /**
     * Extract clean filename from URL.
     */
    fun extractFileName(url: String): String {
        val httpUrl = url.toHttpUrlOrNull() ?: return "download"

        val pathSegment = httpUrl.pathSegments.lastOrNull() ?: "download"

        // Remove query parameters
        return pathSegment.substringBefore('?')
    }

    /**
     * Check if URL supports resumable downloads (Range requests).
     */
    fun isResumable(acceptRangesHeader: String?): Boolean {
        return acceptRangesHeader?.equals("bytes", ignoreCase = true) == true
    }

    /**
     * Detect if URL is YouTube.
     */
    fun isYouTubeUrl(url: String): Boolean {
        val urlLower = url.lowercase()
        return urlLower.contains("youtube.com") ||
                urlLower.contains("youtu.be") ||
                urlLower.contains("m.youtube.com")
    }
}





