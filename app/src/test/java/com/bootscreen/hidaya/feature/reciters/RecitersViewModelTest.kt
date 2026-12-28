package com.bootscreen.hidaya.feature.reciters

import com.bootscreen.hidaya.data.audio.ReciterCatalog
import com.bootscreen.hidaya.domain.model.ReciterInfo
import com.bootscreen.hidaya.domain.model.ReciterTrack
import com.bootscreen.hidaya.domain.model.SurahInfo
import com.bootscreen.hidaya.domain.repository.QuranRepository
import com.bootscreen.hidaya.domain.repository.RecitersRepository
import java.lang.reflect.Proxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecitersViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `filters reciters by country and search query`() = runTest(testDispatcher) {
        val repo = FakeRecitersRepository()
        val viewModel = RecitersViewModel(repo, fakeQuranRepository())
        val collectJob = launch { viewModel.uiState.collect {} }

        advanceUntilIdle()
        assertEquals(ReciterCatalog.ENTRIES.size, viewModel.uiState.value.filteredReciters.size)

        viewModel.selectCountry("Kuwait")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isFiltering)
        assertEquals(1, viewModel.uiState.value.filteredReciters.size)
        assertEquals("Mishari Rashid al-Afasy", viewModel.uiState.value.filteredReciters.first().name)

        viewModel.selectCountry(RecitersUiState.ALL_COUNTRIES)
        viewModel.onSearchQueryChanged("Muallim")
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.filteredReciters.size)
        assertEquals("Muallim", viewModel.uiState.value.filteredReciters.first().style)

        collectJob.cancel()
    }

    @Test
    fun `toggling favourite updates favourites section`() = runTest(testDispatcher) {
        val repo = FakeRecitersRepository()
        val viewModel = RecitersViewModel(repo, fakeQuranRepository())
        val collectJob = launch { viewModel.uiState.collect {} }

        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.favouriteReciters.isEmpty())

        viewModel.toggleFavourite(7)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.favouriteReciters.size)
        assertEquals(7, viewModel.uiState.value.favouriteReciters.first().id)

        collectJob.cancel()
    }

    private class FakeRecitersRepository : RecitersRepository {
        private val favIds = MutableStateFlow<Set<Int>>(emptySet())

        override fun observeReciters(): Flow<List<ReciterInfo>> = favIds.map { favs ->
            ReciterCatalog.ENTRIES.map { it.info.copy(isFavourite = it.info.id in favs) }
        }

        override fun observeReciter(reciterId: Int): Flow<ReciterInfo?> =
            observeReciters().map { list -> list.firstOrNull { it.id == reciterId } }

        override fun observeTracksForReciter(reciterId: Int): Flow<List<ReciterTrack>> =
            flowOf(emptyList())

        override suspend fun toggleFavouriteReciter(reciterId: Int) {
            favIds.value = if (reciterId in favIds.value) {
                favIds.value - reciterId
            } else {
                favIds.value + reciterId
            }
        }

        override suspend fun refreshTracksFromNetwork(reciterId: Int) = Unit
        override suspend fun deleteDownloadedTrack(reciterId: Int, surahId: Int) = Unit
        override fun reciterOfTheDay(reciters: List<ReciterInfo>): ReciterInfo? = reciters.firstOrNull()
    }

    private fun fakeQuranRepository(): QuranRepository = Proxy.newProxyInstance(
        QuranRepository::class.java.classLoader,
        arrayOf(QuranRepository::class.java),
    ) { _, method, _ ->
        when (method.name) {
            "observeSurahs" -> flowOf(emptyList<SurahInfo>())
            "ensureInitialized" -> Unit
            else -> null
        }
    } as QuranRepository
}
