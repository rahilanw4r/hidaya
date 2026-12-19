package com.bootscreen.hidaya.domain.repository

import com.bootscreen.hidaya.domain.model.ReciterInfo
import com.bootscreen.hidaya.domain.model.ReciterTrack
import kotlinx.coroutines.flow.Flow

/**
 * Repository providing reciter directory, favourite reciters, resolved surah MP3 tracks,
 * and offline surah audio downloads.
 */
interface RecitersRepository {
    /** Streams all reciters with favourite state. */
    fun observeReciters(): Flow<List<ReciterInfo>>

    /** Streams a single reciter with favourite state. */
    fun observeReciter(reciterId: Int): Flow<ReciterInfo?>

    /** Streams the 114 surah tracks for [reciterId], combining local downloads and streaming URLs. */
    fun observeTracksForReciter(reciterId: Int): Flow<List<ReciterTrack>>

    /** Toggles favourite status for [reciterId]. */
    suspend fun toggleFavouriteReciter(reciterId: Int)

    /** Refreshes verified chapter MP3 URLs from Quran.com API v4 when online. */
    suspend fun refreshTracksFromNetwork(reciterId: Int)

    /** Deletes a locally downloaded surah MP3 file and its Room record. */
    suspend fun deleteDownloadedTrack(reciterId: Int, surahId: Int)

    /** Selects the deterministic Reciter of the Day from [reciters]. */
    fun reciterOfTheDay(reciters: List<ReciterInfo>): ReciterInfo?
}
