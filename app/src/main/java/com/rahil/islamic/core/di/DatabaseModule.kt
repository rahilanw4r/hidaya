package com.rahil.islamic.core.di

import android.content.Context
import androidx.room.Room
import com.rahil.islamic.data.quran.RoomQuranRepository
import com.rahil.islamic.data.room.IslamicDatabase
import com.rahil.islamic.data.room.QuranDao
import com.rahil.islamic.domain.repository.QuranRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Hilt providers and bindings for Room database and Quran repository. */
@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseModule {

    @Binds
    @Singleton
    abstract fun bindQuranRepository(impl: RoomQuranRepository): QuranRepository

    companion object {
        @Provides
        @Singleton
        fun provideIslamicDatabase(
            @ApplicationContext context: Context,
        ): IslamicDatabase {
            return Room.databaseBuilder(
                context,
                IslamicDatabase::class.java,
                "islamic.db",
            ).build()
        }

        @Provides
        fun provideQuranDao(database: IslamicDatabase): QuranDao = database.quranDao()
    }
}
