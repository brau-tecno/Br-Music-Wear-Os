package com.brautecno.brmusic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.LocalContentColor
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Typography

// Paleta Br Sport: acento naranja oscuro y bordes cian.
val Orange = Color(0xFFFF6D00)
val OrangeDark = Color(0xFFE65100)
val Cyan = Color(0xFF00E5FF)
val BgTop = Color(0xFF0B1F2A)
val BgBottom = Color(0xFF123E4A)
val TextSecondary = Color(0xFFB0BEC5)

/** Color configurable de los bordes (Ajustes). */
val LocalBorderColor = staticCompositionLocalOf { Cyan }

private val DarkScheme = ColorScheme(
    primary = Orange,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF5C2A00),
    onPrimaryContainer = Color.White,
    secondary = OrangeDark,
    onSecondary = Color.White,
    secondaryContainer = BgBottom,
    onSecondaryContainer = Color.White,
    background = BgTop,
    onBackground = Color.White,
    surfaceContainerLow = BgTop,
    surfaceContainer = BgBottom,
    surfaceContainerHigh = Color(0xFF17505E),
    onSurface = Color.White,
    onSurfaceVariant = TextSecondary,
    outline = Orange,
    outlineVariant = Color(0xFF7A4A22),
    error = Color(0xFFFF6B6B),
    onError = Color.Black,
    errorContainer = Color(0xFF5C1A1A),
    onErrorContainer = Color.White,
)

private val LightScheme = ColorScheme(
    primary = Color(0xFFB34700),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBC8),
    onPrimaryContainer = Color(0xFF3A1600),
    secondary = Color(0xFF7A4A22),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE0CC),
    onSecondaryContainer = Color(0xFF2B1200),
    background = Color(0xFFFDF7F2),
    onBackground = BgTop,
    surfaceContainerLow = Color(0xFFFAEEE4),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF3E2D5),
    onSurface = BgTop,
    onSurfaceVariant = Color(0xFF5C4A3D),
    outline = Color(0xFFB34700),
    outlineVariant = Color(0xFFD8BFA9),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

@Composable
fun BrMusicTheme(theme: String, fontScale: Float, borderColor: Int, buttonColor: Int, content: @Composable () -> Unit) {
    val dark = when (theme) {
        "light" -> false
        "system" -> isSystemInDarkTheme()
        else -> true
    }
    // La escala de letra del usuario multiplica la del sistema para toda la app.
    val density = LocalDensity.current
    val scheme = (if (dark) DarkScheme else LightScheme).copy(primary = Color(buttonColor))
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * fontScale),
        LocalBorderColor provides Color(borderColor),
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography(),
            content = content,
        )
    }
}

@Composable
fun BrBackground(content: @Composable () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (dark) Brush.verticalGradient(listOf(BgTop, BgBottom))
                    else Brush.verticalGradient(listOf(Color(0xFFFDF7F2), Color(0xFFF3E6DA)))
                )
        ) { content() }
    }
}
