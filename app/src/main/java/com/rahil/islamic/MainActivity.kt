package com.rahil.islamic

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rahil.islamic.core.navigation.IslamicAppShell
import com.rahil.islamic.core.theme.IslamicTheme
import dagger.hilt.android.AndroidEntryPoint

/** Single-activity host for the Jetpack Compose UI. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            // Default to the dark green & gold palette per design system until settings override is wired.
            IslamicTheme(darkTheme = true) {
                IslamicAppShell()
            }
        }
    }
}
