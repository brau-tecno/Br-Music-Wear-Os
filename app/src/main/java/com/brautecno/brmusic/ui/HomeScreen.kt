package com.brautecno.brmusic.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicTextField
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.brautecno.brmusic.R
import com.brautecno.brmusic.Screen
import com.brautecno.brmusic.data.OnlineResults
import com.brautecno.brmusic.data.Track
import com.brautecno.brmusic.data.online.Archive
import com.brautecno.brmusic.data.online.Audius
import com.brautecno.brmusic.data.online.Online
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class HomeEntry(val key: String, val icon: Int, val label: Int, val screen: Screen)

/** Iconos de Inicio, en su orden por defecto. */
val HOME_ENTRIES = listOf(
    HomeEntry("search", R.drawable.ic_music, R.string.menu_search, Screen.Search),
    HomeEntry("books", R.drawable.ic_book, R.string.menu_books, Screen.BooksSearch),
    HomeEntry("storage", R.drawable.ic_watch, R.string.menu_storage, Screen.Storage),
    HomeEntry("favorites", R.drawable.ic_favorite, R.string.menu_favorites, Screen.Favorites),
    HomeEntry("folders", R.drawable.ic_folder, R.string.menu_folders, Screen.Folders),
    HomeEntry("downloads", R.drawable.ic_download, R.string.menu_downloads, Screen.Downloads),
    HomeEntry("radio", R.drawable.ic_radio, R.string.menu_radio, Screen.Radio),
    HomeEntry("podcasts", R.drawable.ic_podcast, R.string.menu_podcasts, Screen.Podcasts),
    HomeEntry("youtube", R.drawable.ic_youtube, R.string.menu_youtube, Screen.YouTube),
    HomeEntry("settings", R.drawable.ic_settings, R.string.menu_settings, Screen.Settings),
)

@Composable
fun HomeScreen(
    onOpen: (Screen) -> Unit,
    order: List<String> = HOME_ENTRIES.map { it.key },
    hidden: Set<String> = emptySet(),
    onMove: (String, Int) -> Unit = { _, _ -> },
) {
    var moving by remember { mutableStateOf<HomeEntry?>(null) }
    val sorted = HOME_ENTRIES
        .filter { it.key !in hidden || it.key == "settings" }
        .sortedBy { order.indexOf(it.key).let { index -> if (index < 0) Int.MAX_VALUE else index } }
    BrScreen {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                sorted.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { entry ->
                            BrIconButton(
                                painterResource(entry.icon),
                                stringResource(entry.label),
                                size = 52.dp,
                                iconSize = 26.dp,
                                onLongClick = { moving = entry },
                            ) { onOpen(entry.screen) }
                        }
                    }
                }
            }
        }
    }
    moving?.let { entry ->
        BrDialog(onDismiss = { moving = null }) {
            Text(
                stringResource(entry.label),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            BrButton(stringResource(R.string.home_move_left)) {
                onMove(entry.key, -1)
                moving = null
            }
            BrButton(stringResource(R.string.home_move_right)) {
                onMove(entry.key, 1)
                moving = null
            }
            BrButton(stringResource(R.string.common_cancel)) { moving = null }
        }
    }
}

