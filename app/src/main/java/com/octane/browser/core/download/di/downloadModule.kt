package com.octane.browser.core.download.di

import android.content.Context
import androidx.room.Room
import com.octane.browser.core.download.extractor.VideoExtractor
import com.octane.browser.core.download.extractor.YtDlpExtractor
import com.octane.browser.data.local.db.DownloadDatabase
import com.octane.browser.data.repository.DownloadRepositoryImpl
import com.octane.browser.domain.managers.DownloadManager
import com.octane.browser.domain.managers.DownloadNotificationManager
import com.octane.browser.domain.repository.DownloadRepository
import com.octane.browser.domain.usecases.download.StartDownloadUseCase
import okhttp3.OkHttpClient
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

val downloadModule = module {

    single {
        Room.databaseBuilder(
            get<Context>(),
            DownloadDatabase::class.java,
            "download_database"
        )
            .fallbackToDestructiveMigration(false)
            .build()
    }

    single { get<DownloadDatabase>().downloadDao() }

    single {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    single<VideoExtractor> {
        YtDlpExtractor(context = get())
    }

    single<DownloadRepository> {
        DownloadRepositoryImpl(
            context = get(),
            dao = get(),
            extractor = get(),
            networkMonitor = get()
        )
    }

    single {
        DownloadManager(
            context = get(),
            repository = get(),
            okHttpClient = get()
        )
    }

    single {
        DownloadNotificationManager(
            context = get()
        )
    }

    singleOf(::StartDownloadUseCase)
}