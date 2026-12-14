package com.personal.streamhubtv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

object NetflixPalette {
    val Background = Color(0xFF0D0D11)
    val Surface = Color(0xFF16161F)
    val SurfaceElevated = Color(0xFF20202C)
    val Crimson = Color(0xFFE50914)
    val CrimsonDark = Color(0xFFB20710)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB3B3C0)
    val TextMuted = Color(0xFF7A7A8C)
    val FocusBorder = Color(0xFFFFFFFF)
    val RailBackground = Color(0xEE09090D)
}

@OptIn(ExperimentalTvMaterial3Api::class)
private val TvDarkColors = darkColorScheme(
    primary = NetflixPalette.Crimson,
    onPrimary = Color.White,
    secondary = Color(0xFF2B2B38),
    onSecondary = Color.White,
    background = NetflixPalette.Background,
    onBackground = NetflixPalette.TextPrimary,
    surface = NetflixPalette.Surface,
    onSurface = NetflixPalette.TextPrimary,
    surfaceVariant = NetflixPalette.SurfaceElevated,
    onSurfaceVariant = NetflixPalette.TextSecondary
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun StreamHubTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TvDarkColors,
        content = content
    )
}
