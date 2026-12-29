package com.bootscreen.hidaya.domain

import kotlin.math.min

/** Subject filters for Hidaya Guide offline verified retrieval. */
enum class HidayaGuideCategory(val label: String) {
    ALL("All"),
    SALAH("Salah"),
    QURAN("Quran"),
    DUAS("Duas"),
    FIQH("Fiqh"),
}

/** 5 distinct answer formatting modes supported by [HidayaAiEngine]. */
enum class HidayaResponseMode(val label: String) {
    SIMPLE("Simple"),
    BEGINNER("Beginner"),
    SOURCE("With Source"),
    STEP_BY_STEP("Step-by-Step"),
    REVISION("Quick Review"),
}

/** Verified offline topic record used by [HidayaAiEngine]. */
data class HidayaGuideTopic(
    val id: String,
    val category: HidayaGuideCategory,
    val title: String,
    val keywords: List<String>,
    val arabic: String = "",
    val intro: String,
    val points: List<String>,
    val simpleSummary: String,
    val example: String,
    val source: String,
)

/** Conversation context enabling pronoun & short follow-up resolution (Layer 3). */
data class HidayaConversationContext(
    val lastCategory: HidayaGuideCategory? = null,
    val lastTitle: String? = null,
    val lastIntro: String? = null,
    val lastPoints: List<String> = emptyList(),
    val lastArabic: String = "",
    val lastSource: String? = null,
    val lastExample: String? = null,
    val lastSimpleSummary: String? = null,
)

/** Live autocomplete search hit returned by [HidayaAiEngine.searchTopics]. */
data class HidayaTopicHit(
    val topic: HidayaGuideTopic,
    val score: Int,
)

/** Structured reply returned by [HidayaAiEngine.respond]. */
data class HidayaAiReply(
    val title: String,
    val body: String,
    val category: HidayaGuideCategory? = null,
    val mode: HidayaResponseMode,
    val arabic: String = "",
    val sourceNote: String = "",
    val exampleNote: String = "",
    val isGreeting: Boolean = false,
    val isNoMatch: Boolean = false,
    val quranSurahId: Int? = null,
    val quranAyahNumber: Int? = null,
    val quranSurahName: String? = null,
    val hadithCollectionId: String? = null,
    val hadithChapterNumber: Int? = null,
    val hadithNumber: String? = null,
    val updatedContext: HidayaConversationContext,
)

private data class ConfusablePair(
    val termA: String,
    val termB: String,
    val title: String,
    val explanation: String,
    val rows: List<Pair<String, String>>,
    val source: String,
    val category: HidayaGuideCategory,
)

/**
 * Zero-API-key, offline-first intelligent search & verified Islamic Q&A engine for Hidaya.
 *
 * Uses 6 ordered deterministic layers:
 * 0. Empty / punctuation-only input guard
 * 1. Exact greeting & gratitude intent detection (EN / Arabic / Urdu / Hinglish)
 * 2. Confusable term distinctions, foundational bridge definitions & comparison tables
 * 3. Context-aware follow-up resolution via [HidayaConversationContext]
 * 4. NLP preprocessing, stop-word removal, Levenshtein typo correction & synonym expansion
 * 5. Weighted multi-field retrieval with strict relevance threshold (`score >= 20`)
 * 6. Multi-mode answer formatting (`Simple`, `Beginner`, `With Source`, `Step-by-Step`, `Quick Review`)
 *
 * Honest labeling: all answers come strictly from local `OFFLINE VERIFIED NOTES`.
 */
object HidayaAiEngine {

    const val RELEVANCE_THRESHOLD = 20

    val STARTER_PROMPTS: List<String> = listOf(
        "How many rakahs in Fajr?",
        "Difference between Fard and Wajib",
        "Dua for anxiety and stress",
        "How to perform Wudu",
        "What is Surah Al-Kahf on Friday?",
        "How to calculate Zakat",
    )

    private val GREETING_EXACT = setOf(
        "hi", "hii", "hiii", "hello", "hey", "namaste", "merhaba", "selam", "halo", "salamun",
        "salam", "salaam", "assalamu alaikum", "as salamu alaykum", "as-salamu alaykum",
        "assalam o alaikum", "aoa", "good morning", "good evening", "good afternoon",
        "السلام عليكم", "سلام", "नमस्ते", "হ্যালো", "আসসালামু আলাইকুম", "درود",
    )

    private val THANKS_EXACT = setOf(
        "thanks", "thank you", "thank u", "thx", "shukriya", "dhanyawad", "shukran",
        "jazakallah", "jazakallahu khair", "jazak allah", "barakallahu feek",
        "tesekkurler", "teşekkürler", "terima kasih", "makasih", "mamnun", "ممنون", "شکریہ",
        "شكرا", "ধন্যবাদ", "धन्यवाद",
    )

    private val STOP_WORDS = setOf(
        "a", "an", "the", "is", "are", "was", "were", "in", "on", "of", "to", "for", "and", "or",
        "what", "when", "where", "why", "how", "who", "which", "can", "do", "does", "did",
        "tell", "me", "about", "explain", "define", "please", "give", "show", "i", "my", "we",
        "kya", "hai", "hain", "batao", "samjhao", "mujhe", "ka", "ki", "ke", "mein", "se", "aur",
        "कितनी", "क्या", "है", "हैं", "बताओ", "समझाओ", "का", "की", "के", "में", "और",
        "کیا", "ہے", "ہیں", "بتائیں", "میں", "اور", "کا", "کی", "کے",
        "ما", "هو", "هي", "في", "عن", "من", "كيف", "متى",
        "nedir", "nasil", "nasıl", "kaç", "ve", "ile", "bir",
        "apa", "bagaimana", "berapa", "dan", "di", "ke", "yang",
    )

