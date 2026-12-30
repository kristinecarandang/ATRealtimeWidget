package com.example.atrealtimewidget

private const val MILLIS_PER_MINUTE = 60_000L

// What the screen can be showing.
sealed interface DepartureUiState {
    data object Loading : DepartureUiState
    data object NoDepartures : DepartureUiState
    // isRefreshing: a newer board is downloading while this one stays on screen.
    // refreshError: the last refresh failed, so this is still the older board.
    data class Loaded(
        val board: DepartureBoard,
        val updatedAtMillis: Long,
        val isRefreshing: Boolean = false,
        val refreshError: LoadError? = null
    ) : DepartureUiState

    data class Failed(val error: LoadError) : DepartureUiState
}

// A failure never becomes "No departures to show". If a board was already on screen (previous),
// it stays there with the error message. Otherwise the error is shown on its own.
fun toUiState(
    result: Result<DepartureBoard>,
    nowMillis: Long,
    previous: DepartureUiState = DepartureUiState.Loading
): DepartureUiState =
    result.fold(
        onSuccess = { board ->
            if (board.rows.isEmpty()) {
                DepartureUiState.NoDepartures
            } else {
                DepartureUiState.Loaded(board, updatedAtMillis = nowMillis)
            }
        },
        onFailure = { exception ->
            val error = loadErrorFor(exception)
            if (previous is DepartureUiState.Loaded) {
                previous.copy(isRefreshing = false, refreshError = error)
            } else {
                DepartureUiState.Failed(error)
            }
        }
    )

// Refresh is allowed unless a load is already running, so repeated taps don't start several loads.
fun canRefresh(state: DepartureUiState): Boolean = when (state) {
    DepartureUiState.Loading -> false
    is DepartureUiState.Loaded -> !state.isRefreshing
    else -> true
}

// What to show while refreshing: keep the board if there is one, otherwise "Loading...".
fun refreshingState(state: DepartureUiState): DepartureUiState =
    if (state is DepartureUiState.Loaded) {
        state.copy(isRefreshing = true, refreshError = null)
    } else {
        DepartureUiState.Loading
    }

// "Updated just now" for the first minute, then "Updated 3 min ago".
fun updatedText(updatedAtMillis: Long, nowMillis: Long): String {
    val minutes = (nowMillis - updatedAtMillis) / MILLIS_PER_MINUTE
    return if (minutes < 1) "Updated just now" else "Updated $minutes min ago"
}
