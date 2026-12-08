package com.rahil.islamic.core.di

import com.rahil.islamic.data.datastore.DataStoreAppPreferencesRepository
import com.rahil.islamic.data.datastore.DataStoreQiblaPreferencesRepository
import com.rahil.islamic.data.location.FusedLocationRepository
import com.rahil.islamic.data.sensor.AndroidCompassRepository
import com.rahil.islamic.domain.repository.AppPreferencesRepository
import com.rahil.islamic.domain.repository.CompassRepository
import com.rahil.islamic.domain.repository.LocationRepository
import com.rahil.islamic.domain.repository.QiblaPreferencesRepository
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
