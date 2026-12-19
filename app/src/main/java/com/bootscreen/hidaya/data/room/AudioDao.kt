package com.bootscreen.hidaya.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AudioDao {

    @Query("SELECT reciter_id FROM favourite_reciters")
    fun observeFavouriteReciterIds(): Flow<List<Int>>

    @Query("SELECT EXISTS(SELECT 1 FROM favourite_reciters WHERE reciter_id = :reciterId)")
    suspend fun isFavouriteReciter(reciterId: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavouriteReciter(entity: FavouriteReciterEntity)

    @Query("DELETE FROM favourite_reciters WHERE reciter_id = :reciterId")
    suspend fun deleteFavouriteReciter(reciterId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrackUrls(rows: List<ReciterTrackUrlEntity>)

    @Query("SELECT * FROM reciter_tracks WHERE reciter_id = :reciterId ORDER BY surah_id ASC")
    fun observeTrackUrlsForReciter(reciterId: Int): Flow<List<ReciterTrackUrlEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownloadedAudio(entity: DownloadedSurahAudioEntity)

    @Query("SELECT * FROM downloaded_surah_audio WHERE reciter_id = :reciterId")
    fun observeDownloadedForReciter(reciterId: Int): Flow<List<DownloadedSurahAudioEntity>>

    @Query("SELECT * FROM downloaded_surah_audio WHERE track_key = :trackKey LIMIT 1")
    suspend fun getDownloadedByKey(trackKey: String): DownloadedSurahAudioEntity?

    @Query("DELETE FROM downloaded_surah_audio WHERE track_key = :trackKey")
    suspend fun deleteDownloadedByKey(trackKey: String)
}
