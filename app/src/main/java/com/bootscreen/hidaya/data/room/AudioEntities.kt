package com.bootscreen.hidaya.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "favourite_reciters")
data class FavouriteReciterEntity(
    @PrimaryKey @ColumnInfo(name = "reciter_id") val reciterId: Int,
    @ColumnInfo(name = "added_at") val addedAt: Long,
)

@Entity(
    tableName = "reciter_tracks",
    primaryKeys = ["reciter_id", "surah_id"],
    indices = [Index(value = ["reciter_id"])],
)
data class ReciterTrackUrlEntity(
    @ColumnInfo(name = "reciter_id") val reciterId: Int,
    @ColumnInfo(name = "surah_id") val surahId: Int,
    @ColumnInfo(name = "audio_url") val audioUrl: String,
    @ColumnInfo(name = "file_size_bytes") val fileSizeBytes: Long,
)

@Entity(
    tableName = "downloaded_surah_audio",
    indices = [Index(value = ["reciter_id", "surah_id"], unique = true)],
)
data class DownloadedSurahAudioEntity(
    @PrimaryKey @ColumnInfo(name = "track_key") val trackKey: String,
    @ColumnInfo(name = "reciter_id") val reciterId: Int,
    @ColumnInfo(name = "surah_id") val surahId: Int,
    @ColumnInfo(name = "local_path") val localPath: String,
    @ColumnInfo(name = "file_size_bytes") val fileSizeBytes: Long,
    @ColumnInfo(name = "downloaded_at") val downloadedAt: Long,
)
