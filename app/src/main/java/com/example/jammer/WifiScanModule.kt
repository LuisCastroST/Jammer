package com.example.jammer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class WifiScanNetworkUi(
    val bssid: String,
    val ssid: String,
    val rssi: Int,
    val channel: Int
)

data class WifiScanUiState(
    val isScanning: Boolean = false,
    val isScanComplete: Boolean = false,
    val networks: List<WifiScanNetworkUi> = emptyList()
)

object WifiScanParser {
    fun parseStateLine(line: String, current: WifiScanUiState): WifiScanUiState? {
        return when (line.trim()) {
            "STATE|WIFISCAN|SCANNING" -> current.copy(
                isScanning = true,
                isScanComplete = false
            )
            "STATE|WIFISCAN|COMPLETE" -> current.copy(
                isScanning = false,
                isScanComplete = true
            )
            else -> null
        }
    }

    fun parseNetworkLine(line: String): WifiScanNetworkUi? {
        if (!line.startsWith("WIFISCAN_NET|")) return null
        val parts = line.split("|")
        if (parts.size < 5) return null
        val bssid = parts[1].trim()
        if (bssid.isEmpty()) return null
        val ssid = parts[2].trim().ifEmpty { "<Hidden SSID>" }
        val rssi = parts[3].trim().toIntOrNull() ?: -100
        val channel = parts[4].trim().toIntOrNull() ?: 0
        return WifiScanNetworkUi(
            bssid = bssid,
            ssid = ssid,
            rssi = rssi,
            channel = channel
        )
    }
}

@Composable
fun WifiScanPanel(
    state: WifiScanUiState,
    onStartScan: () -> Unit,
    onClearResults: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedNetwork by remember { mutableStateOf<WifiScanNetworkUi?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Text(
                text = "Experimental: puede que no funcione o devuelva pocos resultados debido a que el ESP8266-MOD no tiene una antena muy buena.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(10.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    selectedNetwork = null
                    onStartScan()
                },
                enabled = !state.isScanning,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (state.isScanning) "Escaneando..." else "Escanear Wi-Fi")
            }
            OutlinedButton(
                onClick = {
                    selectedNetwork = null
                    onClearResults()
                },
                enabled = !state.isScanning && state.networks.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Text("Limpiar")
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                val statusText = when {
                    state.isScanning -> "Estado: Escaneando redes Wi-Fi..."
                    state.isScanComplete -> "Estado: Escaneo completo (${state.networks.size} redes)"
                    else -> "Estado: Listo (${state.networks.size} redes)"
                }
                Text(statusText, style = MaterialTheme.typography.titleSmall)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(state.networks, key = { it.bssid }) { net ->
                val isSelected = selectedNetwork?.bssid == net.bssid
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedNetwork = if (isSelected) null else net
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(net.ssid, style = MaterialTheme.typography.titleSmall)
                            Text("CH ${net.channel} | RSSI: ${net.rssi} dBm | ${net.bssid}")
                        }
                        Text(
                            text = if (isSelected) "Ocultar" else "Detalles",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        val activeSelectedNetwork = selectedNetwork?.let { sel ->
            state.networks.find { it.bssid == sel.bssid } ?: sel
        }

        activeSelectedNetwork?.let { net ->
            WifiScanDetailsCard(
                network = net,
                onClose = { selectedNetwork = null }
            )
        }
    }
}

@Composable
private fun WifiScanDetailsCard(
    network: WifiScanNetworkUi,
    onClose: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Detalles de red", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = onClose) {
                    Text("Volver")
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text("SSID: ${network.ssid}")
            Text("BSSID: ${network.bssid}")
            Text("RSSI: ${network.rssi} dBm")
            Text("Channel: ${network.channel}")
        }
    }
}