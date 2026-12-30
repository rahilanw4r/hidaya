package com.bootscreen.hidaya.data.dailyayah

import android.content.Context
import com.bootscreen.hidaya.data.downloads.TranslationDownloadWorker
import com.bootscreen.hidaya.domain.DailyAyahCatalog
import com.bootscreen.hidaya.domain.QuranTextParser
import com.bootscreen.hidaya.domain.model.AppLanguage
import com.bootscreen.hidaya.domain.model.DailyAyah
import com.bootscreen.hidaya.domain.model.QuranReminderSettings
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import com.bootscreen.hidaya.domain.repository.QuranRepository
import com.bootscreen.hidaya.feature.widget.DailyAyahWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class SingleTranslitResponse(
    val translations: List<SingleTranslitItem> = emptyList(),
)

@Serializable
private data class SingleTranslitItem(
    val text: String = "",
)

/**
 * Coordinates Daily Ayah selection, non-repeating delivery history, optional verified transliteration
 * lookup, and home-screen widget synchronization.
 */
@Singleton
class DailyAyahRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val quranRepository: QuranRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val preferences: DailyAyahPreferences,
) {
    private val json = Json { ignoreUnknownKeys = true }

    val reminderSettings: Flow<QuranReminderSettings> = preferences.settings

    suspend fun getOrCreateTodayAyah(
        forceNext: Boolean = false,
        overrideLanguage: String? = null,
    ): DailyAyah? = withContext(Dispatchers.IO) {
        quranRepository.ensureInitialized()
        val today = LocalDate.now().toString()
        val snap = preferences.getSnapshot()
        val reminderSettings = preferences.getSettings()
        val appPrefs = appPreferencesRepository.preferences.first()

        val selectedKey = if (!forceNext && snap.currentDate == today && snap.currentAyahKey.isNotBlank()) {
            snap.currentAyahKey
        } else {
            val allKeys = quranRepository.getAllAyahKeysOrdered()
            val picked = DailyAyahCatalog.selectNextAyahKey(
                allKeys = allKeys,
                recentHistory = snap.recentHistory,
            ) ?: return@withContext null
            preferences.saveTodayAyah(today, picked)
            picked
        }

        val effectiveOverride = overrideLanguage ?: context
            .getSharedPreferences("hidaya_daily_card_prefs", Context.MODE_PRIVATE)
            .getString("language", "English")
            ?: "English"

        val base = when (effectiveOverride) {
            "English", "Arabic only" -> quranRepository.getDailyAyahByKey(
                ayahKey = selectedKey,
                preferredPackId = "en_saheeh",
                fallbackLanguageName = "English",
            )
            else -> {
                val (packId, resourceId, langName, author) = dailyCardLanguageSpec(effectiveOverride)
                val fromRoom = quranRepository.getDailyAyahByKey(
                    ayahKey = selectedKey,
                    preferredPackId = packId,
                    fallbackLanguageName = langName,
                )
                if (fromRoom != null && !fromRoom.localizedTranslation.isNullOrBlank()) {
                    fromRoom
                } else {
                    val fetched = resolveOrFetchSingleTranslation(resourceId, selectedKey)
                    fromRoom?.copy(
                        localizedTranslation = fetched,
                        localizedTranslationSource = if (fetched != null) author else null,
                    )
                }
            }
        } ?: return@withContext null

        val translit = if (reminderSettings.showDailyAyahTransliteration) {
            resolveOrFetchTransliteration(selectedKey, snap.transliterationCache)
        } else {
            null
        }

        val enriched = base.copy(transliteration = translit)
        runCatching {
            DailyAyahWidgetProvider.syncAyahAndUpdate(context, enriched)
        }
        enriched
    }

    suspend fun pickNextReminderAyah(preferredPackId: String? = null): DailyAyah? = withContext(Dispatchers.IO) {
        quranRepository.ensureInitialized()
        val snap = preferences.getSnapshot()
        val settings = preferences.getSettings()
        val appPrefs = appPreferencesRepository.preferences.first()
        val allKeys = quranRepository.getAllAyahKeysOrdered()
        val pickedKey = DailyAyahCatalog.selectNextAyahKey(
            allKeys = allKeys,
            recentHistory = snap.recentHistory,
        ) ?: return@withContext null

        preferences.recordReminderDelivered(pickedKey, System.currentTimeMillis())
        val fallbackLang = appLanguageToPackLanguage(appPrefs.appLanguage)
        quranRepository.getDailyAyahByKey(
            ayahKey = pickedKey,
            preferredPackId = preferredPackId ?: settings.translationPackId,
            fallbackLanguageName = fallbackLang,
        )
    }

    suspend fun toggleBookmark(ayah: DailyAyah): DailyAyah {
        quranRepository.toggleAyahBookmark(ayah.ayahKey, ayah.surahId, ayah.ayahNumber)
        return ayah.copy(isBookmarked = !ayah.isBookmarked)
    }

    suspend fun updateSettings(transform: (QuranReminderSettings) -> QuranReminderSettings) {
        preferences.updateSettings(transform)
    }

    private suspend fun resolveOrFetchTransliteration(
        ayahKey: String,
        cache: Map<String, String>,
    ): String? {
        cache[ayahKey]?.takeIf { it.isNotBlank() }?.let { return it }
        val fetched = runCatching {
            val body = TranslationDownloadWorker.fetchUrl(
                "https://api.quran.com/api/v4/quran/translations/57?verse_key=$ayahKey",
            )
            val parsed = json.decodeFromString<SingleTranslitResponse>(body)
            parsed.translations.firstOrNull()?.text
                ?.let { QuranTextParser.cleanTranslationText(it) }
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
        if (fetched != null) {
            preferences.cacheTransliteration(ayahKey, fetched)
        }
        return fetched
    }

    private fun dailyCardLanguageSpec(label: String): DailyLangSpec = when (label) {
        "Urdu" -> DailyLangSpec("ur_jalandhari", 234, "Urdu", "Fatah Muhammad Jalandhari")
        "Hindi" -> DailyLangSpec("hi_farooq", 122, "Hindi", "Maulana Azizul Haque al-Umari")
        "Hinglish" -> DailyLangSpec("ur_roman", 831, "Roman Urdu", "Abul Ala Maududi")
        "Bengali" -> DailyLangSpec("bn_taisirul", 161, "Bengali", "Taisirul Quran")
        else -> DailyLangSpec("en_saheeh", 20, "English", "Saheeh International")
    }

    private data class DailyLangSpec(
        val packId: String,
        val resourceId: Int,
        val languageName: String,
        val author: String,
    )

    private suspend fun resolveOrFetchSingleTranslation(
        resourceId: Int,
        ayahKey: String,
    ): String? {
        val prefs = context.getSharedPreferences("hidaya_daily_trans_cache", Context.MODE_PRIVATE)
        val cacheKey = "${resourceId}_$ayahKey"
        prefs.getString(cacheKey, null)?.takeIf { it.isNotBlank() }?.let { return it }

        val fetched = runCatching {
            val body = TranslationDownloadWorker.fetchUrl(
                "https://api.quran.com/api/v4/quran/translations/$resourceId?verse_key=$ayahKey",
            )
            val parsed = json.decodeFromString<SingleTranslitResponse>(body)
            parsed.translations.firstOrNull()?.text
                ?.let { QuranTextParser.cleanTranslationText(it) }
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
        if (fetched != null) {
            prefs.edit().putString(cacheKey, fetched).apply()
        }
        return fetched
    }

    private fun appLanguageToPackLanguage(language: AppLanguage): String? = when (language) {
        AppLanguage.BANGLA -> "Bengali"
        AppLanguage.URDU -> "Urdu"
        AppLanguage.TURKISH -> "Turkish"
        AppLanguage.INDONESIAN -> "Indonesian"
        AppLanguage.PERSIAN -> "Persian"
        AppLanguage.ENGLISH -> "English"
        AppLanguage.ARABIC, AppLanguage.SYSTEM -> null
    }
}
