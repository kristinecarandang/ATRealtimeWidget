package com.example.atrealtimewidget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.atrealtimewidget.ui.theme.ATRealtimeWidgetTheme

class MainActivity : ComponentActivity() {
    // Survives rotation, unlike the Activity itself.
    private val viewModel: DepartureViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ATRealtimeWidgetTheme {
                val state by viewModel.state.collectAsState()
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DepartureScreen(
                        state = state,
                        modifier = Modifier.padding(innerPadding),
                        onRefresh = viewModel::refresh
                    )
                }
            }
        }
    }
}
