package com.keyquest.tv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

/** Overscan-safe margins (minimum): 48dp horizontal, 27dp vertical. */
object TvDimens {
    val SafeHorizontal = 48.dp
    val SafeVertical = 27.dp
}

private val KeyQuestColors = darkColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    secondary = Mint,
    onSecondary = Background,
    tertiary = Sunshine,
    onTertiary = Background,
    background = Background,
    onBackground = OnBackground,
    surface = Surface1,
    onSurface = OnBackground,
    surfaceVariant = Surface2,
    onSurfaceVariant = OnSurfaceMuted,
    error = Coral,
    onError = Background,
)

/** Dark-only by design: living-room TVs are bright enough already. */
@Composable
fun KeyQuestTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KeyQuestColors,
        typography = KeyQuestTypography,
        content = content,
    )
}
