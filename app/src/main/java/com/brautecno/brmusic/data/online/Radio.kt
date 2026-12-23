package com.brautecno.brmusic.data.online

import com.brautecno.brmusic.data.SOURCE_RADIO
import com.brautecno.brmusic.data.Track
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Radio en directo: emisoras libres del directorio Radio Browser (sin clave ni cuenta). */
object Radio {
    private const val API = "https://de1.api.radio-browser.info/json/stations/search"

    private const val FILTERS = "&hidebroken=true&lastcheckok=1&order=clickcount&reverse=true"

    suspend fun search(query: String): List<Track> {
        val q = URLEncoder.encode(query, "UTF-8")
        // Por nombre y por género, para que la búsqueda sea amplia.
        val stations = fetch("$API?name=$q$FILTERS&limit=20") + fetch("$API?tag=$q$FILTERS&limit=20")
        return alive(toTracks(stations)).take(25)
    }

    /** Las 10 emisoras más escuchadas que realmente arrancan, al entrar en la pantalla. */
    suspend fun top(): List<Track> =
        alive(toTracks(fetch("$API?$FILTERS&limit=20"))).take(10)

    /** Comprueba en paralelo que cada emisora responde antes de ofrecerla. */
    private suspend fun alive(tracks: List<Track>): List<Track> = coroutineScope {
        val gate = Semaphore(6)
        tracks.map { track ->
            async(Dispatchers.IO) {
                gate.withPermit {
                    track.takeIf { Online.probe(it.uri.substringAfter(':')) in 200..399 }
                }
            }
        }.awaitAll().filterNotNull()
    }


    private fun toTracks(stations: List<JSONObject>): List<Track> = stations.mapNotNull { item ->
        val url = item.optString("url_resolved")
        if (!url.startsWith("http")) return@mapNotNull null
        Track(
            uri = "$SOURCE_RADIO:$url",
            title = item.optString("name").ifBlank { "?" },
            artist = item.optString("tags")
                .split(',')
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString(", "),
            album = "",
            durationMs = 0,
            sizeBytes = 0,
            mime = "audio/mpeg",
            thumbnail = item.optString("favicon"),
            source = SOURCE_RADIO,
            downloadable = false,
        )
    }.distinctBy { it.title }

    private fun fetch(url: String): List<JSONObject> = runCatching {
        val array = JSONArray(httpGet(url))
        (0 until array.length()).mapNotNull { array.optJSONObject(it) }
    }.getOrDefault(emptyList())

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
