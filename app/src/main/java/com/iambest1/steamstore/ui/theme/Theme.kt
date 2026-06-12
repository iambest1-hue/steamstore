package com.iambest1.steamstore.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SteamDarkColorScheme = darkColorScheme(
    primary = SteamLightBlue,
    onPrimary = SteamDarkNavy,
    secondary = SteamAccentBlue,
    background = SteamDarkBlue,
    onBackground = SteamTextPrimary,
    surface = SteamSurface,
    onSurface = SteamTextPrimary,
    surfaceVariant = SteamMediumBlue,
    onSurfaceVariant = SteamTextSecondary
)

@Composable
fun SteamStoreTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SteamDarkColorScheme,
        typography = SteamTypography,
        content = content
    )
}
