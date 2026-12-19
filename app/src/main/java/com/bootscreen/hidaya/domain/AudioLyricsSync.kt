package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.AyahInfo
import com.bootscreen.hidaya.domain.model.AyahTimingWindow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Pure Kotlin/JVM parser and fallback timing calculator for Spotify-style recitation ayah syncing.
 */
object AudioLyricsSync {

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class QdcAudioFilesResponse(
        @SerialName("audio_files")
        val audioFiles: List<QdcAudioFile> = emptyList(),
    )

    @Serializable
    private data class QdcAudioFile(
        @SerialName("verse_timings")
        val verseTimings: List<QdcVerseTiming> = emptyList(),
    )

    @Serializable
    private data class QdcVerseTiming(
        @SerialName("verse_key")
        val verseKey: String = "",
        @SerialName("timestamp_from")
        val timestampFrom: Long = -1L,
        @SerialName("timestamp_to")
        val timestampTo: Long = -1L,
    )

    /**
     * Parses `verse_timings` from the QuranCDN/QDC reciter chapter audio response JSON.
     */
    fun parseQdcTimingsJson(jsonText: String): List<AyahTimingWindow> {
        val parsed = json.decodeFromString<QdcAudioFilesResponse>(jsonText)
        val first = parsed.audioFiles.firstOrNull() ?: return emptyList()
        return first.verseTimings
            .mapNotNull { timing ->
                val ayahNum = timing.verseKey.substringAfter(':', "").toIntOrNull()
                    ?: return@mapNotNull null
                if (timing.timestampFrom < 0L || timing.timestampTo < timing.timestampFrom) {
                    return@mapNotNull null
                }
                AyahTimingWindow(
                    ayahNumber = ayahNum,
                    startMs = timing.timestampFrom,
                    endMs = timing.timestampTo,
                )
            }
            .sortedBy { it.ayahNumber }
    }

    /**
     * Generates proportional ayah timing windows from Arabic text weights when offline or when exact
     * timestamps are unavailable.
     */
    fun estimateTimings(ayahs: List<AyahInfo>, durationMs: Long): List<AyahTimingWindow> {
        if (ayahs.isEmpty() || durationMs <= 0L) return emptyList()
        val weights = ayahs.map { it.textUthmani.length.coerceAtLeast(10).toDouble() }
        val totalWeight = weights.sum().coerceAtLeast(1.0)
        var cursorMs = 0L
        return ayahs.mapIndexed { idx, ayah ->
            val sliceMs = if (idx == ayahs.lastIndex) {
                (durationMs - cursorMs).coerceAtLeast(1L)
            } else {
                ((weights[idx] / totalWeight) * durationMs).toLong().coerceAtLeast(1L)
            }
            val start = cursorMs
            val end = (cursorMs + sliceMs).coerceAtMost(durationMs)
            cursorMs = end
            AyahTimingWindow(ayahNumber = ayah.ayahNumber, startMs = start, endMs = end)
        }
    }

    /**
     * Finds the currently active ayah number at [positionMs], defaulting to the closest prior ayah.
     */
    fun activeAyahNumber(timings: List<AyahTimingWindow>, positionMs: Long): Int? {
        if (timings.isEmpty()) return null
        val exact = timings.firstOrNull { positionMs >= it.startMs && positionMs < it.endMs }
        if (exact != null) return exact.ayahNumber
        if (positionMs < timings.first().startMs) return timings.first().ayahNumber
        return timings.lastOrNull { positionMs >= it.startMs }?.ayahNumber ?: timings.last().ayahNumber
    }
}
