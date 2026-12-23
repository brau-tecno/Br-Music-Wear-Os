package com.brautecno.brmusic.data.online

import com.brautecno.brmusic.data.SOURCE_OPENVERSE
import com.brautecno.brmusic.data.Track
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Catálogo abierto de Openverse (música con licencias Creative Commons de Freesound,
 * Jamendo, Wikimedia y otros), sin clave de API. Solo streaming: nunca se descarga.
 */
object Openverse {
    private const val BASE = "https://api.openverse.org/v1/audio/"

    fun search(query: String): List<Track> {
        // Anónimo: máximo 20 por página; se recogen dos páginas para más catálogo.
        val q = URLEncoder.encode(query, "UTF-8")
        val items = (1..2).flatMap { page ->
            val data = JSONObject(httpGet("$BASE?q=$q&page_size=20&page=$page")).optJSONArray("results")
            if (data == null) emptyList() else (0 until data.length()).mapNotNull { data.optJSONObject(it) }
        }
        return items.mapNotNull { item ->
            val stream = item.optString("url")
            val title = item.optString("title")
            if (!stream.startsWith("http") || title.isBlank()) return@mapNotNull null
            if (item.optBoolean("mature")) return@mapNotNull null
            val type = item.optString("filetype").lowercase()
            // Solo audio de verdad (algunas entradas apuntan a páginas, no a un archivo).
            if (type !in setOf("mp3", "ogg", "wav", "flac")) return@mapNotNull null
            Track(
                uri = "$SOURCE_OPENVERSE:$stream",
                title = title,
                artist = item.optString("creator"),
                album = "",
                durationMs = item.optLong("duration"),
                sizeBytes = item.optLong("filesize"),
                mime = when (type) {
                    "ogg" -> "audio/ogg"
                    "wav" -> "audio/wav"
                    "flac" -> "audio/flac"
                    else -> "audio/mpeg"
                },
                thumbnail = item.optString("thumbnail"),
                source = SOURCE_OPENVERSE,
                downloadable = false,
            )
        }
    }

    private fun httpGet(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "BrMusic")
            val code = connection.responseCode
            if (code in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                val body = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IllegalStateException("HTTP $code: ${body.take(300)}")
            }
        } finally {
            connection.disconnect()
        }
    }
}