    private val SYNONYM_MAP: Map<String, List<String>> = mapOf(
        "namaz" to listOf("salah", "prayer"),
        "namaaz" to listOf("salah", "prayer"),
        "salat" to listOf("salah", "prayer"),
        "صلاة" to listOf("salah", "prayer"),
        "نماز" to listOf("salah", "prayer"),
        "नमाज़" to listOf("salah", "prayer"),
        "नमाज" to listOf("salah", "prayer"),
        "নামাজ" to listOf("salah", "prayer"),
        "wazoo" to listOf("wudu", "ablution"),
        "wuzu" to listOf("wudu", "ablution"),
        "وضو" to listOf("wudu", "ablution"),
        "वज़ू" to listOf("wudu", "ablution"),
        "वुजू" to listOf("wudu", "ablution"),
        "abdest" to listOf("wudu", "ablution"),
        "wudhu" to listOf("wudu", "ablution"),
        "roza" to listOf("fasting", "ramadan"),
        "ramzan" to listOf("fasting", "ramadan"),
        "رمضان" to listOf("fasting", "ramadan"),
        "روزہ" to listOf("fasting", "ramadan"),
        "روزه" to listOf("fasting", "ramadan"),
        "oruc" to listOf("fasting", "ramadan"),
        "oruç" to listOf("fasting", "ramadan"),
        "puasa" to listOf("fasting", "ramadan"),
        "रमज़ान" to listOf("fasting", "ramadan"),
        "रोज़ा" to listOf("fasting", "ramadan"),
        "রমজান" to listOf("fasting", "ramadan"),
        "sehri" to listOf("suhoor", "fasting", "ramadan"),
        "iftari" to listOf("iftar", "fasting", "ramadan"),
        "jumma" to listOf("jummah", "friday"),
        "jumah" to listOf("jummah", "friday"),
        "الجمعة" to listOf("jummah", "friday"),
        "جمعہ" to listOf("jummah", "friday"),
        "kalma" to listOf("shahadah", "faith"),
        "stress" to listOf("anxiety", "sukoon", "worry"),
        "pareshani" to listOf("anxiety", "sukoon", "worry"),
        "chinta" to listOf("anxiety", "sukoon", "worry"),
        "चिंता" to listOf("anxiety", "sukoon", "worry"),
        "परेशानी" to listOf("anxiety", "sukoon", "worry"),
        "قلق" to listOf("anxiety", "sukoon", "worry"),
        "پریشانی" to listOf("anxiety", "sukoon", "worry"),
        "depressed" to listOf("anxiety", "sadness", "sukoon"),
        "tension" to listOf("anxiety", "sukoon", "worry"),
        "fear" to listOf("anxiety", "protection", "sukoon"),
        "scared" to listOf("anxiety", "protection", "sukoon"),
        "forgiveness" to listOf("istighfar", "tawbah", "repentance"),
        "maafi" to listOf("istighfar", "tawbah", "repentance"),
        "توبة" to listOf("istighfar", "tawbah", "repentance"),
        "توبہ" to listOf("istighfar", "tawbah", "repentance"),
        "sorry" to listOf("istighfar", "tawbah"),
        "sleep" to listOf("night", "sleeping", "bedtime"),
        "charity" to listOf("zakat", "sadaqah"),
        "zekat" to listOf("zakat"),
        "زكاة" to listOf("zakat"),
        "زکوٰۃ" to listOf("zakat"),
        "ज़कात" to listOf("zakat"),
        "dhikr" to listOf("adhkar", "tasbih", "remembrance"),
        "zikr" to listOf("adhkar", "tasbih", "remembrance"),
        "tasbeeh" to listOf("tasbih", "dhikr"),
        "azan" to listOf("adhan", "call"),
        "aazan" to listOf("adhan", "call"),
        "zuhr" to listOf("dhuhr"),
        "zohar" to listOf("dhuhr"),
        "asar" to listOf("asr"),
        "esha" to listOf("isha"),
        "fajar" to listOf("fajr"),
        "فجر" to listOf("fajr", "prayer"),
        "فज़र" to listOf("fajr", "prayer"),
        "फ़जर" to listOf("fajr", "prayer"),
        "दुआ" to listOf("dua"),
        "دعاء" to listOf("dua"),
        "دعا" to listOf("dua"),
        "subah" to listOf("morning", "fajr"),
        "shaam" to listOf("evening", "maghrib"),
        "qiyam" to listOf("tahajjud", "night"),
        "tahajud" to listOf("tahajjud", "night"),
    )

    private val CONFUSABLE_PAIRS: List<ConfusablePair> = listOf(
        ConfusablePair(
            termA = "fard",
            termB = "wajib",
            title = "Fard vs Wajib",
            explanation = "In Hanafi Fiqh, Fard and Wajib are distinct obligatory levels. In the other three Sunni schools (Shafi'i, Maliki, Hanbali), both terms are generally treated as equivalent.",
            rows = listOf(
                "Fard" to "Established by decisive evidence (e.g., 5 daily prayers, 2 Fard of Fajr). Leaving it invalidates the prayer.",
                "Wajib (Hanafi)" to "Established by strong probabilistic evidence (e.g., Witr prayer, Surah Al-Fatihah in Hanafi Fiqh). Omitting it accidentally requires Sajdah al-Sahw.",
            ),
            source = "Classical Sunni Usul al-Fiqh",
            category = HidayaGuideCategory.FIQH,
        ),
        ConfusablePair(
            termA = "sunnah",
            termB = "nafl",
            title = "Sunnah vs Nafl",
            explanation = "Both are recommended acts beyond Fard, but they differ in emphasis.",
            rows = listOf(
                "Sunnah (Mu'akkadah)" to "Regularly practiced by the Prophet ﷺ (e.g., 2 Sunnah before Fajr). Consistently leaving it is discouraged.",
                "Nafl (Voluntary)" to "Optional extra worship rewarded generously when performed (e.g., Tahajjud, Duha, extra 2 Rakahs).",
            ),
            source = "Sahih al-Bukhari & Sahih Muslim",
            category = HidayaGuideCategory.SALAH,
        ),
        ConfusablePair(
            termA = "zakat",
            termB = "sadaqah",
            title = "Zakat vs Sadaqah",
            explanation = "Both are acts of charity, but Zakat is an obligatory pillar while Sadaqah is voluntary.",
            rows = listOf(
                "Zakat" to "Obligatory 2.5% annual charity on eligible wealth held above Nisab for one lunar year (Hawl).",
                "Sadaqah" to "Any voluntary act of giving or kindness — money, food, or even a smile — at any time and amount.",
            ),
            source = "Quran 9:60; Sahih Muslim 1076",
            category = HidayaGuideCategory.FIQH,
        ),
        ConfusablePair(
            termA = "adhan",
            termB = "iqamah",
            title = "Adhan vs Iqamah",
            explanation = "Both announce Salah, but at different moments.",
            rows = listOf(
                "Adhan" to "The outer call announcing that the prayer time has entered.",
                "Iqamah" to "The shorter call inside the masjid signaling that the congregational prayer is starting immediately.",
            ),
            source = "Sahih al-Bukhari 604–606",
            category = HidayaGuideCategory.SALAH,
        ),
        ConfusablePair(
            termA = "wudu",
            termB = "ghusl",
            title = "Wudu vs Ghusl",
            explanation = "Both establish ritual purity (Taharah) for prayer, depending on the state.",
            rows = listOf(
                "Wudu (Minor ablution)" to "Washing face, arms, wiping head, and washing feet. Required after minor nullifiers before Salah.",
                "Ghusl (Major bath)" to "Washing the entire body including rinsing mouth and nose. Required after major ritual impurity and Sunnah before Jummah.",
            ),
            source = "Quran 5:6",
            category = HidayaGuideCategory.FIQH,
        ),
        ConfusablePair(
            termA = "qibla",
            termB = "kaaba",
            title = "Qibla vs Kaaba",
            explanation = "Closely related terms referring to the direction and the sacred building.",
            rows = listOf(
                "Kaaba" to "The cubic sacred sanctuary inside Masjid al-Haram in Makkah, built by Ibrahim and Isma'il (AS).",
                "Qibla" to "The direction from anywhere on Earth facing toward the Kaaba during Salah.",
            ),
            source = "Quran 2:144",
            category = HidayaGuideCategory.FIQH,
        ),
        ConfusablePair(
            termA = "quran",
            termB = "hadith",
            title = "Quran vs Hadith",
            explanation = "The two primary foundational sources of Islam.",
            rows = listOf(
                "Quran" to "The literal revealed Word of Allah sent down to Prophet Muhammad ﷺ, preserved verbatim in Arabic.",
                "Hadith" to "Recorded sayings, actions, and tacit approvals of Prophet Muhammad ﷺ compiled by scholars (e.g., Bukhari, Muslim).",
            ),
            source = "Foundations of Islamic Sciences",
            category = HidayaGuideCategory.QURAN,
        ),
    )

