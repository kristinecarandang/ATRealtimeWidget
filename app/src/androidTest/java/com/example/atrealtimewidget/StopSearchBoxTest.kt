package com.example.atrealtimewidget

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.atrealtimewidget.ui.theme.ATRealtimeWidgetTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Draws StopSearchBox with fixed, made-up states. No network.
@RunWith(AndroidJUnit4::class)
class StopSearchBoxTest {
    @get:Rule
    val composeRule = createComposeRule()

    // Two real stops that share a name.
    private val college2390 = Stop("2390-efe943c3", "Mangere College", "2390", false, 3, null)
    private val college2419 = Stop("2419-9c55e172", "Mangere College", "2419", false, 3, null)

    private fun show(
        text: String,
        state: StopSearchUiState,
        actions: StopSearchActions = StopSearchActions()
    ) {
        composeRule.setContent {
            ATRealtimeWidgetTheme {
                StopSearchBox(text = text, state = state, actions = actions) {
                    Text(text = "Departures go here")
                }
            }
        }
    }

    @Test
    fun emptyBox_showsHintAndDepartures_andNoClearButton() {
        show(text = "", state = StopSearchUiState.Hidden)
        composeRule.onNodeWithText("Search bus or train station...").assertIsDisplayed()
        composeRule.onNodeWithText("Departures go here").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Clear search").assertDoesNotExist()
    }

    @Test
    fun typing_callsOnTextChange() {
        var typed = ""
        show("", StopSearchUiState.Hidden, StopSearchActions(onTextChange = { typed = it }))
        composeRule.onNode(hasSetTextAction()).performTextInput("maunga")
        composeRule.runOnIdle { assertEquals("maunga", typed) }
    }

    @Test
    fun tappingClear_callsOnClear() {
        var taps = 0
        show("maunga", StopSearchUiState.NoMatches, StopSearchActions(onClear = { taps++ }))
        composeRule.onNodeWithContentDescription("Clear search").performClick()
        composeRule.runOnIdle { assertEquals(1, taps) }
    }

    @Test
    fun loading_showsMessage() {
        show("maunga", StopSearchUiState.Loading)
        composeRule.onNodeWithText("Loading stations...").assertIsDisplayed()
    }

    @Test
    fun noMatches_showsMessage() {
        show("zzzz", StopSearchUiState.NoMatches)
        composeRule.onNodeWithText("No matches").assertIsDisplayed()
    }

    @Test
    fun failed_showsErrorAndTryAgain() {
        var taps = 0
        show("maunga", StopSearchUiState.Failed(LoadError.NoInternet), StopSearchActions(onRetry = { taps++ }))
        composeRule.onNodeWithText("No internet connection").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.runOnIdle { assertEquals(1, taps) }
    }

    @Test
    fun tappingSuggestion_selectsTheRightOneOfTwoWithTheSameName() {
        var selected: Stop? = null
        show(
            "mangere",
            StopSearchUiState.Suggestions(listOf(college2390, college2419)),
            StopSearchActions(onSelect = { selected = it })
        )
        composeRule.onNodeWithText("2390 · Mangere College").assertIsDisplayed()
        composeRule.onNodeWithText("2419 · Mangere College").performClick()
        composeRule.runOnIdle { assertEquals(college2419, selected) }
    }
}
