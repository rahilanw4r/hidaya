package com.bootscreen.hidaya.data.hadith

import android.content.Context
import com.bootscreen.hidaya.data.room.HadithChapterEntity
import com.bootscreen.hidaya.data.room.HadithCollectionEntity
import com.bootscreen.hidaya.data.room.HadithDao
import com.bootscreen.hidaya.data.room.HadithEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonPrimitive

@Serializable
private data class CollectionsIndexPayload(
    val collections: List<IndexedCollection>,
)

@Serializable
private data class IndexedCollection(
    val id: String,
    val name: String,
    val nameArabic: String,
    val author: String,
    val defaultGrade: String,
    val accentHex: String,
    val hadithCount: Int,
    val chapters: List<IndexedChapter>,
    val category: String = "",
    val sizeLabel: String = "",
    val sourceLabel: String = "",
    val relativePath: String = "",
)

@Serializable
private data class IndexedChapter(
    val number: Int,
    val title: String,
    val first: Int,
    val last: Int,
)

@Serializable
private data class NawawiBundlePayload(
    val collectionId: String,
    val name: String,
    val sections: List<NawawiSection>,
    val hadiths: List<NawawiHadith>,
)

@Serializable
private data class NawawiSection(
    val number: Int,
    val title: String,
)

@Serializable
private data class NawawiHadith(
    val num: String,
    val book: Int,
    val ar: String,
    val en: String,
    val grades: List<NawawiGrade> = emptyList(),
)

@Serializable
private data class NawawiGrade(
    val scholar: String = "",
    val grade: String = "",
)

/** Shared JSON models for `cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1`. */
@Serializable
data class HadithApiResponse(
    val hadiths: List<HadithApiItem> = emptyList(),
)

@Serializable
data class HadithApiItem(
    val hadithnumber: JsonElement,
    val text: String = "",
    val grades: List<HadithApiGrade> = emptyList(),
    val reference: HadithApiReference? = null,
)

@Serializable
data class HadithApiGrade(
    val name: String = "",
    val grade: String = "",
)

@Serializable
data class HadithApiReference(
    val book: Int = 1,
    val hadith: Int = 0,
)

/**
 * Imports the bundled Kutub al-Sittah chapter index and 40 Hadith Nawawi dataset into Room.
 */
