package com.bootscreen.hidaya.data.tools

import com.bootscreen.hidaya.domain.model.FiqhPreference

/** Legal ruling classification for a prayer segment. */
enum class SalahRuling(val label: String) {
    FARD("Fard (Obligatory)"),
    WAJIB("Wajib (Hanafi)"),
    SUNNAH_MUAKKADAH("Sunnah Mu'akkadah"),
    SUNNAH_GHAIR("Sunnah Ghair Mu'akkadah"),
    NAFL("Nafl (Voluntary)"),
}

/** One contiguous prayer unit in a Salah sequence (e.g., "2 Sunnah Mu'akkadah before Fajr"). */
data class RakahSegment(
    val id: String,
    val label: String,
    val rakahs: Int,
    val ruling: SalahRuling,
    val timingNote: String,
)

/** One step inside an interactive Rakah walkthrough. */
data class SalahStep(
    val position: String,
    val instruction: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
)

/** Complete guide definition for one daily, Friday, night, or Eid prayer. */
data class SalahPrayerGuide(
    val id: String,
    val title: String,
    val arabicTitle: String,
    val overview: String,
    val segments: List<RakahSegment>,
    val fiqhNote: String,
    val isOptionalPrayer: Boolean = false,
) {
    val totalRakahs: Int get() = segments.sumOf { it.rakahs }
}

/**
 * Pure, structured Salah & Rakah guide catalog with authentic baseline recitations
 * and respectful Fiqh-aware annotations.
 */
object SalahGuideCatalog {

