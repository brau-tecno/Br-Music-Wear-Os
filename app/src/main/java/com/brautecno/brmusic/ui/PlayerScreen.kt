package com.brautecno.brmusic.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.LinearProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.brautecno.brmusic.R
import com.brautecno.brmusic.data.Folder
import com.brautecno.brmusic.data.SOURCE_ARCHIVE
import com.brautecno.brmusic.data.SOURCE_AUDIUS
import com.brautecno.brmusic.data.SOURCE_CCMIXTER
import com.brautecno.brmusic.data.SOURCE_LIBRIVOX
import com.brautecno.brmusic.data.SOURCE_OPENVERSE
import com.brautecno.brmusic.data.SOURCE_PODCAST
import com.brautecno.brmusic.data.SOURCE_RADIO
import com.brautecno.brmusic.data.SOURCE_YOUTUBE
import com.brautecno.brmusic.data.Track
import com.brautecno.brmusic.playback.PlayerConnection
import kotlinx.coroutines.delay

@Composable
fun sourceLabel(source: String): String = when (source) {
    SOURCE_AUDIUS -> stringResource(R.string.source_audius)
    SOURCE_ARCHIVE -> stringResource(R.string.source_archive)
    SOURCE_OPENVERSE -> stringResource(R.string.source_openverse)
    SOURCE_CCMIXTER -> stringResource(R.string.source_ccmixter)
    SOURCE_LIBRIVOX -> stringResource(R.string.source_librivox)
    SOURCE_RADIO -> stringResource(R.string.source_radio)
    SOURCE_PODCAST -> stringResource(R.string.source_podcast)
    SOURCE_YOUTUBE -> "YouTube"
    else -> ""
}

/** Barras que vibran al ritmo mientras suena algo (la vibración real la hace HapticGenerator). */
@Composable
fun PlayingBars() {
    val transition = rememberInfiniteTransition(label = "bars")
    val pulse by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(380), RepeatMode.Reverse),
        label = "pulse",
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val factor = pulse * (1f - index * 0.2f)
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = (12 * factor).dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
fun PlayerScreen(
    track: Track,
    connection: PlayerConnection,
    isFavorite: Boolean,
    downloadUri: String?,
    folders: List<Folder>,
    savedPosition: Long?,
    onPlayPause: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToFolder: (String) -> Unit,
    onRequestDownload: () -> Unit,
    onDeleteDownload: () -> Unit,
    onSavePosition: (Long) -> Unit,
    onCreateFolder: () -> Unit,
    onBack: () -> Unit,
) {
    var showFolders by remember { mutableStateOf(false) }
    var suggestFolder by remember { mutableStateOf(false) }
    val art = if (track.thumbnail.isNotBlank()) rememberRemoteArt(track.thumbnail) else rememberAlbumArt(track.uri)
    BrScreen {
        header(R.string.player_title, onBack)
        item {
            BrCard(border = BorderStroke(2.dp, LocalBorderColor.current)) {
                if (art != null) {
                    Image(
                        bitmap = art,
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                }
                Text(
                    connection.title.ifBlank { track.title },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    connection.artist.ifBlank { track.artist },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (connection.isPlaying) PlayingBars()
                if (!track.isLocal) {
                    Text(
                        sourceLabel(track.source),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (savedPosition != null && savedPosition > 0) {
                    Text(
                        stringResource(R.string.player_position_saved, formatDuration(savedPosition)),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (connection.durationMs > 0) {
                    var dragging by remember { mutableStateOf(false) }
                    var dragFraction by remember { mutableFloatStateOf(0f) }
                    val fraction = if (dragging) {
                        dragFraction
                    } else {
                        (connection.positionMs.toFloat() / connection.durationMs).coerceIn(0f, 1f)
                    }
                    // Se puede arrastrar la barra para ir adelante o atrás.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .pointerInput(connection.durationMs) {
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        dragging = true
                                        dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                                    },
                                    onDragEnd = {
                                        connection.seekTo((dragFraction * connection.durationMs).toLong())
                                        dragging = false
                                    },
                                    onDragCancel = { dragging = false },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            formatDuration((fraction * connection.durationMs).toLong()),
                            style = MaterialTheme.typography.bodyExtraSmall,
                        )
                        Text(formatDuration(connection.durationMs), style = MaterialTheme.typography.bodyExtraSmall)
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrIconButton(painterResource(R.drawable.ic_prev), stringResource(R.string.cd_previous)) {
                    connection.previous()
                }
                BrIconButton(
                    painterResource(if (connection.isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                    stringResource(if (connection.isPlaying) R.string.cd_pause else R.string.cd_play),
                ) { onPlayPause() }
                BrIconButton(painterResource(R.drawable.ic_next), stringResource(R.string.cd_next)) {
                    connection.next()
                }
            }
        }
        item {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BrIconButton(painterResource(R.drawable.ic_minus), stringResource(R.string.cd_volume_down)) {
                        connection.volume(up = false)
                    }
                    BrIconButton(painterResource(R.drawable.ic_plus), stringResource(R.string.cd_volume_up)) {
                        connection.volume(up = true)
                    }
                }
                connection.volumePercent?.let { percent ->
                    LaunchedEffect(percent) {
                        delay(1500)
                        connection.clearVolumePercent()
                    }
                    Text(
                        "$percent %",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        if (connection.currentUri == null) {
            item { EmptyState(stringResource(R.string.player_nothing)) }
        }
        if (!connection.isPlaying && connection.positionMs > 0) {
            item {
                BrButton(stringResource(R.string.player_save_position)) {
                    onSavePosition(connection.positionMs)
                    suggestFolder = true
                }
            }
        }
        item {
            BrButton(
                text = stringResource(
                    if (isFavorite) R.string.player_fav_remove else R.string.player_fav_add
                ),
                onClick = onToggleFavorite,
            )
        }
        item { BrButton(stringResource(R.string.player_folder_add)) { showFolders = true } }

        when {
            downloadUri != null -> {
                item {
                    Text(
                        stringResource(R.string.player_downloaded),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                item { BrButton(stringResource(R.string.player_download_delete), onClick = onDeleteDownload) }
            }

            !track.isLocal && track.downloadable -> {
                item { BrButton(stringResource(R.string.player_download), onClick = onRequestDownload) }
            }

            !track.isLocal -> {
                item {
                    Text(
                        stringResource(R.string.msg_stream_only),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showFolders) {
        BrDialog(onDismiss = { showFolders = false }) {
            Text(
                stringResource(R.string.folder_picker_title),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            if (folders.isEmpty()) {
                Text(
                    stringResource(R.string.folder_picker_empty),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            } else {
                folders.forEach { folder ->
                    BrButton(folder.name) {
                        onAddToFolder(folder.name)
                        showFolders = false
                    }
                }
            }
            BrButton(stringResource(R.string.common_new_folder)) {
                onCreateFolder()
                showFolders = false
            }
            BrButton(stringResource(R.string.common_cancel)) { showFolders = false }
        }
    }

    if (suggestFolder) {
        BrDialog(onDismiss = { suggestFolder = false }) {
            Text(
                stringResource(R.string.player_save_folder_suggest),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            folders.forEach { folder ->
                BrButton(folder.name) {
                    onAddToFolder(folder.name)
                    suggestFolder = false
                }
            }
            BrButton(stringResource(R.string.menu_new_folder)) {
                suggestFolder = false
                onCreateFolder()
            }
            BrButton(stringResource(R.string.common_cancel)) { suggestFolder = false }
        }
    }
}
