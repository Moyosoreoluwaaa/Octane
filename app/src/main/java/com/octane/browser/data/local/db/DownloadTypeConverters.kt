package com.octane.browser.data.local.db

import androidx.room.TypeConverter
import com.octane.browser.core.download.model.DownloadStatus
import com.octane.browser.core.download.model.MediaType

class DownloadTypeConverters {

    @TypeConverter
    fun fromDownloadStatus(status: DownloadStatus): String = status.name

    @TypeConverter
    fun toDownloadStatus(value: String): DownloadStatus = DownloadStatus.valueOf(value)

    @TypeConverter
    fun fromMediaType(type: MediaType): String = type.name

    @TypeConverter
    fun toMediaType(value: String): MediaType = MediaType.valueOf(value)
}