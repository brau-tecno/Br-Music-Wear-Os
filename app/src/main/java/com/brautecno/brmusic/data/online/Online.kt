package com.brautecno.brmusic.data.online

import com.brautecno.brmusic.data.OnlineResults
import com.brautecno.brmusic.data.SOURCE_ARCHIVE
import com.brautecno.brmusic.data.SOURCE_AUDIUS
import com.brautecno.brmusic.data.SOURCE_CCMIXTER
import com.brautecno.brmusic.data.SOURCE_LIBRIVOX
import com.brautecno.brmusic.data.SOURCE_OPENVERSE
import com.brautecno.brmusic.data.SOURCE_PODCAST
import com.brautecno.brmusic.data.SOURCE_RADIO
import com.brautecno.brmusic.data.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Acceso a las fuentes online gratuitas y legales (música y audiolibros). */
object Online {

    /** Códigos HTTP con los que un servidor indica que el contenido ya no está. */
    val RETIRED = setOf(403, 404, 410)

    suspend fun searchMusic(query: String): OnlineResults = coroutineScope {
        val audius = async(Dispatchers.IO) { runCatching { Audius.search(query) } }
        val archive = async(Dispatchers.IO) { runCatching { Archive.search(query) } }
        val openverse = async(Dispatchers.IO) { runCatching { Openverse.search(query) } }
        val ccmixter = async(Dispatchers.IO) { runCatching { CcMixter.search(query) } }
        val all = listOf(audius.await(), archive.await(), openverse.await(), ccmixter.await())
        OnlineResults(
            audius = all[0].getOrDefault(emptyList()),
            archive = all[1].getOrDefault(emptyList()),
            openverse = all[2].getOrDefault(emptyList()),
            ccmixter = all[3].getOrDefault(emptyList()),
            failed = all.all { it.isFailure },
        )
    }

    suspend fun searchBooks(query: String): OnlineResults = coroutineScope {
        val books = async(Dispatchers.IO) {
            runCatching { Archive.searchAudiobooks(query) + LibriVox.search(query) }
        }
        val result = books.await()
        OnlineResults(
            audiobooks = result.getOrDefault(emptyList()),
            failed = result.isFailure,
        )
    }

    suspend fun resolveStream(track: Track): String? = withContext(Dispatchers.IO) {
        runCatching {
            when (track.source) {
                SOURCE_AUDIUS -> Audius.streamUrl(track.uri.substringAfter(':'))
                SOURCE_ARCHIVE -> Archive.streamUrl(track)
                SOURCE_OPENVERSE, SOURCE_CCMIXTER, SOURCE_LIBRIVOX, SOURCE_RADIO, SOURCE_PODCAST ->
                    track.uri.substringAfter(':')
                // Restos de fuentes antiguas (p. ej. YouTube): solo se intenta si es una URL real.
                else -> track.uri.takeIf { it.startsWith("http") }
            }
        }.getOrNull()
    }

    /** URL de descarga solo si la licencia/el artista la permite. */
    suspend fun downloadUrl(track: Track): String? = withContext(Dispatchers.IO) {
        runCatching {
            when (track.source) {
                SOURCE_ARCHIVE -> Archive.streamUrl(track)
                SOURCE_CCMIXTER, SOURCE_LIBRIVOX, SOURCE_PODCAST ->
                    if (track.downloadable) track.uri.substringAfter(':') else null
                else -> null
            }
        }.getOrNull()
    }

    /** Código HTTP de la fuente (petición de 1 byte); -1 si no hay respuesta (sin red). */
    suspend fun probe(url: String): Int = withContext(Dispatchers.IO) {
        runCatching {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = true
                connection.connectTimeout = 10_000
                connection.readTimeout = 10_000
                connection.setRequestProperty("Range", "bytes=0-0")
                connection.responseCode
            } finally {
                connection.disconnect()
            }
        }.getOrDefault(-1)
    }

    /** Tamaño aproximado del archivo (para avisar antes de descargar). */
    suspend fun contentLength(track: Track): Long = withContext(Dispatchers.IO) {
        if (track.sizeBytes > 0) return@withContext track.sizeBytes
        val url = resolveStream(track) ?: return@withContext 0L
        runCatching {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = true
                connection.connectTimeout = 10_000
                connection.readTimeout = 10_000
                connection.contentLengthLong
            } finally {
                connection.disconnect()
            }
        }.getOrDefault(0L)
    }
}
