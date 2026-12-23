package com.brautecno.brmusic.data.online

import com.brautecno.brmusic.data.SOURCE_YOUTUBE
import com.brautecno.brmusic.data.Track
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * YouTube sin clave: búsqueda y tendencias por una instancia pública Piped;
 * los 3 vídeos más vistos del canal de Brau Tecno salen del RSS del canal.
 * El audio se reproduce en el reproductor web (WebView), no con Media3.
 */
object YouTube {
    private const val PIPED = "https://api.piped.private.coffee"
    private const val CHANNEL = "UCO5ZoqJHkcTKKDVRqq-DtMg"

    fun search(query: String): List<Track> {
        val url = "$PIPED/search?q=${URLEncoder.encode(query, "UTF-8")}&filter=videos"
        return toTracks(JSONObject(httpGet(url)).optJSONArray("items") ?: return emptyList())
    }

    fun trending(): List<Track> {
        val data = JSONArray(httpGet("$PIPED/trending?region=ES"))
        return toTracks(data)
    }

    /** Los 3 vídeos más vistos del canal (entre los últimos publicados, según su RSS). */
    fun channelTop(): List<Track> {
        val xml = httpGet("https://www.youtube.com/feeds/videos.xml?channel_id=$CHANNEL")
        val entries = Regex("<entry>(.*?)</entry>", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml).map { it.groupValues[1] }
        return entries.mapNotNull { entry ->
            val id = Regex("<yt:videoId>(.*?)</yt:videoId>").find(entry)?.groupValues?.get(1) ?: return@mapNotNull null
            val title = Regex("<title>(.*?)</title>").find(entry)?.groupValues?.get(1) ?: return@mapNotNull null
            val views = Regex("views=\"(\\d+)\"").find(entry)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            Triple(views, id, unescape(title))
        }.sortedByDescending { it.first }.take(3).map { (views, id, title) ->
            Track(
                uri = "$SOURCE_YOUTUBE:$id",
                title = title,
                artist = "${views} views",
                album = "",
                durationMs = 0,
                sizeBytes = 0,
                mime = "video/youtube",
                thumbnail = "https://i.ytimg.com/vi/$id/hqdefault.jpg",
                source = SOURCE_YOUTUBE,
                downloadable = false,
            )
        }.toList()
    }

    /** Sugerencias al entrar: tendencias con los 3 vídeos del canal intercalados. */
    fun suggestions(): List<Track> {
        val base = trending()
        val mine = channelTop()
        val result = mutableListOf<Track>()
        var next = 0
        base.forEachIndexed { index, track ->
            result += track
            if ((index + 1) % 3 == 0 && next < mine.size) result += mine[next++]
        }
        result += mine.drop(next)
        return result
    }

    private fun toTracks(items: JSONArray): List<Track> = (0 until items.length()).mapNotNull { index ->
        val item = items.optJSONObject(index) ?: return@mapNotNull null
        val id = item.optString("url").substringAfter("v=", "").takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        Track(
            uri = "$SOURCE_YOUTUBE:$id",
            title = item.optString("title").ifBlank { "?" },
            artist = item.optString("uploaderName"),
            album = "",
            durationMs = item.optLong("duration") * 1000,
            sizeBytes = 0,
            mime = "video/youtube",
            thumbnail = "https://i.ytimg.com/vi/$id/hqdefault.jpg",
            source = SOURCE_YOUTUBE,
            downloadable = false,
        )
    }.distinctBy { it.uri }

    private fun unescape(text: String): String = text
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")

    private fun httpGet(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
