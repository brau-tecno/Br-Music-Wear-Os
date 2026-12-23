package com.brautecno.brmusic.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.brautecno.brmusic.data.Track

fun Track.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(uri)
    .setUri(uri)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .build()
    )
    .build()

/** Conexión de la UI con el servicio de reproducción y su estado observable. */
class PlayerConnection(context: Context) : Player.Listener {
    private val appContext = context.applicationContext
    private var controller: MediaController? = null
    private val future = MediaController.Builder(
        appContext,
        SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java)),
    ).buildAsync()

    var isPlaying by mutableStateOf(false)
        private set
    /** Último error de reproducción, para avisar en pantalla. */
    var error by mutableStateOf<String?>(null)
        private set
    var title by mutableStateOf("")
        private set
    var artist by mutableStateOf("")
        private set
    var currentUri by mutableStateOf<String?>(null)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set

    init {
        future.addListener({
            controller = runCatching { future.get() }.getOrNull()?.also {
                it.addListener(this)
                sync()
            }
        }, ContextCompat.getMainExecutor(appContext))
    }

    override fun onEvents(player: Player, events: Player.Events) = sync()

    override fun onPlayerError(e: PlaybackException) {
        error = e.errorCodeName + ": " + (e.message ?: e.cause?.message.orEmpty())
    }

    fun clearError() {
        error = null
    }

    private fun sync() {
        val c = controller ?: return
        isPlaying = c.isPlaying
        title = c.mediaMetadata.title?.toString().orEmpty()
        artist = c.mediaMetadata.artist?.toString().orEmpty()
        currentUri = c.currentMediaItem?.mediaId
        positionMs = c.currentPosition.coerceAtLeast(0L)
        durationMs = c.duration.coerceAtLeast(0L)
    }

    fun play(queue: List<Track>, start: Int) {
        val c = controller ?: return
        if (queue.isEmpty()) return
        c.setMediaItems(queue.map { it.toMediaItem() }, start.coerceIn(0, queue.lastIndex), 0L)
        c.prepare()
        c.play()
    }

    /** Reproduce un resultado online ya resuelto a su URL de audio. */
    fun playUrl(track: Track, url: String) {
        val c = controller ?: return
        val item = MediaItem.Builder()
            .setMediaId(track.uri)
            .setUri(url)
            .setMimeType(track.mime.ifBlank { null })
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setArtworkUri(track.thumbnail.takeIf { it.startsWith("http") }?.let(Uri::parse))
                    .build()
            )
            .build()
        c.setMediaItem(item)
        c.prepare()
        c.play()
    }

    fun toggle() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun pause() {
        controller?.pause()
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    /** Porcentaje de volumen mostrado tras pulsar −/+. */
    var volumePercent by mutableStateOf<Int?>(null)
        private set

    /** Sube o baja el volumen del sistema para la reproducción. */
    fun volume(up: Boolean) {
        val audio = appContext.getSystemService(android.media.AudioManager::class.java) ?: return
        audio.adjustStreamVolume(
            android.media.AudioManager.STREAM_MUSIC,
            if (up) android.media.AudioManager.ADJUST_RAISE else android.media.AudioManager.ADJUST_LOWER,
            0,
        )
        val max = audio.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        volumePercent = audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) * 100 / max
    }

    fun clearVolumePercent() {
        volumePercent = null
    }

    fun updatePosition() {
        controller?.let {
            positionMs = it.currentPosition.coerceAtLeast(0L)
            durationMs = it.duration.coerceAtLeast(0L)
        }
    }

    fun stop() {
        controller?.stop()
    }

    private var released = false

    fun release() {
        if (released) return
        released = true
        controller?.removeListener(this)
        controller?.release()
        MediaController.releaseFuture(future)
    }
}
