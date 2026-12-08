package com.rahil.islamic.core.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE translation_packs ADD COLUMN resource_id INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ayah_translations (
                        pack_id TEXT NOT NULL,
                        ayah_key TEXT NOT NULL,
                        text TEXT NOT NULL,
                        PRIMARY KEY(pack_id, ayah_key)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_ayah_translations_ayah_key ON ayah_translations(ayah_key)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ayah_tajweed (
                        ayah_key TEXT NOT NULL PRIMARY KEY,
                        text_uthmani_tajweed TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS mushaf_lines (
                        page_number INTEGER NOT NULL,
                        line_number INTEGER NOT NULL,
                        text_uthmani TEXT NOT NULL,
                        PRIMARY KEY(page_number, line_number)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS offline_content_packs (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        subtitle TEXT NOT NULL,
                        size_label TEXT NOT NULL,
                        is_downloaded INTEGER NOT NULL,
                        is_enabled INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        @Provides
        @Singleton
        fun provideIslamicDatabase(
            @ApplicationContext context: Context,
        ): IslamicDatabase {
            return Room.databaseBuilder(
                context,
                IslamicDatabase::class.java,
                "islamic.db",
            )
                .addMigrations(MIGRATION_1_2)
                .build()
        }

        @Provides
        fun provideQuranDao(database: IslamicDatabase): QuranDao = database.quranDao()
    }
}
