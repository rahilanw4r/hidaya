package com.bootscreen.hidaya.core.theme

import com.bootscreen.hidaya.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsThemeAndUiTest {

    @Test
    fun `dark and light theme tokens provide distinct readable selection tints`() {
        assertTrue(DarkIslamicColors.isDark)
        assertFalse(LightIslamicColors.isDark)

        // Selection container tint in light mode uses a translucent tint (< 0.25 alpha)
        // so dark charcoal primary text remains readable over it.
        assertTrue(LightIslamicColors.selectedTint.alpha < 0.25f)
        assertTrue(DarkIslamicColors.selectedTint.alpha >= 0.5f)
        assertNotEquals(LightIslamicColors.selectedAccentText, DarkIslamicColors.selectedAccentText)
        assertEquals(LightIslamicColors.primaryGreen, LightIslamicColors.selectedAccentText)
        assertEquals(DarkIslamicColors.goldAccent, DarkIslamicColors.selectedAccentText)
    }

    @Test
    fun `all three theme modes are supported cleanly`() {
        assertEquals(
            setOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM),
            ThemeMode.entries.toSet(),
        )
    }
}
