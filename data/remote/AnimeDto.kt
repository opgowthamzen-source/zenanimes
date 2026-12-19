package com.anivora.app.data.remote

import com.anivora.app.domain.model.Anime
import com.anivora.app.domain.model.Episode
import com.google.gson.annotations.SerializedName

data class AnimeListResponseDto(
    @SerializedName("data") val data: List<AnimeDto> = emptyList()
)

data class EpisodeListResponseDto(
    @SerializedName("data") val data: List<EpisodeDto> = emptyList()
)

data class AnimeDto(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("synopsis") val synopsis: String? = null,
    @SerializedName("cover_url") val coverUrl: String,
    @SerializedName("banner_url") val bannerUrl: String? = null,
    @SerializedName("rating") val rating: Double? = null,
    @SerializedName("release_year") val releaseYear: Int? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("genres") val genres: List<String>? = null,
    @SerializedName("episode_count") val episodeCount: Int? = null
) {
    fun toDomain(): Anime = Anime(
        id = id,
        title = title,
        synopsis = synopsis.orEmpty(),
        coverUrl = coverUrl,
        bannerUrl = bannerUrl,
        rating = rating,
        releaseYear = releaseYear,
        status = status ?: "Ongoing",
        genres = genres.orEmpty(),
        episodeCount = episodeCount ?: 0
    )
}

data class EpisodeDto(
    @SerializedName("id") val id: String,
    @SerializedName("anime_id") val animeId: String,
    @SerializedName("number") val number: Int,
    @SerializedName("title") val title: String,
    @SerializedName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerializedName("stream_url") val streamUrl: String,
    @SerializedName("duration_ms") val durationMs: Long? = null
) {
    fun toDomain(
        resumePositionMs: Long = 0L,
        isCompleted: Boolean = false
    ): Episode = Episode(
        id = id,
        animeId = animeId,
        number = number,
        title = title,
        thumbnailUrl = thumbnailUrl,
        streamUrl = streamUrl,
        durationMs = durationMs ?: 0L,
        resumePositionMs = resumePositionMs,
        isCompleted = isCompleted
  
    )
}
