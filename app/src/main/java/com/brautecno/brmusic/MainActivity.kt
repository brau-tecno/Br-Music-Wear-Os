package com.brautecno.brmusic

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.ambient.AmbientLifecycleObserver
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.brautecno.brmusic.data.ErrorLog
import com.brautecno.brmusic.data.Folder
import com.brautecno.brmusic.data.Store
import com.brautecno.brmusic.data.Track
import com.brautecno.brmusic.data.SOURCE_YOUTUBE
import com.brautecno.brmusic.data.audioPermission
import com.brautecno.brmusic.data.deleteDownload
import com.brautecno.brmusic.data.downloadOnlineTrack
import com.brautecno.brmusic.data.freeSpace
import com.brautecno.brmusic.data.hasAudioPermission
import com.brautecno.brmusic.data.loadLibrary
import com.brautecno.brmusic.data.online.Online
import com.brautecno.brmusic.data.toJson
import com.brautecno.brmusic.data.trackFromJson
import com.brautecno.brmusic.playback.PlaybackService
import com.brautecno.brmusic.playback.PlayerConnection
import com.brautecno.brmusic.ui.BrActivity
import com.brautecno.brmusic.ui.BrBackground
import com.brautecno.brmusic.ui.BrButton
import com.brautecno.brmusic.ui.BrDialog
import com.brautecno.brmusic.ui.BrMusicTheme
import com.brautecno.brmusic.ui.ConfirmDialog
import com.brautecno.brmusic.ui.CreditsScreen
import com.brautecno.brmusic.ui.DownloadsScreen
import com.brautecno.brmusic.ui.ErrorLogScreen
import com.brautecno.brmusic.ui.FavoritesScreen
import com.brautecno.brmusic.ui.FolderDetailScreen
import com.brautecno.brmusic.ui.FolderNewScreen
import com.brautecno.brmusic.ui.FoldersScreen
import com.brautecno.brmusic.ui.HomeScreen
import com.brautecno.brmusic.ui.HOME_ENTRIES
import com.brautecno.brmusic.ui.PlayerScreen
import com.brautecno.brmusic.ui.PodcastEpisodesScreen
import com.brautecno.brmusic.ui.PodcastsScreen
import com.brautecno.brmusic.ui.RadioScreen
import com.brautecno.brmusic.ui.YouTubePlayerScreen
import com.brautecno.brmusic.ui.YouTubeScreen
import com.brautecno.brmusic.ui.SearchScreen
import com.brautecno.brmusic.ui.SettingsScreen
import com.brautecno.brmusic.ui.StorageScreen
import com.brautecno.brmusic.ui.WarningsScreen
import com.brautecno.brmusic.ui.findActivity
import com.brautecno.brmusic.ui.formatSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Screen {
    data object Home : Screen
    data object Search : Screen
    data object BooksSearch : Screen
    data object Storage : Screen
    data object Favorites : Screen
    data object Folders : Screen
    data class FolderDetail(val name: String) : Screen
    data object FolderNew : Screen
    data object Downloads : Screen
    data object Radio : Screen
    data object Podcasts : Screen
    data class PodcastEpisodes(val feedUrl: String, val name: String, val art: String) : Screen
    data object YouTube : Screen
    data class YouTubePlayer(val videoId: String, val title: String) : Screen
    data class Player(val track: Track, val queue: List<Track>) : Screen
    data object Settings : Screen
    data object Credits : Screen
    data object Warnings : Screen
    data object ErrorLogScreen : Screen
}

class MainActivity : BrActivity() {

    private val ambientCallback = object : AmbientLifecycleObserver.AmbientLifecycleCallback {
        override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        override fun onExitAmbient() {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        override fun onUpdateAmbient() = Unit
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        lifecycle.addObserver(AmbientLifecycleObserver(this, ambientCallback))
        setContent { BrMusicRoot() }
    }

    override fun onStart() {
        super.onStart()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onStop() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        super.onStop()
    }
}

@Composable
fun BrMusicRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { Store(context) }
    val connection = remember { PlayerConnection(context) }
    var positions by remember { mutableStateOf(store.positions) }
    DisposableEffect(Unit) { onDispose { connection.release() } }
    LaunchedEffect(connection.isPlaying) {
        while (connection.isPlaying) {
            delay(500)
            connection.updatePosition()
            // Al terminar la pista se borra la posición guardada (ya no sirve para continuar).
            val id = connection.currentUri
            if (id != null && connection.durationMs > 0 &&
                connection.positionMs >= connection.durationMs - 1500 &&
                positions.containsKey(id)
            ) {
                store.positions = store.positions - id
                positions = store.positions
            }
        }
    }

