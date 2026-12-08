package com.rahil.islamic.data.audio

import com.rahil.islamic.domain.model.ReciterInfo
import java.util.Locale

/**
 * Verified catalog of Quran.com API v4 reciters with country, style, and default MP3 path patterns.
 */
object ReciterCatalog {

    data class CatalogEntry(
        val info: ReciterInfo,
        private val baseUrl: String,
        private val zeroPadSurah: Boolean = false,
    ) {
        fun fallbackUrl(surahId: Int): String {
            val chapterSegment = if (zeroPadSurah) {
                String.format(Locale.US, "%03d", surahId)
            } else {
                surahId.toString()
            }
            return "$baseUrl/$chapterSegment.mp3"
        }
    }

    val ENTRIES: List<CatalogEntry> = listOf(
        CatalogEntry(
            info = ReciterInfo(
                id = 7,
                name = "Mishari Rashid al-Afasy",
                initials = "MA",
                country = "Kuwait",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://download.quranicaudio.com/qdc/mishari_al_afasy/murattal",
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 3,
                name = "Abdur-Rahman as-Sudais",
                initials = "AS",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://download.quranicaudio.com/qdc/abdurrahmaan_as_sudais/murattal",
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 10,
                name = "Sa'ud ash-Shuraym",
                initials = "SS",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://download.quranicaudio.com/qdc/saud_ash-shuraym/murattal",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 4,
                name = "Abu Bakr al-Shatri",
                initials = "BS",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://download.quranicaudio.com/qdc/abu_bakr_shatri/murattal",
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 5,
                name = "Hani ar-Rifai",
                initials = "HR",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://download.quranicaudio.com/qdc/hani_ar_rifai/murattal",
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 2,
                name = "AbdulBaset AbdulSamad",
                initials = "AA",
                country = "Egypt",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://download.quranicaudio.com/qdc/abdul_baset/murattal",
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1,
                name = "AbdulBaset AbdulSamad",
                initials = "AA",
                country = "Egypt",
                style = "Mujawwad",
                isPopular = false,
            ),
            baseUrl = "https://download.quranicaudio.com/qdc/abdul_baset/mujawwad",
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 6,
                name = "Mahmoud Khalil Al-Husary",
                initials = "MH",
                country = "Egypt",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://download.quranicaudio.com/qdc/khalil_al_husary/murattal",
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 12,
                name = "Mahmoud Khalil Al-Husary",
                initials = "MH",
                country = "Egypt",
                style = "Muallim",
                isPopular = false,
            ),
            baseUrl = "https://download.quranicaudio.com/qdc/khalil_al_husary/muallim",
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 9,
                name = "Mohamed Siddiq al-Minshawi",
                initials = "MM",
                country = "Egypt",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://download.quranicaudio.com/qdc/siddiq_minshawi/murattal",
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 8,
                name = "Mohamed Siddiq al-Minshawi",
                initials = "MM",
                country = "Egypt",
                style = "Mujawwad",
                isPopular = false,
            ),
            baseUrl = "https://download.quranicaudio.com/qdc/siddiq_al-minshawi/mujawwad",
            zeroPadSurah = true,
        ),
    )

    fun byId(reciterId: Int): CatalogEntry? = ENTRIES.firstOrNull { it.info.id == reciterId }
}
