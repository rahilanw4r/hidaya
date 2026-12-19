package com.bootscreen.hidaya.data.dailyayah

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bootscreen.hidaya.domain.model.QuranReminderSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dailyAyahStore: DataStore<Preferences> by preferencesDataStore(
    name = "daily_ayah_preferences",
)

/** Snapshot of Daily Ayah state & recent verse history persisted across restarts. */
data class DailyAyahStorageSnapshot(
    val currentDate: String = "",
    val currentAyahKey: String = "",
    val recentHistory: List<String> = emptyList(),
    val lastDeliveredEpochMillis: Long = 0L,
    val transliterationCache: Map<String, String> = emptyMap(),
)

/**
 * DataStore repository backing Today's Daily Ayah, unrepeated verse history,
 * transliteration cache, and Qur'anic Reminder settings.
 */
@Singleton
class DailyAyahPreferences @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true }

    val settings: Flow<QuranReminderSettings> = context.dailyAyahStore.data.map { prefs ->
        val startMin = (prefs[KEY_START_MINUTE] ?: 8 * 60).coerceIn(0, 1438)
        val endMin = (prefs[KEY_END_MINUTE] ?: 21 * 60).coerceIn(startMin + 1, 1439)
        val parsedDays = prefs[KEY_SELECTED_DAYS]
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.filter { it in 1..7 }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: setOf(1, 2, 3, 4, 5, 6, 7)

        QuranReminderSettings(
            enabled = prefs[KEY_REMINDERS_ENABLED] ?: false,
            remindersPerDay = (prefs[KEY_REMINDERS_PER_DAY] ?: 2).coerceIn(
                QuranReminderSettings.MIN_REMINDERS_PER_DAY,
                QuranReminderSettings.MAX_REMINDERS_PER_DAY,
            ),
            startMinuteOfDay = startMin,
            endMinuteOfDay = endMin,
            quietStartMinuteOfDay = (prefs[KEY_QUIET_START_MINUTE] ?: 22 * 60).mod(1440),
            quietEndMinuteOfDay = (prefs[KEY_QUIET_END_MINUTE] ?: 6 * 60).mod(1440),
            selectedDays = parsedDays,
            translationPackId = prefs[KEY_TRANSLATION_PACK_ID] ?: QuranReminderSettings.PACK_ACTIVE,
            showDailyAyahTransliteration = prefs[KEY_SHOW_TRANSLITERATION] ?: false,
        )
    }

    val snapshot: Flow<DailyAyahStorageSnapshot> = context.dailyAyahStore.data.map { prefs ->
        val history = prefs[KEY_RECENT_HISTORY]
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?: emptyList()
        val translitMap = prefs[KEY_TRANSLIT_CACHE]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrNull()
        } ?: emptyMap()

        DailyAyahStorageSnapshot(
            currentDate = prefs[KEY_CURRENT_DATE].orEmpty(),
            currentAyahKey = prefs[KEY_CURRENT_AYAH_KEY].orEmpty(),
            recentHistory = history,
            lastDeliveredEpochMillis = prefs[KEY_LAST_DELIVERED_MS] ?: 0L,
            transliterationCache = translitMap,
        )
    }

    suspend fun getSnapshot(): DailyAyahStorageSnapshot = snapshot.first()
    suspend fun getSettings(): QuranReminderSettings = settings.first()

    suspend fun saveTodayAyah(date: String, ayahKey: String) {
        context.dailyAyahStore.edit { prefs ->
            prefs[KEY_CURRENT_DATE] = date
            prefs[KEY_CURRENT_AYAH_KEY] = ayahKey
            prefs[KEY_RECENT_HISTORY] = prependHistory(prefs[KEY_RECENT_HISTORY], ayahKey)
        }
    }

    suspend fun recordReminderDelivered(ayahKey: String, deliveredAtMillis: Long) {
        context.dailyAyahStore.edit { prefs ->
            prefs[KEY_LAST_DELIVERED_MS] = deliveredAtMillis
            prefs[KEY_RECENT_HISTORY] = prependHistory(prefs[KEY_RECENT_HISTORY], ayahKey)
        }
    }

    suspend fun cacheTransliteration(ayahKey: String, transliteration: String) {
        context.dailyAyahStore.edit { prefs ->
            val current = prefs[KEY_TRANSLIT_CACHE]?.let { raw ->
                runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrNull()
            } ?: emptyMap()
            val updated = LinkedHashMap<String, String>().apply {
                put(ayahKey, transliteration)
                current.entries.take(29).forEach { (k, v) ->
                    if (k != ayahKey) put(k, v)
                }
            }
            prefs[KEY_TRANSLIT_CACHE] = json.encodeToString(updated)
        }
    }

    suspend fun updateSettings(transform: (QuranReminderSettings) -> QuranReminderSettings) {
        val current = getSettings()
        val next = transform(current)
        context.dailyAyahStore.edit { prefs ->
            prefs[KEY_REMINDERS_ENABLED] = next.enabled
            prefs[KEY_REMINDERS_PER_DAY] = next.remindersPerDay.coerceIn(
                QuranReminderSettings.MIN_REMINDERS_PER_DAY,
                QuranReminderSettings.MAX_REMINDERS_PER_DAY,
            )
            val start = next.startMinuteOfDay.coerceIn(0, 1438)
            val end = next.endMinuteOfDay.coerceIn(start + 1, 1439)
            prefs[KEY_START_MINUTE] = start
            prefs[KEY_END_MINUTE] = end
            prefs[KEY_QUIET_START_MINUTE] = next.quietStartMinuteOfDay.mod(1440)
            prefs[KEY_QUIET_END_MINUTE] = next.quietEndMinuteOfDay.mod(1440)
            prefs[KEY_SELECTED_DAYS] = next.selectedDays.filter { it in 1..7 }.sorted().joinToString(",")
            prefs[KEY_TRANSLATION_PACK_ID] = next.translationPackId
            prefs[KEY_SHOW_TRANSLITERATION] = next.showDailyAyahTransliteration
        }
    }

    private fun prependHistory(rawExisting: String?, newKey: String): String {
        val existing = rawExisting?.split(",")?.filter { it.isNotBlank() && it != newKey } ?: emptyList()
        return (listOf(newKey) + existing).take(MAX_HISTORY_SIZE).joinToString(",")
    }

    private companion object {
        const val MAX_HISTORY_SIZE = 120
        val KEY_CURRENT_DATE = stringPreferencesKey("daily_ayah_date")
        val KEY_CURRENT_AYAH_KEY = stringPreferencesKey("daily_ayah_key")
        val KEY_RECENT_HISTORY = stringPreferencesKey("daily_ayah_history")
        val KEY_LAST_DELIVERED_MS = longPreferencesKey("last_delivered_ms")
        val KEY_TRANSLIT_CACHE = stringPreferencesKey("translit_cache")
        val KEY_REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val KEY_REMINDERS_PER_DAY = intPreferencesKey("reminders_per_day")
        val KEY_START_MINUTE = intPreferencesKey("start_minute")
        val KEY_END_MINUTE = intPreferencesKey("end_minute")
        val KEY_QUIET_START_MINUTE = intPreferencesKey("quiet_start_minute")
        val KEY_QUIET_END_MINUTE = intPreferencesKey("quiet_end_minute")
        val KEY_SELECTED_DAYS = stringPreferencesKey("selected_days")
        val KEY_TRANSLATION_PACK_ID = stringPreferencesKey("translation_pack_id")
        val KEY_SHOW_TRANSLITERATION = booleanPreferencesKey("show_transliteration")
    }
}
