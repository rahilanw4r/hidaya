package com.rahil.islamic.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rahil.islamic.domain.model.AsrMadhab
import com.rahil.islamic.domain.model.HighLatitudePreference
import com.rahil.islamic.domain.model.PrayerCalculationMethod
import com.rahil.islamic.domain.model.PresetCities
import com.rahil.islamic.domain.model.ThemeMode
import com.rahil.islamic.domain.repository.AppPreferences
import com.rahil.islamic.domain.repository.AppPreferencesRepository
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
            prayerMethod = prefs[KEY_PRAYER_METHOD]?.let { name ->
                PrayerCalculationMethod.entries.firstOrNull { it.name == name }
            } ?: PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
            asrMadhab = prefs[KEY_ASR_MADHAB]?.let { name ->
                AsrMadhab.entries.firstOrNull { it.name == name }
            } ?: AsrMadhab.SHAFI,
            highLatitudePreference = prefs[KEY_HIGH_LAT_RULE]?.let { name ->
                HighLatitudePreference.entries.firstOrNull { it.name == name }
            } ?: HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
            useDeviceLocation = prefs[KEY_USE_DEVICE_LOCATION] ?: true,
            manualCityId = prefs[KEY_MANUAL_CITY_ID] ?: PresetCities.DEFAULT.id,
            prayerNotificationsEnabled = prefs[KEY_PRAYER_NOTIFICATIONS] ?: false,
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.appPreferencesStore.edit { it[KEY_THEME_MODE] = mode.name }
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

    override suspend fun setUseDeviceLocation(enabled: Boolean) {
        context.appPreferencesStore.edit { it[KEY_USE_DEVICE_LOCATION] = enabled }
    }

    override suspend fun setManualCityId(cityId: String) {
        context.appPreferencesStore.edit { it[KEY_MANUAL_CITY_ID] = cityId }
    }

    override suspend fun setPrayerNotificationsEnabled(enabled: Boolean) {
        context.appPreferencesStore.edit { it[KEY_PRAYER_NOTIFICATIONS] = enabled }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_PRAYER_METHOD = stringPreferencesKey("prayer_method")
        val KEY_ASR_MADHAB = stringPreferencesKey("asr_madhab")
        val KEY_HIGH_LAT_RULE = stringPreferencesKey("high_latitude_rule")
        val KEY_USE_DEVICE_LOCATION = booleanPreferencesKey("use_device_location")
        val KEY_MANUAL_CITY_ID = stringPreferencesKey("manual_city_id")
        val KEY_PRAYER_NOTIFICATIONS = booleanPreferencesKey("prayer_notifications_enabled")
    }
}
