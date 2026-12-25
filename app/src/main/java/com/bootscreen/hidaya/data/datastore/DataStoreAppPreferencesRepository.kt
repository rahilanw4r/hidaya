package com.bootscreen.hidaya.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bootscreen.hidaya.core.theme.LocalizationHelper
import com.bootscreen.hidaya.domain.model.AdhanAlertMode
import com.bootscreen.hidaya.domain.model.AppLanguage
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.AudioQuality
import com.bootscreen.hidaya.domain.model.FiqhPreference
import com.bootscreen.hidaya.domain.model.HighLatitudePreference
import com.bootscreen.hidaya.domain.model.PrayerCalculationMethod
import com.bootscreen.hidaya.domain.model.PrayerManualAdjustments
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.domain.model.PresetCities
import com.bootscreen.hidaya.domain.model.ThemeMode
import com.bootscreen.hidaya.domain.repository.AppPreferences
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appPreferencesStore: DataStore<Preferences> by preferencesDataStore(
    name = "app_preferences",
)

/**
 * DataStore-backed implementation of [AppPreferencesRepository].
 */
@Singleton
class DataStoreAppPreferencesRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : AppPreferencesRepository {

    override val preferences: Flow<AppPreferences> = context.appPreferencesStore.data.map { prefs ->
        AppPreferences(
            themeMode = prefs[KEY_THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.DARK,
            appLanguage = prefs[KEY_APP_LANGUAGE]?.let { name ->
                AppLanguage.entries.firstOrNull { it.name == name }
            } ?: AppLanguage.SYSTEM,
            audioQuality = prefs[KEY_AUDIO_QUALITY]?.let { name ->
                AudioQuality.entries.firstOrNull { it.name == name }
            } ?: AudioQuality.HIGH,
            prayerMethod = prefs[KEY_PRAYER_METHOD]?.let { name ->
                PrayerCalculationMethod.entries.firstOrNull { it.name == name }
            } ?: PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
            asrMadhab = prefs[KEY_ASR_MADHAB]?.let { name ->
                AsrMadhab.entries.firstOrNull { it.name == name }
            } ?: AsrMadhab.SHAFI,
            highLatitudePreference = prefs[KEY_HIGH_LAT_RULE]?.let { name ->
                HighLatitudePreference.entries.firstOrNull { it.name == name }
            } ?: HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
            prayerAdjustments = PrayerManualAdjustments(
                fajrMinutes = prefs[KEY_ADJ_FAJR] ?: 0,
                sunriseMinutes = prefs[KEY_ADJ_SUNRISE] ?: 0,
                dhuhrMinutes = prefs[KEY_ADJ_DHUHR] ?: 0,
                asrMinutes = prefs[KEY_ADJ_ASR] ?: 0,
                maghribMinutes = prefs[KEY_ADJ_MAGHRIB] ?: 0,
                ishaMinutes = prefs[KEY_ADJ_ISHA] ?: 0,
            ),
            adhanAlertMode = prefs[KEY_ADHAN_ALERT_MODE]?.let { name ->
                AdhanAlertMode.entries.firstOrNull { it.name == name }
            } ?: AdhanAlertMode.SOUND,
            use24HourClock = prefs[KEY_USE_24H_CLOCK] ?: false,
            elderFriendlyMode = prefs[KEY_ELDER_FRIENDLY_MODE] ?: false,
            quranArabicFontSizeSp = (prefs[KEY_QURAN_FONT_SIZE] ?: 28).coerceIn(20, 42),
            showQuranTranslationByDefault = prefs[KEY_QURAN_SHOW_TRANSLATION] ?: true,
            useDeviceLocation = prefs[KEY_USE_DEVICE_LOCATION] ?: true,
            hasPromptedLocationOnLaunch = prefs[KEY_PROMPTED_LOCATION_ON_LAUNCH] ?: false,
            manualCityId = prefs[KEY_MANUAL_CITY_ID] ?: PresetCities.DEFAULT.id,
            useCustomCoordinates = prefs[KEY_USE_CUSTOM_COORDS] ?: false,
            customLatitude = prefs[KEY_CUSTOM_LAT],
            customLongitude = prefs[KEY_CUSTOM_LON],
            customLocationLabel = prefs[KEY_CUSTOM_LABEL],
            lastGpsLatitude = prefs[KEY_LAST_GPS_LAT],
            lastGpsLongitude = prefs[KEY_LAST_GPS_LON],
            lastGpsAltitudeMeters = prefs[KEY_LAST_GPS_ALT],
            lastGpsCityName = prefs[KEY_LAST_GPS_CITY],
            lastGpsUpdatedEpochMillis = prefs[KEY_LAST_GPS_UPDATED_AT],
            prayerNotificationsEnabled = prefs[KEY_PRAYER_NOTIFICATIONS] ?: false,
            enabledPrayerReminders = (prefs[KEY_DISABLED_PRAYER_REMINDERS] ?: emptySet()).let { disabled ->
                PrayerType.entries.filter { it.isFard && it.name !in disabled }.toSet()
            },
            surahKahfReminderEnabled = prefs[KEY_KAHF_REMINDER] ?: false,
            fiqhPreference = FiqhPreference.fromStored(prefs[KEY_FIQH_PREFERENCE]),
            hasCompletedFiqhSetup = prefs[KEY_HAS_COMPLETED_FIQH_SETUP] ?: false,
            jummahTimeLabel = prefs[KEY_JUMMAH_TIME_LABEL]?.takeIf { it.isNotBlank() } ?: "1:30 PM",
            hijriAdjustmentDays = (prefs[KEY_HIJRI_ADJUSTMENT_DAYS] ?: 0).coerceIn(-2, 2),
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.appPreferencesStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    override suspend fun setAppLanguage(language: AppLanguage) {
        LocalizationHelper.cacheLanguage(context, language)
        context.appPreferencesStore.edit { it[KEY_APP_LANGUAGE] = language.name }
    }

    override suspend fun setAudioQuality(quality: AudioQuality) {
        context.appPreferencesStore.edit { it[KEY_AUDIO_QUALITY] = quality.name }
    }

    override suspend fun setPrayerMethod(method: PrayerCalculationMethod) {
        context.appPreferencesStore.edit { it[KEY_PRAYER_METHOD] = method.name }
    }

    override suspend fun setAsrMadhab(madhab: AsrMadhab) {
        context.appPreferencesStore.edit { it[KEY_ASR_MADHAB] = madhab.name }
    }

    override suspend fun setHighLatitudePreference(rule: HighLatitudePreference) {
        context.appPreferencesStore.edit { it[KEY_HIGH_LAT_RULE] = rule.name }
    }

    override suspend fun setPrayerAdjustments(adjustments: PrayerManualAdjustments) {
        context.appPreferencesStore.edit { prefs ->
            prefs[KEY_ADJ_FAJR] = adjustments.fajrMinutes.coerceIn(-30, 30)
            prefs[KEY_ADJ_SUNRISE] = adjustments.sunriseMinutes.coerceIn(-30, 30)
            prefs[KEY_ADJ_DHUHR] = adjustments.dhuhrMinutes.coerceIn(-30, 30)
            prefs[KEY_ADJ_ASR] = adjustments.asrMinutes.coerceIn(-30, 30)
            prefs[KEY_ADJ_MAGHRIB] = adjustments.maghribMinutes.coerceIn(-30, 30)
            prefs[KEY_ADJ_ISHA] = adjustments.ishaMinutes.coerceIn(-30, 30)
        }
    }

    override suspend fun setAdhanAlertMode(mode: AdhanAlertMode) {
        context.appPreferencesStore.edit { it[KEY_ADHAN_ALERT_MODE] = mode.name }
    }

    override suspend fun setUse24HourClock(enabled: Boolean) {
        context.appPreferencesStore.edit { it[KEY_USE_24H_CLOCK] = enabled }
    }

    override suspend fun setElderFriendlyMode(enabled: Boolean) {
        context.appPreferencesStore.edit { it[KEY_ELDER_FRIENDLY_MODE] = enabled }
    }

    override suspend fun setQuranArabicFontSizeSp(sizeSp: Int) {
        context.appPreferencesStore.edit { it[KEY_QURAN_FONT_SIZE] = sizeSp.coerceIn(20, 42) }
    }

    override suspend fun setShowQuranTranslationByDefault(enabled: Boolean) {
        context.appPreferencesStore.edit { it[KEY_QURAN_SHOW_TRANSLATION] = enabled }
    }

    override suspend fun setUseDeviceLocation(enabled: Boolean) {
        context.appPreferencesStore.edit { it[KEY_USE_DEVICE_LOCATION] = enabled }
    }

    override suspend fun setHasPromptedLocationOnLaunch(prompted: Boolean) {
        context.appPreferencesStore.edit { it[KEY_PROMPTED_LOCATION_ON_LAUNCH] = prompted }
    }

    override suspend fun setManualCityId(cityId: String) {
        context.appPreferencesStore.edit {
            it[KEY_MANUAL_CITY_ID] = cityId
            it[KEY_USE_CUSTOM_COORDS] = false
        }
    }

    override suspend fun saveCustomLocation(latitude: Double, longitude: Double, label: String?) {
        context.appPreferencesStore.edit { prefs ->
            prefs[KEY_USE_DEVICE_LOCATION] = false
            prefs[KEY_USE_CUSTOM_COORDS] = true
            prefs[KEY_CUSTOM_LAT] = latitude
            prefs[KEY_CUSTOM_LON] = longitude
            val cleanLabel = label?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanLabel != null) {
                prefs[KEY_CUSTOM_LABEL] = cleanLabel
            } else {
                prefs.remove(KEY_CUSTOM_LABEL)
            }
        }
    }

    override suspend fun saveLastGpsLocation(
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double?,
        cityName: String?,
        updatedAtMillis: Long,
    ) {
        context.appPreferencesStore.edit { prefs ->
            prefs[KEY_LAST_GPS_LAT] = latitude
            prefs[KEY_LAST_GPS_LON] = longitude
            prefs[KEY_LAST_GPS_UPDATED_AT] = updatedAtMillis
            if (altitudeMeters != null && altitudeMeters.isFinite()) {
                prefs[KEY_LAST_GPS_ALT] = altitudeMeters
            } else {
                prefs.remove(KEY_LAST_GPS_ALT)
            }
            val cleanCity = cityName?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanCity != null) {
                prefs[KEY_LAST_GPS_CITY] = cleanCity
            } else {
                prefs.remove(KEY_LAST_GPS_CITY)
            }
        }
    }

    override suspend fun setPrayerNotificationsEnabled(enabled: Boolean) {
        context.appPreferencesStore.edit { it[KEY_PRAYER_NOTIFICATIONS] = enabled }
    }

    override suspend fun setPrayerReminderEnabled(prayer: PrayerType, enabled: Boolean) {
        context.appPreferencesStore.edit { prefs ->
            val current = prefs[KEY_DISABLED_PRAYER_REMINDERS]?.toMutableSet() ?: mutableSetOf()
            if (enabled) {
                current.remove(prayer.name)
            } else {
                current.add(prayer.name)
            }
            prefs[KEY_DISABLED_PRAYER_REMINDERS] = current
        }
    }

    override suspend fun setSurahKahfReminderEnabled(enabled: Boolean) {
        context.appPreferencesStore.edit { it[KEY_KAHF_REMINDER] = enabled }
    }

    override suspend fun setFiqhPreference(preference: FiqhPreference, markCompleted: Boolean) {
        context.appPreferencesStore.edit { prefs ->
            prefs[KEY_FIQH_PREFERENCE] = preference.name
            if (markCompleted) {
                prefs[KEY_HAS_COMPLETED_FIQH_SETUP] = true
            }
        }
    }

    override suspend fun setJummahTimeLabel(label: String) {
        context.appPreferencesStore.edit { prefs ->
            prefs[KEY_JUMMAH_TIME_LABEL] = label.trim().ifBlank { "1:30 PM" }
        }
    }

    override suspend fun setHijriAdjustmentDays(days: Int) {
        context.appPreferencesStore.edit { prefs ->
            prefs[KEY_HIJRI_ADJUSTMENT_DAYS] = days.coerceIn(-2, 2)
        }
    }

    override suspend fun resetAllToDefaults() {
        LocalizationHelper.cacheLanguage(context, AppLanguage.SYSTEM)
        context.appPreferencesStore.edit { it.clear() }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val KEY_PRAYER_METHOD = stringPreferencesKey("prayer_method")
        val KEY_ASR_MADHAB = stringPreferencesKey("asr_madhab")
        val KEY_HIGH_LAT_RULE = stringPreferencesKey("high_latitude_rule")
        val KEY_ADJ_FAJR = intPreferencesKey("adj_fajr")
        val KEY_ADJ_SUNRISE = intPreferencesKey("adj_sunrise")
        val KEY_ADJ_DHUHR = intPreferencesKey("adj_dhuhr")
        val KEY_ADJ_ASR = intPreferencesKey("adj_asr")
        val KEY_ADJ_MAGHRIB = intPreferencesKey("adj_maghrib")
        val KEY_ADJ_ISHA = intPreferencesKey("adj_isha")
        val KEY_ADHAN_ALERT_MODE = stringPreferencesKey("adhan_alert_mode")
        val KEY_USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
        val KEY_ELDER_FRIENDLY_MODE = booleanPreferencesKey("elder_friendly_mode")
        val KEY_QURAN_FONT_SIZE = intPreferencesKey("quran_arabic_font_size")
        val KEY_QURAN_SHOW_TRANSLATION = booleanPreferencesKey("quran_show_translation_default")
        val KEY_USE_DEVICE_LOCATION = booleanPreferencesKey("use_device_location")
        val KEY_PROMPTED_LOCATION_ON_LAUNCH = booleanPreferencesKey("prompted_location_on_launch")
        val KEY_MANUAL_CITY_ID = stringPreferencesKey("manual_city_id")
        val KEY_USE_CUSTOM_COORDS = booleanPreferencesKey("use_custom_coordinates")
        val KEY_CUSTOM_LAT = doublePreferencesKey("custom_latitude")
        val KEY_CUSTOM_LON = doublePreferencesKey("custom_longitude")
        val KEY_CUSTOM_LABEL = stringPreferencesKey("custom_location_label")
        val KEY_LAST_GPS_LAT = doublePreferencesKey("last_gps_latitude")
        val KEY_LAST_GPS_LON = doublePreferencesKey("last_gps_longitude")
        val KEY_LAST_GPS_ALT = doublePreferencesKey("last_gps_altitude_meters")
        val KEY_LAST_GPS_CITY = stringPreferencesKey("last_gps_city_name")
        val KEY_LAST_GPS_UPDATED_AT = longPreferencesKey("last_gps_updated_epoch_millis")
        val KEY_PRAYER_NOTIFICATIONS = booleanPreferencesKey("prayer_notifications_enabled")
        val KEY_DISABLED_PRAYER_REMINDERS = stringSetPreferencesKey("disabled_prayer_reminders")
        val KEY_KAHF_REMINDER = booleanPreferencesKey("surah_kahf_reminder_enabled")
        val KEY_FIQH_PREFERENCE = stringPreferencesKey("fiqh_preference")
        val KEY_HAS_COMPLETED_FIQH_SETUP = booleanPreferencesKey("has_completed_fiqh_setup")
        val KEY_JUMMAH_TIME_LABEL = stringPreferencesKey("jummah_time_label")
        val KEY_HIJRI_ADJUSTMENT_DAYS = intPreferencesKey("hijri_adjustment_days")
    }
}
