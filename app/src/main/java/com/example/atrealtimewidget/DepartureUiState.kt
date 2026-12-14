package com.example.atrealtimewidget

// What the screen can be showing.
sealed interface DepartureUiState {
    data object Loading : DepartureUiState
    data object NoDepartures : DepartureUiState
    data class Loaded(val board: DepartureBoard) : DepartureUiState
    data class Failed(val error: LoadError) : DepartureUiState
}

// A failure becomes Failed with its message, never "No departures to show".
fun toUiState(result: Result<DepartureBoard>): DepartureUiState =
    result.fold(
        onSuccess = { board ->
            if (board.rows.isEmpty()) DepartureUiState.NoDepartures else DepartureUiState.Loaded(board)
        },
        onFailure = { error -> DepartureUiState.Failed(loadErrorFor(error)) }
    )
