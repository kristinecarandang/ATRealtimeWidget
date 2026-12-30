package com.example.atrealtimewidget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.atrealtimewidget.ui.theme.ATRealtimeWidgetTheme

class MainActivity : ComponentActivity() {
    // These survive rotation, unlike the Activity itself.
    private val viewModel: DepartureViewModel by viewModels()
    private val searchViewModel: StopSearchViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val searchActions = StopSearchActions(
            onTextChange = searchViewModel::onTextChange,
            onSelect = searchViewModel::onSelect,
            onClear = searchViewModel::onClear,
            onRetry = searchViewModel::onRetry
        )
        setContent {
            ATRealtimeWidgetTheme {
                val state by viewModel.state.collectAsState()
                val stop by viewModel.stop.collectAsState()
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    StopSearchBox(
                        text = searchViewModel.text,
                        state = searchViewModel.state,
                        actions = searchActions,
                        // imePadding keeps the suggestions above the keyboard.
                        modifier = Modifier
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .imePadding()
                    ) {
                        Column {
                            ConfirmStopButton(
                                selectedStop = searchViewModel.selectedStop,
                                onConfirm = { chosenStop ->
                                    viewModel.showStop(chosenStop)
                                    searchViewModel.onClear()
                                }
                            )
                            DepartureScreen(stop = stop, state = state, onRefresh = viewModel::refresh)
                        }
                    }
                }
            }
        }
    }
}