    val TOPICS: List<HidayaGuideTopic> = listOf(
        HidayaGuideTopic(
            id = "fajr",
            category = HidayaGuideCategory.SALAH,
            title = "Fajr Prayer",
            keywords = listOf("fajr", "dawn", "morning", "rakah", "rakahs", "sunnah", "fard", "sunrise"),
            arabic = "صَلَاةُ الْفَجْرِ",
            intro = "Fajr is the dawn obligatory prayer performed between true dawn and sunrise.",
            points = listOf(
                "Total Rakahs: 4 (2 Sunnah Mu'akkadah followed by 2 Fard).",
                "The 2 Sunnah before Fajr are the most emphasized Sunnah prayer of the day.",
                "In congregation (or individually when praying aloud), Al-Fatihah and a Surah are recited aloud in the 2 Fard Rakahs.",
                "Fajr time ends strictly as soon as sunrise begins.",
            ),
            simpleSummary = "Fajr is the early morning prayer before the sun comes up. It has 2 gentle Sunnah Rakahs first, then 2 required Fard Rakahs.",
            example = "Wake up before sunrise, perform Wudu, pray 2 Sunnah Rakahs, then 2 Fard Rakahs.",
            source = "Sahih Muslim 725; Sahih al-Bukhari 579",
        ),
        HidayaGuideTopic(
            id = "dhuhr",
            category = HidayaGuideCategory.SALAH,
            title = "Dhuhr Prayer",
            keywords = listOf("dhuhr", "zuhr", "midday", "noon", "afternoon", "rakah", "rakahs"),
            arabic = "صَلَاةُ الظُّهْرِ",
            intro = "Dhuhr is the midday prayer beginning after the sun passes its highest point (zenith).",
            points = listOf(
                "Standard breakdown: 4 Sunnah (before) + 4 Fard + 2 Sunnah (after) = 10 Rakahs.",
                "Recitation in all 4 Fard Rakahs is silent (Sirri).",
                "Dhuhr time continues until Asr enters (1x shadow length in Standard, 2x in Hanafi).",
                "On Fridays, Jummah prayer replaces Dhuhr in congregation.",
            ),
            simpleSummary = "Dhuhr is the noon prayer performed quietly after the sun moves past straight overhead.",
            example = "Check your Home timetable for Dhuhr start and your mosque's Jama'ah time.",
            source = "Sahih al-Bukhari 541; Sahih Muslim 728",
        ),
        HidayaGuideTopic(
            id = "asr",
            category = HidayaGuideCategory.SALAH,
            title = "Asr Prayer",
            keywords = listOf("asr", "afternoon", "hanafi", "shafi", "shadow", "rakah", "rakahs"),
            arabic = "صَلَاةُ الْعَصْرِ",
            intro = "Asr is the late afternoon obligatory prayer continuing until just before sunset.",
            points = listOf(
                "4 Fard Rakahs (with an optional 4 Sunnah Ghair Mu'akkadah before Fard).",
                "All 4 Fard Rakahs are recited silently.",
                "Start time depends on your Madhhab: Standard (1x object shadow) or Hanafi (2x object shadow).",
                "Change your Madhhab directly from the Home greeting dropdown to recalculate Asr immediately.",
            ),
            simpleSummary = "Asr is the afternoon prayer with 4 required silent Rakahs before sunset.",
            example = "In Hanafi calculation, Asr starts noticeably later than in Shafi'i/Maliki/Hanbali calculation.",
            source = "Sahih al-Bukhari 552; Quran 2:238",
        ),
        HidayaGuideTopic(
            id = "maghrib",
            category = HidayaGuideCategory.SALAH,
            title = "Maghrib Prayer",
            keywords = listOf("maghrib", "sunset", "evening", "iftar", "rakah", "rakahs"),
            arabic = "صَلَاةُ الْمَغْرِبِ",
            intro = "Maghrib is the evening prayer beginning immediately after sunset.",
            points = listOf(
                "3 Fard Rakahs followed by 2 Sunnah Mu'akkadah = 5 Rakahs.",
                "The first 2 Fard Rakahs are recited aloud; the 3rd Rakah is recited silently.",
                "Sit for Tashahhud after the 2nd Rakah and again in the final 3rd Rakah.",
                "During Ramadan, Maghrib marks the exact time to break the fast (Iftar).",
            ),
            simpleSummary = "Maghrib begins right when the sun sets. Pray 3 required Rakahs, then 2 Sunnah Rakahs.",
            example = "In congregation, the Imam recites aloud in the first two Rakahs and silently in the third.",
            source = "Sahih al-Bukhari 559; Sahih Muslim 612",
        ),
        HidayaGuideTopic(
            id = "isha",
            category = HidayaGuideCategory.SALAH,
            title = "Isha & Witr Prayer",
            keywords = listOf("isha", "night", "witr", "qunoot", "rakah", "rakahs"),
            arabic = "صَلَاةُ الْعِشَاءِ وَالْوِتْرُ",
            intro = "Isha is the night obligatory prayer after dusk disappears, concluded with the odd-numbered Witr prayer.",
            points = listOf(
                "4 Fard Rakahs + 2 Sunnah Mu'akkadah + Witr (3 Rakahs Wajib in Hanafi; 1 or 3 Sunnah in other schools).",
                "The first 2 Fard Rakahs are recited aloud; the last 2 are silent.",
                "Dua Qunoot is recited in Witr (in the 3rd Rakah before Ruku in Hanafi practice).",
                "Isha's preferred time lasts until Islamic midnight, though it remains valid until Fajr.",
            ),
            simpleSummary = "Isha is the night prayer (4 required + 2 Sunnah), finished with Witr before sleeping or before Fajr.",
            example = "If you wake up for Tahajjud regularly, you may delay Witr to be your very last prayer of the night.",
            source = "Sahih al-Bukhari 569; Sahih Muslim 749",
        ),
        HidayaGuideTopic(
            id = "jummah",
            category = HidayaGuideCategory.SALAH,
            title = "Jummah (Friday) Prayer",
            keywords = listOf("jummah", "friday", "khutbah", "kahf", "salawat", "congregation"),
            arabic = "صَلَاةُ الْجُمُعَةِ",
            intro = "Jummah is the blessed congregational Friday prayer offered in place of Dhuhr.",
            points = listOf(
                "Consists of two short sermons (Khutbah) followed by 2 obligatory Fard Rakahs aloud behind the Imam.",
                "Listen attentively and avoid talking during the Khutbah.",
                "Recommended Friday Sunnahs: Ghusl, clean attire, perfume, early arrival, abundant Salawat, and reciting Surah Al-Kahf.",
                "Hidaya automatically highlights Jummah inside Salah Guide on Fridays.",
            ),
            simpleSummary = "On Friday afternoon, Jummah replaces Dhuhr with a sermon and 2 group prayer Rakahs.",
            example = "Arrive early, read Surah Al-Kahf, and send blessings upon the Prophet ﷺ throughout Friday.",
            source = "Quran 62:9; Sahih al-Bukhari 877",
        ),
        HidayaGuideTopic(
            id = "tahajjud",
            category = HidayaGuideCategory.SALAH,
            title = "Tahajjud (Night Prayer)",
            keywords = listOf("tahajjud", "qiyam", "night", "last third", "voluntary", "nafl"),
            arabic = "صَلَاةُ التَّهَجُّدِ",
            intro = "Tahajjud is a deeply rewarding voluntary prayer performed after Isha, especially during the last third of the night before Fajr.",
            points = listOf(
                "Prayed in calm sets of 2 Rakahs (2, 4, 8, or more).",
                "The last third of the night begins two-thirds of the way from Maghrib to next Fajr.",
                "Hidaya's Night Prayer widget and Salah Guide calculate your local last-third window automatically.",
                "Conclude with Witr if you have not already prayed Witr after Isha.",
            ),
            simpleSummary = "Tahajjud is a peaceful extra night prayer before Fajr — one of the best times for sincere dua.",
            example = "Even 2 quiet Rakahs before Suhoor or Fajr count as Tahajjud.",
            source = "Quran 17:79; Sahih al-Bukhari 1145",
        ),
        HidayaGuideTopic(
            id = "wudu",
            category = HidayaGuideCategory.SALAH,
            title = "How to Perform Wudu",
            keywords = listOf("wudu", "ablution", "wash", "purification", "taharah", "steps"),
            arabic = "الْوُضُوءُ",
            intro = "Wudu is the ritual ablution that prepares a believer for Salah and touching the Mushaf.",
            points = listOf(
                "Begin with intention in the heart and say Bismillah.",
                "Wash both hands up to the wrists (3×), rinse the mouth (3×), and sniff/rinse the nose (3×).",
                "Wash the entire face (3×), then both arms including elbows starting with the right (3×).",
                "Wipe the head once (Masah) and ears, then wash both feet up to the ankles starting with the right (3×).",
            ),
            simpleSummary = "Wudu cleanses your face, arms, head, and feet in order before standing for prayer.",
            example = "Avoid wasting water — the Prophet ﷺ performed Wudu with very little water.",
            source = "Quran 5:6; Sahih al-Bukhari 159",
        ),
        HidayaGuideTopic(
            id = "surah_fatihah",
            category = HidayaGuideCategory.QURAN,
            title = "Surah Al-Fatihah",
            keywords = listOf("fatihah", "fatiha", "opener", "quran", "surah", "1"),
            arabic = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ۝ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
            intro = "Surah Al-Fatihah (Chapter 1, 7 verses) is the Opening of the Quran and an essential pillar recited in every Rakah of Salah.",
            points = listOf(
                "Known as Umm al-Kitab (Mother of the Book) and As-Sab' al-Mathani (Seven Oft-Repeated Verses).",
                "Combines praise of Allah, mercy, sovereignty, worship, and the core dua for guidance to the straight path.",
                "You can read and listen to Surah Al-Fatihah in Ayah, Book, or Mushaf mode inside Hidaya's Quran tab.",
            ),
            simpleSummary = "Al-Fatihah is the very first chapter of the Quran and is recited in every unit of daily prayer.",
            example = "Say 'Ameen' gently after reciting 'walad-dallin'.",
            source = "Quran 1:1–7; Sahih al-Bukhari 756",
        ),
        HidayaGuideTopic(
            id = "ayatul_kursi",
            category = HidayaGuideCategory.QURAN,
            title = "Ayatul Kursi (2:255)",
            keywords = listOf("ayatul kursi", "kursi", "2:255", "baqarah", "throne", "protection"),
            arabic = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ",
            intro = "Ayatul Kursi (Surah Al-Baqarah, 2:255) is described by the Prophet ﷺ as the greatest verse in the Quran.",
            points = listOf(
                "Affirms Allah's absolute oneness, eternal life, self-sustaining power, and complete knowledge.",
                "Sunnah times to recite: after every obligatory prayer, in morning/evening Adhkar, and before sleeping.",
                "Available with full Arabic, transliteration, and translation inside Hidaya's Adhkar & Duas screen.",
            ),
            simpleSummary = "Ayatul Kursi is the most powerful verse in the Quran, commonly recited for protection after prayer and before sleep.",
            example = "Recite it once after each of the 5 Fard prayers.",
            source = "Quran 2:255; Sahih Muslim 810",
        ),
        HidayaGuideTopic(
            id = "surah_kahf",
            category = HidayaGuideCategory.QURAN,
            title = "Surah Al-Kahf on Friday",
            keywords = listOf("kahf", "friday", "jummah", "surah", "18", "light"),
            arabic = "سُورَةُ الْكَهْفِ",
            intro = "Surah Al-Kahf (Chapter 18) is highly recommended to recite on Fridays (from Maghrib Thursday until Maghrib Friday).",
            points = listOf(
                "Contains four inspiring stories highlighting faith, wealth, knowledge, and power.",
                "Memorizing its first 10 verses offers protection from the trial of Dajjal (Sahih Muslim 809).",
                "Enable the Friday Surah Al-Kahf reminder under Settings → Notifications.",
            ),
            simpleSummary = "Reading Surah Al-Kahf on Fridays is a blessed Sunnah that brings spiritual light through the week.",
            example = "If busy on Friday morning, you can read it anytime from Thursday night until Friday sunset.",
            source = "Sahih Muslim 809; Sunan al-Kubra (al-Bayhaqi)",
        ),
        HidayaGuideTopic(
            id = "dua_anxiety",
            category = HidayaGuideCategory.DUAS,
            title = "Dua for Anxiety & Worry",
            keywords = listOf("anxiety", "worry", "stress", "sadness", "sukoon", "peace", "depression", "grief"),
            arabic = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ",
            intro = "Authentic Prophetic supplication seeking refuge in Allah from anxiety, grief, helplessness, laziness, and heavy debt.",
            points = listOf(
                "Transliteration: Allahumma inni a'udhu bika minal-hammi wal-hazan, wa a'udhu bika minal-'ajzi wal-kasal, wa a'udhu bika minal-jubni wal-bukhl, wa a'udhu bika min ghalabatid-dayni wa qahrir-rijal.",
                "Meaning: O Allah, I seek refuge in You from anxiety and grief, inability and laziness, cowardice and miserliness, and being overwhelmed by debt and overpowering people.",
                "Open Hidaya's Sukoon quick action for more emotion-based Quran & Sunnah supplications.",
            ),
            simpleSummary = "When feeling worried or overwhelmed, turn to Allah with this short authentic dua and calm remembrance.",
            example = "Pair it with slow breathing and Astaghfirullah or Hasbunallahu wa ni'mal-Wakeel.",
            source = "Sahih al-Bukhari 6369",
        ),
        HidayaGuideTopic(
            id = "morning_evening_adhkar",
            category = HidayaGuideCategory.DUAS,
            title = "Morning & Evening Adhkar",
            keywords = listOf("morning", "evening", "adhkar", "azkar", "duas", "protection", "daily"),
            arabic = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ",
            intro = "Daily remembrances taught by the Prophet ﷺ to guard the heart, seek gratitude, and begin and end the day in peace.",
            points = listOf(
                "Morning Adhkar are best recited between Fajr and sunrise (or through the morning).",
                "Evening Adhkar are best recited between Asr and sunset (or early evening).",
                "Key items include Ayatul Kursi, the three Quls (3×), Sayyid al-Istighfar, and SubhanAllah wa bihamdihi.",
                "Hidaya's Smart Daily Dhikr card on Home automatically switches based on your local time.",
            ),
            simpleSummary = "Short daily morning and evening duas protect your heart and keep you mindful of Allah.",
            example = "Start small with Ayatul Kursi and the three Quls after Fajr and Maghrib.",
            source = "Sahih Muslim 2723; Hisn al-Muslim",
        ),
        HidayaGuideTopic(
            id = "istighfar",
            category = HidayaGuideCategory.DUAS,
            title = "Istighfar (Seeking Forgiveness)",
            keywords = listOf("istighfar", "forgiveness", "tawbah", "repentance", "astaghfirullah", "sin"),
            arabic = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ",
            intro = "Istighfar is humbly asking Allah for forgiveness and turning back to Him in sincere repentance (Tawbah).",
            points = listOf(
                "Simple phrase: Astaghfirullah (I seek forgiveness from Allah).",
                "Sayyid al-Istighfar (Master Supplication for Forgiveness) is recited morning and evening.",
                "Conditions of sincere Tawbah: stop the mistake, feel regret, and firmly resolve not to return.",
            ),
            simpleSummary = "Allah's mercy is vast — saying Astaghfirullah sincerely brings peace and wipes away mistakes.",
            example = "Say Astaghfirullah 3 times immediately after finishing every obligatory prayer.",
            source = "Quran 39:53; Sahih al-Bukhari 6306",
        ),
        HidayaGuideTopic(
            id = "dua_sleep",
            category = HidayaGuideCategory.DUAS,
            title = "Dua Before Sleeping",
            keywords = listOf("sleep", "sleeping", "bedtime", "night", "rest"),
            arabic = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            intro = "A short Prophetic remembrance recited right before going to sleep.",
            points = listOf(
                "Meaning: In Your name, O Allah, I die and I live.",
                "Sunnah bedtime routine: dust the bed, sleep on your right side, recite Ayatul Kursi, and blow gently after reciting the three Quls (3×).",
                "Upon waking, recite: Alhamdulillahil-ladhi ahyana ba'da ma amatana wa ilayhin-nushur.",
            ),
            simpleSummary = "Say 'Bismika Allahumma amutu wa ahya' when lying down to sleep for calm protection.",
            example = "Use Hidaya's Tasbih before sleep for SubhanAllah (33), Alhamdulillah (33), and Allahu Akbar (34).",
            source = "Sahih al-Bukhari 6324",
        ),
        HidayaGuideTopic(
            id = "zakat",
            category = HidayaGuideCategory.FIQH,
            title = "Zakat Calculation",
            keywords = listOf("zakat", "nisab", "gold", "silver", "charity", "2.5", "wealth", "hawl"),
            arabic = "الزَّكَاةُ",
            intro = "Zakat is the obligatory annual charity of 2.5% on qualifying net wealth held above the Nisab threshold for one full lunar year.",
            points = listOf(
                "Nisab thresholds: 87.48g of gold (or 612.36g of silver in Hanafi practice).",
                "Rate: 2.5% of total zakatable assets (cash, bank savings, gold/silver, trade goods, investments) minus immediate debts.",
                "Use Hidaya's built-in Zakat calculator under Tools for live currency conversion.",
            ),
            simpleSummary = "If your spare savings stay above the Nisab threshold for a lunar year, give 2.5% to eligible recipients.",
            example = "For ₹1,00,000 eligible savings above Nisab, Zakat is ₹2,500.",
            source = "Quran 9:60; Sahih al-Bukhari 1454",
        ),
        HidayaGuideTopic(
            id = "ramadan_fasting",
            category = HidayaGuideCategory.FIQH,
            title = "Ramadan & Fasting",
            keywords = listOf("ramadan", "fasting", "sawm", "suhoor", "iftar", "sehri", "roza"),
            arabic = "الصِّيَامُ وَرَمَضَانُ",
            intro = "Fasting (Sawm) during the ninth lunar month of Ramadan is one of the Five Pillars of Islam.",
            points = listOf(
                "Abstain from food, drink, and marital relations from Fajr (Suhoor cutoff) until Maghrib (Iftar at sunset).",
                "Suhoor (pre-dawn meal) is a blessed Sunnah, and breaking the fast promptly at sunset is recommended.",
                "Check Hidaya's Hijri Calendar & Ramadan Timetable tool for daily local Sehri and Iftar times.",
            ),
            simpleSummary = "Muslims fast daily in Ramadan from dawn (Fajr) to sunset (Maghrib) to build God-consciousness and gratitude.",
            example = "Breaking the fast with dates and water follows the prophetic Sunnah.",
            source = "Quran 2:183; Sahih al-Bukhari 1923",
        ),
        HidayaGuideTopic(
            id = "tasbih_fatimah",
            category = HidayaGuideCategory.DUAS,
            title = "Tasbih After Prayer",
            keywords = listOf("tasbih", "subhanallah", "alhamdulillah", "allahu akbar", "33", "34", "dhikr"),
            arabic = "سُبْحَانَ اللَّهِ • الْحَمْدُ لِلَّهِ • اللَّهُ أَكْبَرُ",
            intro = "The prophetic dhikr recited immediately after obligatory prayers and before sleeping.",
            points = listOf(
                "Recite SubhanAllah (33×), Alhamdulillah (33×), and Allahu Akbar (33× or 34×).",
                "Often completed at 100 with: La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa huwa 'ala kulli shay'in qadir.",
                "Use Hidaya's persistent Tasbih screen with haptic feedback and cycle tracking.",
            ),
            simpleSummary = "After every Fard prayer, glorify Allah 33 times, praise Him 33 times, and magnify Him 33 times.",
            example = "Tap the Tasbih quick action on Home to track 33, 99, or 100 effortlessly.",
            source = "Sahih Muslim 597",
        ),
    )

