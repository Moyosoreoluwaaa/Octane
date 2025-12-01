package com.octane.browser.core.download.extractor

import android.content.Context
import com.octane.browser.core.download.model.VideoMetadata
import com.octane.browser.core.download.validator.VideoExtractionResult
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Video extractor using yt-dlp (supports 1000+ sites).
 */
class YtDlpExtractor(
    private val context: Context
) : VideoExtractor {

    init {
        // Initialize yt-dlp
        try {
            YoutubeDL.getInstance().init(context)
        } catch (e: Exception) {
            // Already initialized
        }
    }

    override suspend fun extractFormats(url: String): VideoExtractionResult {
        return withContext(Dispatchers.IO) {
            try {
                val request = YoutubeDLRequest(url).apply {
                    addOption("--dump-json")
                    addOption("--no-warnings")
                    addOption("--no-playlist") // Single video only
                }

                val response = YoutubeDL.getInstance().execute(request)
                val json = JSONObject(response.out)

                val formats = parseFormats(json)

                if (formats.isEmpty()) {
                    VideoExtractionResult.Error("No downloadable formats found")
                } else {
                    VideoExtractionResult.Success(formats)
                }
            } catch (e: Exception) {
                VideoExtractionResult.Error(
                    message = "Failed to extract video: ${e.message}",
                    throwable = e
                )
            }
        }
    }

    override suspend fun extractMetadata(url: String): VideoMetadata? {
        return withContext(Dispatchers.IO) {
            try {
                val request = YoutubeDLRequest(url).apply {
                    addOption("--dump-json")
                    addOption("--no-warnings")
                }

                val response = YoutubeDL.getInstance().execute(request)
                val json = JSONObject(response.out)

                VideoMetadata(
                    title = json.optString("title", "Unknown"),
                    thumbnailUrl = json.optString("thumbnail"),
                    duration = json.optLong("duration", 0),
                    uploader = json.optString("uploader")
                )
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun parseFormats(json: JSONObject): List<VideoFormat> {
        val formats = mutableListOf<VideoFormat>()
        val formatsArray = json.optJSONArray("formats") ?: return formats

        // Quality preference order
        val preferredQualities = listOf("1080p", "720p", "540p", "480p", "360p")
        val seenQualities = mutableSetOf<String>()

        for (i in 0 until formatsArray.length()) {
            val format = formatsArray.getJSONObject(i)

            val formatId = format.optString("format_id", "")
            val ext = format.optString("ext", "mp4")
            val height = format.optInt("height", 0)
            val fileSize = format.optLong("filesize", 0).let { if (it > 0) it else null }
            val acodec = format.optString("acodec", "none")
            val vcodec = format.optString("vcodec", "none")

            val isAudioOnly = vcodec == "none" && acodec != "none"
            val isVideoOnly = vcodec != "none" && acodec == "none"

            // Skip video-only formats (need audio)
            if (isVideoOnly) continue

            val quality = when {
                isAudioOnly -> "audio-only"
                height > 0 -> "${height}p"
                else -> continue
            }

            // Filter for preferred qualities
            if (!isAudioOnly && quality !in preferredQualities) continue

            // Avoid duplicates
            if (quality in seenQualities && !isAudioOnly) continue
            seenQualities.add(quality)

            val url = format.optString("url", "")
            if (url.isBlank()) continue

            formats.add(
                VideoFormat(
                    formatId = formatId,
                    url = url,
                    quality = quality,
                    ext = ext,
                    fileSize = fileSize,
                    isAudioOnly = isAudioOnly,
                    codec = if (isAudioOnly) acodec else vcodec
                )
            )
        }

        // Sort: video qualities descending, then audio
        return formats.sortedWith(compareBy(
            { it.isAudioOnly }, // Audio last
            { -parseQuality(it.quality) } // Higher quality first
        ))
    }

    private fun parseQuality(quality: String): Int {
        return quality.removeSuffix("p").toIntOrNull() ?: 0
    }
}