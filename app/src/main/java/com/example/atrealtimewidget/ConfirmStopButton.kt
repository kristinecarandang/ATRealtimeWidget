package com.example.atrealtimewidget

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Switches the departures to the chosen stop. Greyed out until a suggestion is tapped.
@Composable
fun ConfirmStopButton(
    selectedStop: Stop?,
    onConfirm: (Stop) -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = { selectedStop?.let(onConfirm) },
        enabled = selectedStop != null,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(text = "Show departures")
    }
}
