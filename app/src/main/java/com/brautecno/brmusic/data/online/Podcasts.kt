package com.brautecno.brmusic.data.online

import android.util.Xml
import com.brautecno.brmusic.data.SOURCE_PODCAST
import com.brautecno.brmusic.data.Track
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** Podcasts: directorio de iTunes (sin clave) y episodios desde el RSS de cada podcast. */
object Podcasts {

    data class Show(
        val name: String,
        val author: String,
        val feedUrl: String,
        val art: String,
    )

    fun search(query: String): List<Show> {
        // Dos directorios abiertos: iTunes (Apple) y fyyd (sin clave); se unen sin duplicados.
        val apple = runCatching {
            val url = "https://itunes.apple.com/search?term=${URLEncoder.encode(query, "UTF-8")}&media=podcast&limit=15"
            val results = JSONObject(httpGet(url, 500_000)).optJSONArray("results") ?: return@runCatching emptyList()
            (0 until results.length()).mapNotNull { results.optJSONObject(it)?.let(::showOf) }
        }.getOrDefault(emptyList())
        val fyyd = runCatching {
            val url = "https://api.fyyd.de/0.2/search/podcast?title=${URLEncoder.encode(query, "UTF-8")}&count=10"
            val data = JSONObject(httpGet(url, 500_000)).optJSONArray("data") ?: return@runCatching emptyList()
            (0 until data.length()).mapNotNull { index ->
                val item = data.optJSONObject(index) ?: return@mapNotNull null
                val feed = item.optString("xmlURL")
                if (!feed.startsWith("http")) return@mapNotNull null
                Show(
                    name = item.optString("title").ifBlank { "?" },
                    author = item.optString("author"),
                    feedUrl = feed,
                    art = item.optString("layoutImageURL"),
                )
            }
        }.getOrDefault(emptyList())
        return (apple + fyyd).distinctBy { it.feedUrl }
    }

    /** Los 10 podcasts más escuchados del país del sistema, al entrar en la pantalla. */
    fun top(): List<Show> {
        val country = Locale.getDefault().country.lowercase().ifBlank { "us" }
        val chartUrl = "https://rss.applemarketingtools.com/api/v2/$country/podcasts/top/10/podcasts.json"
        val chart = JSONObject(httpGet(chartUrl, 500_000)).optJSONObject("feed")
            ?.optJSONArray("results") ?: return emptyList()
        val ids = (0 until chart.length()).mapNotNull {
            chart.optJSONObject(it)?.optString("id")?.takeIf { id -> id.isNotBlank() }
        }
        if (ids.isEmpty()) return emptyList()
        // El chart solo da la ficha de Apple; una consulta de metadatos da los RSS.
        val lookupUrl = "https://itunes.apple.com/lookup?id=${ids.joinToString(",")}&entity=podcast"
        val found = JSONObject(httpGet(lookupUrl, 500_000)).optJSONArray("results") ?: return emptyList()
        return (0 until found.length()).mapNotNull { found.optJSONObject(it)?.let(::showOf) }
            .distinctBy { it.feedUrl }
    }

    private fun showOf(item: JSONObject): Show? {
        val feed = item.optString("feedUrl")
        if (!feed.startsWith("http")) return null
        return Show(
            name = item.optString("collectionName").ifBlank { "?" },
            author = item.optString("artistName"),
            feedUrl = feed,
            art = item.optString("artworkUrl600").ifBlank { item.optString("artworkUrl100") },
        )
    }

    /** Últimos episodios con audio del podcast, leídos de su RSS. */
    fun episodes(feedUrl: String, art: String = ""): List<Track> {
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(httpGet(feedUrl, 2_000_000)))
        val episodes = mutableListOf<Track>()
        var title = ""
        var audio = ""
        var image = ""
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (parser.name.lowercase()) {
                    "item" -> {
                        title = ""
                        audio = ""
                        image = ""
                    }

                    "title" -> if (title.isBlank()) title = parser.nextText()
                    "enclosure" -> audio = parser.getAttributeValue(null, "url") ?: audio
                    "image" -> image = parser.getAttributeValue(null, "href") ?: image
                }
            } else if (event == XmlPullParser.END_TAG && parser.name.equals("item", true)) {
                if (audio.startsWith("http")) {
                    episodes += Track(
                        uri = "$SOURCE_PODCAST:$audio",
                        title = title.ifBlank { "?" },
                        artist = "",
                        album = "",
                        durationMs = 0,
                        sizeBytes = 0,
                        mime = "audio/mpeg",
                        thumbnail = image.ifBlank { art },
                        source = SOURCE_PODCAST,
                        downloadable = true,
                    )
                }
            }
            event = parser.next()
        }
        return episodes.take(40)
    }

    private fun httpGet(url: String, maxChars: Int): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 20_000
            connection.instanceFollowRedirects = true
            connection.inputStream.bufferedReader().use { reader ->
                val chars = CharArray(maxChars)
                var total = 0
                while (total < maxChars) {
                    val read = reader.read(chars, total, maxChars - total)
                    if (read <= 0) break
                    total += read
                }
                String(chars, 0, total)
            }
        } finally {
            connection.disconnect()
        }
    }
}
