package com.example.atrealtimewidget

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Holds the search text, AT's stop list and the chosen stop, so they survive rotation.
// The list is downloaded when the user first types, then kept while the app is open.
class StopSearchViewModel(
    private val loadStopList: suspend () -> Result<List<Stop>> = ::loadStops,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val searchDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    // Compose state rather than StateFlow, so fast typing never loses a letter.
    var text by mutableStateOf("")
        private set
    var state by mutableStateOf<StopSearchUiState>(StopSearchUiState.Hidden)
        private set
    var selectedStop by mutableStateOf<Stop?>(null)
        private set

    private var stops: List<Stop>? = null
    private var loadJob: Job? = null
    private var searchJob: Job? = null

    fun onTextChange(newText: String) {
        // Moving the cursor can report the same text again. That isn't a new search.
        if (newText == text) return
        text = newText
        selectedStop = null
        search()
    }

    fun onSelect(stop: Stop) {
        searchJob?.cancel()
        text = stopLabel(stop)
        selectedStop = stop
        state = StopSearchUiState.Hidden
    }

    fun onClear() = onTextChange("")

    fun onRetry() = search()

    private fun search() {
        // Only the newest text matters.
        searchJob?.cancel()
        val loadedStops = stops
        when {
            text.isBlank() -> state = StopSearchUiState.Hidden
            loadedStops == null -> {
                state = StopSearchUiState.Loading
                load()
            }
            else -> searchJob = viewModelScope.launch {
                val matches = withContext(searchDispatcher) { searchStops(loadedStops, text) }
                state = toSearchUiState(matches)
            }
        }
    }

    // Ignored while a download is already running, so typing doesn't start several.
    private fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            withContext(ioDispatcher) { loadStopList() }.fold(
                onSuccess = {
                    stops = it
                    search()
                },
                onFailure = {
                    if (text.isNotBlank()) state = StopSearchUiState.Failed(loadErrorFor(it))
                }
            )
        }
    }
}