    private val VOCABULARY: Set<String> by lazy {
        buildSet {
            TOPICS.forEach { t ->
                addAll(tokenize(t.title))
                t.keywords.forEach { addAll(tokenize(it)) }
            }
            CONFUSABLE_PAIRS.forEach { p ->
                add(p.termA)
                add(p.termB)
            }
            addAll(SYNONYM_MAP.keys)
        }
    }

    /** Parses explicit Hadith citation queries such as `Sahih Muslim 726`, `Bukhari 1`, or `Sunan Abu Dawud 112`. */
    data class HadithCitationQuery(
        val collectionId: String,
        val displayName: String,
        val hadithNumber: String,
    )

    /** Parses explicit Quran citation queries such as `2:255`, `Surah 18`, or `Surah Kahf`. */
    data class QuranCitationQuery(
        val surahId: Int? = null,
        val ayahNumber: Int? = null,
        val searchTerm: String? = null,
    )

    private val HADITH_COLLECTION_ALIASES: List<Pair<List<String>, Pair<String, String>>> = listOf(
        listOf("sahih al bukhari", "sahih bukhari", "al bukhari", "bukhari", "buhari", "bokhari") to ("bukhari" to "Sahih al-Bukhari"),
        listOf("sahih muslim", "muslim", "muslem") to ("muslim" to "Sahih Muslim"),
        listOf("sunan abi dawud", "sunan abu dawud", "abi dawud", "abu dawud", "abudawud", "abi daud", "abu daud", "sunan abi daud", "daud", "dawud") to ("abudawud" to "Sunan Abi Dawud"),
        listOf("jami at tirmidhi", "jami tirmidhi", "sunan tirmidhi", "tirmidhi", "tirmizi", "tirmidi") to ("tirmidhi" to "Jami at-Tirmidhi"),
        listOf("sunan an nasai", "sunan nasai", "nasai", "nasayi") to ("nasai" to "Sunan an-Nasa'i"),
        listOf("sunan ibn majah", "ibn majah", "ibnmajah", "majah", "maja") to ("ibnmajah" to "Sunan Ibn Majah"),
        listOf("muwatta imam malik", "muwatta malik", "muwatta", "malik") to ("malik" to "Muwatta Imam Malik"),
        listOf("riyad as salihin", "riyad us saliheen", "riyad salihin", "riyad") to ("riyad_assalihin" to "Riyad as-Salihin"),
        listOf("forty hadith nawawi", "hadith nawawi", "40 hadith nawawi", "nawawi") to ("nawawi" to "40 Hadith an-Nawawi"),
        listOf("forty hadith qudsi", "hadith qudsi", "qudsi") to ("qudsi" to "Forty Hadith Qudsi"),
        listOf("forty hadith dehlawi", "dehlawi") to ("dehlawi" to "Forty Hadith Dehlawi"),
        listOf("musnad ahmad", "ahmad ibn hanbal", "ahmed") to ("ahmed" to "Musnad Ahmad"),
        listOf("sunan al darimi", "sunan darimi", "darimi") to ("darimi" to "Sunan al-Darimi"),
        listOf("al adab al mufrad", "adab mufrad") to ("aladab_almufrad" to "Al-Adab Al-Mufrad"),
        listOf("shamail muhammadiyah", "shamail") to ("shamail_muhammadiyah" to "Shama'il Muhammadiyah"),
        listOf("mishkat al masabih", "mishkat") to ("mishkat_almasabih" to "Mishkat al-Masabih"),
        listOf("bulugh al maram", "bulugh") to ("bulugh_almaram" to "Bulugh al-Maram"),
    )

