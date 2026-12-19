package com.anivora.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AnimeApiService {

    @GET("v1/anime/trending")
    suspend fun getTrendingAnime(): AnimeListResponseDto

    @GET("v1/anime/search")
    suspend fun searchAnime(
        @Query("q") query: String
    ): AnimeListResponseDto

    @GET("v1/anime/{animeId}")
    suspend fun getAnimeDetails(
        @Path("animeId") animeId: String
    ): AnimeDto

    @GET("v1/anime/{animeId}/episodes")
    suspend fun getEpisodes(
        @Path("animeId") animeId: String
    ): EpisodeListResponse
    Dto
}
