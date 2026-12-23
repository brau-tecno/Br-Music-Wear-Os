package com.brautecno.brmusic.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicTextField
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.foundation.lazy.items
import com.brautecno.brmusic.R
import com.brautecno.brmusic.data.Folder
import com.brautecno.brmusic.data.Track

@Composable
fun FavoritesScreen(
    tracks: List<Track>,
    onPlay: (Track, List<Track>) -> Unit,
    onBack: () -> Unit,
) {
    BrScreen {
        header(R.string.favorites_title, onBack)
        if (tracks.isEmpty()) {
            item { EmptyState(stringResource(R.string.favorites_empty)) }
        } else {
            items(tracks, key = { it.uri }) { track ->
                TrackRow(track, onClick = { onPlay(track, tracks) })
            }
        }
    }
}

@Composable
fun FoldersScreen(
    folders: List<Folder>,
    onOpenFolder: (String) -> Unit,
    onNewFolder: () -> Unit,
    onBack: () -> Unit,
) {
    BrScreen {
        header(R.string.folders_title, onBack)
        item { BrButton(stringResource(R.string.menu_new_folder), onClick = onNewFolder) }
        if (folders.isEmpty()) {
            item { EmptyState(stringResource(R.string.folders_empty)) }
        } else {
            items(folders, key = { it.name }) { folder ->
                BrCard(onClick = { onOpenFolder(folder.name) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_folder),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(folder.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        Text(
                            folder.tracks.size.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FolderDetailScreen(
    folder: Folder,
    tracks: List<Track>,
    onPlay: (Track, List<Track>) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onDeleteFolder: () -> Unit,
    onBack: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    BrScreen {
        header(folder.name, onBack)
        item { BrButton(stringResource(R.string.folder_delete)) { confirmDelete = true } }
        if (tracks.isEmpty()) {
            item { EmptyState(stringResource(R.string.folder_empty)) }
        } else {
            items(tracks, key = { it.uri }) { track ->
                TrackRow(
                    track = track,
                    onClick = { onPlay(track, tracks) },
                    trailing = {
                        BrIconButton(
                            painterResource(R.drawable.ic_close),
                            stringResource(R.string.folder_remove_track),
                            onClick = { onRemoveTrack(track.uri) },
                        )
                    },
                )
            }
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.folder_delete_confirm, folder.name),
            confirm = stringResource(R.string.common_delete),
            onConfirm = { confirmDelete = false; onDeleteFolder() },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
fun FolderNewScreen(onCreate: (String) -> Unit, onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var focused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    BackHandler(enabled = focused) {
        keyboard?.hide()
        focusManager.clearFocus()
        focused = false
    }
    BrScreen {
        header(R.string.folder_new_title, onBack)
        item {
            BrCard(modifier = Modifier.height(36.dp)) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(32.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        decorationBox = { inner ->
                            if (name.isEmpty()) {
                                Text(
                                    stringResource(R.string.folder_name_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            inner()
                        },
                    )
                }
            }
        }
        item {
            BrButton(
                text = stringResource(R.string.folder_create),
                onClick = { onCreate(name.trim()) },
                enabled = name.isNotBlank(),
            )
        }
    }
}

@Composable
fun DownloadsScreen(
    downloads: List<Track>,
    onPlay: (Track, List<Track>) -> Unit,
    onDelete: (Track) -> Unit,
    onDeleteAll: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<Track?>(null) }
    var confirmAll by remember { mutableStateOf(false) }
    BrScreen {
        header(R.string.downloads_title, onBack)
        if (downloads.isEmpty()) {
            item { EmptyState(stringResource(R.string.downloads_empty)) }
        } else {
            item {
                Text(
                    stringResource(R.string.downloads_total, formatSize(context, downloads.sumOf { it.sizeBytes })),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item { BrButton(stringResource(R.string.downloads_delete_all)) { confirmAll = true } }
            items(downloads, key = { it.uri }) { track ->
                TrackRow(
                    track = track,
                    onClick = { onPlay(track, downloads) },
                    trailing = {
                        BrIconButton(
                            painterResource(R.drawable.ic_delete),
                            stringResource(R.string.cd_delete),
                            onClick = { pendingDelete = track },
                        )
                    },
                )
            }
        }
    }
    pendingDelete?.let { track ->
        ConfirmDialog(
            title = stringResource(R.string.downloads_confirm_one),
            confirm = stringResource(R.string.common_delete),
            onConfirm = { pendingDelete = null; onDelete(track) },
            onDismiss = { pendingDelete = null },
        )
    }
    if (confirmAll) {
        ConfirmDialog(
            title = stringResource(R.string.downloads_confirm_all),
            confirm = stringResource(R.string.common_delete),
            onConfirm = { confirmAll = false; onDeleteAll() },
            onDismiss = { confirmAll = false },
        )
    }
}