    /** Converts Arabic-Indic (٠-٩) and Persian (۰-۹) digits into ASCII 0-9. */
    fun normalizeDigits(text: String): String = buildString(text.length) {
        for (ch in text) {
            when (ch) {
                in '٠'..'٩' -> append((ch - '٠') + '0'.code)
                in '۰'..'۹' -> append((ch - '۰') + '0'.code)
                else -> append(ch)
            }
        }
    }

    /** Detects a concise language code (`en`, `ar`, `ur`, `hi`, `fa`, `tr`, `bn`, `id`) for natural replies. */
    fun detectLanguage(rawQuery: String, preferredTag: String? = null): String {
        preferredTag?.takeIf { it.isNotBlank() }?.let {
            return it.substringBefore("-").lowercase()
        }
        val text = rawQuery.lowercase()
        return when {
            text.any { it in '\u0900'..'\u097F' } -> "hi"
            text.any { it in '\u0980'..'\u09FF' } -> "bn"
            text.any { it == 'پ' || it == 'چ' || it == 'ژ' || it == 'گ' } &&
                !text.contains("ڈ") && !text.contains("ڑ") && !text.contains("ں") -> "fa"
            text.any { it in listOf('ٹ', 'ڈ', 'ڑ', 'ں', 'ے', 'ہ') } -> "ur"
            text.any { it in '\u0600'..'\u06FF' } -> "ar"
            text.any { it in listOf('ğ', 'ş', 'ı', 'ç', 'ö', 'ü') } -> "tr"
            Regex("""\b(namaz|roza|kya|hai|kitni|rakat|batao|mujhe|pareshani|shukriya|kaise|kab)\b""").containsMatchIn(text) -> "hi"
            Regex("""\b(apa|bagaimana|sholat|puasa|terima kasih)\b""").containsMatchIn(text) -> "id"
            else -> "en"
        }
    }

