package com.example.atrealtimewidget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// The stop shown when the app opens, until the user picks another.
val DEFAULT_STOP = Stop(
    id = "136-2d5b76e2",
    name = "Maungawhau Train Station",
    number = "136",
    isStation = true,
    vehicleType = 2,
    parentStationId = null
)

// Holds what the screen shows. Android keeps it alive when the phone rotates,
// so the board isn't lost or reloaded. The constructor arguments let tests swap in a fake loader and clock.
class DepartureViewModel(
    initialStop: Stop = DEFAULT_STOP,
    private val loadBoard: suspend (String) -> Result<DepartureBoard> = ::loadDepartureBoard,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val nowMillis: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _stop = MutableStateFlow(initialStop)
    val stop: StateFlow<Stop> = _stop.asStateFlow()

    private val _state = MutableStateFlow<DepartureUiState>(DepartureUiState.Loading)
    val state: StateFlow<DepartureUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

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

    // Clears the old stop's departures straight away, so they never appear under the new name.
    fun showStop(newStop: Stop) {
        _stop.value = newStop
        _state.value = DepartureUiState.Loading
        load()
    }

    private fun load() {
        // A download still running is for the previous stop.
        loadJob?.cancel()
        val stopId = _stop.value.id
        loadJob = viewModelScope.launch {
            val result = withContext(ioDispatcher) { loadBoard(stopId) }
            _state.value = toUiState(result, nowMillis(), previous = _state.value)
        }
    }
}
