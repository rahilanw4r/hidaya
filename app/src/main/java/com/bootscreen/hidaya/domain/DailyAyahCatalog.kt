package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.DailyAyah
import kotlin.random.Random

/**
 * Curated high-reflection Qur'anic verse catalog (prioritizing Patience, Gratitude, Mercy,
 * Forgiveness, Hope, Faith, Prayer, Good Character, Trust in Allah, and Repentance)
 * paired with full-corpus unrepeated selection and safe text sharing formatting.
 */
object DailyAyahCatalog {

    data class CuratedThemeEntry(
        val ayahKey: String,
        val theme: String,
    )

    val CURATED_ENTRIES: List<CuratedThemeEntry> = listOf(
        // Patience
        CuratedThemeEntry("2:45", "Patience"),
        CuratedThemeEntry("2:153", "Patience"),
        CuratedThemeEntry("2:155", "Patience"),
        CuratedThemeEntry("3:200", "Patience"),
        CuratedThemeEntry("16:127", "Patience"),
        CuratedThemeEntry("39:10", "Patience"),
        CuratedThemeEntry("94:5", "Patience & Hope"),
        CuratedThemeEntry("94:6", "Patience & Hope"),
        CuratedThemeEntry("103:3", "Patience"),
        // Gratitude
        CuratedThemeEntry("2:152", "Gratitude"),
        CuratedThemeEntry("14:7", "Gratitude"),
        CuratedThemeEntry("16:18", "Gratitude"),
        CuratedThemeEntry("27:40", "Gratitude"),
        CuratedThemeEntry("31:12", "Gratitude"),
        CuratedThemeEntry("55:13", "Gratitude"),
        CuratedThemeEntry("93:11", "Gratitude"),
        // Mercy
        CuratedThemeEntry("6:12", "Mercy"),
        CuratedThemeEntry("6:54", "Mercy"),
        CuratedThemeEntry("7:156", "Mercy"),
        CuratedThemeEntry("12:92", "Mercy"),
        CuratedThemeEntry("21:107", "Mercy"),
        CuratedThemeEntry("39:53", "Mercy & Forgiveness"),
        CuratedThemeEntry("42:25", "Mercy"),
        // Forgiveness & Repentance
        CuratedThemeEntry("2:222", "Repentance"),
        CuratedThemeEntry("2:286", "Forgiveness"),
        CuratedThemeEntry("3:135", "Forgiveness"),
        CuratedThemeEntry("4:110", "Forgiveness"),
        CuratedThemeEntry("11:3", "Repentance"),
        CuratedThemeEntry("11:90", "Forgiveness"),
        CuratedThemeEntry("25:70", "Repentance"),
        CuratedThemeEntry("66:8", "Repentance"),
        CuratedThemeEntry("71:10", "Forgiveness"),
        // Hope
        CuratedThemeEntry("2:186", "Hope"),
        CuratedThemeEntry("3:139", "Hope"),
        CuratedThemeEntry("12:87", "Hope"),
        CuratedThemeEntry("15:56", "Hope"),
        CuratedThemeEntry("65:2", "Hope"),
        CuratedThemeEntry("93:5", "Hope"),
        // Faith
        CuratedThemeEntry("2:255", "Faith"),
        CuratedThemeEntry("2:285", "Faith"),
        CuratedThemeEntry("3:8", "Faith"),
        CuratedThemeEntry("13:28", "Faith"),
        CuratedThemeEntry("24:35", "Faith"),
        CuratedThemeEntry("57:4", "Faith"),
        CuratedThemeEntry("59:22", "Faith"),
        // Prayer
        CuratedThemeEntry("1:5", "Prayer"),
        CuratedThemeEntry("11:114", "Prayer"),
        CuratedThemeEntry("14:40", "Prayer"),
        CuratedThemeEntry("20:14", "Prayer"),
        CuratedThemeEntry("29:45", "Prayer"),
        CuratedThemeEntry("40:60", "Prayer"),
        // Good character
        CuratedThemeEntry("2:83", "Good Character"),
        CuratedThemeEntry("3:134", "Good Character"),
        CuratedThemeEntry("16:90", "Good Character"),
        CuratedThemeEntry("17:23", "Good Character"),
        CuratedThemeEntry("25:63", "Good Character"),
        CuratedThemeEntry("31:18", "Good Character"),
        CuratedThemeEntry("41:34", "Good Character"),
        CuratedThemeEntry("49:11", "Good Character"),
        CuratedThemeEntry("49:12", "Good Character"),
        // Trust in Allah
        CuratedThemeEntry("3:159", "Trust in Allah"),
        CuratedThemeEntry("3:173", "Trust in Allah"),
        CuratedThemeEntry("8:2", "Trust in Allah"),
        CuratedThemeEntry("9:51", "Trust in Allah"),
        CuratedThemeEntry("12:64", "Trust in Allah"),
        CuratedThemeEntry("14:12", "Trust in Allah"),
        CuratedThemeEntry("33:3", "Trust in Allah"),
        CuratedThemeEntry("65:3", "Trust in Allah"),
    )

    private val THEME_BY_KEY: Map<String, String> = CURATED_ENTRIES.associate { it.ayahKey to it.theme }

    fun themeForKey(ayahKey: String): String? = THEME_BY_KEY[ayahKey]

    /**
     * Picks an unrepeated Ayah key from [allKeys], prioritizing [CURATED_ENTRIES] (~75% draw rate
     * when unshown curated verses remain) while preserving the entire Qur'an corpus cleanly.
     */
    fun selectNextAyahKey(
        allKeys: List<String>,
        recentHistory: List<String>,
        random: Random = Random.Default,
    ): String? {
        if (allKeys.isEmpty()) return null
        val allSet = allKeys.toHashSet()
        val recentSet = recentHistory.toHashSet()

        val unshownCurated = CURATED_ENTRIES
            .map { it.ayahKey }
            .distinct()
            .filter { it in allSet && it !in recentSet }

        val unshownAll = allKeys.filter { it !in recentSet }

        if (unshownCurated.isNotEmpty() && (unshownAll.isEmpty() || random.nextInt(100) < 75)) {
            return unshownCurated[random.nextInt(unshownCurated.size)]
        }

        if (unshownAll.isNotEmpty()) {
            return unshownAll[random.nextInt(unshownAll.size)]
        }

        // All keys exhausted: pick excluding the most recent single verse so it never repeats back-to-back.
        val lastKey = recentHistory.firstOrNull()
        val fallbackPool = if (allKeys.size > 1 && lastKey != null) {
            allKeys.filter { it != lastKey }
        } else {
            allKeys
        }
        return fallbackPool[random.nextInt(fallbackPool.size)]
    }

    /** Formats a Daily Ayah for sharing cleanly with authentic Arabic, translation, and source reference. */
    fun formatShareText(ayah: DailyAyah): String = buildString {
        appendLine(ayah.textArabic)
        appendLine()
        val primaryText = ayah.localizedTranslation?.takeIf { it.isNotBlank() } ?: ayah.translationEnglish
        val source = ayah.localizedTranslationSource?.takeIf { it.isNotBlank() } ?: "Saheeh International"
        appendLine("\"$primaryText\"")
        if (!ayah.localizedTranslation.isNullOrBlank() && ayah.localizedTranslation != ayah.translationEnglish) {
            appendLine()
            appendLine("\"${ayah.translationEnglish}\" (Saheeh International)")
        }
        appendLine()
        appendLine("— Surah ${ayah.surahNameEnglish} (${ayah.surahId}:${ayah.ayahNumber}) · $source")
        append("Shared from Hidaya")
    }
}
