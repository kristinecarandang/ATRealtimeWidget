package com.example.atrealtimewidget

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.atrealtimewidget.ui.theme.ATRealtimeWidgetTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Draws DepartureScreen with fixed, made-up states and checks what's on screen.
// No network: nothing here calls loadDepartureBoard().
@RunWith(AndroidJUnit4::class)
class DepartureScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val onehunga = Stop("605-b9605c8e", "Onehunga Train Station", "605", true, 2, null)
    private val college = Stop("2419-9c55e172", "Mangere College", "2419", false, 3, null)

    private fun show(state: DepartureUiState, stop: Stop = onehunga, onRefresh: () -> Unit = {}) {
        composeRule.setContent {
            ATRealtimeWidgetTheme {
                DepartureScreen(stop = stop, state = state, onRefresh = onRefresh)
            }
        }
    }

    private fun loaded(board: DepartureBoard) =
        DepartureUiState.Loaded(board, updatedAtMillis = System.currentTimeMillis())

    private val trainBoard = DepartureBoard(
        rows = listOf(DepartureRow("14:37", "Henderson via Grafton", "2 min late", platform = "1"))
    )

    private val busBoard = DepartureBoard(
        rows = listOf(DepartureRow("08:14", "ONEHUNGA", "On time", route = "38"))
    )

    @Test
    fun loading_showsLoadingText() {
        show(DepartureUiState.Loading)
        composeRule.onNodeWithText("Loading...").assertIsDisplayed()
    }

    @Test
    fun trainDepartures_showStationRowAndPlatform() {
        show(loaded(trainBoard))
        composeRule.onNodeWithText("605 · Onehunga Train Station").assertIsDisplayed()
        composeRule.onNodeWithText("Updated just now").assertIsDisplayed()
        composeRule.onNodeWithText("14:37").assertIsDisplayed()
        composeRule.onNodeWithText("Henderson via Grafton").assertIsDisplayed()
        composeRule.onNodeWithText("2 min late").assertIsDisplayed()
        composeRule.onNodeWithText("Pl. 1").assertIsDisplayed()
    }

    @Test
    fun busDepartures_showRouteAndNoPlatform() {
        show(loaded(busBoard), stop = college)
        composeRule.onNodeWithText("2419 · Mangere College").assertIsDisplayed()
        composeRule.onNodeWithText("08:14").assertIsDisplayed()
        composeRule.onNodeWithText("38 · ONEHUNGA").assertIsDisplayed()
        composeRule.onNodeWithText("On time").assertIsDisplayed()
        composeRule.onNodeWithText("Pl.", substring = true).assertDoesNotExist()
    }

    @Test
    fun longDestination_doesNotPushOutStatusOrPlatform() {
        val row = DepartureRow("14:37", "Henderson via Grafton ".repeat(10), "2 min late", platform = "1")
        show(loaded(DepartureBoard(listOf(row))))
        composeRule.onNodeWithText("2 min late").assertIsDisplayed()
        composeRule.onNodeWithText("Pl. 1").assertIsDisplayed()
    }

    @Test
    fun noDepartures_showsMessageAndStop() {
        show(DepartureUiState.NoDepartures)
        composeRule.onNodeWithText("No departures to show").assertIsDisplayed()
        // Still says which stop this is about.
        composeRule.onNodeWithText("605 · Onehunga Train Station").assertIsDisplayed()
    }

    @Test
    fun noInternetError_showsMessage() {
        show(DepartureUiState.Failed(LoadError.NoInternet))
        composeRule.onNodeWithText("No internet connection").assertIsDisplayed()
    }

    @Test
    fun atUnavailableError_showsMessage() {
        show(DepartureUiState.Failed(LoadError.AtUnavailable))
        composeRule.onNodeWithText("Couldn't reach Auckland Transport").assertIsDisplayed()
    }

    @Test
    fun unknownError_showsMessage() {
        show(DepartureUiState.Failed(LoadError.Unknown))
        composeRule.onNodeWithText("Something went wrong").assertIsDisplayed()
    }

    @Test
    fun tappingRefresh_callsOnRefresh() {
        var taps = 0
        show(loaded(trainBoard), onRefresh = { taps++ })
        composeRule.onNodeWithContentDescription("Refresh").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(1, taps) }
    }

    @Test
    fun pullingDown_callsOnRefresh() {
        var pulls = 0
        show(loaded(trainBoard), onRefresh = { pulls++ })
        composeRule.onRoot().performTouchInput { swipeDown() }
        composeRule.runOnIdle { assertEquals(1, pulls) }
    }

    @Test
    fun refreshing_keepsBoardOnScreen() {
        show(loaded(trainBoard).copy(isRefreshing = true))
        composeRule.onNodeWithText("Henderson via Grafton").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Refreshing").assertIsNotEnabled()
    }

    @Test
    fun failedRefresh_showsErrorAndKeepsBoard() {
        show(loaded(trainBoard).copy(refreshError = LoadError.NoInternet))
        composeRule.onNodeWithText("No internet connection").assertIsDisplayed()
        composeRule.onNodeWithText("Henderson via Grafton").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Refresh").assertIsEnabled()
    }

    @Test
    fun refresh_isDisabledWhileLoading() {
        var taps = 0
        show(DepartureUiState.Loading, onRefresh = { taps++ })
        composeRule.onNodeWithContentDescription("Refreshing").assertIsNotEnabled().performClick()
        composeRule.runOnIdle { assertEquals(0, taps) }
    }

    @Test
    fun refresh_isEnabledAfterErrorToRetry() {
        show(DepartureUiState.Failed(LoadError.NoInternet))
        composeRule.onNodeWithContentDescription("Refresh").assertIsEnabled()
    }
}
