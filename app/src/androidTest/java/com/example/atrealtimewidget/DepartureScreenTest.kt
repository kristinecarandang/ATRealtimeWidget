package com.example.atrealtimewidget

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

    private fun show(state: DepartureUiState, onRefresh: () -> Unit = {}) {
        composeRule.setContent {
            ATRealtimeWidgetTheme {
                DepartureScreen(state = state, onRefresh = onRefresh)
            }
        }
    }

    private val trainBoard = DepartureBoard(
        stopName = "Onehunga Train Station",
        rows = listOf(DepartureRow("14:37", "Henderson via Grafton", "2 min late", platform = "1"))
    )

    private val busBoard = DepartureBoard(
        stopName = "Mangere College",
        rows = listOf(DepartureRow("08:14", "ONEHUNGA", "on time", route = "38"))
    )

    @Test
    fun loading_showsLoadingText() {
        show(DepartureUiState.Loading)
        composeRule.onNodeWithText("Loading...").assertIsDisplayed()
    }

    @Test
    fun trainDepartures_showStationRowAndPlatform() {
        show(DepartureUiState.Loaded(trainBoard))
        composeRule.onNodeWithText("Onehunga Train Station").assertIsDisplayed()
        composeRule.onNodeWithText("14:37   Henderson via Grafton   2 min late").assertIsDisplayed()
        composeRule.onNodeWithText("Pl. 1").assertIsDisplayed()
    }

    @Test
    fun busDepartures_showRouteAndNoPlatform() {
        show(DepartureUiState.Loaded(busBoard))
        composeRule.onNodeWithText("Mangere College").assertIsDisplayed()
        composeRule.onNodeWithText("08:14   38   ONEHUNGA   on time").assertIsDisplayed()
        composeRule.onNodeWithText("Pl.", substring = true).assertDoesNotExist()
    }

    @Test
    fun noDepartures_showsMessage() {
        show(DepartureUiState.NoDepartures)
        composeRule.onNodeWithText("No departures to show").assertIsDisplayed()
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
        show(DepartureUiState.Loaded(trainBoard), onRefresh = { taps++ })
        composeRule.onNodeWithText("Refresh").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(1, taps) }
    }

    @Test
    fun refresh_isDisabledWhileLoading() {
        var taps = 0
        show(DepartureUiState.Loading, onRefresh = { taps++ })
        composeRule.onNodeWithText("Refresh").assertIsNotEnabled().performClick()
        composeRule.runOnIdle { assertEquals(0, taps) }
    }

    @Test
    fun refresh_isEnabledAfterErrorToRetry() {
        show(DepartureUiState.Failed(LoadError.NoInternet))
        composeRule.onNodeWithText("Refresh").assertIsEnabled()
    }
}
