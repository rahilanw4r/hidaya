package com.bootscreen.hidaya.data.audio

import com.bootscreen.hidaya.domain.model.ReciterInfo
import java.util.Locale

/**
 * Verified catalog of Quran.com QDC, Archive.org, and international MP3Quran CDN reciters
 * spanning 17 countries and multiple authentic Qira'at & Riwayat.
 */
object ReciterCatalog {

    data class CatalogEntry(
        val info: ReciterInfo,
        private val baseUrl: String,
        private val zeroPadSurah: Boolean = false,
        private val filePrefix: String = "",
    ) {
        fun fallbackUrl(surahId: Int): String {
            val chapterSegment = if (zeroPadSurah) {
                String.format(Locale.US, "%03d", surahId)
            } else {
                surahId.toString()
            }
            return "$baseUrl/$filePrefix$chapterSegment.mp3"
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
        CatalogEntry(
            info = ReciterInfo(
                id = 1031,
                name = "Wadee Al-Yamani",
                initials = "WY",
                country = "Yemen",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/wadee-yamani/r1",
            zeroPadSurah = true,
        ),
        // Pakistan
        CatalogEntry(
            info = ReciterInfo(
                id = 1023,
                name = "Qari Sohaib Meer Muhammadi",
                initials = "SM",
                country = "Pakistan",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://archive.org/download/QuranSoha57807870780ibMeerMuhammadi002",
            zeroPadSurah = true,
            filePrefix = "Quran_Sohaib_meer_muhammadi_",
        ),
        // India
        CatalogEntry(
            info = ReciterInfo(
                id = 1024,
                name = "Mohammed Osman Khan",
                initials = "OK",
                country = "India",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/muhammad-khan/r1",
            zeroPadSurah = true,
        ),
        // Algeria
        CatalogEntry(
            info = ReciterInfo(
                id = 1022,
                name = "Yassine El Jazairi",
                initials = "YJ",
                country = "Algeria",
                style = "Warsh",
                isPopular = true,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/yassen-jazairi/r1",
            zeroPadSurah = true,
        ),
        // Morocco (additional reciters)
        CatalogEntry(
            info = ReciterInfo(
                id = 1019,
                name = "Aloyoon Al-Koshi",
                initials = "AK",
                country = "Morocco",
                style = "Warsh",
                isPopular = true,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/laayoun-kouchi/r1",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1020,
                name = "Abdelmoujib Benkirane",
                initials = "AB",
                country = "Morocco",
                style = "Warsh",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/abdelmoujib-benkirane/r1",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1021,
                name = "Mustapha Gharbi",
                initials = "MG",
                country = "Morocco",
                style = "Warsh",
                isPopular = false,
            ),
            baseUrl = "https://server15.mp3quran.net/m-gharbi/Rewayat-Warsh-A-n-Nafi",
            zeroPadSurah = true,
        ),
        // Saudi Arabia (additional portraits & renowned reciters)
        CatalogEntry(
            info = ReciterInfo(
                id = 1010,
                name = "Bandar Baleela",
                initials = "BB",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/bandar-baleela/r1",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1011,
                name = "Nasser Al-Qatami",
                initials = "NQ",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/nasser-qatami/r1",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1012,
                name = "Abdullah Al-Juhany",
                initials = "AJ",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/abdullah-juhani/r1",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1013,
                name = "Ali Jaber",
                initials = "AJ",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/ali-jaber/r1",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1014,
                name = "Muhammad Ayyub",
                initials = "MA",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/muhammad-ayyub/r2",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1015,
                name = "Ahmad Al-Ajmi",
                initials = "AA",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/ahmad-ajmi/r1",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1016,
                name = "Idrees Abkr",
                initials = "IA",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/idrees-abkar/r1",
            zeroPadSurah = true,
        ),
        // Egypt (additional portraits & masters)
        CatalogEntry(
            info = ReciterInfo(
                id = 1017,
                name = "Mahmoud Ali Al-Banna",
                initials = "MB",
                country = "Egypt",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/mahmoud-banna/r2",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1018,
                name = "Mohammed Jibreel",
                initials = "MJ",
                country = "Egypt",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/muhammad-jibreel/r1",
            zeroPadSurah = true,
        ),
        // Syria
        CatalogEntry(
            info = ReciterInfo(
                id = 1025,
                name = "Ayman Rushdi Swaid",
                initials = "AS",
                country = "Syria",
                style = "Tajweed",
                isPopular = true,
            ),
            baseUrl = "https://server15.mp3quran.net/a-rushdi/Almusshaf-Al-Mo-lim",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1026,
                name = "Yahya Hawwa",
                initials = "YH",
                country = "Syria",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/yahya-hawwa/r1",
            zeroPadSurah = true,
        ),
        // Iraq
        CatalogEntry(
            info = ReciterInfo(
                id = 1027,
                name = "Raad Mohammad Al-Kurdi",
                initials = "RK",
                country = "Iraq",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/raad-kurdi/r1",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1028,
                name = "Shirzad Taher",
                initials = "ST",
                country = "Iraq",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/shirzad-taher/r1",
            zeroPadSurah = true,
        ),
        // Somalia
        CatalogEntry(
            info = ReciterInfo(
                id = 1029,
                name = "Abdulrasheed Soufi",
                initials = "RS",
                country = "Somalia",
                style = "As-Susi",
                isPopular = true,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/abdulrasheed-sufi/r3",
            zeroPadSurah = true,
        ),
        // Libya
        CatalogEntry(
            info = ReciterInfo(
                id = 1030,
                name = "Addokali Mohammad Al-Alim",
                initials = "DA",
                country = "Libya",
                style = "Qalun",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/dokali-alim/r1",
            zeroPadSurah = true,
        ),
        // Uzbekistan
        CatalogEntry(
            info = ReciterInfo(
                id = 1032,
                name = "Alijon Qori",
                initials = "AQ",
                country = "Uzbekistan",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/alijon-hamdan/r1",
            zeroPadSurah = true,
        ),
        // Mali
        CatalogEntry(
            info = ReciterInfo(
                id = 1033,
                name = "Issa Omar Sanankoua",
                initials = "IS",
                country = "Mali",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/issa-sanankoua/r1",
            zeroPadSurah = true,
        ),
        // Ghana
        CatalogEntry(
            info = ReciterInfo(
                id = 1034,
                name = "Okasha Kameny",
                initials = "OK",
                country = "Ghana",
                style = "Al-Bazzi",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/okasha-kameny/r2",
            zeroPadSurah = true,
        ),
        // Saudi Arabia (Madinah & Makkah Imams)
        CatalogEntry(
            info = ReciterInfo(
                id = 1035,
                name = "Salah Al-Budair",
                initials = "SB",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = true,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/salah-budair/r1",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1036,
                name = "Abdulmohsen Al-Qasim",
                initials = "AQ",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/abdulmohsen-qasim/r1",
            zeroPadSurah = true,
        ),
        CatalogEntry(
            info = ReciterInfo(
                id = 1037,
                name = "Adel Al-Kalbani",
                initials = "AK",
                country = "Saudi Arabia",
                style = "Murattal",
                isPopular = false,
            ),
            baseUrl = "https://cdn.mp3quran.net/audio/adel-kalbani/r1",
            zeroPadSurah = true,
        ),
    )

    fun byId(reciterId: Int): CatalogEntry? = ENTRIES.firstOrNull { it.info.id == reciterId }
}
