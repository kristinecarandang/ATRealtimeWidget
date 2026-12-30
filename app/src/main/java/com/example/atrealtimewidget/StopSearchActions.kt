package com.example.atrealtimewidget

// What the search box can ask for.
data class StopSearchActions(
    val onTextChange: (String) -> Unit = {},
    val onSelect: (Stop) -> Unit = {},
    val onClear: () -> Unit = {},
    val onRetry: () -> Unit = {}
)
