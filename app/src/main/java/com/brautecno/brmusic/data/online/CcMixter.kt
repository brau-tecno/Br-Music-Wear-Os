package com.brautecno.brmusic.data.online

import com.brautecno.brmusic.data.SOURCE_CCMIXTER
import com.brautecno.brmusic.data.Track
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Música con licencias Creative Commons de ccMixter (sin clave de API).
 * Todas sus obras son CC, así que se pueden descargar y escuchar online.
 */
object CcMixter {
    private const val BASE = "https://ccmixter.org/api/query"

    fun search(query: String): List<Track> {
        val url = "$BASE?f=json&search=${URLEncoder.encode(query, "UTF-8")}&limit=20"
        val data = JSONArray(httpGet(url))
        return (0 until data.length()).mapNotNull { index ->
            val item = data.optJSONObject(index) ?: return@mapNotNull null
            val file = bestFile(item.optJSONArray("files")) ?: return@mapNotNull null
            val stream = file.optString("download_url")
            if (!stream.startsWith("http")) return@mapNotNull null
            val info = file.optJSONObject("file_format_info") ?: JSONObject()
            Track(
                uri = "$SOURCE_CCMIXTER:$stream",
                title = item.optString("upload_name").ifBlank { "?" },
                artist = item.optString("user_real_name").ifBlank { item.optString("user_name") },
                album = "",
                durationMs = parseTime(info.optString("ps")),
                sizeBytes = file.optLong("file_rawsize"),
                mime = info.optString("mime_type").ifBlank { "audio/mpeg" },
                thumbnail = "",
                source = SOURCE_CCMIXTER,
                downloadable = true,
            )
        }
    }

    private fun bestFile(files: JSONArray?): JSONObject? {
        if (files == null) return null
        return (0 until files.length())
            .mapNotNull { files.optJSONObject(it) }
            .firstOrNull {
                val info = it.optJSONObject("file_format_info")
                info?.optString("media-type") == "audio" && info.optString("mime_type").startsWith("audio/")
            }
    }

    /** «mm:ss» o «h:mm:ss» del campo ps a milisegundos. */
    private fun parseTime(text: String): Long {
        val parts = text.split(':').mapNotNull { it.trim().toLongOrNull() }
        if (parts.isEmpty()) return 0
        var seconds = 0L
        for (part in parts) seconds = seconds * 60 + part
        return seconds * 1000
    }

    private fun httpGet(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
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
