package com.octane.browser.domain.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.octane.browser.domain.repository.DownloadRepository
import java.util.concurrent.TimeUnit


class DownloadWorker(
    context: Context,
    params: WorkerParameters,
    private val repository: DownloadRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val downloadId = inputData.getString("download_id") ?: return Result.failure()

        return try {
            repository.resumeDownload(downloadId)
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}

// ✅ FIX: Extension function with Context
fun Context.scheduleDownloadRetry(downloadId: String) {
    val request = OneTimeWorkRequestBuilder<DownloadWorker>()
        .setInputData(workDataOf("download_id" to downloadId))
        .setConstraints(Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build())
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
        .build()

    WorkManager.getInstance(this).enqueueUniqueWork(
        "download_retry_$downloadId",
        ExistingWorkPolicy.REPLACE,
        request
    )
}