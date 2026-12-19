package com.bootscreen.hidaya.core.di

import com.bootscreen.hidaya.data.datastore.DataStoreAppPreferencesRepository
import com.bootscreen.hidaya.data.datastore.DataStoreQiblaPreferencesRepository
import com.bootscreen.hidaya.data.location.FusedLocationRepository
import com.bootscreen.hidaya.data.sensor.AndroidCompassRepository
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import com.bootscreen.hidaya.domain.repository.CompassRepository
import com.bootscreen.hidaya.domain.repository.LocationRepository
import com.bootscreen.hidaya.domain.repository.QiblaPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Hilt bindings for location, compass sensor, and application preferences repositories. */
@Module
@InstallIn(SingletonComponent::class)
abstract class QiblaModule {

    @Binds
    @Singleton
    abstract fun bindLocationRepository(impl: FusedLocationRepository): LocationRepository

    @Binds
    @Singleton
    abstract fun bindCompassRepository(impl: AndroidCompassRepository): CompassRepository

    @Binds
    @Singleton
    abstract fun bindQiblaPreferencesRepository(
        impl: DataStoreQiblaPreferencesRepository,
    ): QiblaPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindAppPreferencesRepository(
        impl: DataStoreAppPreferencesRepository,
    ): AppPreferencesRepository
}
