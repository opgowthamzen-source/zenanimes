package com.anivora.app.data.remote

import retrofit2.http.Body
import retrofit2.http.POST

interface ZenUploadApi {
    @POST("v1/episodes/publish")
    suspend fun publishEpisode(
        @Body request: VideoUploadRequest
    ): VideoUploadResponse
    
}
