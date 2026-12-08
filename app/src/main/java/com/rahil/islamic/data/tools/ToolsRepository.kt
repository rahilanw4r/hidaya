package com.rahil.islamic.data.tools

import android.content.Context
import com.rahil.islamic.domain.model.AdhkarCategory
import com.rahil.islamic.domain.model.AdhkarItem
import com.rahil.islamic.domain.model.AsmaUlHusnaEntry
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/**
 * Loads verified, bundled extra tools datasets (Adhkar, Duas, and 99 Names of Allah)
 * from `assets/tools/`.
 */
@Singleton
class ToolsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    @Volatile
    private var cachedAdhkar: List<AdhkarCategory>? = null

    @Volatile
    private var cachedNames: List<AsmaUlHusnaEntry>? = null

    suspend fun loadAdhkarCategories(): List<AdhkarCategory> = withContext(Dispatchers.IO) {
        cachedAdhkar?.let { return@withContext it }
        val jsonText = context.assets.open("tools/adhkar_bundle.json").bufferedReader().use { it.readText() }
        val array = JSONArray(jsonText)
        val categories = buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val itemsArr = obj.getJSONArray("items")
                val items = buildList(itemsArr.length()) {
                    for (j in 0 until itemsArr.length()) {
                        val item = itemsArr.getJSONObject(j)
                        add(
                            AdhkarItem(
                                id = item.getString("id"),
                                title = item.optString("title", ""),
                                arabic = item.getString("arabic"),
                                transliteration = item.optString("transliteration", ""),
                                translation = item.getString("translation"),
                                notes = item.optString("notes", ""),
                                repeatCount = item.optInt("repeatCount", 1).coerceAtLeast(1),
                                benefit = item.optString("benefit", ""),
                                source = item.optString("source", ""),
                            ),
                        )
                    }
                }
                add(
                    AdhkarCategory(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        items = items,
                    ),
                )
            }
        }
        cachedAdhkar = categories
        categories
    }

    suspend fun loadNamesOfAllah(): List<AsmaUlHusnaEntry> = withContext(Dispatchers.IO) {
        cachedNames?.let { return@withContext it }
        val jsonText = context.assets.open("tools/asma_ul_husna.json").bufferedReader().use { it.readText() }
        val array = JSONArray(jsonText)
        val entries = buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    AsmaUlHusnaEntry(
                        number = obj.getInt("number"),
                        arabic = obj.getString("arabic"),
                        transliteration = obj.getString("transliteration"),
                        meaning = obj.getString("meaning"),
                    ),
                )
            }
        }
        cachedNames = entries
        entries
    }
}
