package com.example.playlistmaker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = Blue,
    onPrimary = White,
    primaryContainer = LightGrey,
    onPrimaryContainer = Black,
    secondary = Black,
    onSecondary = White,
    secondaryContainer = LightGrey,
    onSecondaryContainer = Black,
    background = White,
    onBackground = Black,
    surface = White,
    onSurface = Black,
    surfaceVariant = LightGrey,
    onSurfaceVariant = Black,
    surfaceTint = Blue,
    outline = Grey,
    error = Red,
    onError = Black,
)

private val DarkColorScheme = darkColorScheme(
    primary = Blue,
    onPrimary = White,
    primaryContainer = LightBlack,
    onPrimaryContainer = White,
    secondary = White,
    onSecondary = Black,
    secondaryContainer = LightBlack,
    onSecondaryContainer = White,
    background = LightBlack,
    onBackground = White,
    surface = LightBlack,
    onSurface = White,
    surfaceVariant = LightBlack,
    onSurfaceVariant = White,
    surfaceTint = Blue,
    outline = Grey,
    error = Red,
    onError = Black,
)

@Composable
fun PlaylistMakerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = PlaylistMakerTypography,
        content = content,
    )
}
