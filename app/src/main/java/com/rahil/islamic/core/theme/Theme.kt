package com.rahil.islamic.core.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryGreen,
    onPrimary = DarkBackground,
    primaryContainer = DeepGreen,
    onPrimaryContainer = DarkTextPrimary,
    secondary = DarkGoldAccent,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceHigh,
    onSecondaryContainer = DarkGoldAccent,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = DarkError,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimaryGreen,
    onPrimary = Color.White,
    primaryContainer = LightSurfaceHigh,
    onPrimaryContainer = LightDeepGreen,
    secondary = LightGoldAccent,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceHigh,
    onSecondaryContainer = LightGoldAccent,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextMuted,
    outline = LightOutline,
    outlineVariant = LightOutline,
    error = LightError,
    onError = Color.White,
)

/** Exposes whether the user has disabled or reduced system animations. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * Root theme for Rahil Islamic.
 *
 * Defaults to the calm dark green and gold palette while supporting a matching light palette
 * and respecting the device animator duration scale for reduced motion.
 */
@Composable
fun IslamicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    val islamicColors = if (darkTheme) DarkIslamicColors else LightIslamicColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalIslamicColors provides islamicColors,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IslamicTypography,
            shapes = IslamicShapes,
            content = content,
        )
    }
}

/** Convenience accessor for custom theme colour tokens. */
object IslamicThemeTokens {
    val colors: IslamicColors
        @Composable get() = LocalIslamicColors.current

    val reduceMotion: Boolean
        @Composable get() = LocalReduceMotion.current
}
