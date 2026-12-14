package com.example.atrealtimewidget

import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.UnknownHostException

class DepartureUiStateTest {
    private val row = DepartureRow("14:37", "Henderson via Grafton", "on time")

    @Test
    fun boardWithNoRows_meansNoDepartures() {
        val board = DepartureBoard("Onehunga Train Station", emptyList())
        assertEquals(DepartureUiState.NoDepartures, toUiState(Result.success(board)))
    }

    @Test
    fun boardWithRows_isLoaded() {
        val board = DepartureBoard("Onehunga Train Station", listOf(row))
        assertEquals(DepartureUiState.Loaded(board), toUiState(Result.success(board)))
    }

    @Test
    fun failure_isFailedNotNoDepartures() {
        val result = Result.failure<DepartureBoard>(UnknownHostException("api.at.govt.nz"))
        assertEquals(DepartureUiState.Failed(LoadError.NoInternet), toUiState(result))
    }

    @Test
    fun unexpectedFailure_isSomethingWentWrong() {
        val result = Result.failure<DepartureBoard>(IllegalStateException("oops"))
        assertEquals(DepartureUiState.Failed(LoadError.Unknown), toUiState(result))
    }

    @Test
    fun loading_cannotRefresh() {
        assertEquals(false, canRefresh(DepartureUiState.Loading))
    }

    @Test
    fun loaded_canRefresh() {
        val board = DepartureBoard("Onehunga Train Station", listOf(row))
        assertEquals(true, canRefresh(DepartureUiState.Loaded(board)))
    }

    @Test
    fun noDepartures_canRefresh() {
        assertEquals(true, canRefresh(DepartureUiState.NoDepartures))
    }

    @Test
    fun failed_canRefreshToRetry() {
        assertEquals(true, canRefresh(DepartureUiState.Failed(LoadError.NoInternet)))
    }
}