    /** Normalizes common voice-to-text (ASR) & multilingual mishearings before parsing. */
    fun normalizeVoiceQuery(rawQuery: String): String {
        var s = normalizeDigits(rawQuery.trim())
        val replacements = listOf(
            Regex("""(?i)\bsoon\s+abu\s+dhabi\b""") to "Sunan Abi Dawud",
            Regex("""(?i)\bsunana\s+bhi\s+daud\b""") to "Sunan Abi Dawud",
            Regex("""(?i)\bsunan\s+a?\s*bhi\s+daud\b""") to "Sunan Abi Dawud",
            Regex("""(?i)\babu\s+dhabi\b""") to "Abi Dawud",
            Regex("""(?i)\babi\s+daud\b""") to "Abi Dawud",
            Regex("""(?i)\babu\s+daud\b""") to "Abi Dawud",
            Regex("""(?i)\bsudhar\b""") to "Surah",
            Regex("""(?i)\bsurah\s+fatiha\b""") to "Surah Al-Fatihah",
            Regex("""(?i)\bsora\b""") to "Surah",
            Regex("""(?i)\bsure\b""") to "Surah",
            Regex("""(?i)\bbuhari\b""") to "Bukhari",
            Regex("""(?i)\btirmizi\b""") to "Tirmidhi",
            Regex("""(?i)\bmaja\b""") to "Majah",
            // Multilingual script equivalents for Hadith & Quran citations
            Regex("""سورة|سورہ|सूरह|সূরা""") to "Surah",
            Regex("""آية|آیت|आयत|আয়াত""") to "Ayah",
            Regex("""صحيح\s+البخاري|صحیح\s+بخاری|सहीह\s+बुखारी|بخاري|بخاری|बुखारी""") to "Bukhari",
            Regex("""صحيح\s+مسلم|صحیح\s+مسلم|सहीह\s+मुस्लिम|مسلم|मुस्लिम""") to "Muslim",
            Regex("""سنن\s+أبي\s+داود|سنن\s+ابو\s+داؤد|अबू\s+दाऊद|أبي\s+داود|أبو\s+داود|ابو\s+داؤد""") to "Sunan Abi Dawud",
            Regex("""الترمذي|ترمذی|तिर्मिज़ी""") to "Tirmidhi",
            Regex("""النسائي|نسائی|नसाई""") to "Nasai",
            Regex("""ابن\s+ماجه|ابن\s+ماجہ|इब्न\s+माजा""") to "Ibn Majah",
        )
        for ((regex, repl) in replacements) {
            s = regex.replace(s, repl)
        }
        return s
    }

    /** Cleans raw database punctuation quirks (backticks, missing space after colon, unbalanced quotes). */
    fun cleanDisplayText(raw: String): String {
        var s = raw
            .replace('`', '\'')
            .replace(Regex("""([A-Za-z'’]):([A-Za-z'’])"""), "$1: $2")
            .replace(Regex("""\s+"""), " ")
            .trim()
        val quoteCount = s.count { it == '"' }
        if (quoteCount % 2 == 1) {
            s = "$s\""
        }
        return s
    }

    /** Formats single vs multi-page ranges cleanly (`Page 604` instead of `Pages 604–604`). */
    fun formatPageRange(startPage: Int, endPage: Int): String =
        if (startPage == endPage) "Page $startPage" else "Pages $startPage–$endPage"

    fun parseHadithCitation(rawQuery: String): HadithCitationQuery? {
        val norm = normalize(normalizeVoiceQuery(rawQuery))
        if (norm.isBlank()) return null
        val numberMatch = Regex("""\b(\d{1,5})\b""").find(norm) ?: return null
        val num = numberMatch.groupValues[1]
        for ((aliases, idAndName) in HADITH_COLLECTION_ALIASES) {
            if (aliases.any { alias -> norm.contains(alias) }) {
                return HadithCitationQuery(
                    collectionId = idAndName.first,
                    displayName = idAndName.second,
                    hadithNumber = num,
                )
            }
        }
        return null
    }

    fun parseQuranCitation(rawQuery: String): QuranCitationQuery? {
        val trimmed = normalizeVoiceQuery(rawQuery).trim()
        val refMatch = Regex("""^(\d{1,3})\s*[:\-]\s*(\d{1,3})$""").matchEntire(trimmed)
        if (refMatch != null) {
            val s = refMatch.groupValues[1].toIntOrNull()
            val a = refMatch.groupValues[2].toIntOrNull()
            if (s != null && s in 1..114 && a != null && a >= 1) {
                return QuranCitationQuery(surahId = s, ayahNumber = a)
            }
        }
        val norm = normalize(trimmed)
        if (norm == "ayatul kursi" || norm == "ayat al kursi" || norm == "ayat kursi" || norm == "throne verse") {
            return QuranCitationQuery(surahId = 2, ayahNumber = 255)
        }
        val surahNumMatch = Regex("""^(?:surah|surat|chapter)\s+(\d{1,3})$""").matchEntire(norm)
        if (surahNumMatch != null) {
            val s = surahNumMatch.groupValues[1].toIntOrNull()
            if (s != null && s in 1..114) {
                return QuranCitationQuery(surahId = s)
            }
        }
        val surahNameMatch = Regex("""^(?:surah|surat|ayah|ayat)\s+(.+)$""").matchEntire(norm)
        if (surahNameMatch != null) {
            val term = surahNameMatch.groupValues[1].trim()
            if (term.isNotBlank()) return QuranCitationQuery(searchTerm = term)
        }
        return null
    }