@Singleton
class HadithAssetImporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val hadithDao: HadithDao,
) {
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    /** Ensures all 17 Hadith collections and chapter metadata are present in Room. */
    suspend fun ensureImported() {
        if (hadithDao.getCollectionCount() >= EXPECTED_COLLECTION_COUNT) return
        mutex.withLock {
            if (hadithDao.getCollectionCount() >= EXPECTED_COLLECTION_COUNT) return
            withContext(Dispatchers.IO) {
                val indexRaw = context.assets.open(INDEX_ASSET_PATH).bufferedReader().use { it.readText() }
                val indexPayload = json.decodeFromString<CollectionsIndexPayload>(indexRaw)

                val extRaw = context.assets.open(EXTENDED_INDEX_ASSET_PATH).bufferedReader().use { it.readText() }
                val extPayload = json.decodeFromString<CollectionsIndexPayload>(extRaw)

                val nawawiRaw = context.assets.open(NAWAWI_ASSET_PATH).bufferedReader().use { it.readText() }
                val nawawiPayload = json.decodeFromString<NawawiBundlePayload>(nawawiRaw)

                val collectionEntities = mutableListOf<HadithCollectionEntity>()
                val chapterEntities = mutableListOf<HadithChapterEntity>()

                fun addIndexedCollection(col: IndexedCollection, sourceType: String) {
                    val category = col.category.ifBlank {
                        when (col.id) {
                            "qudsi", "dehlawi" -> "Forty Collections"
                            else -> "The Nine Books"
                        }
                    }
                    val sizeLabel = col.sizeLabel.ifBlank {
                        when {
                            col.hadithCount >= 5000 -> "~6.5 MB"
                            col.hadithCount >= 1000 -> "~2.5 MB"
                            else -> "~0.2 MB"
                        }
                    }
                    val sourceLabel = col.sourceLabel.ifBlank {
                        "fawazahmed0/hadith-api (Unlicense)"
                    }
                    collectionEntities.add(
                        HadithCollectionEntity(
                            id = col.id,
                            name = col.name,
                            nameArabic = col.nameArabic,
                            author = col.author,
                            defaultGrade = col.defaultGrade,
                            accentHex = col.accentHex,
                            hadithCount = col.hadithCount,
                            chapterCount = col.chapters.size,
                            isBundled = false,
                            isDownloaded = false,
                            category = category,
                            sizeLabel = sizeLabel,
                            sourceLabel = sourceLabel,
                            sourceType = sourceType,
                            sourcePath = col.relativePath,
                        ),
                    )
                    col.chapters.forEach { ch ->
                        chapterEntities.add(
                            HadithChapterEntity(
                                chapterKey = "${col.id}_${ch.number}",
                                collectionId = col.id,
                                chapterNumber = ch.number,
                                title = ch.title,
                                firstHadith = ch.first,
                                lastHadith = ch.last,
                            ),
                        )
                    }
                }

                indexPayload.collections.forEach { addIndexedCollection(it, sourceType = "fawaz") }
                extPayload.collections.forEach { addIndexedCollection(it, sourceType = "baset") }

                collectionEntities.add(
                    HadithCollectionEntity(
                        id = nawawiPayload.collectionId,
                        name = nawawiPayload.name,
                        nameArabic = "الأربعون النووية",
                        author = "Imam Yahya ibn Sharaf an-Nawawi",
                        defaultGrade = "Sahih / Hasan",
                        accentHex = "#24523C",
                        hadithCount = nawawiPayload.hadiths.size,
                        chapterCount = nawawiPayload.sections.size.coerceAtLeast(1),
                        isBundled = true,
                        isDownloaded = true,
                        category = "Forty Collections",
                        sizeLabel = "Bundled",
                        sourceLabel = "Bundled offline edition",
                        sourceType = "bundled",
                        sourcePath = "",
                    ),
                )
                if (nawawiPayload.sections.isNotEmpty()) {
                    nawawiPayload.sections.forEach { sec ->
                        chapterEntities.add(
                            HadithChapterEntity(
                                chapterKey = "${nawawiPayload.collectionId}_${sec.number}",
                                collectionId = nawawiPayload.collectionId,
                                chapterNumber = sec.number,
                                title = sec.title,
                                firstHadith = 1,
                                lastHadith = nawawiPayload.hadiths.size,
                            ),
                        )
                    }
                } else {
                    chapterEntities.add(
                        HadithChapterEntity(
                            chapterKey = "${nawawiPayload.collectionId}_1",
                            collectionId = nawawiPayload.collectionId,
                            chapterNumber = 1,
                            title = "Forty Hadith",
                            firstHadith = 1,
                            lastHadith = nawawiPayload.hadiths.size,
                        ),
                    )
                }

                val nawawiEntities = nawawiPayload.hadiths.map { h ->
                    val gradeText = h.grades.firstOrNull { it.grade.isNotBlank() }?.let { g ->
                        if (g.scholar.isNotBlank()) "${g.grade} (${g.scholar})" else g.grade
                    } ?: "Sahih / Verified"
                    HadithEntity(
                        hadithKey = "${nawawiPayload.collectionId}_${h.num}",
                        collectionId = nawawiPayload.collectionId,
                        chapterNumber = h.book.coerceAtLeast(1),
                        hadithNumber = h.num,
                        hadithSort = h.num.toDoubleOrNull() ?: 0.0,
                        textArabic = h.ar,
                        textEnglish = h.en,
                        grading = gradeText,
                        referenceText = "${nawawiPayload.name} · Hadith ${h.num}",
                        translationSource = "Bundled offline edition",
                    )
                }

                hadithDao.importInitialCatalog(
                    collections = collectionEntities,
                    chapters = chapterEntities,
                    nawawiHadiths = nawawiEntities,
                )
            }
        }
    }

    companion object {
        const val EXPECTED_COLLECTION_COUNT = 17
        const val INDEX_ASSET_PATH = "hadith/collections_index.json"
        const val EXTENDED_INDEX_ASSET_PATH = "hadith/extended_index.json"
        const val NAWAWI_ASSET_PATH = "hadith/nawawi_bundle.json"

        fun normalizeHadithNumber(raw: JsonElement): String {
            val content = raw.jsonPrimitive.content.trim()
            return if (content.endsWith(".0")) content.dropLast(2) else content
        }

        fun formatGrade(grades: List<HadithApiGrade>, fallback: String): String {
            val first = grades.firstOrNull { it.grade.isNotBlank() } ?: return fallback
            return if (first.name.isNotBlank()) {
                "${first.grade} (${first.name})"
            } else {
                first.grade
            }
        }
    }
}
