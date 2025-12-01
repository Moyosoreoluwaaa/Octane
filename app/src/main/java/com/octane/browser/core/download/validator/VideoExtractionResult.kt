package com.octane.browser.core.download.validator

import com.octane.browser.core.download.extractor.VideoFormat

sealed interface VideoExtractionResult {
    data class Success(val formats: List<VideoFormat>) : VideoExtractionResult
    data class Error(val message: String, val throwable: Throwable? = null) : VideoExtractionResult
}