    /** Instant autocomplete dropdown search returning up to [limit] matching topics. */
    fun searchTopics(
        query: String,
        preferredCategory: HidayaGuideCategory = HidayaGuideCategory.ALL,
        limit: Int = 5,
    ): List<HidayaTopicHit> {
        val cleaned = normalize(query)
        if (cleaned.isBlank()) return emptyList()
        val tokens = expandTokens(tokenize(cleaned))
        if (tokens.isEmpty()) return emptyList()

        return poolFor(preferredCategory)
            .map { topic -> HidayaTopicHit(topic, scoreTopic(topic, cleaned, tokens)) }
            .filter { it.score >= RELEVANCE_THRESHOLD }
            .sortedByDescending { it.score }
            .take(limit)
    }

    /** Processes [rawQuery] through all 6 ordered layers and returns a grounded [HidayaAiReply]. */
    fun respond(
        rawQuery: String,
        selectedCategory: HidayaGuideCategory = HidayaGuideCategory.ALL,
        mode: HidayaResponseMode = HidayaResponseMode.SIMPLE,
        context: HidayaConversationContext = HidayaConversationContext(),
    ): HidayaAiReply {
        // Layer 0 — Empty / punctuation-only guard
        val normalized = normalize(rawQuery)
        if (normalized.isBlank()) {
            return HidayaAiReply(
                title = "Ask Hidaya Guide",
                body = "Type a topic or question to search offline verified notes.\n\nTry:\n• \"How many rakahs in Fajr?\"\n• \"Difference between Fard and Wajib\"\n• \"Dua for anxiety\"",
                mode = mode,
                isNoMatch = true,
                updatedContext = context,
            )
        }

        // Layer 1 — Greeting / Thanks intent detection (exact boundary before search)
        val lang = detectLanguage(rawQuery)
        if (normalized in GREETING_EXACT) {
            val (gTitle, gBody) = when (lang) {
                "ar" -> "وعليكم السلام" to "مرحباً بك في هداية. اسألني عن الصلاة، الوضوء، القرآن، الحديث، أو الأدعية بأي لغة."
                "ur" -> "وعلیکم السلام" to "ہدایہ میں خوش آمدید۔ نماز، وضو، قرآن، حدیث یا دعا کے بارے میں پوچھیں۔"
                "hi" -> "Wa Alaikum Assalam" to "Hidaya Guide me aapka swagat hai! Namaz, Wudu, Quran, Hadith ya Dua ke bare me poochhein."
                "fa" -> "علیکم السلام" to "به هدایه خوش آمدید. درباره نماز، وضو، قرآن، حدیث یا دعا بپرسید."
                "tr" -> "Ve Aleyküm Selam" to "Hidaya'ya hoş geldiniz. Namaz, abdest, Kur'an, hadis veya dualar hakkında sorabilirsiniz."
                "bn" -> "ওয়া আলাইকুমুস সালাম" to "হিদায়া-তে স্বাগতম। নামাজ, ওজু, কুরআন, হাদিস বা দোয়া সম্পর্কে জিজ্ঞাসা করুন।"
                "id" -> "Wa'alaikumussalam" to "Selamat datang di Hidaya. Tanyakan tentang shalat, wudhu, Al-Qur'an, hadits, atau doa."
                else -> "Wa Alaikum Assalam" to "Welcome to Hidaya Guide! Ask me about prayer Rakahs, Wudu, Duas, Zakat, Ramadan, or specific Quran & Hadith references."
            }
            return HidayaAiReply(
                title = gTitle,
                body = gBody,
                mode = mode,
                isGreeting = true,
                updatedContext = context,
            )
        }
        if (normalized in THANKS_EXACT) {
            val (tTitle, tBody) = when (lang) {
                "ar" -> "وإياكم" to "تقبل الله طاعتكم. يمكنك طرح أي سؤال آخر في أي وقت."
                "ur" -> "وإیاکم" to "اللہ آپ کی کوششیں قبول فرمائے۔ کوئی اور سوال ہو تو ضرور پوچھیں۔"
                "hi" -> "Wa Iyyakum" to "Allah aapki ibadat qubool kare. Aur kuch poochhna ho to zaroor poochhein!"
                "tr" -> "Rica ederim" to "Allah kabul etsin. İstediğiniz zaman başka bir soru sorabilirsiniz."
                "id" -> "Wa iyyakum" to "Semoga Allah menerima amal Anda. Silakan bertanya lagi kapan saja."
                else -> "Wa Iyyakum" to "May Allah accept your efforts and keep you steadfast. Feel free to ask another question anytime."
            }
            return HidayaAiReply(
                title = tTitle,
                body = tBody,
                mode = mode,
                isGreeting = true,
                updatedContext = context,
            )
        }

        // Layer 2 — Confusable term distinctions & comparison tables
        val comparisonMatch = findComparisonPair(normalized)
        if (comparisonMatch != null) {
            val rowsText = comparisonMatch.rows.joinToString("\n\n") { (term, desc) ->
                "• $term: $desc"
            }
            return HidayaAiReply(
                title = comparisonMatch.title,
                body = "${comparisonMatch.explanation}\n\n$rowsText",
                category = comparisonMatch.category,
                mode = mode,
                sourceNote = comparisonMatch.source,
                updatedContext = HidayaConversationContext(
                    lastCategory = comparisonMatch.category,
                    lastTitle = comparisonMatch.title,
                    lastIntro = comparisonMatch.explanation,
                    lastPoints = comparisonMatch.rows.map { "${it.first}: ${it.second}" },
                    lastSource = comparisonMatch.source,
                    lastExample = "You can switch your Fiqh preference anytime from the Home greeting dropdown.",
                    lastSimpleSummary = comparisonMatch.explanation,
                ),
            )
        }

        // Layer 3 — Context-aware follow-up resolution
        if (isFollowUpQuery(normalized)) {
            if (context.lastTitle == null) {
                return HidayaAiReply(
                    title = "Which topic do you mean?",
                    body = "I don't have an active topic in this chat yet. Ask a specific question first, such as:\n• \"Fajr prayer\"\n• \"How to perform Wudu\"\n• \"Dua for anxiety\"",
                    mode = mode,
                    isNoMatch = true,
                    updatedContext = context,
                )
            }
            return buildFollowUpReply(normalized, mode, context)
        }

        // Layer 4 & 5 — NLP preprocessing, Levenshtein fuzzy correction, synonyms & weighted scoring
        // Never let "sunan" fuzzy-match "sunnah" and falsely return a prayer guide.
        val rawTokens = tokenize(normalized).filter { it !in STOP_WORDS && it != "sunan" }
        val expandedTokens = expandTokens(rawTokens.ifEmpty { tokenize(normalized) })
        val hits = poolFor(selectedCategory)
            .map { topic -> HidayaTopicHit(topic, scoreTopic(topic, normalized, expandedTokens)) }
            .filter { it.score >= RELEVANCE_THRESHOLD }
            .sortedByDescending { it.score }

        if (hits.isEmpty()) {
            val scopeHint = if (selectedCategory != HidayaGuideCategory.ALL) {
                " inside ${selectedCategory.label}. Try switching the filter to All"
            } else {
                ". Try shorter keywords like \"Fajr\", \"Wudu\", \"Anxiety\", \"Zakat\", or \"Ramadan\""
            }
            return HidayaAiReply(
                title = "No exact match found",
                body = "I couldn't find verified offline notes matching \"$rawQuery\"$scopeHint.",
                mode = mode,
                isNoMatch = true,
                updatedContext = context,
            )
        }

        // Layer 6 — Multi-mode answer formatting
        val best = hits.first().topic
        val nextContext = HidayaConversationContext(
            lastCategory = best.category,
            lastTitle = best.title,
            lastIntro = best.intro,
            lastPoints = best.points,
            lastArabic = best.arabic,
            lastSource = best.source,
            lastExample = best.example,
            lastSimpleSummary = best.simpleSummary,
        )
        return formatTopicReply(best, mode, nextContext)
    }

