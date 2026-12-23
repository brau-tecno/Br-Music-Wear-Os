package com.brautecno.brmusic.playback

import android.content.Intent
import android.media.audiofx.HapticGenerator
import android.os.Build
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/** Reproducción en segundo plano con sesión multimedia (notificación del sistema). */
class PlaybackService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var session: MediaSession? = null

    /** Vibración sincronizada con la música (Android 12+), para todas las reproducciones. */
    private var haptics: HapticGenerator? = null

    override fun onCreate() {
        super.onCreate()
        val exo = ExoPlayer.Builder(this).build()
        player = exo
        exo.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) attachHaptics() else releaseHaptics()
            }
        })
        session = MediaSession.Builder(this, exo).build()
    }

    private fun attachHaptics() {
        if (Build.VERSION.SDK_INT < 31 || haptics != null) return
        val id = player?.audioSessionId ?: return
        if (id == 0) return
        haptics = runCatching {
            HapticGenerator.create(id).apply { enabled = true }
        }.getOrNull()
    }

    private fun releaseHaptics() {
        runCatching { haptics?.release() }
        haptics = null
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /** Parada explícita al salir de la app: se libera la sesión y no queda nada vivo. */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            player?.stop()
            player?.clearMediaItems()
            session?.release()
            session = null
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        return super.onStartCommand(intent, flags, startId)
    }

    /** Al cerrar la app no quedan procesos ni reproducción residual. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        stopSelf()
    }

    override fun onDestroy() {
        releaseHaptics()
        session?.release()
        player?.release()
        session = null
        player = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.brautecno.brmusic.action.STOP"
    }
}
