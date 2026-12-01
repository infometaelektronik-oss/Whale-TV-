package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val TvDarkColorScheme = darkColorScheme(
    primary = TvCyanPrimary,
    onPrimary = TvBackground,
    primaryContainer = TvCardFocused,
    onPrimaryContainer = TvCyanPrimary,
    secondary = TvEmeraldSuccess,
    onSecondary = TvBackground,
    secondaryContainer = TvSurfaceVariant,
    onSecondaryContainer = TvTextPrimary,
    tertiary = TvAmberWarning,
    onTertiary = TvBackground,
    background = TvBackground,
    onBackground = TvTextPrimary,
    surface = TvSurface,
    onSurface = TvTextPrimary,
    surfaceVariant = TvSurfaceVariant,
    onSurfaceVariant = TvTextSecondary,
    error = TvRoseError,
    onError = TvTextPrimary
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Enforce consistent TV high-contrast cyber theme
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TvDarkColorScheme,
        typography = Typography,
        content = content
    )
}
