package com.bootscreen.hidaya.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class QuranTextParserTest {

    @Test
    fun `strips inline footnote sup tags and normalizes spacing`() {
        val raw = "[All] praise is [due] to Allāh, Lord<sup foot_note=195933>1</sup> of the worlds."
        assertEquals("[All] praise is [due] to Allāh, Lord of the worlds.", QuranTextParser.cleanTranslationText(raw))
    }

    @Test
    fun `parses tajweed spans and drops end verse marker`() {
        val raw = "بِسْمِ <tajweed class=ham_wasl>ٱ</tajweed>للَّهِ <tajweed class=madda_normal>ـٰ</tajweed>نِ <span class=end>١</span>"
        val segments = QuranTextParser.parseTajweedSegments(raw)

        assertEquals(5, segments.size)
        assertEquals(TajweedSegment("بِسْمِ ", TajweedRule.NONE), segments[0])
        assertEquals(TajweedSegment("ٱ", TajweedRule.SILENT), segments[1])
        assertEquals(TajweedSegment("للَّهِ ", TajweedRule.NONE), segments[2])
        assertEquals(TajweedSegment("ـٰ", TajweedRule.MADDAH), segments[3])
        assertEquals(TajweedSegment("نِ", TajweedRule.NONE), segments[4])
    }

    @Test
    fun `formats arabic indic digits for mushaf markers`() {
        assertEquals("٢٥٥", QuranTextParser.toArabicIndicDigits(255))
        assertEquals("١", QuranTextParser.toArabicIndicDigits(1))
    }
}