    val STANDARD_RAKAH_STEPS: List<SalahStep> = listOf(
        SalahStep(
            position = "Niyyah & Takbir (Qiyam)",
            instruction = "Face the Qibla with calm focus, form your intention silently in the heart, raise both hands and say Takbir.",
            arabic = "اللَّهُ أَكْبَرُ",
            transliteration = "Allahu Akbar",
            translation = "Allah is the Greatest",
        ),
        SalahStep(
            position = "Opening (Sana / Istiftah)",
            instruction = "In the first Rakah, recite the opening supplication softly before Surah Al-Fatihah.",
            arabic = "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ وَتَبَارَكَ اسْمُكَ وَتَعَالَىٰ جَدُّكَ وَلَا إِلَٰهَ غَيْرُكَ",
            transliteration = "Subhanaka Allahumma wa bihamdika, wa tabarakasmuka, wa ta'ala jadduka, wa la ilaha ghairuk",
            translation = "Glory be to You, O Allah, and praise. Blessed is Your Name, exalted is Your majesty, and there is no god besides You.",
        ),
        SalahStep(
            position = "Surah Al-Fatihah",
            instruction = "Recite Surah Al-Fatihah in full in every Rakah. In the first two Rakahs, follow it with another Surah or verses.",
            arabic = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ۝ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ۝ الرَّحْمَٰنِ الرَّحِيمِ ۝ مَالِكِ يَوْمِ الدِّينِ ۝ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ۝ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ۝ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ",
            transliteration = "Bismillahir-Rahmanir-Rahim. Al-hamdu lillahi Rabbil-'alamin. Ar-Rahmanir-Rahim. Maliki yawmid-din. Iyyaka na'budu wa iyyaka nasta'in. Ihdinas-siratal-mustaqim. Siratal-ladhina an'amta 'alayhim, ghayril-maghdubi 'alayhim wa lad-dallin.",
            translation = "In the name of Allah, the Entirely Merciful, the Especially Merciful. All praise is due to Allah, Lord of the worlds. The Entirely Merciful, the Especially Merciful. Sovereign of the Day of Recompense. It is You we worship and You we ask for help. Guide us to the straight path — the path of those upon whom You have bestowed favor, not of those who have evoked anger or of those who are astray.",
        ),
        SalahStep(
            position = "Ruku (Bowing)",
            instruction = "Bow calmly with a straight back and hands resting on your knees. Repeat at least 3 times.",
            arabic = "سُبْحَانَ رَبِّيَ الْعَظِيمِ",
            transliteration = "Subhana Rabbiyal-'Azim",
            translation = "Glory be to my Lord, the Most Great",
        ),
        SalahStep(
            position = "Qiyam after Ruku (I'tidal)",
            instruction = "Rise upright while praising Allah, then pause briefly with stillness.",
            arabic = "سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ — رَبَّنَا وَلَكَ الْحَمْدُ",
            transliteration = "Sami'Allahu liman hamidah — Rabbana wa lakal-hamd",
            translation = "Allah hears the one who praises Him — Our Lord, to You belongs all praise",
        ),
        SalahStep(
            position = "Sujood (Prostration)",
            instruction = "Prostrate with forehead, nose, both palms, both knees, and toes grounded. Repeat at least 3 times. Perform two prostrations per Rakah with a brief calm sitting between them.",
            arabic = "سُبْحَانَ رَبِّيَ الْأَعْلَىٰ",
            transliteration = "Subhana Rabbiyal-A'la",
            translation = "Glory be to my Lord, the Most High",
        ),
        SalahStep(
            position = "Sitting between Prostrations (Jalsah)",
            instruction = "Sit briefly between the two prostrations and ask Allah for forgiveness.",
            arabic = "رَبِّ اغْفِرْ لِي",
            transliteration = "Rabbighfir li",
            translation = "My Lord, forgive me",
        ),
        SalahStep(
            position = "Tashahhud (Attahiyyat)",
            instruction = "Recite while sitting after every two Rakahs and in the final sitting.",
            arabic = "التَّحِيَّاتُ لِلَّهِ وَالصَّلَوَاتُ وَالطَّيِّبَاتُ، السَّلَامُ عَلَيْكَ أَيُّهَا النَّبِيُّ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ، السَّلَامُ عَلَيْنَا وَعَلَىٰ عِبَادِ اللَّهِ الصَّالِحِينَ، أَشْهَدُ أَنْ لَا إِلَٰهَ إِلَّا اللَّهُ وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ",
            transliteration = "At-tahiyyatu lillahi was-salawatu wat-tayyibat. As-salamu 'alayka ayyuhan-Nabiyyu wa rahmatullahi wa barakatuh. As-salamu 'alayna wa 'ala 'ibadillahis-salihin. Ash-hadu an la ilaha illallah, wa ash-hadu anna Muhammadan 'abduhu wa rasuluh.",
            translation = "All greetings, prayers, and good deeds are for Allah. Peace be upon you, O Prophet, and the mercy of Allah and His blessings. Peace be upon us and upon the righteous servants of Allah. I bear witness that there is no god but Allah, and I bear witness that Muhammad is His servant and Messenger.",
        ),
        SalahStep(
            position = "Durood Ibrahim (Final Sitting)",
            instruction = "In the final sitting, send peace and blessings upon Prophet Muhammad ﷺ and his family.",
            arabic = "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ وَعَلَىٰ آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَىٰ إِبْرَاهِيمَ وَعَلَىٰ آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ، اللَّهُمَّ بَارِكْ عَلَىٰ مُحَمَّدٍ وَعَلَىٰ آلِ مُحَمَّدٍ كَمَا بَارَكْتَ عَلَىٰ إِبْرَاهِيمَ وَعَلَىٰ آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ",
            transliteration = "Allahumma salli 'ala Muhammadin wa 'ala ali Muhammad, kama sallayta 'ala Ibrahima wa 'ala ali Ibrahim, innaka Hamidun Majid. Allahumma barik 'ala Muhammadin wa 'ala ali Muhammad, kama barakta 'ala Ibrahima wa 'ala ali Ibrahim, innaka Hamidun Majid.",
            translation = "O Allah, send prayers upon Muhammad and upon the family of Muhammad, as You sent prayers upon Ibrahim and upon the family of Ibrahim; indeed, You are Praiseworthy and Glorious. O Allah, bless Muhammad and the family of Muhammad, as You blessed Ibrahim and the family of Ibrahim; indeed, You are Praiseworthy and Glorious.",
        ),
        SalahStep(
            position = "Salam (Closing)",
            instruction = "Turn your face first to the right and then to the left, saying the greeting of peace to conclude the prayer.",
            arabic = "السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ",
            transliteration = "As-salamu 'alaykum wa rahmatullah",
            translation = "Peace and mercy of Allah be upon you",
        ),
    )

