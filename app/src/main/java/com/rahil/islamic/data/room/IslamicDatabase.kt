package com.rahil.islamic.data.room

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Primary offline Room database storing Quran text, downloaded translations, Tajweed,
 * Mushaf page lines, bookmarks, reading progress, and audio reciter downloads.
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
        AyahTranslationEntity::class,
        AyahTajweedEntity::class,
        MushafLineEntity::class,
        OfflineContentPackEntity::class,
        FavouriteReciterEntity::class,
        ReciterTrackUrlEntity::class,
        DownloadedSurahAudioEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class IslamicDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao
    abstract fun audioDao(): AudioDao
}
