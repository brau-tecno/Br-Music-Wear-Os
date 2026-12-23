package com.brautecno.brmusic.data.online

import com.brautecno.brmusic.data.SOURCE_ARCHIVE
import com.brautecno.brmusic.data.Track
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Catálogo libre de Internet Archive (dominio público y Creative Commons),
 * sin clave de API ni cuenta.
 */
object Archive {
    private const val SEARCH = "https://archive.org/advancedsearch.php"
    private const val METADATA = "https://archive.org/metadata/"
    private const val DOWNLOAD = "https://archive.org/download/"

    fun search(query: String): List<Track> = searchItems("($query) AND mediatype:audio", rows = 25)

    /** Audiolibros de dominio público (LibriVox) alojados en Internet Archive. */
    fun searchAudiobooks(query: String): List<Track> =
        searchItems("($query) AND collection:librivoxaudio", rows = 15)

    /** Los 10 audiolibros más descargados, al entrar en la pantalla. */
    fun popularAudiobooks(): List<Track> =
        searchItems("collection:librivoxaudio AND mediatype:audio", rows = 10, sort = "downloads desc")

    private fun searchItems(query: String, rows: Int, sort: String? = null): List<Track> {
        val q = URLEncoder.encode(query, "UTF-8")
        val sortParam = sort?.let { "&sort%5B%5D=" + URLEncoder.encode(it, "UTF-8") } ?: ""
        val url = "$SEARCH?q=$q&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=creator&rows=$rows&page=1$sortParam&output=json"
        val docs = JSONObject(httpGet(url)).getJSONObject("response").optJSONArray("docs") ?: return emptyList()
        return (0 until docs.length()).mapNotNull { index ->
            val doc = docs.optJSONObject(index) ?: return@mapNotNull null
            val identifier = doc.optString("identifier")
            if (identifier.isBlank()) return@mapNotNull null
            Track(
                uri = "$SOURCE_ARCHIVE:$identifier",
                title = doc.optString("title").ifBlank { identifier },
                artist = doc.optString("creator"),
                album = "",
                durationMs = 0,
                sizeBytes = 0,
                mime = "audio/mpeg",
                thumbnail = "https://archive.org/services/img/$identifier",
                source = SOURCE_ARCHIVE,
            )
        }
    }

    /** Primer MP3 del elemento (los detalles se resuelven solo al reproducir o descargar). */
    fun streamUrl(track: Track): String? {
        val identifier = track.uri.substringAfter(':')
        if (identifier.isBlank()) return null
        val meta = JSONObject(httpGet(METADATA + URLEncoder.encode(identifier, "UTF-8")))
        val files = meta.optJSONArray("files") ?: return null
        var best: String? = null
        for (index in 0 until files.length()) {
            val file = files.optJSONObject(index) ?: continue
            val name = file.optString("name")
            if (name.endsWith(".mp3", ignoreCase = true)) {
                best = name
                break
            }
        }
        return best?.let { DOWNLOAD + identifier + "/" + it }
    }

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
