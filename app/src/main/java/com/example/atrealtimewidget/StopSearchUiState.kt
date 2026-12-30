package com.example.atrealtimewidget

// What to show under the search box.
sealed interface StopSearchUiState {
    // Nothing: the box is empty, or a stop has been chosen.
    data object Hidden : StopSearchUiState
    data object Loading : StopSearchUiState
    data object NoMatches : StopSearchUiState
    data class Suggestions(val stops: List<Stop>) : StopSearchUiState
    data class Failed(val error: LoadError) : StopSearchUiState
}

fun toSearchUiState(matches: List<Stop>): StopSearchUiState =
    if (matches.isEmpty()) StopSearchUiState.NoMatches else StopSearchUiState.Suggestions(matches)
