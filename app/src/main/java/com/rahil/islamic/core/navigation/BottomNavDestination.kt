package com.rahil.islamic.core.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.rahil.islamic.core.designsystem.icons.IslamicIcons

/**
 * Top-level destinations rendered in the floating bottom navigation pill.
 */
enum class BottomNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME(route = "home", label = "Home", icon = IslamicIcons.Home),
    QURAN(route = "quran", label = "Quran", icon = IslamicIcons.Quran),
    RECITERS(route = "reciters", label = "Reciters", icon = IslamicIcons.Reciters),
    BOOKS(route = "books", label = "Books", icon = IslamicIcons.Books),
    QIBLA(route = "qibla", label = "Qibla", icon = IslamicIcons.Compass),
}

/** Secondary navigation routes outside the 5-tab bottom bar. */
object AppRoutes {
    const val SETTINGS = "settings"
    const val TASBIH = "tasbih"
}
