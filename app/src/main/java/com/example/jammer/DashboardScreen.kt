package com.example.jammer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun DashboardScreen(
    viewModel: UsbDashboardViewModel,
    onToggleUsb: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "USB: ${uiState.usbStatusText}",
                style = MaterialTheme.typography.titleMedium
            )
            Button(onClick = onToggleUsb) {
                Text(if (uiState.isUsbConnected) "Cortar USB" else "Conectar USB")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppMode.entries.forEach { mode ->
                FilterChip(
                    selected = uiState.activeMode == mode,
                    onClick = { viewModel.setMode(mode) },
                    label = { Text(mode.label) }
                )
            }
        }

        when (uiState.activeMode) {
            AppMode.ANALYZER -> {
                AnalyzerPanel(
                    state = uiState.analyzer,
                    onStart = { viewModel.startAnalyzer() },
                    onStop = { viewModel.stopAnalyzer() }
                )
            }

            AppMode.BLACKOUT -> {
                BlackoutPanel(
                    state = uiState.blackout,
                    onSelectProtocol = { viewModel.selectBlackoutProtocol(it) },
                    onStart = { viewModel.startBlackout() },
                    onStop = { viewModel.stopBlackout() }
                )
            }

            AppMode.BLE_SCAN -> {
                BleScanPanel(
                    devices = uiState.foundDevices,
                    blockedMac = uiState.blockedMac,
                    onBlockDevice = { viewModel.blockDevice(it) },
                    onUnblockDevice = { viewModel.unblockDevice() },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}