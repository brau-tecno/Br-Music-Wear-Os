package com.brautecno.brmusic.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextToggleButton
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import com.brautecno.brmusic.R
import com.brautecno.brmusic.data.ErrorLog
import com.brautecno.brmusic.data.Store

private const val CHANNEL_URL = "https://www.youtube.com/@brau_tecno_sport"

@Composable
fun SettingsScreen(
    theme: String,
    fontScale: Float,
    language: String,
    borderColor: Int,
    buttonColor: Int,
    homeHidden: Set<String>,
    onTheme: (String) -> Unit,
    onFont: (Float) -> Unit,
    onLanguage: (String) -> Unit,
    onBorderColor: (Int) -> Unit,
    onButtonColor: (Int) -> Unit,
    onToggleHome: (String) -> Unit,
    onWarnings: () -> Unit,
    onCredits: () -> Unit,
    onErrorLog: () -> Unit,
    onBack: () -> Unit,
) {
    // Solo una sección abierta a la vez; se pliega al volver a pulsar su botón.
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    BrScreen {
        header(R.string.settings_title, onBack)

        item { SectionToggle(stringResource(R.string.settings_theme), open == "theme") { open = if (open == "theme") null else "theme" } }
        if (open == "theme") {
            item { OptionRow(stringResource(R.string.theme_dark), theme == Store.THEME_DARK) { onTheme(Store.THEME_DARK) } }
            item { OptionRow(stringResource(R.string.theme_light), theme == Store.THEME_LIGHT) { onTheme(Store.THEME_LIGHT) } }
            item { OptionRow(stringResource(R.string.theme_system), theme == Store.THEME_SYSTEM) { onTheme(Store.THEME_SYSTEM) } }
        }

        item { SectionToggle(stringResource(R.string.settings_font), open == "font") { open = if (open == "font") null else "font" } }
        if (open == "font") {
            listOf(
                0.85f to R.string.font_small,
                1f to R.string.font_normal,
                1.2f to R.string.font_large,
                1.4f to R.string.font_huge,
            ).forEach { (scale, label) ->
                item { OptionRow(stringResource(label), fontScale == scale) { onFont(scale) } }
            }
        }

        item { SectionToggle(stringResource(R.string.settings_language), open == "language") { open = if (open == "language") null else "language" } }
        if (open == "language") {
            item { OptionRow(stringResource(R.string.language_system), language == Store.LANGUAGE_SYSTEM) { onLanguage(Store.LANGUAGE_SYSTEM) } }
            item { OptionRow("Español", language == Store.LANGUAGE_ES) { onLanguage(Store.LANGUAGE_ES) } }
            item { OptionRow("English", language == Store.LANGUAGE_EN) { onLanguage(Store.LANGUAGE_EN) } }
            item { OptionRow("Deutsch", language == Store.LANGUAGE_DE) { onLanguage(Store.LANGUAGE_DE) } }
        }

        item { SectionToggle(stringResource(R.string.settings_border_color), open == "border") { open = if (open == "border") null else "border" } }
        if (open == "border") colorOptions(borderColor, onBorderColor)

        item { SectionToggle(stringResource(R.string.settings_button_color), open == "button") { open = if (open == "button") null else "button" } }
        if (open == "button") colorOptions(buttonColor, onButtonColor)

        // Ocultar iconos de Inicio que no se usen (al ocultarse, el resto se recoloca sin huecos).
        item { SectionToggle(stringResource(R.string.settings_home_icons), open == "home") { open = if (open == "home") null else "home" } }
        if (open == "home") {
            // Ajustes no se puede ocultar (siempre visible) y quedan al menos 4 iconos.
            HOME_ENTRIES.filter { it.key != "settings" }.forEach { entry ->
                item {
                    OptionRow(
                        stringResource(entry.label),
                        checked = entry.key !in homeHidden,
                        onSelect = { onToggleHome(entry.key) },
                    )
                }
            }
        }

        item { BrButton(stringResource(R.string.settings_warnings), onClick = onWarnings) }
        item { BrButton(stringResource(R.string.settings_error_log), onClick = onErrorLog) }
        item { BrButton(stringResource(R.string.settings_credits), onClick = onCredits) }
    }
}

/** Botón de sección de Ajustes: abre y cierra sus opciones. */
@Composable
private fun SectionToggle(label: String, expanded: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp).padding(vertical = 2.dp),
        border = BorderStroke(2.dp, LocalBorderColor.current),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
    ) {
        Text(
            if (expanded) "$label ▾" else "$label ▸",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun OptionRow(label: String, checked: Boolean, onSelect: () -> Unit) {
    TextToggleButton(
        checked = checked,
        onCheckedChange = { onSelect() },
        modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp).padding(vertical = 2.dp),
        border = BorderStroke(2.dp, LocalBorderColor.current),
    ) {
        Text(
            label,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Opciones de color (borde o botón) con su muestra y vista previa en el borde. */
private fun TransformingLazyColumnScope.colorOptions(selected: Int, onSelect: (Int) -> Unit) {
    listOf(
        0xFFFF6D00.toInt() to R.string.color_orange,
        0xFF00E5FF.toInt() to R.string.color_cyan,
        0xFFFFFFFF.toInt() to R.string.color_white,
        0xFF69F0AE.toInt() to R.string.color_green,
        0xFFFF4081.toInt() to R.string.color_pink,
    ).forEach { (value, label) ->
        item {
            TextToggleButton(
                checked = selected == value,
                onCheckedChange = { onSelect(value) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp).padding(vertical = 2.dp),
                border = BorderStroke(2.dp, Color(value)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .background(Color(value), CircleShape)
                    )
                    Text(
                        "  " + stringResource(label),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
fun CreditsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    BrScreen {
        header(R.string.credits_title, onBack)
        item {
            BrCard {
                Text(
                    stringResource(R.string.credits_author, CHANNEL_URL),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item { BrButton(stringResource(R.string.credits_open_channel)) { openUrl(context, CHANNEL_URL) } }
        item {
            BrCard {
                Text(
                    stringResource(R.string.credits_collaborate),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            BrCard {
                Text(
                    stringResource(R.string.credits_thanks),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun WarningsScreen(onBack: () -> Unit) {
    BrScreen {
        header(R.string.warnings_title, onBack)
        item {
            BrCard(border = BorderStroke(2.dp, LocalBorderColor.current)) {
                Text(
                    stringResource(R.string.warnings_body),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun ErrorLogScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var log by remember { mutableStateOf(ErrorLog.read(context)) }
    var confirmDelete by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    BrScreen {
        header(R.string.error_log_title, onBack)
        if (log.isEmpty()) {
            item { EmptyState(stringResource(R.string.error_log_empty)) }
        } else {
            item {
                BrButton(stringResource(R.string.error_log_copy)) {
                    copyToClipboard(context, "Br Music", log)
                    message = context.getString(R.string.error_copied)
                }
            }
            item { BrButton(stringResource(R.string.error_log_share)) { shareText(context, log) } }
            item { BrButton(stringResource(R.string.error_log_delete)) { confirmDelete = true } }
            item { BrCard { Text(log, style = MaterialTheme.typography.bodyExtraSmall) } }
        }
        message?.let {
            item {
                Text(
                    it,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.error_log_delete_confirm),
            confirm = stringResource(R.string.common_delete),
            onConfirm = {
                ErrorLog.clear(context)
                log = ""
                confirmDelete = false
                message = context.getString(R.string.error_log_deleted)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    runCatching { context.startActivity(Intent.createChooser(intent, null)) }
}
