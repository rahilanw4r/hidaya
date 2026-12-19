package com.bootscreen.hidaya.core.theme

import androidx.compose.ui.unit.LayoutDirection
import com.bootscreen.hidaya.domain.model.AppLanguage
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationCoverageTest {

    @Test
    fun `bangla language is registered with correct tag label and LTR direction`() {
        assertTrue(AppLanguage.entries.contains(AppLanguage.BANGLA))
        assertEquals("বাংলা", AppLanguage.BANGLA.label)
        assertEquals("bn", AppLanguage.BANGLA.languageTag)
        assertFalse(AppLanguage.BANGLA.isRtl)
        assertEquals(LayoutDirection.Ltr, LocalizationHelper.resolveLayoutDirection(AppLanguage.BANGLA))
        assertEquals("bn", LocalizationHelper.resolveLocale(AppLanguage.BANGLA).language)
    }

    @Test
    fun `rtl languages resolve to LayoutDirection Rtl while ltr languages resolve to Ltr`() {
        listOf(AppLanguage.ARABIC, AppLanguage.URDU, AppLanguage.PERSIAN).forEach { rtlLang ->
            assertTrue("${rtlLang.name} must be RTL", rtlLang.isRtl)
            assertEquals(
                LayoutDirection.Rtl,
                LocalizationHelper.resolveLayoutDirection(rtlLang, systemLocale = Locale.ENGLISH),
            )
        }

        listOf(
            AppLanguage.ENGLISH,
            AppLanguage.BANGLA,
            AppLanguage.TURKISH,
            AppLanguage.INDONESIAN,
        ).forEach { ltrLang ->
            assertFalse("${ltrLang.name} must be LTR", ltrLang.isRtl)
            assertEquals(
                LayoutDirection.Ltr,
                LocalizationHelper.resolveLayoutDirection(ltrLang, systemLocale = Locale.forLanguageTag("ar")),
            )
        }
    }

    @Test
    fun `system language follows startup or current system locale cleanly`() {
        assertEquals(
            LayoutDirection.Rtl,
            LocalizationHelper.resolveLayoutDirection(AppLanguage.SYSTEM, Locale.forLanguageTag("ar")),
        )
        assertEquals(
            LayoutDirection.Ltr,
            LocalizationHelper.resolveLayoutDirection(AppLanguage.SYSTEM, Locale.forLanguageTag("bn")),
        )
        assertEquals(
            "bn",
            LocalizationHelper.resolveLocale(AppLanguage.SYSTEM, Locale.forLanguageTag("bn")).language,
        )
    }
}
