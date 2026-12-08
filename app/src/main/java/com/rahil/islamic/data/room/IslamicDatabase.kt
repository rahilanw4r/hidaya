package com.rahil.islamic.data.room

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Primary offline Room database storing Quran text, translations, bookmarks, and reading progress.
 */
@Database(
    entities = [
        SurahEntity::class,
        AyahEntity::class,
        FavouriteSurahEntity::class,
        BookmarkEntity::class,
        ReadingProgressEntity::class,
        KhatamGoalEntity::class,
        ReadPageLogEntity::class,
        TranslationPackEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class IslamicDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao
}
