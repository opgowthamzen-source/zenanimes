package com.anivora.app.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anivora.app.core.common.NetworkResult
import com.anivora.app.domain.model.Anime
import com.anivora.app.domain.model.Episode
import com.anivora.app.domain.repository.AnimeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DetailsUiState(
    val isLoading: Boolean = true,
    val anime: Anime? = null,
    val episodes: List<Episode> = emptyList(),
    val errorMessage: String? = null
) {
    val nextEpisode: Episode?
        get() = episodes.firstOrNull { !it.isCompleted } ?: episodes.firstOrNull()
}

@HiltViewModel
class DetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: AnimeRepository
) : ViewModel() {

    private val animeId: String = checkNotNull(savedStateHandle["animeId"])

    private val _uiState = MutableStateFlow(DetailsUiState())
    val uiState: StateFlow<DetailsUiState> = _uiState.asStateFlow()

    init {
        loadDetails()
    }

    fun loadDetails() {
        viewModelScope.launch {
            combine(
                repository.getAnimeDetails(animeId),
                repository.getEpisodes(animeId)
            ) { animeResult, episodesResult ->
                Pair(animeResult, episodesResult)
            }.collect { (animeResult, episodesResult) ->
                val isLoading = animeResult is NetworkResult.Loading ||
                    episodesResult is NetworkResult.Loading
                val errorMessage = (animeResult as? NetworkResult.Error)?.message
                    ?: (episodesResult as? NetworkResult.Error)?.message

                _uiState.update { current ->
                    current.copy(
                        isLoading = isLoading && current.anime == null,
                        anime = (animeResult as? NetworkResult.Success)?.data ?: current.anime,
                        episodes = (episodesResult as? NetworkResult.Success)?.data ?: current.episodes,
                        errorMessage = if (current.anime == null) errorMessage else null
                    )
                }
            }
        }
        
    }
}
