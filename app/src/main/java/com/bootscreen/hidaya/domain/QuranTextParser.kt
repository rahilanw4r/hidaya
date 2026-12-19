package com.bootscreen.hidaya.domain

import java.util.Locale

/** Tajweed color categories mapped to calm, readable accent tones in the UI. */
enum class TajweedRule {
    NONE,
    SILENT,
    MADDAH,
    GHUNNAH_IKHFA,
    QALQALAH,
    IQLAB,
}

/** A styled segment inside a Tajweed-annotated Ayah. */
data class TajweedSegment(
    val text: String,
    val rule: TajweedRule,
)

/**
 * Pure Kotlin helpers for cleaning translation footnote markup, parsing Tajweed span tags,
 * and formatting Arabic-Indic digits for Mushaf page markers.
 */
object QuranTextParser {

    private val SUP_TAG_REGEX = Regex("""<sup\b[^>]*>.*?</sup>""", RegexOption.IGNORE_CASE)
    private val ANY_TAG_REGEX = Regex("""<[^>]+>""")
    private val MULTI_SPACE_REGEX = Regex("""\s{2,}""")
    private val END_MARKER_REGEX = Regex("""<span\s+class=end>.*?</span>""", RegexOption.IGNORE_CASE)
    private val TAJWEED_TAG_REGEX = Regex(
        """<tajweed\s+class=([a-zA-Z0-9_]+)>(.*?)</tajweed>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    /** Removes Quran.com inline `<sup foot_note=...>` footnote markers and decodes HTML entities. */
    fun cleanTranslationText(raw: String): String {
        val withoutSups = SUP_TAG_REGEX.replace(raw, "")
        val withoutTags = ANY_TAG_REGEX.replace(withoutSups, "")
        val unescaped = withoutTags
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
        return MULTI_SPACE_REGEX.replace(unescaped, " ").trim()
    }

    /** Parses `text_uthmani_tajweed` HTML markup into ordered [TajweedSegment] runs. */
    fun parseTajweedSegments(rawTajweed: String): List<TajweedSegment> {
        val cleaned = END_MARKER_REGEX.replace(rawTajweed, "").trim()
        val segments = mutableListOf<TajweedSegment>()
        var cursor = 0

        for (match in TAJWEED_TAG_REGEX.findAll(cleaned)) {
            if (match.range.first > cursor) {
                val plain = ANY_TAG_REGEX.replace(cleaned.substring(cursor, match.range.first), "")
                if (plain.isNotEmpty()) {
                    segments.add(TajweedSegment(text = plain, rule = TajweedRule.NONE))
                }
            }
            val className = match.groupValues[1].lowercase(Locale.ROOT)
            val innerText = ANY_TAG_REGEX.replace(match.groupValues[2], "")
            if (innerText.isNotEmpty()) {
                segments.add(TajweedSegment(text = innerText, rule = mapClassToRule(className)))
            }
            cursor = match.range.last + 1
        }

        if (cursor < cleaned.length) {
            val tail = ANY_TAG_REGEX.replace(cleaned.substring(cursor), "")
            if (tail.isNotEmpty()) {
                segments.add(TajweedSegment(text = tail, rule = TajweedRule.NONE))
            }
        }
        return segments
    }

    /** Converts Western digits in [number] to Arabic-Indic digits (`١`, `٢`, `٣`...) for Mushaf markers. */
    fun toArabicIndicDigits(number: Int): String {
        val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return number.toString().map { ch ->
            if (ch in '0'..'9') digits[ch - '0'] else ch
        }.joinToString("")
    }

    private fun mapClassToRule(className: String): TajweedRule = when (className) {
        "ham_wasl", "laam_shamsiyah", "slnt", "idgham_wo_ghunnah" -> TajweedRule.SILENT
        "madda_normal", "madda_permissible", "madda_necessary", "madda_obligatory" -> TajweedRule.MADDAH
        "ghunnah", "ikhafa", "ikhafa_shafawi", "idgham_ghunnah", "idgham_shafawi" -> TajweedRule.GHUNNAH_IKHFA
        "qalqalah" -> TajweedRule.QALQALAH
        "iqlab" -> TajweedRule.IQLAB
        else -> TajweedRule.NONE
    }
}
