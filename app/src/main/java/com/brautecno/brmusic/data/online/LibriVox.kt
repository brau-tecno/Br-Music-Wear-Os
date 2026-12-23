package com.brautecno.brmusic.data.online

import com.brautecno.brmusic.data.SOURCE_LIBRIVOX
import com.brautecno.brmusic.data.Track
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Audiolibros de dominio público de LibriVox (API pública, sin clave).
 * Cada capítulo es una pista descargable (los MP3 están en archive.org).
 */
object LibriVox {
    private const val BASE = "https://librivox.org/api/feed/audiobooks/"

    fun search(query: String): List<Track> {
        val url = "$BASE?title=${URLEncoder.encode(query, "UTF-8")}&format=json&extended=1&limit=3"
        val books = JSONObject(httpGet(url)).optJSONArray("books") ?: return emptyList()
        val tracks = mutableListOf<Track>()
        for (index in 0 until books.length()) {
            val book = books.optJSONObject(index) ?: continue
            val title = book.optString("title")
            val authors = book.optJSONArray("authors")
            val author = if (authors == null) "" else (0 until authors.length()).mapNotNull { i ->
                authors.optJSONObject(i)?.let { a ->
                    listOf(a.optString("first_name"), a.optString("last_name"))
                        .filter { it.isNotBlank() }.joinToString(" ")
                }
            }.joinToString(", ")
            val archiveId = book.optString("url_iarchive").substringAfterLast('/')
            val cover = if (archiveId.isBlank()) "" else "https://archive.org/services/img/$archiveId"
            val sections = book.optJSONArray("sections") ?: continue
            for (s in 0 until sections.length()) {
                val section = sections.optJSONObject(s) ?: continue
                val stream = section.optString("listen_url")
                if (!stream.startsWith("http")) continue
                tracks += Track(
                    uri = "$SOURCE_LIBRIVOX:$stream",
                    title = "$title · ${section.optString("title")}",
                    artist = author,
                    album = title,
                    durationMs = 0,
                    sizeBytes = 0,
                    mime = "audio/mpeg",
                    thumbnail = cover,
                    source = SOURCE_LIBRIVOX,
                    downloadable = true,
                )
                if (tracks.size >= 40) return tracks
            }
        }
        return tracks
    }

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
