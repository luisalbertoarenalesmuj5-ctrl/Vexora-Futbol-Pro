package com.example.data.util

import com.example.data.model.ChannelHealthInfo
import com.example.data.model.ChannelHealthState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI

/**
 * Lightweight, real HTTP/HLS reachability probe for IPTV sports streams.
 * Checks status codes, follows cross-protocol redirects (HTTP <-> HTTPS),
 * measures real latency, and rejects HTML error pages returned on .m3u8 URLs.
 */
object ChannelHealthChecker {

    private const val CONNECT_TIMEOUT_MS = 4500
    private const val READ_TIMEOUT_MS = 4500
    private const val MAX_REDIRECTS = 3
    private const val USER_AGENT = "VexoraFutbolPro/1.0 (Android; IPTV Analyzer)"

    suspend fun checkStream(streamUrl: String): ChannelHealthInfo = withContext(Dispatchers.IO) {
        val trimmed = streamUrl.trim()
        val lowerUrl = trimmed.lowercase()
        if (!lowerUrl.startsWith("http://") && !lowerUrl.startsWith("https://")) {
            return@withContext ChannelHealthInfo(
                state = ChannelHealthState.OFFLINE,
                checkedAtMs = System.currentTimeMillis(),
            )
        }

        val startMs = System.currentTimeMillis()
        var currentUrl = trimmed
        var redirects = 0

        try {
            while (redirects <= MAX_REDIRECTS) {
                val uri = URI(currentUrl)
                val conn = (uri.toURL().openConnection() as? HttpURLConnection)
                    ?: return@withContext offline(startMs)

                try {
                    conn.requestMethod = "GET"
                    conn.instanceFollowRedirects = false
                    conn.connectTimeout = CONNECT_TIMEOUT_MS
                    conn.readTimeout = READ_TIMEOUT_MS
                    conn.setRequestProperty("User-Agent", USER_AGENT)
                    conn.setRequestProperty("Accept", "*/*")
                    conn.setRequestProperty("Range", "bytes=0-511")
                    conn.setRequestProperty("Connection", "close")

                    val code = conn.responseCode
                    if (code in 300..399) {
                        val location = conn.getHeaderField("Location")?.trim()
                        conn.disconnect()
                        if (location.isNullOrBlank()) {
                            return@withContext offline(startMs, code)
                        }
                        currentUrl = uri.resolve(location).toString()
                        val nextLower = currentUrl.lowercase()
                        if (!nextLower.startsWith("http://") && !nextLower.startsWith("https://")) {
                            return@withContext offline(startMs, code)
                        }
                        redirects++
                        continue
                    }

                    val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                    if (code !in 200..299 && code != 206) {
                        conn.disconnect()
                        return@withContext ChannelHealthInfo(
                            state = ChannelHealthState.OFFLINE,
                            latencyMs = latency,
                            httpCode = code,
                            checkedAtMs = System.currentTimeMillis(),
                        )
                    }

                    // Peek the first bytes to catch disguised HTML error pages on HLS playlists.
                    val isPlaylistUrl = lowerUrl.contains(".m3u8") || lowerUrl.contains(".m3u")
                    val contentType = conn.contentType?.lowercase().orEmpty()
                    val preview = readPreview(conn)
                    val looksLikeHtml = preview.startsWith("<!doctype html") ||
                        preview.startsWith("<html") ||
                        contentType.contains("text/html")

                    conn.disconnect()

                    val isAlive = if (isPlaylistUrl && looksLikeHtml && !preview.contains("#extm3u")) {
                        false
                    } else if (isPlaylistUrl && preview.isNotEmpty() && preview.contains("#extm3u")) {
                        true
                    } else {
                        !looksLikeHtml
                    }

                    return@withContext ChannelHealthInfo(
                        state = if (isAlive) ChannelHealthState.ONLINE else ChannelHealthState.OFFLINE,
                        latencyMs = latency,
                        httpCode = code,
                        checkedAtMs = System.currentTimeMillis(),
                    )
                } catch (_: Exception) {
                    runCatching { conn.disconnect() }
                    return@withContext offline(startMs)
                }
            }
            offline(startMs)
        } catch (_: Exception) {
            offline(startMs)
        }
    }

    private fun readPreview(conn: HttpURLConnection): String = runCatching {
        val stream = conn.inputStream ?: return@runCatching ""
        val buffer = ByteArray(256)
        val read = stream.read(buffer)
        runCatching { stream.close() }
        if (read <= 0) "" else String(buffer, 0, read, Charsets.UTF_8).trim().lowercase()
    }.getOrDefault("")

    private fun offline(startMs: Long, httpCode: Int? = null): ChannelHealthInfo =
        ChannelHealthInfo(
            state = ChannelHealthState.OFFLINE,
            latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
            httpCode = httpCode,
            checkedAtMs = System.currentTimeMillis(),
        )
}
