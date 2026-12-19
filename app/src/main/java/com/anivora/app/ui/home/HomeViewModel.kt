package com.anivora.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anivora.app.core.common.NetworkResult
import com.anivora.app.domain.model.Anime
import com.anivora.app.domain.usecase.GetTrendingAnimeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val trendingAnime: List<Anime> = emptyList(),
    val searchQuery: String = "",
    val selectedGenre: String = ALL_GENRES,
    val availableGenres: List<String> = listOf(ALL_GENRES),
    val errorMessage: String? = null
) {
    val displayedAnime: List<Anime>
        get() {
            val cleanQuery = searchQuery.trim()
            return trendingAnime.filter { anime ->
                val matchesGenre = selectedGenre == ALL_GENRES ||
                    anime.genres.any { it.equals(selectedGenre, ignoreCase = true) }
                val matchesQuery = cleanQuery.isEmpty() ||
                    anime.title.contains(cleanQuery, ignoreCase = true) ||
                    anime.genres.any { it.contains(cleanQuery, ignoreCase = true) }
                matchesGenre && matchesQuery
            }
        }

    val heroAnime: Anime?
        get() = displayedAnime.firstOrNull()

    val isEmptySearchResult: Boolean
        get() = !isLoading && errorMessage == null && trendingAnime.isNotEmpty() && displayedAnime.isEmpty()

    companion object {
        const val ALL_GENRES = "All"
    }
}

sealed interface HomeUiEvent {
    data class ShowMessage(val message: String) : HomeUiEvent
}

@OptIn(FlowPreview::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getTrendingAnimeUseCase: GetTrendingAnimeUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<HomeUiEvent>()
    val events: SharedFlow<HomeUiEvent> = _events.asSharedFlow()

    private val rawSearchQuery = MutableStateFlow("")
    private var loadJob: Job? = null

    init {
        observeSearchQuery()
        loadTrending()
    }

    private fun observeSearchQuery() {
        rawSearchQuery
            .debounce(250L)
            .distinctUntilChanged()
            .onEach { debouncedQuery ->
                _uiState.update { it.copy(searchQuery = debouncedQuery) }
            }
            .launchIn(viewModelScope)
    }

    fun loadTrending(isRefresh: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            getTrendingAnimeUseCase().collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { state ->
                            state.copy(
                                isLoading = !isRefresh && state.trendingAnime.isEmpty(),
                                isRefreshing = isRefresh,
                                errorMessage = null
                            )
                        }
                    }

                    is NetworkResult.Success -> {
                        val extractedGenres = buildList {
                            add(HomeUiState.ALL_GENRES)
                            addAll(
                                result.data
                                    .flatMap { it.genres }
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .distinctBy { it.lowercase() }
                                    .sorted()
                            )
                        }
                        _uiState.update { state ->
                            val validGenre = if (state.selectedGenre in extractedGenres) {
                                state.selectedGenre
                            } else {
                                HomeUiState.ALL_GENRES
                            }
                            state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                trendingAnime = result.data,
                                availableGenres = extractedGenres,
                                selectedGenre = validGenre,
                                errorMessage = null
                            )
                        }
                    }

                    is NetworkResult.Error -> {
                        val message = result.message
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                errorMessage = if (state.trendingAnime.isEmpty()) message else null
                            )
                        }
                        if (_uiState.value.trendingAnime.isNotEmpty()) {
                            _events.emit(HomeUiEvent.ShowMessage(message))
                        }
                    }
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        rawSearchQuery.value = query
    }

    fun clearSearch() {
        rawSearchQuery.value = ""
        _uiState.update { it.copy(searchQuery = "") }
    }

    fun onGenreSelected(genre: String) {
        _uiState.update { it.copy(selectedGenre = genre) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
