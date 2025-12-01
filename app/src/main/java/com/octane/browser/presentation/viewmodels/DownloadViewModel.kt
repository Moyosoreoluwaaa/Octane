package com.octane.browser.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.octane.browser.core.download.extractor.VideoFormat
import com.octane.browser.core.download.model.MediaType
import com.octane.browser.domain.managers.DownloadManager
import com.octane.browser.domain.models.Download
import com.octane.browser.domain.repository.DownloadRepository
import com.octane.browser.domain.usecases.download.DownloadEvent
import com.octane.browser.domain.usecases.download.StartDownloadUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class DownloadViewModel(
    private val repository: DownloadRepository,
    private val downloadManager: DownloadManager,
    private val startDownloadUseCase: StartDownloadUseCase
) : ViewModel() {

    val downloads: StateFlow<List<Download>> = repository
        .observeDownloads()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val activeDownloads: StateFlow<List<Download>> = repository
        .observeActiveDownloads()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _uiState = MutableStateFlow<DownloadUiState>(DownloadUiState.Idle)
    val uiState: StateFlow<DownloadUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<UiEvent>(replay = 0, extraBufferCapacity = 10)
    val uiEvent: SharedFlow<UiEvent> = _uiEvent.asSharedFlow()

    init {
        observeDownloadEvents()
    }

    private fun observeDownloadEvents() {
        viewModelScope.launch {
            downloadManager.downloadEvents.collect { event ->
                when (event) {
                    is DownloadEvent.Completed -> {
                        _uiEvent.emit(UiEvent.ShowToast("Download completed"))
                    }
                    is DownloadEvent.Failed -> {
                        _uiEvent.emit(UiEvent.ShowError(event.error))
                    }
                    is DownloadEvent.WaitingNetwork -> {
                        _uiEvent.emit(UiEvent.ShowToast("Waiting for network..."))
                    }
                    else -> { /* Handle other events if needed */ }
                }
            }
        }
    }

    fun getAvailableQualities(url: String) {
        viewModelScope.launch {
            _uiState.value = DownloadUiState.LoadingQualities

            withTimeoutOrNull(15000) { // 15 second timeout
                repository.getAvailableQualities(url)
            }?.fold(
                onSuccess = { formats ->
                    _uiState.value = DownloadUiState.QualitySelection(url, formats)
                },
                onFailure = { error ->
                    _uiEvent.emit(UiEvent.ShowError(error.message ?: "Extraction timeout"))
                    _uiState.value = DownloadUiState.Idle
                }
            ) ?: run {
                _uiEvent.emit(UiEvent.ShowError("Request timed out"))
                _uiState.value = DownloadUiState.Idle
            }
        }
    }

    fun startDownload(url: String, format: VideoFormat, type: MediaType) {
        viewModelScope.launch {
            val result = startDownloadUseCase(url, format, type)

            result.fold(
                onSuccess = {
                    _uiEvent.emit(UiEvent.ShowToast("Download started"))
                    _uiState.value = DownloadUiState.Idle
                },
                onFailure = { error ->
                    _uiEvent.emit(UiEvent.ShowError(error.message ?: "Failed to start download"))
                }
            )
        }
    }

    fun pauseDownload(id: String) {
        viewModelScope.launch {
            downloadManager.pauseDownload(id)
        }
    }

    fun resumeDownload(id: String) {
        viewModelScope.launch {
            downloadManager.resumeDownload(id)
        }
    }

    fun cancelDownload(id: String) {
        viewModelScope.launch {
            downloadManager.cancelDownload(id)
        }
    }

    fun deleteDownload(id: String) {
        viewModelScope.launch {
            downloadManager.deleteDownload(id)
        }
    }

    fun retryDownload(id: String) {
        viewModelScope.launch {
            val result = downloadManager.retryDownload(id)
            result.onFailure { error ->
                _uiEvent.emit(UiEvent.ShowError(error.message ?: "Failed to retry"))
            }
        }
    }

    fun pauseAll() {
        viewModelScope.launch {
            downloadManager.pauseAll()
        }
    }

    fun resumeAll() {
        viewModelScope.launch {
            downloadManager.resumeAll()
        }
    }
}

sealed interface DownloadUiState {
    data object Idle : DownloadUiState
    data object LoadingQualities : DownloadUiState
    data class QualitySelection(
        val url: String,
        val formats: List<VideoFormat>
    ) : DownloadUiState
}

sealed interface UiEvent {
    data class ShowToast(val message: String) : UiEvent
    data class ShowError(val message: String) : UiEvent
    data class NavigateToFile(val filePath: String) : UiEvent
}