    /** Formats a topic using the requested [mode] without inventing content. */
    fun formatTopicReply(
        topic: HidayaGuideTopic,
        mode: HidayaResponseMode,
        context: HidayaConversationContext,
    ): HidayaAiReply {
        val body = when (mode) {
            HidayaResponseMode.SIMPLE -> buildString {
                append(topic.intro)
                append("\n\n")
                topic.points.take(4).forEach { append("• $it\n") }
            }.trimEnd()

            HidayaResponseMode.BEGINNER -> buildString {
                append(topic.simpleSummary)
                append("\n\nKey takeaways:\n")
                topic.points.take(2).forEach { append("• $it\n") }
            }.trimEnd()

            HidayaResponseMode.SOURCE -> buildString {
                append(topic.intro)
                append("\n\n")
                topic.points.forEach { append("• $it\n") }
                append("\nReference: ${topic.source}")
            }.trimEnd()

            HidayaResponseMode.STEP_BY_STEP -> buildString {
                append(topic.intro)
                append("\n\n")
                topic.points.forEachIndexed { idx, p ->
                    append("${idx + 1}. $p\n")
                }
            }.trimEnd()

            HidayaResponseMode.REVISION -> topic.points.joinToString("\n") { "✓ $it" }
        }

        return HidayaAiReply(
            title = topic.title,
            body = body,
            category = topic.category,
            mode = mode,
            arabic = topic.arabic,
            sourceNote = topic.source,
            exampleNote = topic.example,
            updatedContext = context,
        )
    }

    private fun buildFollowUpReply(
        normalized: String,
        mode: HidayaResponseMode,
        context: HidayaConversationContext,
    ): HidayaAiReply {
        val title = context.lastTitle ?: "Topic"
        val body = when {
            "example" in normalized -> context.lastExample ?: context.lastIntro.orEmpty()
            "source" in normalized || "reference" in normalized || "dalil" in normalized ->
                "Verified reference for $title:\n${context.lastSource ?: "Classical Sunni reference"}"
            "simple" in normalized || "easy" in normalized ->
                context.lastSimpleSummary ?: context.lastIntro.orEmpty()
            "arabic" in normalized ->
                if (context.lastArabic.isNotBlank()) "Arabic text for $title is shown below." else "No short Arabic phrase is stored for this summary."
            else -> buildString {
                context.lastIntro?.let { append("$it\n\n") }
                context.lastPoints.take(3).forEach { append("• $it\n") }
            }.trimEnd()
        }
        return HidayaAiReply(
            title = "$title — Follow-up",
            body = body,
            category = context.lastCategory,
            mode = mode,
            arabic = if ("arabic" in normalized) context.lastArabic else "",
            sourceNote = context.lastSource.orEmpty(),
            exampleNote = context.lastExample.orEmpty(),
            updatedContext = context,
        )
    }

    private fun poolFor(category: HidayaGuideCategory): List<HidayaGuideTopic> =
        if (category == HidayaGuideCategory.ALL) TOPICS else TOPICS.filter { it.category == category }

    private fun scoreTopic(
        topic: HidayaGuideTopic,
        fullQuery: String,
        tokens: Set<String>,
    ): Int {
        var score = 0
        val titleLower = normalize(topic.title)
        val titleWords = titleLower.split(" ").toSet()
        // Intentionally exclude topic.source so citations like "Sahih Muslim 726" never falsely match unrelated topics.
        val keywordsText = normalize(topic.keywords.joinToString(" "))
        val introLower = normalize(topic.intro)
        val pointsLower = normalize(topic.points.joinToString(" "))

        if (fullQuery.length >= 3 && titleLower.contains(fullQuery)) {
            score += 100
        }

        for (token in tokens) {
            if (token.length < 2) continue
            when {
                token in titleWords -> score += 45
                token.length >= 4 && titleLower.contains(token) -> score += 22
            }
            if (keywordsText.split(" ").contains(token)) score += 30
            if (token.length >= 4 && introLower.contains(token)) score += 8
            if (token.length >= 4 && pointsLower.contains(token)) score += 5
        }
        return score
    }

    private fun findComparisonPair(normalized: String): ConfusablePair? {
        val asksDiff = "difference" in normalized || " vs " in normalized ||
            "versus" in normalized || "between" in normalized || "fark" in normalized
        if (!asksDiff) {
            return CONFUSABLE_PAIRS.firstOrNull { pair ->
                normalized.contains(pair.termA) && normalized.contains(pair.termB)
            }
        }
        return CONFUSABLE_PAIRS.firstOrNull { pair ->
            normalized.contains(pair.termA) && normalized.contains(pair.termB)
        }
    }

    private fun isFollowUpQuery(normalized: String): Boolean {
        val patterns = listOf(
            "give example", "example", "simple version", "explain simply",
            "source", "reference", "dalil", "arabic", "why", "when does it",
            "where does it", "tell me more", "more detail",
        )
        return normalized in patterns || normalized.startsWith("give an example") ||
            (normalized.split(" ").size <= 4 && (" it " in " $normalized " || " this " in " $normalized "))
    }

    /** Preserves Arabic (`\u0600-\u06FF`) and Devanagari (`\u0900-\u097F`) scripts while stripping punctuation. */
    fun normalize(text: String): String =
        text.lowercase()
            .replace(Regex("""[^\p{L}\p{N}\u0600-\u06FF\u0900-\u097F\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun tokenize(normalized: String): List<String> =
        normalized.split(" ").filter { it.isNotBlank() }

    private fun expandTokens(tokens: List<String>): Set<String> {
        val result = mutableSetOf<String>()
        for (raw in tokens) {
            val corrected = correctSpelling(raw)
            result.add(raw)
            result.add(corrected)
            SYNONYM_MAP[raw]?.let { result.addAll(it) }
            SYNONYM_MAP[corrected]?.let { result.addAll(it) }
        }
        return result
    }

    private fun correctSpelling(token: String): String {
        if (token.length < 5 || token in VOCABULARY) return token
        var best = token
        var bestDist = 3
        for (vocab in VOCABULARY) {
            if (vocab.length < 4 || kotlin.math.abs(vocab.length - token.length) > 2) continue
            val d = levenshtein(token, vocab)
            if (d < bestDist) {
                bestDist = d
                best = vocab
            }
        }
        return best
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }
}
