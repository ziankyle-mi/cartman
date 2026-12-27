package com.cartman.scanner.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ObsidianColorScheme = darkColorScheme(
    primary = CartmanColors.AccentTagYellow,
    onPrimary = CartmanColors.TextOnIvory,
    secondary = CartmanColors.CardIvory,
    onSecondary = CartmanColors.TextOnIvory,
    tertiary = CartmanColors.SemanticLockGreen,
    onTertiary = CartmanColors.TextOnIvory,
    background = CartmanColors.BgObsidian,
    onBackground = CartmanColors.TextOnDark,
    surface = CartmanColors.BgSurface,
    onSurface = CartmanColors.TextOnDark,
    surfaceVariant = CartmanColors.BgSurfaceAlt,
    onSurfaceVariant = CartmanColors.TextOnDarkMuted,
    outline = CartmanColors.BorderSubtle,
    error = CartmanColors.SemanticDangerRed,
    onError = CartmanColors.TextOnDark,
)

@Composable
fun CartmanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ObsidianColorScheme,
        typography = CartmanTypography,
        content = content,
    )
}
