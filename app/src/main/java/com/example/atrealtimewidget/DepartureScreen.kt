package com.example.atrealtimewidget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.atrealtimewidget.ui.theme.ATRealtimeWidgetTheme
import kotlinx.coroutines.delay

private const val UPDATED_TEXT_TICK_MILLIS = 10_000L

// Pull down, or tap the icon beside the title, to refresh.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepartureScreen(
    state: DepartureUiState,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit = {}
) {
    PullToRefreshBox(
        isRefreshing = !canRefresh(state),
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        // Must be scrollable, even when everything fits, for the pull gesture to work.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(all = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Title(state = state, modifier = Modifier.weight(1f))
                RefreshButton(enabled = canRefresh(state), onRefresh = onRefresh)
            }
            if (state is DepartureUiState.Loaded) {
                UpdatedText(state.updatedAtMillis)
                state.refreshError?.let { error ->
                    Text(
                        text = error.message,
                        modifier = Modifier.padding(top = 8.dp),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                DepartureList(state.board)
            }
        }
    }
}

// The station name, or a message when there's no board to show.
@Composable
private fun Title(state: DepartureUiState, modifier: Modifier = Modifier) {
    when (state) {
        DepartureUiState.Loading -> Text(text = "Loading...", modifier = modifier)
        DepartureUiState.NoDepartures -> Text(text = "No departures to show", modifier = modifier)
        is DepartureUiState.Failed -> Text(text = state.error.message, modifier = modifier)
        is DepartureUiState.Loaded -> Text(
            text = state.board.stopName,
            modifier = modifier,
            style = MaterialTheme.typography.titleLarge
        )
    }
}

@Composable
private fun RefreshButton(enabled: Boolean, onRefresh: () -> Unit) {
    IconButton(onClick = onRefresh, enabled = enabled) {
        Icon(
            painter = painterResource(R.drawable.ic_refresh),
            // Read aloud by screen readers, and used by the tests to find the button.
            contentDescription = if (enabled) "Refresh" else "Refreshing"
        )
    }
}

// "Updated just now", then counts up while the screen stays open.
@Composable
private fun UpdatedText(updatedAtMillis: Long) {
    var now by remember(updatedAtMillis) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(updatedAtMillis) {
        while (true) {
            delay(UPDATED_TEXT_TICK_MILLIS)
            now = System.currentTimeMillis()
        }
    }
    Text(
        text = updatedText(updatedAtMillis, now),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
private fun DepartureList(board: DepartureBoard) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(space = 12.dp)
    ) {
        board.rows.forEach { row -> DepartureCard(row) }
    }
}

@Preview(showBackground = true)
@Composable
fun DepartureScreenPreview() {
    ATRealtimeWidgetTheme {
        DepartureScreen(
            state = DepartureUiState.Loaded(
                board = DepartureBoard(
                    stopName = "Maungawhau Train Station",
                    rows = listOf(
                        DepartureRow(
                            "14:01", "Manukau via City Centre", "1 min late", "1", statusLevel = StatusLevel.Minor
                        ),
                        DepartureRow("14:07", "Swanson", "On time", "2", statusLevel = StatusLevel.OnTime),
                        DepartureRow("14:15", "Henderson", "Scheduled (no live data)", "4")
                    )
                ),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DepartureScreenErrorPreview() {
    ATRealtimeWidgetTheme {
        DepartureScreen(state = DepartureUiState.Failed(LoadError.NoInternet))
    }
}