    fun guidesFor(fiqh: FiqhPreference): List<SalahPrayerGuide> {
        val handNote = when (fiqh) {
            FiqhPreference.HANAFI -> "Hanafi practice commonly places hands below the navel during Qiyam."
            FiqhPreference.MALIKI -> "Many Malikis leave arms at the sides (Sadl) during Qiyam, while others fold on the chest."
            FiqhPreference.JAFARI -> "In Ja'fari prayer, hands remain at the sides during Qiyam and prostration is performed on natural earth/turbah."
            FiqhPreference.SHAFI -> "Shafi'i practice commonly places hands between the chest and navel, and recites Qunoot in Fajr."
            FiqhPreference.HANBALI -> "Hanbali practice commonly places hands below or above the navel near the chest."
            FiqhPreference.SALAFI_ATHARI -> "Commonly follows placing the right hand over the left on the chest based on narrations attributed to the Prophet ﷺ."
            else -> "Hand placement varies respectfully across scholars; follow your trusted teacher or local masjid."
        }

        val witrSegment = when (fiqh) {
            FiqhPreference.HANAFI -> RakahSegment(
                id = "isha_witr",
                label = "Witr",
                rakahs = 3,
                ruling = SalahRuling.WAJIB,
                timingNote = "Performed as 3 connected Rakahs with Dua Qunoot in the 3rd Rakah (Wajib in Hanafi Fiqh).",
            )
            FiqhPreference.JAFARI -> RakahSegment(
                id = "isha_witr",
                label = "Witr (Night Prayer)",
                rakahs = 1,
                ruling = SalahRuling.NAFL,
                timingNote = "Offered as the concluding odd Rakah of Salat al-Layl.",
            )
            else -> RakahSegment(
                id = "isha_witr",
                label = "Witr",
                rakahs = 3,
                ruling = SalahRuling.SUNNAH_MUAKKADAH,
                timingNote = "Odd-numbered concluding prayer (commonly 1 or 3 Rakahs; often prayed as 2+1 with Salam).",
            )
        }

        return listOf(
            SalahPrayerGuide(
                id = "fajr",
                title = "Fajr",
                arabicTitle = "الفجر",
                overview = "Dawn prayer before sunrise.",
                segments = listOf(
                    RakahSegment("fajr_s1", "Sunnah", 2, SalahRuling.SUNNAH_MUAKKADAH, "Before Fard — strongly emphasized by the Prophet ﷺ."),
                    RakahSegment("fajr_f", "Fard", 2, SalahRuling.FARD, "Obligatory dawn prayer (recited aloud in congregation or individually)."),
                ),
                fiqhNote = handNote + if (fiqh == FiqhPreference.SHAFI) " Qunoot is recited in the second Rakah after Ruku." else "",
            ),
            SalahPrayerGuide(
                id = "dhuhr",
                title = "Dhuhr",
                arabicTitle = "الظهر",
                overview = "Midday prayer after the sun passes its zenith.",
                segments = listOf(
                    RakahSegment("dhuhr_s1", "Sunnah (Before)", 4, SalahRuling.SUNNAH_MUAKKADAH, "Prayed as 2+2 (or 4 in Hanafi practice) before Fard."),
                    RakahSegment("dhuhr_f", "Fard", 4, SalahRuling.FARD, "Obligatory silent midday prayer."),
                    RakahSegment("dhuhr_s2", "Sunnah (After)", 2, SalahRuling.SUNNAH_MUAKKADAH, "2 emphasized Sunnah Rakahs after Fard."),
                ),
                fiqhNote = handNote,
            ),
            SalahPrayerGuide(
                id = "asr",
                title = "Asr",
                arabicTitle = "العصر",
                overview = "Late afternoon prayer before sunset.",
                segments = listOf(
                    RakahSegment("asr_s1", "Sunnah (Optional)", 4, SalahRuling.SUNNAH_GHAIR, "Encouraged voluntary prayer before Fard (2+2 or 4)."),
                    RakahSegment("asr_f", "Fard", 4, SalahRuling.FARD, "Obligatory silent afternoon prayer."),
                ),
                fiqhNote = "$handNote Asr entry time follows your selected Asr calculation method (Standard or Hanafi).",
            ),
            SalahPrayerGuide(
                id = "maghrib",
                title = "Maghrib",
                arabicTitle = "المغرب",
                overview = "Evening prayer immediately after sunset.",
                segments = listOf(
                    RakahSegment("maghrib_f", "Fard", 3, SalahRuling.FARD, "Obligatory evening prayer (first 2 Rakahs recited aloud)."),
                    RakahSegment("maghrib_s2", "Sunnah (After)", 2, SalahRuling.SUNNAH_MUAKKADAH, "2 emphasized Sunnah Rakahs after Fard."),
                ),
                fiqhNote = handNote,
            ),
            SalahPrayerGuide(
                id = "isha",
                title = "Isha",
                arabicTitle = "العشاء",
                overview = "Night prayer after twilight disappears.",
                segments = listOf(
                    RakahSegment("isha_f", "Fard", 4, SalahRuling.FARD, "Obligatory night prayer (first 2 Rakahs recited aloud)."),
                    RakahSegment("isha_s2", "Sunnah (After)", 2, SalahRuling.SUNNAH_MUAKKADAH, "2 emphasized Sunnah Rakahs after Fard."),
                    witrSegment,
                ),
                fiqhNote = handNote,
            ),
            SalahPrayerGuide(
                id = "jummah",
                title = "Jummah (Friday)",
                arabicTitle = "الجمعة",
                overview = "Congregational Friday prayer performed in place of Dhuhr.",
                segments = listOf(
                    RakahSegment("jum_s1", "Sunnah (Before)", 4, SalahRuling.SUNNAH_MUAKKADAH, "Commonly prayed before the Khutbah upon arriving (or 2 Tahiyyat al-Masjid)."),
                    RakahSegment("jum_f", "Fard (Behind Imam)", 2, SalahRuling.FARD, "2 obligatory Rakahs aloud following the two Friday sermons (Khutbah)."),
                    RakahSegment("jum_s2", "Sunnah (After)", 4, SalahRuling.SUNNAH_MUAKKADAH, "Prayed as 4 (2+2) in the masjid or 2 at home, depending on school."),
                ),
                fiqhNote = "On Friday, prepare with Ghusl, clean attire, miswak/oral hygiene, early arrival, abundant Salawat, and reciting Surah Al-Kahf.",
                isOptionalPrayer = false,
            ),
            SalahPrayerGuide(
                id = "tahajjud",
                title = "Tahajjud & Night Prayer",
                arabicTitle = "التهجد",
                overview = "Blessed voluntary prayer during the last third of the night before Fajr.",
                segments = listOf(
                    RakahSegment("tah_1", "Tahajjud (Qiyam)", 2, SalahRuling.NAFL, "Prayed in sets of 2 Rakahs (commonly 2, 4, 8, or more)."),
                    RakahSegment("tah_2", "Witr (if not prayed)", 3, SalahRuling.SUNNAH_MUAKKADAH, "Conclude night prayer with an odd number (1 or 3 Rakahs)."),
                ),
                fiqhNote = "Tahajjud is voluntary (Nafl) and deeply rewarding. Pray quietly with unhurried recitation and heartfelt dua.",
                isOptionalPrayer = true,
            ),
        )
    }
}
