package com.bootscreen.hidaya.feature.quran

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.data.dailyayah.DailyAyahPreferences
import com.bootscreen.hidaya.data.dailyayah.DailyAyahRepository
import com.bootscreen.hidaya.data.dailyayah.QuranReminderScheduler
import com.bootscreen.hidaya.data.dailyayah.QuranReminderWorker
import com.bootscreen.hidaya.domain.model.DailyAyah
import com.bootscreen.hidaya.domain.model.QuranReminderSettings
import com.bootscreen.hidaya.domain.model.TranslationPack
import com.bootscreen.hidaya.domain.repository.QuranRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Immutable state for [QuranRemindersScreen]. */
data class QuranRemindersUiState(
    val settings: QuranReminderSettings = QuranReminderSettings(),
    val downloadedPacks: List<TranslationPack> = emptyList(),
    val previewAyah: DailyAyah? = null,
    val statusMessage: String? = null,
)

/**
 * ViewModel managing Qur'anic Reminder notification preferences, quiet hours,
 * randomized WorkManager scheduling, and test/preview generation.
 */
@HiltViewModel
class QuranRemindersViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val preferences: DailyAyahPreferences,
    private val repository: DailyAyahRepository,
    private val scheduler: QuranReminderScheduler,
    private val quranRepository: QuranRepository,
) : ViewModel() {

    private val previewAyah = MutableStateFlow<DailyAyah?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<QuranRemindersUiState> = combine(
        preferences.settings,
        quranRepository.observeTranslationPacks(),
        previewAyah,
        statusMessage,
    ) { settings, packs, preview, status ->
        QuranRemindersUiState(
            settings = settings,
            downloadedPacks = packs.filter { it.isDownloaded },
            previewAyah = preview,
            statusMessage = status,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QuranRemindersUiState(),
    )

    init {
        refreshPreview()
    }

    fun setEnabled(enabled: Boolean) {
        updateAndReschedule { it.copy(enabled = enabled) }
    }

    fun setRemindersPerDay(count: Int) {
        updateAndReschedule {
            it.copy(
                remindersPerDay = count.coerceIn(
                    QuranReminderSettings.MIN_REMINDERS_PER_DAY,
                    QuranReminderSettings.MAX_REMINDERS_PER_DAY,
                ),
            )
        }
    }

    fun setActiveWindow(startMinute: Int, endMinute: Int) {
        val safeStart = startMinute.coerceIn(0, 1438)
        val safeEnd = endMinute.coerceIn(safeStart + 1, 1439)
        updateAndReschedule {
            it.copy(startMinuteOfDay = safeStart, endMinuteOfDay = safeEnd)
        }
    }

    fun setQuietHours(startMinute: Int, endMinute: Int) {
        updateAndReschedule {
            it.copy(
                quietStartMinuteOfDay = startMinute.mod(1440),
                quietEndMinuteOfDay = endMinute.mod(1440),
            )
        }
    }

    fun toggleDay(dayOfWeekValue: Int) {
        updateAndReschedule { current ->
            val next = if (dayOfWeekValue in current.selectedDays) {
                if (current.selectedDays.size > 1) current.selectedDays - dayOfWeekValue else current.selectedDays
            } else {
                current.selectedDays + dayOfWeekValue
            }
            current.copy(selectedDays = next)
        }
    }

    fun setTranslationPack(packId: String) {
        viewModelScope.launch {
            preferences.updateSettings { it.copy(translationPackId = packId) }
            scheduler.rescheduleFromPreferences()
            refreshPreview()
        }
    }

    fun setShowTransliteration(show: Boolean) {
        viewModelScope.launch {
            preferences.updateSettings { it.copy(showDailyAyahTransliteration = show) }
            repository.getOrCreateTodayAyah(forceNext = false)
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            if (!QuranReminderWorker.hasNotificationPermission(context)) {
                statusMessage.value = "Grant notification permission to test alerts."
                return@launch
            }
            val ayah = repository.pickNextReminderAyah(uiState.value.settings.translationPackId)
            if (ayah != null) {
                previewAyah.value = ayah
                QuranReminderWorker.postVerseNotification(context, ayah)
                statusMessage.value = "Test reminder sent (${ayah.surahNameEnglish} ${ayah.surahId}:${ayah.ayahNumber})."
            } else {
                statusMessage.value = "Unable to load Qur'an dataset right now."
            }
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    private fun refreshPreview() {
        viewModelScope.launch {
            previewAyah.value = repository.getOrCreateTodayAyah(forceNext = false)
        }
    }

    private fun updateAndReschedule(
        transform: (QuranReminderSettings) -> QuranReminderSettings,
    ) {
        viewModelScope.launch {
            preferences.updateSettings(transform)
            scheduler.rescheduleFromPreferences()
        }
    }
}
