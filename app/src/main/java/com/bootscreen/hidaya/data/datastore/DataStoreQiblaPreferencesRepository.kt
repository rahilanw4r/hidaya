package com.bootscreen.hidaya.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bootscreen.hidaya.domain.model.DistanceUnit
import com.bootscreen.hidaya.domain.repository.QiblaPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.qiblaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "qibla_preferences",
)

/**
 * DataStore-backed persistence for Qibla display settings.
 */
@Singleton
class DataStoreQiblaPreferencesRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : QiblaPreferencesRepository {

    override val distanceUnit: Flow<DistanceUnit> = context.qiblaDataStore.data.map { prefs ->
        when (prefs[KEY_DISTANCE_UNIT]) {
            DistanceUnit.MILES.name -> DistanceUnit.MILES
            else -> DistanceUnit.KM
        }
    }

    override suspend fun setDistanceUnit(unit: DistanceUnit) {
        context.qiblaDataStore.edit { prefs ->
            prefs[KEY_DISTANCE_UNIT] = unit.name
        }
    }

    private companion object {
        val KEY_DISTANCE_UNIT = stringPreferencesKey("distance_unit")
    }
}
