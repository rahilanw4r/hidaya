package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.AyahInfo
import com.bootscreen.hidaya.domain.model.AyahTimingWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioLyricsSyncTest {

    @Test
    fun parseQdcTimingsJsonExtractsVerseKeysAndMilliseconds() {
        val sample = """
            {
              "audio_files": [
                {
                  "chapter_id": 1,
                  "verse_timings": [
                    {"verse_key": "1:1", "timestamp_from": 0, "timestamp_to": 6090},
                    {"verse_key": "1:2", "timestamp_from": 6090, "timestamp_to": 11680}
                  ]
                }
              ]
            }
        """.trimIndent()
        val parsed = AudioLyricsSync.parseQdcTimingsJson(sample)
        assertEquals(2, parsed.size)
        assertEquals(AyahTimingWindow(1, 0L, 6090L), parsed[0])
        assertEquals(AyahTimingWindow(2, 6090L, 11680L), parsed[1])
    }

    @Test
    fun estimateTimingsCoversFullDurationProportionally() {
        val ayahs = listOf(
            AyahInfo("1:1", 1, 1, 1, 1, "بِسْمِ اللَّهِ", null, "In the name of Allah", false),
            AyahInfo("1:2", 1, 2, 1, 1, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ الْعَظِيمِ", null, "All praise is due to Allah", false),
        )
        val estimated = AudioLyricsSync.estimateTimings(ayahs, durationMs = 10_000L)
        assertEquals(2, estimated.size)
        assertEquals(0L, estimated.first().startMs)
        assertEquals(10_000L, estimated.last().endMs)
        assertTrue(estimated[1].endMs - estimated[1].startMs > estimated[0].endMs - estimated[0].startMs)
    }

    @Test
    fun activeAyahNumberMatchesCurrentPosition() {
        val windows = listOf(
            AyahTimingWindow(1, 0L, 5_000L),
            AyahTimingWindow(2, 5_000L, 12_000L),
            AyahTimingWindow(3, 12_000L, 20_000L),
        )
        assertEquals(1, AudioLyricsSync.activeAyahNumber(windows, 2_500L))
        assertEquals(2, AudioLyricsSync.activeAyahNumber(windows, 5_000L))
        assertEquals(3, AudioLyricsSync.activeAyahNumber(windows, 25_000L))
    }
}