    var theme by remember { mutableStateOf(store.theme) }
    var homeOrder by remember { mutableStateOf(store.homeOrder) }
    var homeHidden by remember { mutableStateOf(store.homeHidden) }
    var fontScale by remember { mutableStateOf(store.fontScale) }
    var borderColor by remember { mutableStateOf(store.borderColor) }
    var buttonColor by remember { mutableStateOf(store.buttonColor) }
    var hasPermission by remember { mutableStateOf(hasAudioPermission(context)) }
    var library by remember { mutableStateOf(emptyList<Track>()) }
    var favorites by remember { mutableStateOf(store.favorites) }
    var folders by remember { mutableStateOf(store.folders) }
    var onlineMeta by remember { mutableStateOf(store.onlineMeta) }
    var unavailable by remember { mutableStateOf(store.unavailable) }
    var downloadMap by remember { mutableStateOf(store.downloadMap) }
    var pendingDownload by remember { mutableStateOf<Pair<Track, Long>?>(null) }
    var downloadProgress by remember { mutableStateOf<Pair<Track, Float?>?>(null) }
    var folderTrack by remember { mutableStateOf<Track?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var booksQuery by remember { mutableStateOf("") }
    var radioQuery by remember { mutableStateOf("") }
    var podcastQuery by remember { mutableStateOf("") }
    var youtubeQuery by remember { mutableStateOf("") }
    var noticeText by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(hasPermission, refresh) {
        library = withContext(Dispatchers.IO) { loadLibrary(context, store) }
        downloadMap = store.downloadMap
    }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasPermission = hasAudioPermission(context) }

