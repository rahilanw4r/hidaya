package com.bootscreen.hidaya.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Dark theme tokens (default)
val DarkBackground = Color(0xFF0F1411)
val DarkSurface = Color(0xFF1A201C)
val DarkSurfaceHigh = Color(0xFF232B26)
val PrimaryGreen = Color(0xFF2E9E6B)
val DeepGreen = Color(0xFF14513A)
val DarkGoldAccent = Color(0xFFE0B861)
val DarkTextPrimary = Color(0xFFF2F5F3)
val DarkTextMuted = Color(0xFF9AA6A0)
val DarkOutline = Color(0xFF2B352F)
val DarkError = Color(0xFFE06C6C)

// Light theme tokens
val LightBackground = Color(0xFFF7F8F5)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceHigh = Color(0xFFEDF1EC)
val LightPrimaryGreen = Color(0xFF1A6B46)
val LightDeepGreen = Color(0xFF14513A)
val LightGoldAccent = Color(0xFF9A6E1B)
val LightTextPrimary = Color(0xFF121915)
val LightTextMuted = Color(0xFF5A6760)
val LightOutline = Color(0xFFD9E1DC)
val LightError = Color(0xFFB94040)

/** Extended semantic colour tokens beyond Material 3 defaults. */
@Immutable
data class IslamicColors(
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val primaryGreen: Color,
    val deepGreen: Color,
    val goldAccent: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val outline: Color,
    val error: Color,
    val isDark: Boolean,
) {
    /** High-contrast selection/highlight container tint that remains legible in both Light & Dark themes. */
    val selectedTint: Color
        get() = deepGreen.copy(alpha = if (isDark) 0.55f else 0.12f)

    /** Accent label/icon color paired safely with [selectedTint] or surface cards in both themes. */
    val selectedAccentText: Color
        get() = if (isDark) goldAccent else primaryGreen

    /** Crisp light text used on dark-green hero cards ([deepGreen] / [primaryGreen]) in both themes. */
    val onHeroPrimary: Color
        get() = Color(0xFFF2F5F3)

    /** Muted light text used on dark-green hero cards in both themes. */
    val onHeroMuted: Color
        get() = Color(0xFFC8D7CE)

    /** Warm gold accent that maintains high contrast on dark-green hero cards in both themes. */
    val onHeroGold: Color
        get() = Color(0xFFE0B861)
}

val DarkIslamicColors = IslamicColors(
    background = DarkBackground,
    surface = DarkSurface,
    surfaceHigh = DarkSurfaceHigh,
    primaryGreen = PrimaryGreen,
    deepGreen = DeepGreen,
    goldAccent = DarkGoldAccent,
    textPrimary = DarkTextPrimary,
    textMuted = DarkTextMuted,
    outline = DarkOutline,
    error = DarkError,
    isDark = true,
)

val LightIslamicColors = IslamicColors(
    background = LightBackground,
    surface = LightSurface,
    surfaceHigh = LightSurfaceHigh,
    primaryGreen = LightPrimaryGreen,
    deepGreen = LightDeepGreen,
    goldAccent = LightGoldAccent,
    textPrimary = LightTextPrimary,
    textMuted = LightTextMuted,
    outline = LightOutline,
    error = LightError,
    isDark = false,
)

val LocalIslamicColors = staticCompositionLocalOf { DarkIslamicColors }
