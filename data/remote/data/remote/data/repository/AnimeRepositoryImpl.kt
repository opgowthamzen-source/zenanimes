package com.anivora.app.data.repository

import com.anivora.app.core.common.NetworkResult
import com.anivora.app.core.common.asNetworkResult
import com.anivora.app.data.remote.AnimeApiService
import com.anivora.app.di.WatchProgressDao
import com.anivora.app.di.WatchProgressEntity
import com.anivora.app.domain.model.Anime
import com.anivora.app.domain.model.Episode
import com.anivora.app.domain.repository.AnimeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnimeRepositoryImpl @Inject constructor(
    private val apiService: AnimeApiService,
    private val watchProgressDao: WatchProgressDao
) : AnimeRepository {

    override fun getTrendingAnime(): Flow<NetworkResult<List<Anime>>> = flow {
        val response = apiService.getTrendingAnime()
        emit(response.data.map { it.toDomain() })
    }.asNetworkResult()

    override fun searchAnime(query: String): Flow<NetworkResult<List<Anime>>> = flow {
        val response = apiService.searchAnime(query.trim())
        emit(response.data.map { it.toDomain() })
    }.asNetworkResult()

    override fun getAnimeDetails(animeId: String): Flow<NetworkResult<Anime>> = flow {
        emit(apiService.getAnimeDetails(animeId).toDomain())
    }.asNetworkResult()

    override fun getEpisodes(animeId: String): Flow<NetworkResult<List<Episode>>> = flow {
        val response = apiService.getEpisodes(animeId)
        emit(response.data)
    }.let { remoteFlow ->
        // Merge remote episode metadata with local Room resume state
        val progressFlow = watchProgressDao.observeContinueWatching().map { entries ->
            entries.associateBy { it.episodeId }
        }
        flow {
            remoteFlow.collect { result ->
                when (result) {
                    is NetworkResult.Loading -> emit(NetworkResult.Loading)
                    is NetworkResult.Error -> emit(result)
                    is NetworkResult.Success -> {
                        progressFlow.collect { progressMap ->
                            val merged = result.data.map { dto ->
                                val saved = progressMap[dto.id]
                                dto.toDomain(
                                    resumePositionMs = saved?.positionMs ?: 0L,
                                    isCompleted = saved?.isCompleted ?: false
                                )
                            }
                            emit(NetworkResult.Success(merged))
                            return@collect
                        }
                    }
                }
            }
        }
    }

    override suspend fun saveWatchProgress(
        episodeId: String,
        animeId: String,
        positionMs: Long,
        durationMs: Long,
        isCompleted: Boolean
    ) {
        watchProgressDao.upsertProgress(
            WatchProgressEntity(
                episodeId = episodeId,
                animeId = animeId,
                positionMs = positionMs,
                durationMs = durationMs,
                isCompleted = isCompleted,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
 
    }
}
