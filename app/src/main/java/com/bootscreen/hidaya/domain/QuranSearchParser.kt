package com.bootscreen.hidaya.domain

/** Parsed user intent from the Quran search bar. */
sealed interface QuranSearchQuery {
    data object Empty : QuranSearchQuery
    data class AyahReference(val surahId: Int, val ayahNumber: Int) : QuranSearchQuery
    data class Juz(val juzNumber: Int) : QuranSearchQuery
    data class Page(val pageNumber: Int) : QuranSearchQuery
    data class Text(val raw: String, val normalizedArabic: String) : QuranSearchQuery
}

/**
 * Parses Quran search inputs (`2:255`, `juz 30`, `page 604`, surah numbers, and text)
 * and normalizes Arabic script for diacritic-insensitive matching.
 */
object QuranSearchParser {

    private val REF_REGEX = Regex("""^\s*(\d{1,3})\s*[:./]\s*(\d{1,3})\s*$""")
    private val JUZ_REGEX = Regex("""^\s*(?:juz|j)\s*(\d{1,2})\s*$""", RegexOption.IGNORE_CASE)
    private val PAGE_REGEX = Regex("""^\s*(?:page|pg|p)\s*(\d{1,3})\s*$""", RegexOption.IGNORE_CASE)
    private val ARABIC_DIACRITICS = Regex("""[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640]""")

    /** Parses [input] into a structured [QuranSearchQuery]. */
    fun parse(input: String): QuranSearchQuery {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return QuranSearchQuery.Empty

        REF_REGEX.matchEntire(trimmed)?.let { match ->
            val surah = match.groupValues[1].toIntOrNull()
            val ayah = match.groupValues[2].toIntOrNull()
            if (surah != null && surah in 1..114 && ayah != null && ayah >= 1) {
                return QuranSearchQuery.AyahReference(surah, ayah)
            }
        }

        JUZ_REGEX.matchEntire(trimmed)?.let { match ->
            val juz = match.groupValues[1].toIntOrNull()
            if (juz != null && juz in 1..30) {
                return QuranSearchQuery.Juz(juz)
            }
        }

        PAGE_REGEX.matchEntire(trimmed)?.let { match ->
            val page = match.groupValues[1].toIntOrNull()
            if (page != null && page in 1..604) {
                return QuranSearchQuery.Page(page)
            }
        }

        return QuranSearchQuery.Text(
            raw = trimmed,
            normalizedArabic = normalizeArabic(trimmed),
        )
    }

    /** Strips Arabic harakat/diacritics and normalizes letter forms for search matching. */
    fun normalizeArabic(text: String): String {
        val stripped = ARABIC_DIACRITICS.replace(text, "")
        val sb = StringBuilder(stripped.length)
        for (ch in stripped) {
            sb.append(
                when (ch) {
                    '\u0671', '\u0623', '\u0625', '\u0622' -> '\u0627' // Alif variants -> Alif
                    '\u0649' -> '\u064A' // Alif maksura -> Ya
                    '\u0629' -> '\u0647' // Ta marbuta -> Ha
                    else -> ch
                },
            )
        }
        return sb.toString().trim()
    }
}
