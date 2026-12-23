package com.brautecno.brmusic.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import java.util.Collections

// Caché pequeña: carátulas reducidas para reloj.
private val artCache = LruCache<String, Bitmap>(40)
private val withoutArt = Collections.synchronizedSet(mutableSetOf<String>())

private fun decodePicture(bytes: ByteArray, max: Int = 96): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= max && bounds.outHeight / (sample * 2) >= max) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}

// Carátulas remotas (miniaturas de resultados online) con la misma caché reducida.
private val imageCache = LruCache<String, Bitmap>(48)

suspend fun loadImage(source: String): Bitmap? = withContext(Dispatchers.IO) {
    if (source.isBlank()) return@withContext null
    imageCache.get(source)?.let { return@withContext it }
    val bitmap = runCatching {
        if (source.startsWith("http")) {
            val connection = URL(source).openConnection() as java.net.HttpURLConnection
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.inputStream.use { decodePicture(it.readBytes()) }
        } else {
            decodePicture(File(source).readBytes())
        }
    }.getOrNull()
    if (bitmap != null) imageCache.put(source, bitmap)
    bitmap
}

@Composable
fun rememberRemoteArt(source: String): ImageBitmap? {
    val art by produceState<ImageBitmap?>(initialValue = null, key1 = source) {
        value = loadImage(source)?.asImageBitmap()
    }
    return art
}

suspend fun loadAlbumArt(context: Context, uri: String): Bitmap? = withContext(Dispatchers.IO) {
    artCache.get(uri)?.let { return@withContext it }
    if (uri in withoutArt) return@withContext null
    val bitmap = runCatching {
        MediaMetadataRetriever().use { retriever ->
            retriever.setDataSource(context, Uri.parse(uri))
            retriever.embeddedPicture?.let { decodePicture(it) }
        }
    }.getOrNull()
    if (bitmap != null) artCache.put(uri, bitmap) else withoutArt.add(uri)
    bitmap
}

@Composable
fun rememberAlbumArt(uri: String): ImageBitmap? {
    val context = LocalContext.current
    val art by produceState<ImageBitmap?>(initialValue = null, key1 = uri) {
        value = loadAlbumArt(context, uri)?.asImageBitmap()
    }
    return art
}
