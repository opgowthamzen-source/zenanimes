package com.anivora.app.data.repository

import com.anivora.app.data.remote.VideoUploadRequest
import com.anivora.app.data.remote.ZenUploadApi
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ZenUploadRepository @Inject constructor(
    private val api: ZenUploadApi,
    private val catalogRepository: StreamCatalogRepository
) {
    suspend fun publishEpisode(
        request: VideoUploadRequest,
        allowDuplicate: Boolean = false
    ): PublishResult {
        val normalizedUrl = request.streamUrl.trim()
        if (!allowDuplicate) {
            catalogRepository.validateStreamUrl(normalizedUrl)?.let {
                return PublishResult.Error(it)
            }
        }

        val cleanRequest = request.copy(
            title = request.title.trim(),
            streamUrl = normalizedUrl,
            thumbnailUrl = request.thumbnailUrl?.trim()?.ifBlank { null },
            refererUrl = request.refererUrl?.trim()?.ifBlank { null }
        )

        return catalogRepository.publishStream(
            request = cleanRequest,
            allowDuplicate = allowDuplicate,
            apiCall = { req -> api.publishEpisode(req) }
        ).let { result ->
            if (result is PublishResult.Error) {
                PublishResult.Error(mapErrorMessage(result.reason))
            } else {
                result
            }
        }
    }

    private fun mapErrorMessage(raw: String): String = when {
        raw.contains("HTTP 401") || raw.contains("HTTP 403") -> "Unauthorized publish request (check API key)"
        raw.contains("HTTP 409") -> "Episode or stream URL already exists"
        raw.contains("HTTP 422") -> "Invalid stream metadata sent to server"
        raw.contains("Unable to resolve host") || raw is IOException -> "Network error — check internet connection"
        raw is HttpException -> "Server error (${raw.code()})"
        else -> raw
  
    }
}
