package com.bootscreen.hidaya.data.hadith

import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

class HadithFormattingTest {

    @Test
    fun `normalizes integer and decimal hadith numbers cleanly`() {
        assertEquals("1", HadithAssetImporter.normalizeHadithNumber(JsonPrimitive(1)))
        assertEquals("256", HadithAssetImporter.normalizeHadithNumber(JsonPrimitive(256.0)))
        assertEquals("123.1", HadithAssetImporter.normalizeHadithNumber(JsonPrimitive(123.1)))
    }

    @Test
    fun `formats scholar grading with fallback`() {
        val grades = listOf(
            HadithApiGrade(name = "Al-Albani", grade = "Hasan Sahih"),
            HadithApiGrade(name = "Shuaib Al Arnaut", grade = "Sahih"),
        )
        assertEquals("Hasan Sahih (Al-Albani)", HadithAssetImporter.formatGrade(grades, "Graded"))
        assertEquals("Sahih", HadithAssetImporter.formatGrade(emptyList(), "Sahih"))
    }
}
