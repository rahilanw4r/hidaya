package com.bootscreen.hidaya.data.quran

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QiraatChapterParserTest {

    @Test
    fun `parses valid qiraat chapter array into verse map`() {
        val sample = """
            {
              "chapter": [
                {"chapter": 1, "verse": 1, "text": "بِسْمِ اِ۬للَّهِ"},
                {"chapter": 1, "verse": 4, "text": "مَلِكِ يَوْمِ اِ۬لدِّينِۖ"}
              ]
            }
        """.trimIndent()

        val parsed = QiraatChapterParser.parseChapterVerses(sample)
        assertEquals(2, parsed.size)
        assertEquals("مَلِكِ يَوْمِ اِ۬لدِّينِۖ", parsed[4])
    }

    @Test
    fun `returns empty map for malformed input`() {
        assertTrue(QiraatChapterParser.parseChapterVerses("{}").isEmpty())
        assertTrue(QiraatChapterParser.parseChapterVerses("bad").isEmpty())
    }
}
