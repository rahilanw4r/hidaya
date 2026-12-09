package com.rahil.islamic.data.audio

import com.rahil.islamic.domain.model.ReciterInfo
import java.util.Locale

/**
 * Verified catalog of Quran.com QDC and international MP3Quran CDN reciters
 * spanning Kuwait, Saudi Arabia, Egypt, United Arab Emirates, Sudan, Morocco, and Yemen.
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
        // Kuwait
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
        // Saudi Arabia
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
                id = 97,
                name = "Yasser Al-Dosari",
                initials = "YD",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://download.quranicaudio.com/quran/yasser_ad-dussary",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1001,
                name = "Maher Al-Muaiqly",
                initials = "MM",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/maher-muaiqly/r3",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1002,
                name = "Saad Al-Ghamdi",
                initials = "SG",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/saad-ghamdi/r1",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1003,
                name = "Ali Al-Hudhaify",
                initials = "AH",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/ali-hudhaifi/r1",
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
        // Egypt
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
                initials = "MS",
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
                initials = "MS",
                country = "Egypt",
                style = "Mujawwad",
                isPopular = false,
            ),
            baseUrl = "https://download.quranicaudio.com/qdc/siddiq_al-minshawi/mujawwad",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1005,
                name = "Mustafa Ismail",
                initials = "MI",
                country = "Egypt",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/mustafa-ismail/r1",
            zeroPadSurah = true,
        ),
        // United Arab Emirates
        CatalogEntry(
            info = ReciterInfo(
                id = 161,
                name = "Khalifah Al Tunaiji",
                initials = "KT",
                country = "United Arab Emirates",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://download.quranicaudio.com/qdc/khalifah_taniji/murattal",
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1004,
                name = "Salah Bukhatir",
                initials = "SB",
                country = "United Arab Emirates",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/salah-bukhatir/r1",
            zeroPadSurah = true,
        ),
        // Sudan
        CatalogEntry(
            info = ReciterInfo(
                id = 1006,
                name = "Noreen Mohammad Siddiq",
                initials = "NS",
                country = "Sudan",
                style = "Ad-Duri",
                isPopular = true,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/noreen-siddiq/r1",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1007,
                name = "Al-Zain Mohammad Ahmad",
                initials = "ZA",
                country = "Sudan",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/zain-ahmad/r1",
            zeroPadSurah = true,
        ),
        // Morocco
        CatalogEntry(
            info = ReciterInfo(
                id = 1008,
                name = "Omar Al-Qazabri",
                initials = "OQ",
                country = "Morocco",
                style = "Warsh",
                isPopular = true,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/omar-kazabri/r1",
            zeroPadSurah = true,
        ),
        // Yemen
        CatalogEntry(
            info = ReciterInfo(
                id = 1009,
                name = "Fares Abbad",
                initials = "FA",
                country = "Yemen",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/fares-abbad/r1",
            zeroPadSurah = true,
        ),
    )

    fun byId(reciterId: Int): CatalogEntry? = ENTRIES.firstOrNull { it.info.id == reciterId }
}
