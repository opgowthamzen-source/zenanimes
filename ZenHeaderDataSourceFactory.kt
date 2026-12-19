package com.anivora.app.player

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer

@OptIn(UnstableApi::class)
class ZenHeaderDataSourceFactory(
    private val playerProvider: () -> ExoPlayer,
    private val baseFactory: DefaultHttpDataSource.Factory
) : DataSource.Factory {

    override fun createDataSource(): DataSource {
        val dataSource = baseFactory.createDataSource()
        val currentItem = runCatching { playerProvider().currentMediaItem }.getOrNull()
        val extras = currentItem?.requestMetadata?.extras

        val userAgent = extras?.getString("user_agent")?.trim().orEmpty()
        val referer = extras?.getString("referer")?.trim().orEmpty()
        val origin = extras?.getString("origin")?.trim().orEmpty()

        if (userAgent.isNotEmpty()) {
            dataSource.setRequestProperty("User-Agent", userAgent)
        }
        if (referer.isNotEmpty()) {
            dataSource.setRequestProperty("Referer", referer)
            val resolvedOrigin = origin.ifEmpty { extractOrigin(referer) }
            if (resolvedOrigin.isNotEmpty()) {
                dataSource.setRequestProperty("Origin", resolvedOrigin)
            }
        } else if (origin.isNotEmpty()) {
            dataSource.setRequestProperty("Origin", origin)
        }

        val keys = extras?.getStringArray("header_keys")
        val values = extras?.getStringArray("header_values")
        if (keys != null && values != null && keys.size == values.size) {
            for (i in keys.indices) {
                val key = keys[i].trim()
                val value = values[i].trim()
                if (key.isNotEmpty() && value.isNotEmpty()) {
                    dataSource.setRequestProperty(key, value)
                }
            }
        }

        return dataSource
    }

    private fun extractOrigin(referer: String): String {
        val schemeEnd = referer.indexOf("://")
        if (schemeEnd == -1) return ""
        val pathStart = referer.indexOf('/', schemeEnd + 3)
        return if (pathStart == -1) referer else referer.substring(0, pathStart)
        
    }
}
