package com.octane.browser.domain.managers

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.octane.R
import com.octane.browser.domain.models.Download

class DownloadNotificationManager(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "downloads"
        private const val CHANNEL_NAME = "Downloads"
        private const val NOTIFICATION_ID_BASE = 1000
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Download progress notifications"
                setShowBadge(false)
            }

            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun getNotificationId(downloadId: String): Int {
        return NOTIFICATION_ID_BASE + downloadId.hashCode()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)

    private fun hasNotificationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun showDownloadProgress(download: Download) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission()) {

            return // Silently skip if permission denied

        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.app_pas)
            .setContentTitle(download.title)
            .setContentText("Downloading ${download.quality}")
            .setProgress(100, download.progress, false)
            .setOngoing(true)
            .setAutoCancel(false)
            .build()

        NotificationManagerCompat.from(context)
            .notify(getNotificationId(download.id), notification)
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun showDownloadCompleted(download: Download) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(download.title)
            .setContentText("Download completed")
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context)
            .notify(getNotificationId(download.id), notification)
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun showDownloadFailed(download: Download) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(download.title)
            .setContentText("Download failed: ${download.errorMessage}")
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context)
            .notify(getNotificationId(download.id), notification)
    }

    fun cancelNotification(downloadId: String) {
        NotificationManagerCompat.from(context)
            .cancel(getNotificationId(downloadId))
    }
}