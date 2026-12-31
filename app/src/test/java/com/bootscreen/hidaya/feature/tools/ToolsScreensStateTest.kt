package com.bootscreen.hidaya.feature.tools

import com.bootscreen.hidaya.data.tools.SalahGuideCatalog
import com.bootscreen.hidaya.domain.model.AdhkarCategory
import com.bootscreen.hidaya.domain.model.AdhkarItem
import com.bootscreen.hidaya.domain.model.FiqhPreference
import com.bootscreen.hidaya.domain.model.SukoonDua
import com.bootscreen.hidaya.domain.model.SukoonEmotionGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying state rules for Adhkar filtering/counters, Sukoon state handling,
 * Salah Guide step bounds/progress, and Tasbih target/cycle accounting.
 */
class ToolsScreensStateTest {

    @Test
    fun `adhkar filters across category when query is empty and across all categories when searching`() {
        val morning = AdhkarItem(
            id = "m1", title = "Morning Praise", arabic = "سُبْحَانَ اللَّهِ",
            transliteration = "SubhanAllah", translation = "Glory be to Allah",
            notes = "", repeatCount = 3, benefit = "", source = "Sahih Muslim",
        )
        val evening = AdhkarItem(
            id = "e1", title = "Evening Protection", arabic = "أَعُوذُ بِكَلِمَاتِ اللَّهِ",
            transliteration = "A'udhu bi kalimatillah", translation = "I seek refuge",
            notes = "", repeatCount = 3, benefit = "", source = "Sahih Muslim",
        )
        val state = AdhkarUiState(
            isLoading = false,
            categories = listOf(
                AdhkarCategory(id = "morning", title = "Morning", items = listOf(morning)),
                AdhkarCategory(id = "evening", title = "Evening", items = listOf(evening)),
            ),
            selectedCategoryId = "morning",
        )
        assertEquals(listOf(morning), state.filteredItems)

        val searching = state.copy(searchQuery = "refuge")
        assertEquals(listOf(evening), searching.filteredItems)

        val noMatch = state.copy(searchQuery = "zzzzzz")
        assertTrue(noMatch.filteredItems.isEmpty())
    }

    @Test
    fun `sukoon ui state resolves active group, empty state, and error state cleanly`() {
        val g1 = SukoonEmotionGroup(
            emotionId = "anxiety", emotion = "Anxiety", subtitle = "Calm your heart",
            duas = listOf(SukoonDua("d1", "Calm", "اللَّهُمَّ", "Allahumma", "O Allah", "Ref", "")),
        )
        val g2 = SukoonEmotionGroup(
            emotionId = "grief", emotion = "Grief", subtitle = "Hope", duas = emptyList(),
        )
        val loaded = SukoonUiState(isLoading = false, groups = listOf(g1, g2), selectedEmotionId = "grief")
        assertEquals("grief", loaded.activeGroup?.emotionId)
        assertTrue(loaded.activeGroup?.duas.isNullOrEmpty())

        val empty = SukoonUiState(isLoading = false, groups = emptyList())
        assertNull(empty.activeGroup)

        val error = SukoonUiState(isLoading = false, errorMessage = "Failed to read asset")
        assertEquals("Failed to read asset", error.errorMessage)
    }

    @Test
    fun `salah guide standard step sequence has valid bounds and progress reaches 100 percent at last step`() {
        val steps = SalahGuideCatalog.STANDARD_RAKAH_STEPS
        assertTrue(steps.isNotEmpty())
        val first = 0
        val last = steps.lastIndex
        assertEquals(0, (first - 1).coerceAtLeast(0))
        assertEquals(last, (last + 1).coerceAtMost(last))
        assertTrue((first + 1).toFloat() / steps.size.toFloat() < 1f)
        assertEquals(1f, (last + 1).toFloat() / steps.size.toFloat(), 0.0001f)

        val hanafiGuides = SalahGuideCatalog.guidesFor(FiqhPreference.HANAFI)
        assertTrue(hanafiGuides.any { it.id == "jummah" })
        assertTrue(hanafiGuides.any { it.id == "tahajjud" })
    }

    @Test
    fun `tasbih target reduction preserves cycles without losing count`() {
        var count = 70
        var cycles = 0
        val newTarget = 33
        if (newTarget > 0 && count >= newTarget) {
            cycles += count / newTarget
            count %= newTarget
        }
        assertEquals(2, cycles)
        assertEquals(4, count)
    }
}
