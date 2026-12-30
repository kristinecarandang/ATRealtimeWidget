package com.example.atrealtimewidget

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.atrealtimewidget.ui.theme.ATRealtimeWidgetTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConfirmStopButtonTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val college = Stop("2419-9c55e172", "Mangere College", "2419", false, 3, null)
    private var confirmed: Stop? = null

    private fun show(selectedStop: Stop?) {
        composeRule.setContent {
            ATRealtimeWidgetTheme {
                ConfirmStopButton(selectedStop = selectedStop, onConfirm = { confirmed = it })
            }
        }
    }

    @Test
    fun noStopChosen_isDisabled() {
        show(selectedStop = null)
        composeRule.onNodeWithText("Show departures").assertIsNotEnabled().performClick()
        composeRule.runOnIdle { assertNull(confirmed) }
    }

    @Test
    fun stopChosen_tappingConfirmsThatStop() {
        show(selectedStop = college)
        composeRule.onNodeWithText("Show departures").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(college, confirmed) }
    }
}
