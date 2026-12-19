package com.bootscreen.hidaya.core.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.bootscreen.hidaya.data.audio.RoomRecitersRepository
import com.bootscreen.hidaya.data.hadith.RoomHadithRepository
import com.bootscreen.hidaya.data.quran.RoomQuranRepository
import com.bootscreen.hidaya.data.room.AudioDao
import com.bootscreen.hidaya.data.room.HadithDao
import com.bootscreen.hidaya.data.room.IslamicDatabase
import com.bootscreen.hidaya.data.room.QuranDao
import com.bootscreen.hidaya.domain.repository.HadithRepository
import com.bootscreen.hidaya.domain.repository.QuranRepository
import com.bootscreen.hidaya.domain.repository.RecitersRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Hilt providers and bindings for Room database, Quran, and Reciters repositories. */
@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseModule {

    @Binds
    @Singleton
    abstract fun bindQuranRepository(impl: RoomQuranRepository): QuranRepository

    @Binds
    @Singleton
    abstract fun bindRecitersRepository(impl: RoomRecitersRepository): RecitersRepository

    @Binds
    @Singleton
    abstract fun bindHadithRepository(impl: RoomHadithRepository): HadithRepository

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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS favourite_reciters (
                        reciter_id INTEGER NOT NULL PRIMARY KEY,
                        added_at INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reciter_tracks (
                        reciter_id INTEGER NOT NULL,
                        surah_id INTEGER NOT NULL,
                        audio_url TEXT NOT NULL,
                        file_size_bytes INTEGER NOT NULL,
                        PRIMARY KEY(reciter_id, surah_id)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_reciter_tracks_reciter_id ON reciter_tracks(reciter_id)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS downloaded_surah_audio (
                        track_key TEXT NOT NULL PRIMARY KEY,
                        reciter_id INTEGER NOT NULL,
                        surah_id INTEGER NOT NULL,
                        local_path TEXT NOT NULL,
                        file_size_bytes INTEGER NOT NULL,
                        downloaded_at INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_downloaded_surah_audio_reciter_id_surah_id ON downloaded_surah_audio(reciter_id, surah_id)",
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS hadith_collections (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        name_arabic TEXT NOT NULL,
                        author TEXT NOT NULL,
                        default_grade TEXT NOT NULL,
                        accent_hex TEXT NOT NULL,
                        hadith_count INTEGER NOT NULL,
                        chapter_count INTEGER NOT NULL,
                        is_bundled INTEGER NOT NULL,
                        is_downloaded INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS hadith_chapters (
                        chapter_key TEXT NOT NULL PRIMARY KEY,
                        collection_id TEXT NOT NULL,
                        chapter_number INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        first_hadith INTEGER NOT NULL,
                        last_hadith INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_hadith_chapters_collection_id_chapter_number ON hadith_chapters(collection_id, chapter_number)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS hadiths (
                        hadith_key TEXT NOT NULL PRIMARY KEY,
                        collection_id TEXT NOT NULL,
                        chapter_number INTEGER NOT NULL,
                        hadith_number TEXT NOT NULL,
                        hadith_sort REAL NOT NULL,
                        text_arabic TEXT NOT NULL,
                        text_english TEXT NOT NULL,
                        grading TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_hadiths_collection_id_chapter_number ON hadiths(collection_id, chapter_number)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_hadiths_collection_id_hadith_number ON hadiths(collection_id, hadith_number)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS hadith_bookmarks (
                        hadith_key TEXT NOT NULL PRIMARY KEY,
                        collection_id TEXT NOT NULL,
                        hadith_number TEXT NOT NULL,
                        added_at INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE hadith_collections ADD COLUMN category TEXT NOT NULL DEFAULT 'Primary'")
                db.execSQL("ALTER TABLE hadith_collections ADD COLUMN size_label TEXT NOT NULL DEFAULT '~2.0 MB'")
                db.execSQL("ALTER TABLE hadith_collections ADD COLUMN source_label TEXT NOT NULL DEFAULT 'fawazahmed0/hadith-api (Unlicense)'")
                db.execSQL("ALTER TABLE hadith_collections ADD COLUMN source_type TEXT NOT NULL DEFAULT 'fawaz'")
                db.execSQL("ALTER TABLE hadith_collections ADD COLUMN source_path TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE hadiths ADD COLUMN narrator TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE hadiths ADD COLUMN reference_text TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE hadiths ADD COLUMN translation_source TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS hadith_history (
                        id INTEGER NOT NULL PRIMARY KEY,
                        collection_id TEXT NOT NULL,
                        collection_name TEXT NOT NULL,
                        chapter_number INTEGER NOT NULL,
                        chapter_title TEXT NOT NULL,
                        hadith_number TEXT NOT NULL,
                        opened_at INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_hadiths_collection_id_hadith_sort ON hadiths(collection_id, hadith_sort)",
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
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .build()
        }

        @Provides
        fun provideQuranDao(database: IslamicDatabase): QuranDao = database.quranDao()

        @Provides
        fun provideAudioDao(database: IslamicDatabase): AudioDao = database.audioDao()

        @Provides
        fun provideHadithDao(database: IslamicDatabase): HadithDao = database.hadithDao()
    }
}
