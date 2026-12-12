package com.rahil.islamic.data.room

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Primary offline Room database storing Quran, Hadith, audio reciters, bookmarks, and progress.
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
        HadithCollectionEntity::class,
        HadithChapterEntity::class,
        HadithEntity::class,
        HadithBookmarkEntity::class,
        HadithHistoryEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class IslamicDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao
    abstract fun audioDao(): AudioDao
    abstract fun hadithDao(): HadithDao
}
