package com.brautecno.brmusic.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.brautecno.brmusic.R
import com.brautecno.brmusic.data.Track
import com.brautecno.brmusic.data.online.Podcasts
import com.brautecno.brmusic.data.online.Radio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Radio en directo: al entrar se listan las 10 más escuchadas; el buscador filtra. */
@Composable
fun RadioScreen(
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
                runCatching { Radio.top() }
            } else {
                delay(600)
                runCatching { Radio.search(query.trim()) }
            }
        }
        results = result.getOrDefault(emptyList())
        failed = result.isFailure
        loading = false
    }
    BrScreen {
        header(R.string.radio_title, onBack)
        item { BrSearchField(query, onQueryChange, stringResource(R.string.radio_hint)) }
        if (loading) item { CircularProgressIndicator() }
        if (failed) item { EmptyState(stringResource(R.string.search_online_failed)) }
        if (query.isBlank() && results.isNotEmpty()) header(R.string.search_top)
        items(results, key = { it.uri }) { track ->
            TrackRow(track, onClick = { onOpen(track) })
        }
    }
}

/** Directorio de podcasts: al entrar, los 10 más escuchados; el buscador filtra. */
@Composable
fun PodcastsScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpen: (Podcasts.Show) -> Unit,
    onBack: () -> Unit,
) {
    var results by remember { mutableStateOf<List<Podcasts.Show>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(query) {
        loading = true
        failed = false
        val result = withContext(Dispatchers.IO) {
            if (query.isBlank()) {
                runCatching { Podcasts.top() }
            } else {
                delay(600)
                runCatching { Podcasts.search(query.trim()) }
            }
        }
        results = result.getOrDefault(emptyList())
        failed = result.isFailure
        loading = false
    }
    BrScreen {
        header(R.string.podcasts_title, onBack)
        item { BrSearchField(query, onQueryChange, stringResource(R.string.podcasts_hint)) }
        if (loading) item { CircularProgressIndicator() }
        if (failed) item { EmptyState(stringResource(R.string.search_online_failed)) }
        if (query.isBlank() && results.isNotEmpty()) header(R.string.search_top)
        items(results, key = { it.feedUrl }) { show ->
            BrCard(onClick = { onOpen(show) }) {
                Column(Modifier.fillMaxWidth()) {
                    Text(show.name, style = MaterialTheme.typography.bodySmall)
                    if (show.author.isNotBlank()) {
                        Text(
                            show.author,
                            style = MaterialTheme.typography.bodyExtraSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** Episodios de un podcast, leídos de su RSS: tocar uno lo reproduce. */
@Composable
fun PodcastEpisodesScreen(
    feedUrl: String,
    name: String,
    art: String,
    onPlay: (Track) -> Unit,
    onBack: () -> Unit,
) {
    var episodes by remember { mutableStateOf<List<Track>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(feedUrl) {
        val result = withContext(Dispatchers.IO) { runCatching { Podcasts.episodes(feedUrl, art) } }
        episodes = result.getOrDefault(emptyList())
        failed = result.isFailure
        loading = false
    }
    BrScreen {
        header(name, onBack)
        if (loading) item { CircularProgressIndicator() }
        if (failed) item { EmptyState(stringResource(R.string.search_online_failed)) }
        if (!loading && !failed && episodes.isEmpty()) item { EmptyState(stringResource(R.string.podcasts_empty)) }
        items(episodes, key = { it.uri }) { track ->
            TrackRow(track, onClick = { onPlay(track) })
        }
    }
}
