package com.anivora.app.core.common

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import retrofit2.HttpException
import java.io.IOException

sealed interface NetworkResult<out T> {
    data object Loading : NetworkResult<Nothing>
    data class Success<T>(val data: T) : NetworkResult<T>
    data class Error(
        val message: String,
        val code: Int? = null,
        val throwable: Throwable? = null
    ) : NetworkResult<Nothing>
}

fun <T> Flow<T>.asNetworkResult(): Flow<NetworkResult<T>> =
    map<T, NetworkResult<T>> { NetworkResult.Success(it) }
        .onStart { emit(NetworkResult.Loading) }
        .catch { throwable ->
            emit(throwable.toNetworkError())
        }

fun Throwable.toNetworkError(): NetworkResult.Error = when (this) {
    is HttpException -> NetworkResult.Error(
        message = when (code()) {
            401 -> "Session expired. Please sign in again."
            403 -> "You do not have permission to access this content."
            404 -> "Requested Zen Animes resource was not found."
            500, 502, 503 -> "Server is temporarily unavailable. Try again shortly."
            else -> "Server error (${code()})."
        },
        code = code(),
        throwable = this
    )
    is IOException -> NetworkResult.Error(
        message = "No internet connection. Check your network and retry.",
        throwable = this
    )
    else -> NetworkResult.Error(
        message = localizedMessage ?: "An unexpected error occurred.",
        throwable = this
    )
}
