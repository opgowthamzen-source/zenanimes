package com.anivora.app.player

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import java.util.UUID

enum class StreamSourceType {
    HLS,
    DASH,
    MP4,
    UNKNOWN
}

data class StreamSourceSpec(
    val mediaId: String,
    val title: String,
    val streamUrl: String,
    val thumbnailUrl: String? = null,
    val refererUrl: String? = null,
    val originUrl: String? = null,
    val userAgent: String = "ZenAnimes/1.0",
    val extraHeaders: Map<String, String> = emptyMap(),
    val drmLicenseUrl: String? = null
)

object ZenMediaItemFactory {

    fun detectSourceType(url: String): StreamSourceType {
        val lower = url.lowercase()
        return when {
            lower.contains(".m3u8") || lower.contains("hls") -> StreamSourceType.HLS
            lower.contains(".mpd") || lower.contains("dash") -> StreamSourceType.DASH
            lower.endsWith(".mp4") || lower.contains(".mp4?") || lower.contains("video/mp4") -> StreamSourceType.MP4
            else -> StreamSourceType.UNKNOWN
        }
    }

    fun create(spec: StreamSourceSpec): MediaItem {
        val cleanUrl = spec.streamUrl.trim()
        val uri = Uri.parse(cleanUrl)
        val sourceType = detectSourceType(cleanUrl)

        val metadata = MediaMetadata.Builder()
            .setTitle(spec.title.trim().ifEmpty { "Untitled Episode" })
            .setArtworkUri(
                spec.thumbnailUrl
                    ?.trim()
                    ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
                    ?.let(Uri::parse)
            )
            .build()

        val builder = MediaItem.Builder()
            .setMediaId(spec.mediaId.ifBlank { UUID.randomUUID().toString() })
            .setUri(uri)
            .setMediaMetadata(metadata)

        when (sourceType) {
            StreamSourceType.HLS -> builder.setMimeType(MimeTypes.APPLICATION_M3U8)
            StreamSourceType.DASH -> builder.setMimeType(MimeTypes.APPLICATION_MPD)
            StreamSourceType.MP4 -> builder.setMimeType(MimeTypes.VIDEO_MP4)
            StreamSourceType.UNKNOWN -> Unit
        }

        // Optional DRM (Widevine) config when a license URL is provided
        val licenseUrl = spec.drmLicenseUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (licenseUrl != null) {
            builder.setDrmConfiguration(
                MediaItem.DrmConfiguration.Builder(androidx.media3.common.C.WIDEVINE_UUID)
                    .setLicenseUri(licenseUrl)
                    .build()
            )
        }

        // Store per-item headers in RequestMetadata for ZenHeaderDataSourceFactory
        val extras = Bundle().apply {
            putString("source_type", sourceType.name)
            putString("user_agent", spec.userAgent.trim())
            spec.refererUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { putString("referer", it) }
            spec.originUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { putString("origin", it) }

            if (spec.extraHeaders.isNotEmpty()) {
                val keys = spec.extraHeaders.keys.toTypedArray()
                val values = spec.extraHeaders.values.toTypedArray()
                putStringArray("header_keys", keys)
                putStringArray("header_values", values)
            }
        }

        builder.setRequestMetadata(
            MediaItem.RequestMetadata.Builder()
                .setMediaUri(uri)
                .setExtras(extras)
                .build()
        )

        return builder.bu
        ild()
    }
}
