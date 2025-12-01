package com.octane.browser.core.download.extractor

import com.octane.browser.core.download.model.VideoMetadata
import com.octane.browser.core.download.validator.VideoExtractionResult

/**
 * Interface for video/audio extraction from websites.
 */
interface VideoExtractor {
    /**
     * Extract available formats from URL.
     *
     * @param url Video page URL
     * @return List of available formats
     */
    suspend fun extractFormats(url: String): VideoExtractionResult

    /**
     * Get video title/metadata.
     */
    suspend fun extractMetadata(url: String): VideoMetadata?
}