    fun requestPermissions() {
        val permissions = mutableListOf(audioPermission())
        if (Build.VERSION.SDK_INT >= 33) permissions += Manifest.permission.POST_NOTIFICATIONS
        permissionLauncher.launch(permissions.toTypedArray())
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) requestPermissions()
    }

    val backStack = remember { mutableStateListOf<Screen>(Screen.Home) }
    var exitDialog by remember { mutableStateOf(false) }

    fun navigate(screen: Screen) {
        backStack.add(screen)
    }

    fun goBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    /** Atrás del usuario: primero pausa la canción y luego retrocede. */
    fun userBack() {
        connection.pause()
        goBack()
    }

    /** Aviso corto en pantalla; el detalle completo queda en el registro de errores (Ajustes). */
    fun noticeError(short: String, detail: String? = null) {
        ErrorLog.save(context, ErrorLog.fullText(context, IllegalStateException(detail ?: short)))
        noticeText = short
    }

    /** Reproduce una pista online; si no hay URL o red, lo dice en pantalla. */
    fun playOnline(track: Track, resume: Long) {
        scope.launch {
            val url = Online.resolveStream(track)
            if (url == null) {
                noticeError(context.getString(R.string.play_failed, track.title))
                return@launch
            }
            val code = Online.probe(url)
            when {
                // El servidor ya no sirve el audio (retirado o censurado): no se vuelve a ofrecer,
                // ni esta variante ni las copias con el mismo título.
                code in Online.RETIRED -> {
                    store.unavailable = store.unavailable + setOf(track.uri, "title:" + track.title)
                    unavailable = store.unavailable
                    noticeError(
                        context.getString(R.string.play_removed_short),
                        context.getString(R.string.play_removed, track.title),
                    )
                }

                // Sin respuesta, servidor caído o límite de peticiones: aviso de conexión
                // (no se marca como retirada, puede ser temporal).
                code == -1 || code in 400..599 ->
                    noticeError(context.getString(R.string.play_failed, track.title), "HTTP $code")

                else -> {
                    connection.playUrl(track, url)
                    if (resume > 0) connection.seekTo(resume)
                }
            }
        }
    }

    fun play(track: Track, queue: List<Track>) {
        // YouTube se escucha en su reproductor web (WebView), no con Media3.
        if (track.source == SOURCE_YOUTUBE) {
            navigate(Screen.YouTubePlayer(track.uri.substringAfter(':'), track.title))
            return
        }
        navigate(Screen.Player(track, queue))
        val resume = positions[track.uri] ?: 0L
        if (track.isLocal) {
            val localQueue = queue.filter { it.isLocal }
            connection.play(localQueue, localQueue.indexOf(track).coerceAtLeast(0))
            if (resume > 0) connection.seekTo(resume)
        } else {
            playOnline(track, resume)
        }
    }

    fun resolve(key: String): Track? =
        library.find { it.uri == key } ?: onlineMeta[key]?.let { trackFromJson(key, it) }

    fun saveFolders(value: List<Folder>) {
        folders = value
        store.folders = value
    }

    fun saveFavorites(value: Set<String>) {
        favorites = value
        store.favorites = value
    }

    fun rememberOnline(track: Track) {
        if (track.isLocal) return
        val meta = store.onlineMeta + (track.uri to track.toJson())
        store.onlineMeta = meta
        onlineMeta = meta
    }

    fun deleteDownloaded(uri: String) {
        scope.launch {
            withContext(Dispatchers.IO) { deleteDownload(context, store, uri) }
            refresh++
        }
    }

    // Atrás: pausa la canción; en Inicio, además, pregunta antes de salir.
    // El botón Inicio del sistema no se toca: la reproducción sigue en segundo plano.
    BackHandler {
        connection.pause()
        if (backStack.size > 1) goBack() else exitDialog = true
    }

    // Si el reproductor falla a mitad (enlace roto, red…), aviso corto y el detalle al registro.
    LaunchedEffect(connection.error) {
        val err = connection.error ?: return@LaunchedEffect
        val name = connection.title.ifBlank { "?" }
        noticeError(context.getString(R.string.play_failed, name), err)
        connection.clearError()
    }

    BrMusicTheme(theme = theme, fontScale = fontScale, borderColor = borderColor, buttonColor = buttonColor) {
        BrBackground {
            when (val screen = backStack.last()) {
                Screen.Home -> HomeScreen(
                    order = homeOrder,
                    hidden = homeHidden,
                    onMove = { key, delta ->
                        val list = homeOrder.toMutableList()
                        val from = list.indexOf(key)
                        val to = (from + delta).coerceIn(0, list.lastIndex)
                        if (from >= 0 && to != from) {
                            val other = list[to]
                            list[to] = list[from]
                            list[from] = other
                        }
                        homeOrder = list
                        store.homeOrder = list
                    },
                    onOpen = { screen ->
                        when (screen) {
                            Screen.Search -> searchQuery = ""
                            Screen.BooksSearch -> booksQuery = ""
                            else -> Unit
                        }
                        navigate(screen)
                    },
                )

                Screen.Search -> SearchScreen(
                    library = library,
                    unavailable = unavailable,
                    onDead = { track ->
                        store.unavailable = store.unavailable + setOf(track.uri, "title:" + track.title)
                        unavailable = store.unavailable
                    },
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onPlayLocal = ::play,
                    onOpenOnline = { play(it, listOf(it)) },
                )

                Screen.BooksSearch -> SearchScreen(
                    library = library,
                    books = true,
                    unavailable = unavailable,
                    query = booksQuery,
                    onQueryChange = { booksQuery = it },
                    onPlayLocal = ::play,
                    onOpenOnline = { play(it, listOf(it)) },
                )

                Screen.Storage -> StorageScreen(
                    library = library,
                    hasPermission = hasPermission,
                    onRequestPermission = ::requestPermissions,
                    onPlay = ::play,
                    onBack = ::userBack,
                )

                Screen.Favorites -> FavoritesScreen(
                    tracks = favorites.mapNotNull(::resolve),
                    onPlay = ::play,
                    onBack = ::userBack,
                )

                Screen.Folders -> FoldersScreen(
                    folders = folders,
                    onOpenFolder = { navigate(Screen.FolderDetail(it)) },
                    onNewFolder = { navigate(Screen.FolderNew) },
                    onBack = ::userBack,
                )

                is Screen.FolderDetail -> {
                    val folder = folders.find { it.name == screen.name }
                    if (folder != null) {
                        FolderDetailScreen(
                            folder = folder,
                            tracks = folder.tracks.mapNotNull(::resolve),
                            onPlay = ::play,
                            onRemoveTrack = { uri ->
                                saveFolders(folders.map { if (it.name == folder.name) it.copy(tracks = it.tracks - uri) else it })
                            },
                            onDeleteFolder = {
                                saveFolders(folders.filterNot { it.name == folder.name })
                                goBack()
                            },
                            onBack = ::userBack,
                        )
                    } else {
                        LaunchedEffect(Unit) { goBack() }
                    }
                }

                Screen.FolderNew -> FolderNewScreen(
                    onCreate = { name ->
                        if (name.isNotBlank() && folders.none { it.name.equals(name, ignoreCase = true) }) {
                            val pending = folderTrack
                            saveFolders(
                                folders + Folder(name, listOfNotNull(pending?.uri))
                            )
                            pending?.let(::rememberOnline)
                        }
                        folderTrack = null
                        goBack()
                    },
                    onBack = {
                        folderTrack = null
                        goBack()
                    },
                )

                Screen.Downloads -> DownloadsScreen(
                    downloads = library.filter { it.isDownload },
                    onPlay = ::play,
                    onDelete = { deleteDownloaded(it.uri) },
                    onDeleteAll = {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                library.filter { it.isDownload }.forEach { deleteDownload(context, store, it.uri) }
                            }
                            refresh++
                        }
                    },
                    onBack = ::userBack,
                )

                Screen.Radio -> RadioScreen(
                    query = radioQuery,
                    onQueryChange = { radioQuery = it },
                    onOpen = { play(it, listOf(it)) },
                    onBack = ::userBack,
                )

                Screen.Podcasts -> PodcastsScreen(
                    query = podcastQuery,
                    onQueryChange = { podcastQuery = it },
                    onOpen = { show ->
                        navigate(Screen.PodcastEpisodes(show.feedUrl, show.name, show.art))
                    },
                    onBack = ::userBack,
                )

                is Screen.PodcastEpisodes -> PodcastEpisodesScreen(
                    feedUrl = screen.feedUrl,
                    name = screen.name,
                    art = screen.art,
                    onPlay = { play(it, listOf(it)) },
                    onBack = ::userBack,
                )

                Screen.YouTube -> YouTubeScreen(
                    query = youtubeQuery,
                    onQueryChange = { youtubeQuery = it },
                    onOpen = { play(it, listOf(it)) },
                    onBack = ::userBack,
                )

                is Screen.YouTubePlayer -> YouTubePlayerScreen(
                    videoId = screen.videoId,
                    title = screen.title,
                    onBack = ::userBack,
                )

                is Screen.Player -> {
                    val track = screen.track
                    val current = library.find { it.uri == track.uri }
                    val isDownloadTrack = current?.isDownload == true
                    val downloadUri = if (isDownloadTrack) track.uri else downloadMap[track.uri]
                    PlayerScreen(
                        track = track,
                        connection = connection,
                        isFavorite = track.uri in favorites,
                        downloadUri = downloadUri,
                        folders = folders,
                        savedPosition = positions[track.uri],
                        onPlayPause = {
                            val resume = positions[track.uri] ?: 0L
                            when {
                                connection.currentUri == track.uri -> connection.toggle()
                                track.isLocal -> {
                                    val localQueue = screen.queue.filter { it.isLocal }
                                    connection.play(localQueue, localQueue.indexOf(track).coerceAtLeast(0))
                                    if (resume > 0) connection.seekTo(resume)
                                }

                                else -> playOnline(track, resume)
                            }
                        },
                        onToggleFavorite = {
                            val added = track.uri !in favorites
                            saveFavorites(if (added) favorites + track.uri else favorites - track.uri)
                            if (added) rememberOnline(track)
                        },
                        onAddToFolder = { name ->
                            saveFolders(folders.map {
                                if (it.name == name && track.uri !in it.tracks) it.copy(tracks = it.tracks + track.uri) else it
                            })
                            rememberOnline(track)
                        },
                        onRequestDownload = {
                            scope.launch {
                                val size = Online.contentLength(track)
                                pendingDownload = track to size
                            }
                        },
                        onDeleteDownload = { downloadUri?.let(::deleteDownloaded) },
                        onSavePosition = { ms ->
                            store.positions = store.positions + (track.uri to ms)
                            positions = store.positions
                        },
                        onCreateFolder = {
                            folderTrack = track
                            navigate(Screen.FolderNew)
                        },
                        onBack = ::userBack,
                    )
                }

                Screen.Settings -> SettingsScreen(
                    theme = theme,
                    fontScale = fontScale,
                    language = store.language,
                    borderColor = borderColor,
                    buttonColor = buttonColor,
                    homeHidden = homeHidden,
                    onTheme = { theme = it; store.theme = it },
                    onFont = { fontScale = it; store.fontScale = it },
                    onLanguage = { store.language = it; context.findActivity()?.recreate() },
                    onBorderColor = { borderColor = it; store.borderColor = it },
                    onButtonColor = { buttonColor = it; store.buttonColor = it },
                    onToggleHome = { key ->
                        val visible = HOME_ENTRIES.count { it.key !in homeHidden }
                        val hiding = key !in homeHidden
                        // Ajustes nunca se oculta y siempre quedan al menos 4 iconos.
                        if (key != "settings" && (!hiding || visible > 4)) {
                            homeHidden = if (hiding) homeHidden + key else homeHidden - key
                            store.homeHidden = homeHidden
                        }
                    },
                    onWarnings = { navigate(Screen.Warnings) },
                    onCredits = { navigate(Screen.Credits) },
                    onErrorLog = { navigate(Screen.ErrorLogScreen) },
                    onBack = ::userBack,
                )

                Screen.Credits -> CreditsScreen(onBack = ::userBack)
                Screen.Warnings -> WarningsScreen(onBack = ::userBack)
                Screen.ErrorLogScreen -> ErrorLogScreen(onBack = ::userBack)
            }

            if (exitDialog) {
                ConfirmDialog(
                    title = stringResource(R.string.exit_title),
                    confirm = stringResource(R.string.exit_confirm),
                    onConfirm = {
                        exitDialog = false
                        connection.stop()
                        connection.release()
                        context.startService(
                            Intent(context, PlaybackService::class.java).setAction(PlaybackService.ACTION_STOP)
                        )
                        context.findActivity()?.finishAndRemoveTask()
                    },
                    onDismiss = { exitDialog = false },
                )
            }

            pendingDownload?.let { (track, size) ->
                ConfirmDialog(
                    title = stringResource(R.string.download_confirm_title, track.title) + "\n" +
                        stringResource(
                            R.string.download_confirm_details,
                            formatSize(context, size),
                            formatSize(context, freeSpace(context)),
                        ),
                    confirm = stringResource(R.string.player_download),
                    onConfirm = {
                        pendingDownload = null
                        scope.launch {
                            val url = Online.downloadUrl(track)
                            var saved: String? = null
                            if (url == null) {
                                noticeError(context.getString(R.string.download_failed) + ": " + track.title)
                            } else {
                                downloadProgress = track to null
                                saved = withContext(Dispatchers.IO) {
                                    downloadOnlineTrack(context, store, track, url) { done, total ->
                                        downloadProgress = track to
                                            if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else null
                                    }
                                }
                                downloadProgress = null
                                if (saved == null) {
                                    noticeError(context.getString(R.string.download_failed) + ": " + track.title)
                                }
                            }
                            refresh++
                        }
                    },
                    onDismiss = { pendingDownload = null },
                )
            }

            downloadProgress?.let { (track, progress) ->
                BrDialog(onDismiss = {}) {
                    Text(
                        track.title,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        stringResource(R.string.download_in_progress),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyExtraSmall,
                    )
                    CircularProgressIndicator()
                    if (progress != null) {
                        Text(
                            "${(progress * 100).toInt()} %",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            // Aviso corto de error (el detalle completo queda en el registro de errores).
            noticeText?.let { text ->
                BrDialog(onDismiss = { noticeText = null }) {
                    Text(
                        text,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    BrButton(stringResource(R.string.common_close)) { noticeText = null }
                }
            }
        }
    }
}
