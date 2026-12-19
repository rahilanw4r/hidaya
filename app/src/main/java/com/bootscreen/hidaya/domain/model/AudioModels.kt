package com.bootscreen.hidaya.domain.model

/**
 * Reciter metadata for the audio directory.
 */
data class ReciterInfo(
    val id: Int,
    val name: String,
    val initials: String,
    val country: String,
    val style: String,
    val isPopular: Boolean,
    val isFavourite: Boolean = false,
)

/**
 * Single Surah audio track for a specific reciter.
 */
data class ReciterTrack(
    val trackKey: String,
    val reciterId: Int,
    val surahId: Int,
    val surahNameEnglish: String,
    val surahNameArabic: String,
    val ayahCount: Int,
    val audioUrl: String,
    val localFilePath: String? = null,
    val isDownloaded: Boolean = false,
)

/** Repeat modes for Surah playback. */
enum class AudioRepeatMode(val label: String) {
    OFF("Repeat off"),
    ONE("Repeat surah"),
    ALL("Repeat all"),
}

/** Active playback state observed by the mini player and full player. */
data class AudioPlaybackState(
    val reciter: ReciterInfo? = null,
    val currentSurahId: Int? = null,
    val surahNameEnglish: String = "",
    val surahNameArabic: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: AudioRepeatMode = AudioRepeatMode.OFF,
    val sleepTimerRemainingSeconds: Int? = null,
    val errorMessage: String? = null,
) {
    val hasActiveTrack: Boolean get() = reciter != null && currentSurahId != null
}

/** Timestamp window (in milliseconds) for one recited ayah within a surah MP3. */
data class AyahTimingWindow(
    val ayahNumber: Int,
    val startMs: Long,
    val endMs: Long,
)

/** Lyrics/ayah display state paired with active recitation playback. */
data class RecitationLyricsState(
    val surahId: Int? = null,
    val ayahs: List<AyahInfo> = emptyList(),
    val timings: List<AyahTimingWindow> = emptyList(),
    val isExactSynced: Boolean = false,
)
