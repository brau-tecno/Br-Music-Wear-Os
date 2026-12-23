package com.brautecno.brmusic.data

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.io.File
import java.net.URL

fun audioPermission(): String =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

fun hasAudioPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, audioPermission()) == PackageManager.PERMISSION_GRANTED

/** Lee la música del reloj desde MediaStore y enriquece las descargas con sus metadatos. */
fun loadLibrary(context: Context, store: Store): List<Track> {
    if (!hasAudioPermission(context)) return emptyList()
    val tracks = mutableListOf<Track>()
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.SIZE,
        MediaStore.Audio.Media.MIME_TYPE,
    )
    context.contentResolver.query(
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        projection,
        "${MediaStore.Audio.Media.IS_MUSIC} != 0",
        null,
        null,
    )?.use { cursor ->
        while (cursor.moveToNext()) {
            val uri = ContentUris
                .withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cursor.getLong(0))
                .toString()
            tracks += Track(
                uri = uri,
                title = cursor.getString(1) ?: uri.substringAfterLast('/'),
                artist = cursor.getString(2).orEmpty(),
                album = cursor.getString(3).orEmpty(),
                durationMs = cursor.getLong(4),
                sizeBytes = cursor.getLong(5),
                mime = cursor.getString(6).orEmpty(),
            )
        }
    }

    val downloadMap = store.downloadMap
    val downloadedMeta = store.downloadedMeta
    // La descarga se guarda en la URI de external_primary y la biblioteca lee la de
    // external: se comparan por id de MediaStore para que coincidan.
    val downloadIds = downloadMap.values.mapNotNull { mediaId(it) }.toSet()
    val metaById = downloadedMeta.entries.mapNotNull { (uri, json) ->
        val id = mediaId(uri) ?: return@mapNotNull null
        id to json
    }.toMap()
    return tracks
        .distinctBy { it.uri }
        .map { track ->
            val id = mediaId(track.uri)
            val meta = metaById[id]?.let { runCatching { JSONObject(it) }.getOrNull() }
            if (meta != null) {
                track.copy(
                    title = meta.optString("title").ifBlank { track.title },
                    artist = meta.optString("artist").ifBlank { track.artist },
                    album = meta.optString("album"),
                    thumbnail = meta.optString("thumbnail"),
                    isDownload = true,
                )
            } else {
                track.copy(isDownload = id != null && id in downloadIds)
            }
        }
        .sortedBy { it.title.lowercase() }
}

/** Id numérico de una URI de MediaStore. */
private fun mediaId(uri: String): String? =
    runCatching { Uri.parse(uri).lastPathSegment }.getOrNull()

/**
 * Copia una pista online a la carpeta compartida Música/Br Music (MediaStore),
 * accesible para otros reproductores, y guarda sus metadatos y carátula.
 */
fun downloadOnlineTrack(
    context: Context,
    store: Store,
    track: Track,
    url: String,
    onProgress: (Long, Long) -> Unit = { _, _ -> },
): String? {
    val name = track.title.replace(Regex("[^\\p{L}\\p{N} ._-]"), "_").take(80).ifBlank { "music" }
    val ext = when {
        track.mime.contains("mp4") || track.mime.contains("aac") -> "m4a"
        track.mime.contains("ogg") || track.mime.contains("opus") -> "ogg"
        track.mime.contains("flac") -> "flac"
        else -> "mp3"
    }
    val values = ContentValues().apply {
        put(MediaStore.Audio.Media.DISPLAY_NAME, "$name.$ext")
        put(MediaStore.Audio.Media.MIME_TYPE, track.mime.ifBlank { "audio/mpeg" })
        put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Br Music")
        put(MediaStore.Audio.Media.IS_MUSIC, 1)
        put(MediaStore.Audio.Media.TITLE, track.title)
        put(MediaStore.Audio.Media.ARTIST, track.artist)
    }
    val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    val target = runCatching { context.contentResolver.insert(collection, values) }.getOrNull() ?: return null
    return try {
        val connection = URL(url).openConnection() as java.net.HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                context.contentResolver.openOutputStream(target).use { output ->
                    requireNotNull(output)
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        done += read
                        onProgress(done, total)
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
        val cover = saveCover(context, track)
        val meta = JSONObject()
            .put("title", track.title)
            .put("artist", track.artist)
            .put("album", track.album)
            .put("thumbnail", cover)
            .put("source", track.source)
            .toString()
        store.downloadedMeta = store.downloadedMeta + (target.toString() to meta)
        store.downloadMap = store.downloadMap + (track.uri to target.toString())
        target.toString()
    } catch (e: Exception) {
        runCatching { context.contentResolver.delete(target, null, null) }
        null
    }
}

/** Guarda la carátula online en local para poder verla sin conexión. */
private fun saveCover(context: Context, track: Track): String {
    if (track.thumbnail.isBlank()) return ""
    val dir = File(context.filesDir, "covers").apply { mkdirs() }
    val file = File(dir, track.uri.hashCode().toUInt().toString(16))
    if (!file.exists()) {
        runCatching {
            val bytes = if (track.thumbnail.startsWith("http")) {
                URL(track.thumbnail).openStream().use { it.readBytes() }
            } else {
                File(track.thumbnail).readBytes()
            }
            file.writeBytes(bytes)
        }
    }
    return if (file.exists()) file.absolutePath else ""
}

/** Borra una copia descargada (archivo + registro). */
fun deleteDownload(context: Context, store: Store, uri: String): Boolean {
    val deleted = runCatching { context.contentResolver.delete(Uri.parse(uri), null, null) }.getOrDefault(0)
    store.downloadMap = store.downloadMap.filterValues { it != uri }
    store.downloadedMeta = store.downloadedMeta - uri
    return deleted > 0
}

/** Espacio libre en el almacenamiento donde se guardan las descargas. */
fun freeSpace(context: Context): Long {
    val stat = StatFs(context.getExternalFilesDir(null)?.absolutePath ?: context.filesDir.absolutePath)
    return stat.availableBytes
}
