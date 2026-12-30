package com.example.atrealtimewidget

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.atrealtimewidget.ui.theme.ATRealtimeWidgetTheme

// The search box stays at the top. Suggestions drop down over the content below it.
@Composable
fun StopSearchBox(
    text: String,
    state: StopSearchUiState,
    actions: StopSearchActions,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    // The Back button closes the suggestions before it leaves the app.
    BackHandler(enabled = state != StopSearchUiState.Hidden, onBack = actions.onClear)

    Column(modifier = modifier) {
        SearchField(text = text, actions = actions)
        Box(modifier = Modifier.fillMaxSize()) {
            content()
            if (state != StopSearchUiState.Hidden) {
                SearchDropdown(
                    state = state,
                    onSelect = { stop ->
                        // Also hides the keyboard.
                        focusManager.clearFocus()
                        actions.onSelect(stop)
                    },
                    onRetry = actions.onRetry
                )
            }
        }
    }
}

@Composable
private fun SearchField(text: String, actions: StopSearchActions) {
    OutlinedTextField(
        value = text,
        onValueChange = actions.onTextChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = {
            Text(text = "Search bus or train station...", maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        leadingIcon = {
            Icon(painter = painterResource(R.drawable.ic_search), contentDescription = null)
        },
        trailingIcon = {
            if (text.isNotEmpty()) {
                IconButton(onClick = actions.onClear) {
                    Icon(painter = painterResource(R.drawable.ic_close), contentDescription = "Clear search")
                }
            }
        },
        singleLine = true,
        shape = CircleShape
    )
}

@Composable
private fun SearchDropdown(state: StopSearchUiState, onSelect: (Stop) -> Unit, onRetry: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp
    ) {
        when (state) {
            StopSearchUiState.Hidden -> Unit
            StopSearchUiState.Loading -> DropdownMessage("Loading stations...")
            StopSearchUiState.NoMatches -> DropdownMessage("No matches")
            is StopSearchUiState.Failed -> Column {
                DropdownMessage(state.error.message)
                TextButton(onClick = onRetry) { Text(text = "Try again") }
            }
            is StopSearchUiState.Suggestions -> LazyColumn(
                // New results start from the top, even if the old ones were scrolled.
                state = remember(state.stops) { LazyListState() }
            ) {
                items(items = state.stops, key = { it.id }) { stop ->
                    SuggestionRow(stop = stop, onClick = { onSelect(stop) })
                }
            }
        }
    }
}

@Composable
private fun DropdownMessage(message: String) {
    Text(text = message, modifier = Modifier.padding(all = 16.dp))
}

@Composable
private fun SuggestionRow(stop: Stop, onClick: () -> Unit) {
    Text(
        text = stopLabel(stop),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(all = 16.dp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Preview(showBackground = true)
@Composable
fun StopSearchBoxPreview() {
    val station = Stop(
        id = "136-2d5b76e2",
        name = "Maungawhau Train Station",
        number = "136",
        isStation = true,
        vehicleType = 2,
        parentStationId = null
    )
    ATRealtimeWidgetTheme {
        StopSearchBox(
            text = "maunga",
            state = StopSearchUiState.Suggestions(listOf(station)),
            actions = StopSearchActions()
        )
    }
}
