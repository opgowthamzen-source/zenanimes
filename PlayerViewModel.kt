package com.anivora.app.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.exoplayer.ExoPlayer
import com.anivora.app.data.remote.VideoUploadRequest
import com.anivora.app.data.remote.VideoUploadResponse
import com.anivora.app.data.repository.PublishResult
import com.anivora.app.data.repository.StreamCatalogRepository
import com.anivora.app.player.StreamSourceSpec
import com.anivora.app.player.ZenMediaItemFactory
import com.anivora.app.player.ZenPlaybackController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlayerUiState(
    val currentTitle: String = "",
    val isDataSaverEnabled: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val statusMessage: String? = null,
    val isPublishing: Boolean = false
)

@HiltViewModel
class PlayerViewModel @Inject constructor(
    val player: ExoPlayer,
    private val playbackController: ZenPlaybackController,
    private val catalogRepository: StreamCatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var progressJob: Job? = null

    fun playEpisode(spec: StreamSourceSpec, playWhenReady: Boolean = true) {
        val mediaItem = ZenMediaItemFactory.create(spec)
        val savedPosition = catalogRepository.watchHistory.value[mediaItem.mediaId]?.positionMs ?: 0L

        player.setMediaItem(mediaItem)
        player.prepare()
        playbackController.resumeFrom(savedPosition)
        player.playWhenReady = playWhenReady

        _uiState.value = _uiState.value.copy(
            currentTitle = spec.title,
            statusMessage = null
        )
        startProgressTracking()
    }

    fun toggleDataSaver(enabled: Boolean) {
        playbackController.setDataSaverMode(enabled)
        _uiState.value = _uiState.value.copy(isDataSaverEnabled = enabled)
    }

    fun setSpeed(speed: Float) {
        playbackController.setPlaybackSpeed(speed)
        _uiState.value = _uiState.value.copy(playbackSpeed = speed)
    }

    fun publishAndPlay(
        request: VideoUploadRequest,
        apiCall: suspend (VideoUploadRequest) -> VideoUploadResponse
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isPublishing = true, statusMessage = null)
            when (val result = catalogRepository.publishStream(request, apiCall = apiCall)) {
                is PublishResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isPublishing = false,
                        statusMessage = if (result.response.notificationQueued) {
                            "Published & FCM notification queued"
                        } else {
                            "Published stream URL"
                        }
                    )
                    playEpisode(
                        StreamSourceSpec(
                            mediaId = result.response.episodeId,
                            title = request.title,
                            streamUrl = request.streamUrl,
                            thumbnailUrl = request.thumbnailUrl,
                            refererUrl = request.refererUrl
                        )
                    )
                }
                is PublishResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isPublishing = false,
                        statusMessage = result.reason
                    )
                }
            }
        }
    }

    private fun startProgressTracking() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                val mediaId = player.currentMediaItem?.mediaId.orEmpty()
                val duration = player.duration
                val position = player.currentPosition
                if (mediaId.isNotBlank() && duration > 0L && player.isPlaying) {
                    catalogRepository.saveProgress(mediaId, position, duration)
                }
                delay(5_000L)
            }
        }
    }

    override fun onCleared() {
        progressJob?.cancel()
        super.onClear
        ed()
    }
}
