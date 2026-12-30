package com.example.atrealtimewidget

import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.UnknownHostException

private const val NOW = 1_000_000L

class DepartureUiStateTest {
    private val row = DepartureRow("14:37", "Henderson via Grafton", "on time")

    @Test
    fun boardWithNoRows_meansNoDepartures() {
        val board = DepartureBoard("Onehunga Train Station", emptyList())
        assertEquals(DepartureUiState.NoDepartures, toUiState(Result.success(board), NOW))
    }

    @Test
    fun boardWithRows_isLoaded() {
        val board = DepartureBoard("Onehunga Train Station", listOf(row))
        assertEquals(DepartureUiState.Loaded(board, NOW), toUiState(Result.success(board), NOW))
    }

    @Test
    fun failure_isFailedNotNoDepartures() {
        val result = Result.failure<DepartureBoard>(UnknownHostException("api.at.govt.nz"))
        assertEquals(DepartureUiState.Failed(LoadError.NoInternet), toUiState(result, NOW))
    }

    @Test
    fun unexpectedFailure_isSomethingWentWrong() {
        val result = Result.failure<DepartureBoard>(IllegalStateException("oops"))
        assertEquals(DepartureUiState.Failed(LoadError.Unknown), toUiState(result, NOW))
    }

    @Test
    fun loading_cannotRefresh() {
        assertEquals(false, canRefresh(DepartureUiState.Loading))
    }

    @Test
    fun loaded_canRefresh() {
        val board = DepartureBoard("Onehunga Train Station", listOf(row))
        assertEquals(true, canRefresh(DepartureUiState.Loaded(board, NOW)))
    }

    @Test
    fun noDepartures_canRefresh() {
        assertEquals(true, canRefresh(DepartureUiState.NoDepartures))
    }

    @Test
    fun failed_canRefreshToRetry() {
        assertEquals(true, canRefresh(DepartureUiState.Failed(LoadError.NoInternet)))
    }

    private val loaded = DepartureUiState.Loaded(DepartureBoard("Onehunga Train Station", listOf(row)), NOW)

    @Test
    fun alreadyRefreshing_cannotRefresh() {
        assertEquals(false, canRefresh(loaded.copy(isRefreshing = true)))
    }

    @Test
    fun refreshing_keepsTheBoard() {
        assertEquals(loaded.copy(isRefreshing = true), refreshingState(loaded))
    }

    @Test
    fun refreshing_clearsTheLastError() {
        val afterError = loaded.copy(refreshError = LoadError.NoInternet)
        assertEquals(loaded.copy(isRefreshing = true), refreshingState(afterError))
    }

    @Test
    fun failedRefresh_keepsOldBoardAndItsTime() {
        val result = Result.failure<DepartureBoard>(UnknownHostException("api.at.govt.nz"))
        assertEquals(
            loaded.copy(refreshError = LoadError.NoInternet),
            toUiState(result, NOW + 60_000, previous = loaded.copy(isRefreshing = true))
        )
    }

    @Test
    fun refreshing_withNoBoard_showsLoading() {
        assertEquals(DepartureUiState.Loading, refreshingState(DepartureUiState.Failed(LoadError.NoInternet)))
        assertEquals(DepartureUiState.Loading, refreshingState(DepartureUiState.NoDepartures))
    }

    @Test
    fun updatedText_underAMinute_saysJustNow() {
        assertEquals("Updated just now", updatedText(NOW, NOW + 59_999))
    }

    @Test
    fun updatedText_afterAMinute_countsMinutes() {
        assertEquals("Updated 1 min ago", updatedText(NOW, NOW + 60_000))
        assertEquals("Updated 3 min ago", updatedText(NOW, NOW + 200_000))
    }
}
