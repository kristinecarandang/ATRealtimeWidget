package com.example.atrealtimewidget

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.net.UnknownHostException

private const val NOW = 1_000_000L

@OptIn(ExperimentalCoroutinesApi::class)
class DepartureViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val board = DepartureBoard(
        listOf(DepartureRow("14:37", "Henderson via Grafton", "on time"))
    )
    private val onehunga = Stop("605-id", "Onehunga Train Station", "605", true, 2, null)
    private val college = Stop("2419-id", "Mangere College", "2419", false, 3, null)
    private var loadCount = 0

    // Stands in for the real AT download. Counts calls so tests can check for repeat loads.
    private fun viewModelReturning(result: Result<DepartureBoard>) =
        DepartureViewModel(
            initialStop = onehunga,
            loadBoard = { loadCount++; result },
            ioDispatcher = dispatcher,
            nowMillis = { NOW }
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
    fun startsLoading_thenShowsBoard() = runTest(dispatcher) {
        val viewModel = viewModelReturning(Result.success(board))
        assertEquals(DepartureUiState.Loading, viewModel.state.value)
        advanceUntilIdle()
        assertEquals(DepartureUiState.Loaded(board, NOW), viewModel.state.value)
    }

    @Test
    fun failedLoad_showsError() = runTest(dispatcher) {
        val viewModel = viewModelReturning(Result.failure(UnknownHostException("api.at.govt.nz")))
        advanceUntilIdle()
        assertEquals(DepartureUiState.Failed(LoadError.NoInternet), viewModel.state.value)
    }

    @Test
    fun refreshWhileLoading_doesNotStartSecondLoad() = runTest(dispatcher) {
        val viewModel = viewModelReturning(Result.success(board))
        viewModel.refresh()
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(1, loadCount)
    }

    @Test
    fun refreshAfterLoad_keepsBoardWhileReloading() = runTest(dispatcher) {
        val viewModel = viewModelReturning(Result.success(board))
        advanceUntilIdle()
        viewModel.refresh()
        assertEquals(DepartureUiState.Loaded(board, NOW, isRefreshing = true), viewModel.state.value)
        advanceUntilIdle()
        assertEquals(DepartureUiState.Loaded(board, NOW), viewModel.state.value)
        assertEquals(2, loadCount)
    }

    @Test
    fun failedRefresh_keepsBoardAndShowsError_untilNextSuccess() = runTest(dispatcher) {
        var result = Result.success(board)
        val viewModel = DepartureViewModel(
            initialStop = onehunga,
            loadBoard = { result },
            ioDispatcher = dispatcher,
            nowMillis = { NOW }
        )
        advanceUntilIdle()

        result = Result.failure(UnknownHostException("api.at.govt.nz"))
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(
            DepartureUiState.Loaded(board, NOW, refreshError = LoadError.NoInternet),
            viewModel.state.value
        )

        result = Result.success(board)
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(DepartureUiState.Loaded(board, NOW), viewModel.state.value)
    }

    // Each stop gets its own board, and "605-id" is slow to download.
    private val collegeBoard = DepartureBoard(listOf(DepartureRow("08:14", "ONEHUNGA", "On time", route = "38")))

    private fun viewModelWithSlowFirstStop() = DepartureViewModel(
        initialStop = onehunga,
        loadBoard = { stopId ->
            if (stopId == "605-id") {
                delay(5_000)
                Result.success(board)
            } else {
                Result.success(collegeBoard)
            }
        },
        ioDispatcher = dispatcher,
        nowMillis = { NOW }
    )

    @Test
    fun showStop_clearsOldBoard_thenLoadsTheNewStop() = runTest(dispatcher) {
        val viewModel = viewModelWithSlowFirstStop()
        advanceUntilIdle()
        assertEquals(DepartureUiState.Loaded(board, NOW), viewModel.state.value)

        viewModel.showStop(college)
        assertEquals(college, viewModel.stop.value)
        assertEquals(DepartureUiState.Loading, viewModel.state.value)
        advanceUntilIdle()
        assertEquals(DepartureUiState.Loaded(collegeBoard, NOW), viewModel.state.value)
    }

    @Test
    fun showStop_duringADownload_neverShowsTheOldStopsBoard() = runTest(dispatcher) {
        val viewModel = viewModelWithSlowFirstStop()
        runCurrent()
        viewModel.showStop(college)
        // Long enough for the old stop's download to have finished, if it wasn't cancelled.
        advanceUntilIdle()
        assertEquals(DepartureUiState.Loaded(collegeBoard, NOW), viewModel.state.value)
    }

    @Test
    fun refreshAfterShowStop_reloadsTheNewStop() = runTest(dispatcher) {
        val viewModel = viewModelWithSlowFirstStop()
        viewModel.showStop(college)
        advanceUntilIdle()
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(DepartureUiState.Loaded(collegeBoard, NOW), viewModel.state.value)
    }
}
