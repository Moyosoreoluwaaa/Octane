package com.octane.browser.domain.managers

import android.content.Context
import com.octane.browser.domain.repository.DownloadRepository
import com.octane.browser.domain.usecases.download.DownloadEvent
import com.tonyodev.fetch2.DefaultFetchNotificationManager
import com.tonyodev.fetch2.Error
import com.tonyodev.fetch2.Fetch
import com.tonyodev.fetch2.FetchConfiguration
import com.tonyodev.fetch2.FetchListener
import com.tonyodev.fetch2.NetworkType
import com.tonyodev.fetch2.Priority
import com.tonyodev.fetch2.Request
import com.tonyodev.fetch2core.DownloadBlock
import com.tonyodev.fetch2okhttp.OkHttpDownloader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class DownloadManager(
    private val context: Context,
    private val repository: DownloadRepository,
    private val okHttpClient: OkHttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // ✅ FIX: Map UUIDs to unique Fetch IDs
    private val downloadIdMap = ConcurrentHashMap<String, Int>()
    private val nextRequestId = AtomicInteger(1)

    private val _downloadEvents = MutableSharedFlow<DownloadEvent>(replay = 0, extraBufferCapacity = 10)
    val downloadEvents: SharedFlow<DownloadEvent> = _downloadEvents.asSharedFlow()

    private val fetch: Fetch by lazy {
        val fetchConfig = FetchConfiguration.Builder(context)
            .setDownloadConcurrentLimit(3)
            .setHttpDownloader(OkHttpDownloader(okHttpClient))
            .setNotificationManager(object : DefaultFetchNotificationManager(context) {
                override fun getFetchInstanceForNamespace(namespace: String): Fetch {
                    return this@DownloadManager.fetch
                }
            })
            .enableRetryOnNetworkGain(true)
            .enableAutoStart(true)
            .build()

        Fetch.getInstance(fetchConfig).apply {
            addListener(fetchListener)
        }
    }

    private val fetchListener = object : FetchListener {
        override fun onQueued(download: com.tonyodev.fetch2.Download, waitingOnNetwork: Boolean) {
            scope.launch {
                repository.updateProgress(
                    id = download.tag ?: return@launch,
                    downloadedBytes = download.downloaded,
                    totalBytes = download.total
                )
                _downloadEvents.emit(DownloadEvent.Queued(download.tag!!))
            }
        }

        override fun onStarted(
            download: com.tonyodev.fetch2.Download,
            downloadBlocks: List<DownloadBlock>,
            totalBlocks: Int
        ) {
            scope.launch {
                repository.updateProgress(
                    id = download.tag ?: return@launch,
                    downloadedBytes = download.downloaded,
                    totalBytes = download.total
                )
                _downloadEvents.emit(DownloadEvent.Started(download.tag!!))
            }
        }

        override fun onProgress(
            download: com.tonyodev.fetch2.Download,
            etaInMilliSeconds: Long,
            downloadedBytesPerSecond: Long
        ) {
            scope.launch {
                repository.updateProgress(
                    id = download.tag ?: return@launch,
                    downloadedBytes = download.downloaded,
                    totalBytes = download.total
                )

                _downloadEvents.emit(
                    DownloadEvent.Progress(
                        id = download.tag!!,
                        downloadedBytes = download.downloaded,
                        totalBytes = download.total,
                        speedBytesPerSecond = downloadedBytesPerSecond
                    )
                )
            }
        }

        override fun onCompleted(download: com.tonyodev.fetch2.Download) {
            scope.launch {
                repository.markCompleted(download.tag ?: return@launch)
                _downloadEvents.emit(DownloadEvent.Completed(download.tag!!))
            }
        }

        override fun onError(download: com.tonyodev.fetch2.Download, error: Error, throwable: Throwable?) {
            scope.launch {
                val errorMessage = throwable?.message ?: error.toString()
                repository.markFailed(
                    id = download.tag ?: return@launch,
                    error = errorMessage
                )
                _downloadEvents.emit(
                    DownloadEvent.Failed(
                        id = download.tag!!,
                        error = errorMessage
                    )
                )
            }
        }

        override fun onPaused(download: com.tonyodev.fetch2.Download) {
            scope.launch {
                repository.pauseDownload(download.tag ?: return@launch)
                _downloadEvents.emit(DownloadEvent.Paused(download.tag!!))
            }
        }

        override fun onResumed(download: com.tonyodev.fetch2.Download) {
            scope.launch {
                _downloadEvents.emit(DownloadEvent.Resumed(download.tag!!))
            }
        }

        override fun onCancelled(download: com.tonyodev.fetch2.Download) {
            scope.launch {
                _downloadEvents.emit(DownloadEvent.Cancelled(download.tag!!))
            }
        }

        override fun onRemoved(download: com.tonyodev.fetch2.Download) {}
        override fun onDeleted(download: com.tonyodev.fetch2.Download) {}
        override fun onDownloadBlockUpdated(
            download: com.tonyodev.fetch2.Download,
            downloadBlock: DownloadBlock,
            totalBlocks: Int
        ) {}
        override fun onAdded(download: com.tonyodev.fetch2.Download) {}
        override fun onWaitingNetwork(download: com.tonyodev.fetch2.Download) {
            scope.launch {
                _downloadEvents.emit(DownloadEvent.WaitingNetwork(download.tag!!))
            }
        }
    }

    fun startDownload(
        id: String,
        url: String,
        filePath: String
    ): Result<Unit> {
        return try {
            val file = File(filePath)
            val requestId = nextRequestId.getAndIncrement()
            downloadIdMap[id] = requestId

            val request = Request(url, file.absolutePath).apply {
                tag = id
                priority = Priority.NORMAL
                networkType = NetworkType.ALL
                addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36")
            }

            fetch.enqueue(request, { updatedRequest ->
                // Success
            }, { error ->
                scope.launch {
                    repository.markFailed(id, error.toString())
                }
            })

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pauseDownload(id: String): Result<Unit> {
        return try {
            val requestId = downloadIdMap[id]
                ?: return Result.failure(Exception("Download not found"))
            fetch.pause(requestId)
            repository.pauseDownload(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resumeDownload(id: String): Result<Unit> {
        return try {
            val requestId = downloadIdMap[id]
                ?: return Result.failure(Exception("Download not found"))
            fetch.resume(requestId)
            repository.resumeDownload(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelDownload(id: String): Result<Unit> {
        return try {
            val requestId = downloadIdMap[id]
                ?: return Result.failure(Exception("Download not found"))
            fetch.cancel(requestId)
            downloadIdMap.remove(id)
            repository.cancelDownload(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDownload(id: String): Result<Unit> {
        return try {
            val requestId = downloadIdMap[id]
                ?: return Result.failure(Exception("Download not found"))
            fetch.delete(requestId)
            downloadIdMap.remove(id)
            repository.deleteDownload(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun retryDownload(id: String): Result<Unit> {
        return try {
            val requestId = downloadIdMap[id]
                ?: return Result.failure(Exception("Download not found"))
            fetch.retry(requestId)
            repository.retryDownload(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun pauseAll(): Result<Unit> {
        return try {
            fetch.pauseAll()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun resumeAll(): Result<Unit> {
        return try {
            fetch.resumeAll()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun release() {
        fetch.removeListener(fetchListener)
        fetch.close()
    }
}