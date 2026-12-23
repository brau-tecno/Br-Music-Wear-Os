package com.brautecno.brmusic.ui

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.brautecno.brmusic.R
import com.brautecno.brmusic.data.Track
import com.brautecno.brmusic.data.online.YouTube
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView

/** YouTube: al entrar, tendencias con los vídeos del canal intercalados; el buscador filtra. */
@Composable
fun YouTubeScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpen: (Track) -> Unit,
    onBack: () -> Unit,
) {
    var results by remember { mutableStateOf<List<Track>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(query) {
        loading = true
        failed = false
        val result = withContext(Dispatchers.IO) {
            if (query.isBlank()) {
                runCatching { YouTube.suggestions() }
            } else {
                delay(600)
                runCatching { YouTube.search(query.trim()) }
            }
        }
        results = result.getOrDefault(emptyList())
        failed = result.isFailure
        loading = false
    }
    BrScreen {
        header(R.string.youtube_title, onBack)
        item { BrSearchField(query, onQueryChange, stringResource(R.string.youtube_hint)) }
        if (loading) item { CircularProgressIndicator() }
        if (failed) item { EmptyState(stringResource(R.string.search_online_failed)) }
        if (query.isBlank() && results.isNotEmpty()) header(R.string.search_top)
        items(results, key = { it.uri }) { track ->
            TrackRow(track, onClick = { onOpen(track) })
        }
    }
}

/** Motor Gecko único por proceso (crear uno por pantalla agota la memoria del reloj). */
private object Gecko {
    @Volatile
    private var runtime: GeckoRuntime? = null

    @Synchronized
    fun runtime(context: Context): GeckoRuntime {
        runtime?.let { return it }
        val settings = GeckoRuntimeSettings.Builder()
            .javaScriptEnabled(true)
            // Render ligero en el reloj: sin fuentes web ni inflado de texto.
            .webFontsEnabled(false)
            .fontInflation(false)
            .automaticFontSizeAdjustment(false)
            // Bloqueo integrado de anuncios y rastreadores.
            .contentBlocking(
                ContentBlocking.Settings.Builder()
                    .antiTracking(
                        ContentBlocking.AntiTracking.AD or
                            ContentBlocking.AntiTracking.ANALYTIC or
                            ContentBlocking.AntiTracking.SOCIAL or
                            ContentBlocking.AntiTracking.CRYPTOMINING or
                            ContentBlocking.AntiTracking.FINGERPRINTING
                    )
                    .build()
            )
            .build()
        val created = try {
            GeckoRuntime.create(context, settings)
        } catch (e: IllegalStateException) {
            GeckoRuntime.getDefault(context)
        }
        runtime = created
        return created
    }
}

/**
 * Audio de YouTube con el reproductor web de GeckoView (trae su propio motor,
 * Wear OS no incluye WebView de forma fiable). Sin autoplay: el usuario pulsa
 * play en el reproductor; después, nuestro reproductor tapa la web por completo
 * (título, animación, pausa y volumen) y la imagen del vídeo se oculta: solo audio.
 */
@Composable
fun YouTubePlayerScreen(
    videoId: String,
    title: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var tapped by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(true) }
    val audio = context.getSystemService(AudioManager::class.java)
    val session = remember {
        GeckoSession(
            GeckoSessionSettings.Builder()
                .userAgentMode(GeckoSessionSettings.USER_AGENT_MODE_MOBILE)
                .viewportMode(GeckoSessionSettings.VIEWPORT_MODE_MOBILE)
                .build()
        ).apply {
            open(Gecko.runtime(context))
            // El play lo pulsa el usuario; si YouTube pide permiso de reproducción, se concede.
            permissionDelegate = object : GeckoSession.PermissionDelegate {
                override fun onContentPermissionRequest(
                    session: GeckoSession,
                    perm: GeckoSession.PermissionDelegate.ContentPermission,
                ): GeckoResult<Int> = GeckoResult.fromValue(
                    if (perm.permission == GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE ||
                        perm.permission == GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE
                    ) {
                        GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                    } else {
                        GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                    }
                )
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { session.close() }
    }
    LaunchedEffect(videoId, tapped) {
        if (!tapped) {
            // Web móvil de YouTube (el embed da error 153 en Gecko).
            session.loadUri("https://m.youtube.com/watch?v=$videoId")
            // La pantalla de consentimiento tapa el vídeo: se pulsa «Aceptar» por el
            // motor propio (una vez aceptada, la cookie queda guardada y no vuelve a salir).
            // GeckoView ejecuta JavaScript cargando una URI javascript: (sin «?» ni «#»).
            repeat(6) {
                delay(4_000)
                session.loadUri(
                    "javascript:(function(){var b=document.querySelectorAll('button,a');for(var i=0;i<b.length;i++){var t=(b[i].textContent||'').toLowerCase();if(t.indexOf('accept all')>=0||t.indexOf('aceptar todo')>=0||t.indexOf('alle akzeptieren')>=0){b[i].click();return}}})()"
                )
            }
            return@LaunchedEffect
        }
        // Al pulsar play el contador arranca de cero: el ciclo se renueva todo el rato.
        // Oculta la imagen (solo audio) y salta los anuncios en vídeo que YouTube cuele.
        repeat(45) {
            session.loadUri(
                "javascript:(function(){var v=document.querySelector('video');if(!v){return}var ad=document.querySelector('.ad-showing');if(ad){v.muted=true;v.currentTime=v.duration||999}else{v.style.visibility='hidden';v.muted=false}})()"
            )
            delay(8_000)
        }
    }
    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                GeckoView(ctx).apply {
                    setSession(session)
                    setOnTouchListener { _, _ ->
                        tapped = true
                        false
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (tapped) {
            // Nuestro reproductor tapa YouTube por completo: no se pueden elegir otros vídeos.
            BrBackground {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        BrIconButton(
                            painterResource(R.drawable.ic_back),
                            stringResource(R.string.common_back),
                            size = 32.dp,
                            iconSize = 16.dp,
                        ) { onBack() }
                    }
                    BrCard {
                        Text(
                            title,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (playing) PlayingBars()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BrIconButton(
                                painterResource(R.drawable.ic_minus),
                                stringResource(R.string.cd_volume_down),
                            ) {
                                audio?.adjustStreamVolume(
                                    AudioManager.STREAM_MUSIC,
                                    AudioManager.ADJUST_LOWER,
                                    0,
                                )
                            }
                            BrIconButton(
                                painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play),
                                stringResource(if (playing) R.string.cd_pause else R.string.cd_play),
                            ) {
                                val action = if (playing) "pause" else "play"
                                session.loadUri(
                                    "javascript:(function(){var v=document.querySelector('video');if(v){v.$action()}})()"
                                )
                                playing = !playing
                            }
                            BrIconButton(
                                painterResource(R.drawable.ic_plus),
                                stringResource(R.string.cd_volume_up),
                            ) {
                                audio?.adjustStreamVolume(
                                    AudioManager.STREAM_MUSIC,
                                    AudioManager.ADJUST_RAISE,
                                    0,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(2.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                BrIconButton(
                    painterResource(R.drawable.ic_back),
                    stringResource(R.string.common_back),
                    size = 32.dp,
                    iconSize = 16.dp,
                ) { onBack() }
            }
        }
    }
}