@Composable
fun StorageScreen(
    library: List<Track>,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onPlay: (Track, List<Track>) -> Unit,
    onBack: () -> Unit,
) {
    BrScreen {
        header(R.string.storage_title, onBack)
        when {
            !hasPermission -> {
                item { EmptyState(stringResource(R.string.library_permission)) }
                item { BrButton(stringResource(R.string.library_grant), onClick = onRequestPermission) }
            }

            library.isEmpty() -> item { EmptyState(stringResource(R.string.library_empty)) }

            else -> {
                item {
                    Text(
                        pluralStringResource(R.plurals.storage_count, library.size, library.size),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(library, key = { it.uri }) { track ->
                    TrackRow(track, onClick = { onPlay(track, library) })
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    library: List<Track>,
    books: Boolean = false,
    query: String,
    onQueryChange: (String) -> Unit,
    onPlayLocal: (Track, List<Track>) -> Unit,
    onOpenOnline: (Track) -> Unit,
    unavailable: Set<String> = emptySet(),
    onDead: (Track) -> Unit = {},
) {
    var results by remember { mutableStateOf<OnlineResults?>(null) }
    var loading by remember { mutableStateOf(false) }
    var top by remember { mutableStateOf<List<Track>>(emptyList()) }

    // Los 10 más buscados de la fuente, al entrar con la búsqueda vacía.
    LaunchedEffect(books) {
        top = withContext(Dispatchers.IO) {
            runCatching {
                if (books) Archive.popularAudiobooks() else Audius.trending()
            }.getOrDefault(emptyList())
        }
    }

    val local = remember(query, library, books) {
        if (books || query.isBlank()) emptyList()
        else library.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
        }
    }

    // Búsqueda online con una pequeña espera mientras se escribe (música o libros por separado).
    LaunchedEffect(query, books) {
        if (query.isBlank()) {
            results = null
            loading = false
            return@LaunchedEffect
        }
        delay(600)
        loading = true
        results = if (books) Online.searchBooks(query.trim()) else Online.searchMusic(query.trim())
        loading = false
    }

    // Comprueba en segundo plano las pistas recién listadas y descarta las que el servidor ya no sirve
    // (las de Archive se comprueban al reproducir: resolverlas cuesta una consulta extra de metadatos).
    LaunchedEffect(results) {
        val online = results ?: return@LaunchedEffect
        val candidates = (online.audius + online.openverse + online.ccmixter)
            .filterNot { it.uri in unavailable || "title:" + it.title in unavailable }
            .distinctBy { it.title to it.artist }
        if (candidates.isEmpty()) return@LaunchedEffect
        val gate = Semaphore(3)
        val dead = supervisorScope {
            candidates.map { track ->
                async(Dispatchers.IO) {
                    val url = gate.withPermit { Online.resolveStream(track) }
                    track to (url != null && gate.withPermit { Online.probe(url) } in Online.RETIRED)
                }
            }.awaitAll().filter { it.second }.map { it.first }
        }
        dead.forEach(onDead)
    }

    BrScreen {
        item {
            BrSearchField(
                query,
                onQueryChange,
                stringResource(if (books) R.string.search_books_hint else R.string.search_hint),
            )
        }
        if (loading) {
            item { CircularProgressIndicator() }
        }
        if (query.isBlank() && top.isNotEmpty()) {
            header(R.string.search_top)
            items(top, key = { it.uri }) { track ->
                TrackRow(track, onClick = { onOpenOnline(track) })
            }
        }
        if (local.isNotEmpty()) {
            header(R.string.search_local)
            items(local, key = { it.uri }) { track ->
                TrackRow(track, onClick = { onPlayLocal(track, local) })
            }
        }
        results?.let { raw ->
            // Las pistas retiradas del servidor (o sus copias con el mismo título) no se muestran,
            // y los resultados idénticos se muestran una sola vez.
            fun visible(list: List<Track>) = list
                .filterNot { it.uri in unavailable || "title:" + it.title in unavailable }
                .distinctBy { it.title to it.artist }
            val online = raw.copy(
                audius = visible(raw.audius),
                archive = visible(raw.archive),
                openverse = visible(raw.openverse),
                ccmixter = visible(raw.ccmixter),
                audiobooks = visible(raw.audiobooks),
            )
            if (!books && online.audius.isNotEmpty()) {
                header(R.string.search_audius)
                items(online.audius, key = { it.uri }) { track ->
                    TrackRow(track, onClick = { onOpenOnline(track) })
                }
            }
            if (!books && online.archive.isNotEmpty()) {
                header(R.string.search_archive)
                items(online.archive, key = { it.uri }) { track ->
                    TrackRow(track, onClick = { onOpenOnline(track) })
                }
            }
            if (!books && online.openverse.isNotEmpty()) {
                header(R.string.search_openverse)
                items(online.openverse, key = { it.uri }) { track ->
                    TrackRow(track, onClick = { onOpenOnline(track) })
                }
            }
            if (!books && online.ccmixter.isNotEmpty()) {
                header(R.string.search_ccmixter)
                items(online.ccmixter, key = { it.uri }) { track ->
                    TrackRow(track, onClick = { onOpenOnline(track) })
                }
            }
            if (online.audiobooks.isNotEmpty()) {
                header(R.string.search_audiobooks)
                items(online.audiobooks, key = { it.uri }) { track ->
                    TrackRow(track, onClick = { onOpenOnline(track) })
                }
            }
            if (online.failed) {
                item { EmptyState(stringResource(R.string.search_online_failed)) }
            } else if (!loading && online.audius.isEmpty() && online.archive.isEmpty() &&
                online.openverse.isEmpty() && online.ccmixter.isEmpty() &&
                online.audiobooks.isEmpty() && local.isEmpty()
            ) {
                item { EmptyState(stringResource(R.string.search_empty)) }
            }
        }
    }
}
