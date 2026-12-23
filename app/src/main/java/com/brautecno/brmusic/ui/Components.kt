package com.brautecno.brmusic.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import com.brautecno.brmusic.R
import com.brautecno.brmusic.data.Track

/**
 * Pantalla Wear estándar: scroll vertical con 2 espacios arriba y 3 abajo
 * (16 dp / 24 dp) además del padding del scaffold.
 */
@Composable
fun BrScreen(
    state: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
    content: TransformingLazyColumnScope.() -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        ScreenScaffold(scrollState = state) { padding ->
            TransformingLazyColumn(
                state = state,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = padding.calculateStartPadding(LocalLayoutDirection.current) + 4.dp,
                    end = padding.calculateEndPadding(LocalLayoutDirection.current) + 4.dp,
                    top = padding.calculateTopPadding() + 40.dp,
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = content,
            )
        }
        TimeText(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp),
        )
    }
}

/** Título de pantalla con texto ya resuelto (nombres dinámicos). */
fun TransformingLazyColumnScope.header(text: String, onBack: (() -> Unit)? = null) {
    headerItem(onBack) { Text(text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
}

/** Título de pantalla a partir de un recurso de texto. */
fun TransformingLazyColumnScope.header(@StringRes textRes: Int, onBack: (() -> Unit)? = null) {
    headerItem(onBack) {
        Text(stringResource(textRes), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

private fun TransformingLazyColumnScope.headerItem(onBack: (() -> Unit)?, title: @Composable () -> Unit) {
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (onBack != null) {
                BrIconButton(painterResource(R.drawable.ic_back), stringResource(R.string.common_back)) { onBack() }
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { title() }
        }
    }
}

@Composable
fun BrButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp),
        enabled = enabled,
        border = BorderStroke(2.dp, LocalBorderColor.current),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
    ) {
        Text(text, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun BrIconButton(
    icon: Painter,
    description: String,
    enabled: Boolean = true,
    size: Dp = 40.dp,
    iconSize: Dp = 18.dp,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .border(BorderStroke(2.dp, LocalBorderColor.current), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun BrCard(
    onClick: (() -> Unit)? = null,
    border: BorderStroke = BorderStroke(2.dp, LocalBorderColor.current),
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (onClick != null) {
        Card(
            onClick = onClick,
            border = border,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
        ) { content() }
    } else {
        Card(
            border = border,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
        ) { content() }
    }
}

@Composable
fun TrackRow(
    track: Track,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val art = if (track.thumbnail.isNotBlank()) rememberRemoteArt(track.thumbnail) else rememberAlbumArt(track.uri)
    // Compacta a escala normal; crece lo necesario para no recortar nunca el texto.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val enlarged = density.fontScale > 1.05f
    BrCard(
        onClick = onClick,
        border = BorderStroke(2.dp, LocalBorderColor.current),
        modifier = Modifier.heightIn(min = if (enlarged) 54.dp else 38.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        ) {
            if (art != null) {
                Image(
                    bitmap = art,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp).clip(RoundedCornerShape(5.dp)),
                )
            } else {
                Icon(
                    painterResource(R.drawable.ic_music),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.bodySmall)
                if (track.artist.isNotBlank()) {
                    Text(
                        track.artist,
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            when {
                track.isDownload -> Icon(
                    painterResource(R.drawable.ic_download),
                    contentDescription = stringResource(R.string.player_downloaded),
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )

                !track.isLocal && track.downloadable -> Icon(
                    painterResource(R.drawable.ic_download),
                    contentDescription = stringResource(R.string.cd_download),
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )

                !track.isLocal -> Icon(
                    painterResource(R.drawable.ic_cloud),
                    contentDescription = stringResource(R.string.msg_stream_only),
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            trailing?.invoke()
        }
    }
}

@Composable
fun EmptyState(text: String) {
    BrCard {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Diálogo con tarjeta redondeada y borde de acento, estilo Br Sport. */
@Composable
fun BrDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BrBackground {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    border = BorderStroke(2.dp, LocalBorderColor.current),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    BrDialog(onDismiss) {
        Text(
            title,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleSmall,
        )
        Spacer(Modifier.height(4.dp))
        BrButton(confirm, onClick = onConfirm)
        BrButton(stringResource(R.string.common_cancel), onClick = onDismiss)
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun formatDuration(ms: Long): String = DateUtils.formatElapsedTime((ms / 1000).coerceAtLeast(0))

/** Campo de búsqueda de texto de la app (con teclado y atrás para cerrarlo). */
@Composable
fun BrSearchField(query: String, onQueryChange: (String) -> Unit, hint: String) {
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    BackHandler(enabled = focused) {
        keyboard?.hide()
        focusManager.clearFocus()
    }
    BrCard(modifier = Modifier.height(36.dp)) {
        Box(
            modifier = Modifier.fillMaxWidth().height(32.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
                    .onFocusChanged { focused = it.isFocused },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            hint,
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

fun formatSize(context: Context, bytes: Long): String = Formatter.formatShortFileSize(context, bytes)
