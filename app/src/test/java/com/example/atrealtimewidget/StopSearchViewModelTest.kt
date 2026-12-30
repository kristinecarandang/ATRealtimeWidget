package com.example.atrealtimewidget

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.net.UnknownHostException

@OptIn(ExperimentalCoroutinesApi::class)
class StopSearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val station = Stop("136-id", "Maungawhau Train Station", "136", true, 2, null)
    private val college = Stop("2419-id", "Mangere College", "2419", false, 3, null)

    private var loadCount = 0
    private var result: Result<List<Stop>> = Result.success(listOf(station, college))

    private fun newViewModel() = StopSearchViewModel(
        loadStopList = { loadCount++; result },
        ioDispatcher = dispatcher,
        searchDispatcher = dispatcher
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun nothingTyped_downloadsNothing() = runTest(dispatcher) {
        val viewModel = newViewModel()
        advanceUntilIdle()
        assertEquals(StopSearchUiState.Hidden, viewModel.state)
        assertEquals(0, loadCount)
    }

    @Test
    fun typing_showsLoadingThenSuggestions() = runTest(dispatcher) {
        val viewModel = newViewModel()
        viewModel.onTextChange("maunga")
        assertEquals(StopSearchUiState.Loading, viewModel.state)
        advanceUntilIdle()
        assertEquals(StopSearchUiState.Suggestions(listOf(station)), viewModel.state)
    }

    @Test
    fun typingMore_downloadsOnlyOnce_andUsesTheNewestText() = runTest(dispatcher) {
        val viewModel = newViewModel()
        viewModel.onTextChange("m")
        viewModel.onTextChange("ma")
        advanceUntilIdle()
        viewModel.onTextChange("maunga")
        viewModel.onTextChange("mangere")
        advanceUntilIdle()
        assertEquals(StopSearchUiState.Suggestions(listOf(college)), viewModel.state)
        assertEquals(1, loadCount)
    }

    @Test
    fun noMatch_saysSo() = runTest(dispatcher) {
        val viewModel = newViewModel()
        viewModel.onTextChange("zzzz")
        advanceUntilIdle()
        assertEquals(StopSearchUiState.NoMatches, viewModel.state)
    }

    @Test
    fun failedDownload_showsError_thenRetryWorks() = runTest(dispatcher) {
        result = Result.failure(UnknownHostException("api.at.govt.nz"))
        val viewModel = newViewModel()
        viewModel.onTextChange("maunga")
        advanceUntilIdle()
        assertEquals(StopSearchUiState.Failed(LoadError.NoInternet), viewModel.state)

        result = Result.success(listOf(station))
        viewModel.onRetry()
        assertEquals(StopSearchUiState.Loading, viewModel.state)
        advanceUntilIdle()
        assertEquals(StopSearchUiState.Suggestions(listOf(station)), viewModel.state)
    }

    @Test
    fun selecting_remembersStop_fillsBox_andHidesSuggestions() = runTest(dispatcher) {
        val viewModel = newViewModel()
        viewModel.onTextChange("maunga")
        advanceUntilIdle()
        viewModel.onSelect(station)
        advanceUntilIdle()
        assertEquals(station, viewModel.selectedStop)
        assertEquals("136 · Maungawhau Train Station", viewModel.text)
        assertEquals(StopSearchUiState.Hidden, viewModel.state)
    }

    @Test
    fun editingAfterSelecting_forgetsTheStop() = runTest(dispatcher) {
        val viewModel = newViewModel()
        viewModel.onSelect(station)
        viewModel.onTextChange("136 · Maungawhau Train Statio")
        assertNull(viewModel.selectedStop)
    }

    @Test
    fun clearing_emptiesTheBox_evenDuringTheDownload() = runTest(dispatcher) {
        val viewModel = newViewModel()
        viewModel.onTextChange("maunga")
        viewModel.onClear()
        advanceUntilIdle()
        assertEquals("", viewModel.text)
        assertEquals(StopSearchUiState.Hidden, viewModel.state)
    }
}
