package com.example.atrealtimewidget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// The stop being tracked. Later this will come from the UI instead.
const val DEFAULT_STOP_ID = "136-2d5b76e2" // Maungawhau Train Station

// Holds what the screen shows. Android keeps it alive when the phone rotates,
// so the board isn't lost or reloaded. The constructor arguments let tests swap in a fake loader and clock.
class DepartureViewModel(
    private val stopId: String = DEFAULT_STOP_ID,
    private val loadBoard: suspend (String) -> Result<DepartureBoard> = ::loadDepartureBoard,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val nowMillis: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _state = MutableStateFlow<DepartureUiState>(DepartureUiState.Loading)
    val state: StateFlow<DepartureUiState> = _state.asStateFlow()

    init {
        load()
    }

    // Ignored while a load is already running, so repeated taps don't start several loads.
    fun refresh() {
        if (canRefresh(_state.value)) {
            _state.value = refreshingState(_state.value)
            load()
        }
    }

    private fun load() {
        viewModelScope.launch {
            val result = withContext(ioDispatcher) { loadBoard(stopId) }
            _state.value = toUiState(result, nowMillis(), previous = _state.value)
        }
    }
}
