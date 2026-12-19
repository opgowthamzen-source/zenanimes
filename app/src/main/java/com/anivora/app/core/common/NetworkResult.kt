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

/**
 * Flow ను సురక్షితంగా Loading / Success / Error స్టేట్‌లలోకి మారుస్తుంది.
 * అన్ని API కాల్స్‌లో try-catch రాయకుండా క్లీన్ కోడ్ ఉంచడానికి ఇది ఉపయోగపడుతుంది.
 */
fun <T> Flow<T>.asNetworkResult(): Flow<NetworkResult<T>> =
    map<T, NetworkResult<T>> { NetworkResult.Success(it) }
        .onStart { emit(NetworkResult.Loading) }
        .catch { throwable ->
            emit(throwable.toNetworkError())
        }

/**
 * నెట్‌వర్క్ లేదా సర్వర్ ఎర్రర్లను యూజర్‌కు అర్థమయ్యేలా మారుస్తుంది.
 */
fun Throwable.toNetworkError(): NetworkResult.Error = when (this) {
    is HttpException -> NetworkResult.Error(
        message = when (code()) {
            401 -> "సెషన్ గడువు ముగిసింది. మళ్లీ లాగిన్ చేయండి."
            403 -> "ఈ కంటెంట్‌ను యాక్సెస్ చేసే అనుమతి లేదు."
            404 -> "కావాల్సిన సమాచారం దొరకలేదు."
            500, 502, 503 -> "సర్వర్ తాత్కాలికంగా అందుబాటులో లేదు. కాసేపాగి ప్రయత్నించండి."
            else -> "సర్వర్ ఎర్రర్ (${code()})."
        },
        code = code(),
        throwable = this
    )
    is IOException -> NetworkResult.Error(
        message = "ఇంటర్నెట్ కనెక్షన్ లేదు. దయచేసి మీ నెట్‌వర్క్ తనిఖీ చేయండి.",
        throwable = this
    )
    else -> NetworkResult.Error(
        message = localizedMessage ?: "అనుకోని ఎర్రర్ ఏర్పడింది.",
        throwable = this
    
    )
}
