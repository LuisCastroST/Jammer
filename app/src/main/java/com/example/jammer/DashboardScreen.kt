package com.example.jammer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: UsbDashboardViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshStatus()
    }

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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "HTTP: ${uiState.statusText}",
                    style = MaterialTheme.typography.titleMedium
                )
                uiState.lastError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Button(onClick = { viewModel.refreshStatus() }) {
                Text("Probar conexión")
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            uiState.availableModes.forEach { mode ->
                FilterChip(
                    selected = uiState.activeMode == mode,
                    onClick = { viewModel.setMode(mode) },
                    label = { Text(mode.label) }
                )
            }
        }

        if (uiState.activeMode == AppMode.SOUR_APPLE || uiState.activeMode == AppMode.SPOOFER) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Text(
                    text = "Nota: esta ruta HTTP está expuesta en el servidor, pero no activa ninguna acción en el firmware actual del ESP32.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        when (uiState.activeMode) {
            AppMode.ANALYZER -> {
                AnalyzerPanel(
                    state = uiState.analyzer,
                    onStart = { viewModel.startAnalyzer() },
                    onStop = { viewModel.stopAnalyzer() },
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                )
            }

            AppMode.BLACKOUT -> {
                BlackoutPanel(
                    state = uiState.blackout,
                    onSelectProtocol = { viewModel.selectBlackoutProtocol(it) },
                    onStart = { viewModel.startBlackout() },
                    onStop = { viewModel.stopBlackout() },
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                )
            }

            AppMode.BLE_SCAN -> {
                BleScanPanel(
                    state = uiState.bleScan,
                    onStartScan = { viewModel.startBleScan() },
                    onClearResults = { viewModel.clearBleScanResults() },
                    modifier = Modifier.weight(1f)
                )
            }

            AppMode.WIFI_SCAN -> {
                WifiScanPanel(
                    state = uiState.wifiScan,
                    onStartScan = { viewModel.startWifiScan() },
                    onClearResults = { viewModel.clearWifiScanResults() },
                    modifier = Modifier.weight(1f)
                )
            }

            AppMode.JAMMER -> {
                JammerPanel(
                    state = uiState.jammer,
                    onChannelChange = { viewModel.setJammerChannel(it) },
                    onDataRateSelect = { viewModel.selectJammerDataRate(it) },
                    onPaLevelSelect = { viewModel.selectJammerPaLevel(it) },
                    onStart = { viewModel.startJammer() },
                    onStop = { viewModel.stopJammer() },
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                )
            }

            AppMode.BLE_JAMMER -> {
                BleJammerPanel(
                    state = uiState.bleJammer,
                    onSelectTarget = { viewModel.selectBleJammerTarget(it) },
                    onStart = { viewModel.startBleJammer() },
                    onStop = { viewModel.stopBleJammer() },
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                )
            }

            AppMode.SCANNER -> {
                ScannerPanel(
                    state = uiState.scanner,
                    onStart = { viewModel.startScanner() },
                    onStop = { viewModel.stopScanner() },
                    onClearHistory = { viewModel.clearScannerHistory() },
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                )
            }

            AppMode.SOUR_APPLE -> {
                SourApplePanel(
                    state = uiState.sourApple,
                    onStart = { viewModel.startSourApple() },
                    onStop = { viewModel.stopSourApple() },
                    onClearLogs = { viewModel.clearSourAppleLogs() },
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                )
            }

            AppMode.SPOOFER -> {
                SpooferPanel(
                    state = uiState.spoofer,
                    onDeviceSelect = { viewModel.selectSpooferDevice(it) },
                    onAdvTypeSelect = { viewModel.selectSpooferAdvType(it) },
                    onStart = { viewModel.startSpoofer() },
                    onStop = { viewModel.stopSpoofer() },
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                )
            }
        }
    }
}