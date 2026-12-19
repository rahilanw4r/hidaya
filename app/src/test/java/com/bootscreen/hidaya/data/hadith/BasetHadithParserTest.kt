package com.bootscreen.hidaya.data.hadith

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BasetHadithParserTest {

    @Test
    fun parsesBilingualRiyadAsSalihinWithNarratorAndReferencePreserved() {
        val sampleJson = """
            {
              "id": 13,
              "hadiths": [
                {
                  "id": 41066,
                  "idInBook": 1,
                  "chapterId": 1,
                  "arabic": "إنما الأعمال بالنيات",
                  "english": {
                    "narrator": "'Umar bin Al-Khattab (May Allah be pleased with him) reported:",
                    "text": "Actions are but by intention."
                  }
                }
              ]
            }
        """.trimIndent()

        val entities = BasetHadithParser.parseBookHadiths(
            collectionId = "riyad_assalihin",
            collectionName = "Riyad as-Salihin",
            defaultGrade = "Riyad as-Salihin (Agreed / Sunnah)",
            sourceLabel = "AhmedBaset/hadith-json (ISC)",
            jsonText = sampleJson,
        )

        assertEquals(1, entities.size)
        val item = entities.first()
        assertEquals("riyad_assalihin_1", item.hadithKey)
        assertEquals(1, item.chapterNumber)
        assertEquals("1", item.hadithNumber)
        assertTrue(item.narrator.contains("Umar bin Al-Khattab"))
        assertEquals("Actions are but by intention.", item.textEnglish)
        assertEquals("Riyad as-Salihin · Book 1, Hadith 1", item.referenceText)
        assertEquals("AhmedBaset/hadith-json (ISC)", item.translationSource)
    }
}
