package com.cartman.scanner.ui.theme

import androidx.compose.ui.graphics.Color

// Matches Figma "Cartman Tokens" (Obsidian mode) 1:1.
object CartmanColors {
    val BgObsidian = Color(0xFF0E1013)
    val BgSurface = Color(0xFF181B21)
    val BgSurfaceAlt = Color(0xFF232730)
    val BgKeyRecessed = Color(0xFF14171C)
    val BorderSubtle = Color(0xFF282C36)
    val WhisperRim = Color(0xFFFFFFFF).copy(alpha = 0.08f)
    val WhisperRimStrong = Color(0xFFFFFFFF).copy(alpha = 0.12f)

    val CardIvory = Color(0xFFF9F7F0)
    val CardIvoryMuted = Color(0xFFECE8DD)
    val CardIvoryBorder = Color(0xFFE2DDD0)

    val AccentTagYellow = Color(0xFFF5C518)
    val SemanticLockGreen = Color(0xFF24C068)
    val SemanticAmberWarn = Color(0xFFF59E0B)
    val SemanticDangerRed = Color(0xFFEF4444)

    val TextOnDark = Color(0xFFF7F7F5)
    val TextOnDarkMuted = Color(0xFF8D93A0)
    val TextOnIvory = Color(0xFF131416)
    val TextOnIvoryMuted = Color(0xFF6C6A64)
}
