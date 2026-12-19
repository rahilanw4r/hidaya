package com.bootscreen.hidaya.data.quran

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Authentic Qira'at / Riwayah transmission or orthography available in [QuranReaderScreen]. */
enum class QuranRiwayah(
    val id: String,
    val label: String,
    val imam: String,
    val region: String,
    val editionSlug: String?,
) {
    HAFS("hafs", "Hafs 'an Asim", "Imam 'Asim al-Kufi", "Global Standard", null),
    WARSH("warsh", "Warsh 'an Nafi'", "Imam Nafi' al-Madani", "Morocco, Algeria, West Africa", "ara-quranwarsh"),
    QALUN("qalun", "Qalun 'an Nafi'", "Imam Nafi' al-Madani", "Libya & Tunisia", "ara-quranqaloon"),
    SHUBAH("shubah", "Shu'bah 'an Asim", "Imam 'Asim al-Kufi", "Kufa Transmission", "ara-quranshouba"),
    DURI("duri", "Ad-Duri 'an Abi 'Amr", "Imam Abu 'Amr al-Basri", "Sudan & East Africa", "ara-qurandoori"),
    SUSI("susi", "As-Susi 'an Abi 'Amr", "Imam Abu 'Amr al-Basri", "Basra Transmission", "ara-quransoosi"),
    BAZZI("bazzi", "Al-Bazzi 'an Ibn Kathir", "Imam Ibn Kathir al-Makki", "Makkah Transmission", "ara-quranbazzi"),
    QUMBUL("qumbul", "Qunbul 'an Ibn Kathir", "Imam Ibn Kathir al-Makki", "Makkah Transmission", "ara-quranqumbul"),
    INDOPAK("indopak", "IndoPak Script", "Nastaliq / Majidi Style", "India, Pakistan & Bangladesh", "ara-quranindopak"),
}

/**
 * Pure parser for `fawazahmed0/quran-api` per-surah Qira'at JSON (`chapter` array).
 */
object QiraatChapterParser {
    fun parseChapterVerses(jsonText: String): Map<Int, String> {
        val root = runCatching { Json.parseToJsonElement(jsonText).jsonObject }.getOrNull() ?: return emptyMap()
        val array = root["chapter"]?.jsonArray ?: return emptyMap()
        return buildMap(array.size) {
            for (elem in array) {
                val obj = runCatching { elem.jsonObject }.getOrNull() ?: continue
                val verse = obj["verse"]?.jsonPrimitive?.intOrNull ?: continue
                val text = obj["text"]?.jsonPrimitive?.content ?: continue
                if (verse > 0 && text.isNotBlank()) {
                    put(verse, text)
                }
            }
        }
    }
}

/**
 * Fetches and permanently caches verified Qira'at / Riwayah Quran chapter texts.
 */
@Singleton
class QiraatRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    suspend fun loadSurahTextForRiwayah(
        surahId: Int,
        riwayah: QuranRiwayah,
    ): Result<Map<Int, String>> = withContext(Dispatchers.IO) {
        val slug = riwayah.editionSlug ?: return@withContext Result.success(emptyMap())
        val cacheDir = File(context.filesDir, "qiraat/$slug")
        val cacheFile = File(cacheDir, "$surahId.json")

        if (cacheFile.exists() && cacheFile.length() > 16) {
            val cached = runCatching {
                QiraatChapterParser.parseChapterVerses(cacheFile.readText())
            }.getOrDefault(emptyMap())
            if (cached.isNotEmpty()) {
                return@withContext Result.success(cached)
            }
        }

        runCatching {
            val url = "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions/$slug/$surahId.json"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "HidayaApp/1.0")
            }
            val body = try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("HTTP $code while loading ${riwayah.label}")
                }
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
            val verses = QiraatChapterParser.parseChapterVerses(body)
            require(verses.isNotEmpty()) { "Empty chapter payload for ${riwayah.label}" }
            cacheDir.mkdirs()
            cacheFile.writeText(body)
            verses
        }
    }
}
