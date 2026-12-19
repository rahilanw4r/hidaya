package com.bootscreen.hidaya.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranSearchParserTest {

    @Test
    fun `parses colon reference into ayah lookup`() {
        val parsed = QuranSearchParser.parse("2:255")
        assertEquals(QuranSearchQuery.AyahReference(surahId = 2, ayahNumber = 255), parsed)
    }

    @Test
    fun `parses juz and page queries`() {
        assertEquals(QuranSearchQuery.Juz(30), QuranSearchParser.parse("juz 30"))
        assertEquals(QuranSearchQuery.Juz(1), QuranSearchParser.parse("j1"))
        assertEquals(QuranSearchQuery.Page(604), QuranSearchParser.parse("page 604"))
        assertEquals(QuranSearchQuery.Page(42), QuranSearchParser.parse("p 42"))
    }

    @Test
    fun `out of range reference falls back to text query`() {
        val parsed = QuranSearchParser.parse("115:1")
        assertTrue(parsed is QuranSearchQuery.Text)
    }

    @Test
    fun `normalizes arabic diacritics and alif wasla`() {
        val normalized = QuranSearchParser.normalizeArabic("ٱلْحَمْدُ لِلَّهِ")
        assertEquals("الحمد لله", normalized)
    }
}
