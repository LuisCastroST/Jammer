package com.example.jammer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.jammer.ui.theme.JammerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: UsbDashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JammerTheme {
                Surface(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                    DashboardScreen(
                        viewModel = viewModel,
                        onToggleUsb = { viewModel.toggleUsbConnection() }
                    )
                }
            }
        }
    }
}