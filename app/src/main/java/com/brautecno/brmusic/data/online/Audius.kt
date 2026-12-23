package com.brautecno.brmusic.data.online

import com.brautecno.brmusic.data.SOURCE_AUDIUS
import com.brautecno.brmusic.data.Track
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Catálogo libre de Audius (sin clave de API ni cuenta).
 * Solo se muestran pistas gratuitas y se permite descargar las que el artista habilita.
 */
object Audius {
    private const val BASE = "https://api.audius.co"
    private const val APP = "BrMusic"

    fun search(query: String): List<Track> {
        val url = "$BASE/v1/tracks/search?query=${URLEncoder.encode(query, "UTF-8")}&app_name=$APP&limit=50"
        val data = JSONObject(httpGet(url)).optJSONArray("data") ?: return emptyList()
        return toTracks(data)
    }

    /** Las 10 pistas en tendencia, al entrar en la pantalla. */
    fun trending(limit: Int = 10): List<Track> {
        val url = "$BASE/v1/tracks/trending?app_name=$APP&limit=$limit"
        val data = JSONObject(httpGet(url)).optJSONArray("data") ?: return emptyList()
        return toTracks(data)
    }

    private fun toTracks(data: org.json.JSONArray): List<Track> = (0 until data.length()).mapNotNull { index ->
        val item = data.optJSONObject(index) ?: return@mapNotNull null
        val id = item.optString("id")
        if (id.isBlank()) return@mapNotNull null
        if (item.optBoolean("is_stream_gated")) return@mapNotNull null
        if (item.optBoolean("is_delete")) return@mapNotNull null
        if (!item.optBoolean("is_streamable", true)) return@mapNotNull null
        // La descarga de Audius exige cuenta autenticada; sin cuentas solo se permite streaming.
        Track(
            uri = "$SOURCE_AUDIUS:$id",
            title = item.optString("title").ifBlank { "?" },
            artist = item.optJSONObject("user")?.optString("name").orEmpty(),
            album = "",
            durationMs = item.optLong("duration") * 1000,
            sizeBytes = 0,
            mime = "audio/mpeg",
            thumbnail = item.optString("artwork"),
            source = SOURCE_AUDIUS,
            downloadable = false,
        )
    }

    fun streamUrl(id: String): String = "$BASE/v1/tracks/$id/stream?app_name=$APP"

    private fun httpGet(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
