package com.personal.streamhubtv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

object NetflixPalette {
    val Background = Color(0xFF060609)
    val Surface = Color(0xFF101016)
    val SurfaceElevated = Color(0xFF191923)
    val Glass = Color(0xB8111118)
    val Hairline = Color(0x26FFFFFF)
    val Crimson = Color(0xFFE50914)
    val CrimsonGlow = Color(0x66E50914)
    val Gold = Color(0xFFF5C518)
    val TextPrimary = Color(0xFFFAFAFC)
    val TextSecondary = Color(0xFFB5B5C2)
    val TextMuted = Color(0xFF707080)
    val FocusBorder = Color(0xFFFFFFFF)
    val RailBackground = Color(0xCC060609)
}

@OptIn(ExperimentalTvMaterial3Api::class)
private val TvDarkColors = darkColorScheme(
    primary = NetflixPalette.Crimson,
    onPrimary = Color.White,
    secondary = NetflixPalette.SurfaceElevated,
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
