package com.brautecno.brmusic.data

import org.json.JSONObject

const val SOURCE_LOCAL = "local"
const val SOURCE_AUDIUS = "audius"
const val SOURCE_ARCHIVE = "archive"
const val SOURCE_OPENVERSE = "openverse"
const val SOURCE_CCMIXTER = "ccmixter"
const val SOURCE_LIBRIVOX = "librivox"
const val SOURCE_RADIO = "radio"
const val SOURCE_PODCAST = "podcast"
const val SOURCE_YOUTUBE = "youtube"

/** Una canción local o un resultado online. [uri] es su clave estable. */
data class Track(
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val mime: String = "",
    /** Copia descargada por Br Music en la carpeta compartida. */
    val isDownload: Boolean = false,
    /** URL o ruta de la carátula. */
    val thumbnail: String = "",
    /** local, audius o archive. */
    val source: String = SOURCE_LOCAL,
    /** El artista permite descargar esta pista. */
    val downloadable: Boolean = true,
) {
    val isLocal: Boolean get() = source == SOURCE_LOCAL
}

/** Carpeta (lista de reproducción) creada por el usuario con claves de pistas. */
data class Folder(
    val name: String,
    val tracks: List<String> = emptyList(),
)

/** Resultados de las fuentes online (cada una puede fallar por separado). */
data class OnlineResults(
    val audius: List<Track> = emptyList(),
    val archive: List<Track> = emptyList(),
    val openverse: List<Track> = emptyList(),
    val ccmixter: List<Track> = emptyList(),
    val audiobooks: List<Track> = emptyList(),
    val failed: Boolean = false,
)

/** Serialización de una pista para guardarla en favoritos/carpetas sin conexión. */
fun Track.toJson(): String = JSONObject()
    .put("title", title)
    .put("artist", artist)
    .put("album", album)
    .put("duration", durationMs)
    .put("thumbnail", thumbnail)
    .put("source", source)
    .put("downloadable", downloadable)
    .put("mime", mime)
    .toString()

fun trackFromJson(uri: String, json: String): Track? = runCatching {
    val item = JSONObject(json)
    Track(
        uri = uri,
        title = item.getString("title"),
        artist = item.optString("artist"),
        album = item.optString("album"),
        durationMs = item.optLong("duration"),
        sizeBytes = 0,
        mime = item.optString("mime"),
        thumbnail = item.optString("thumbnail"),
        source = item.optString("source", SOURCE_LOCAL),
        downloadable = item.optBoolean("downloadable", true),
    )
}.getOrNull()
