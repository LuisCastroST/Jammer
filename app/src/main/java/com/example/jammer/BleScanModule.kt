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

data class BleScanDeviceUi(
    val address: String,
    val name: String,
    val rssi: Int
)

data class BleScanUiState(
    val isScanning: Boolean = false,
    val isScanComplete: Boolean = false,
    val devices: List<BleScanDeviceUi> = emptyList()
)

object BleScanParser {
    fun parseStateLine(line: String, current: BleScanUiState): BleScanUiState? {
        return when {
            line == "STATE|BLESCAN|SCANNING" -> current.copy(
                isScanning = true,
                isScanComplete = false
            )
            line == "STATE|BLESCAN|COMPLETE" -> current.copy(
                isScanning = false,
                isScanComplete = true
            )
            else -> null
        }
    }

    fun parseDeviceLine(line: String): BleScanDeviceUi? {
        if (!line.startsWith("BLESCAN_DEV|")) return null
        val parts = line.split("|")
        if (parts.size < 4) return null
        val address = parts[1].trim()
        if (address.isEmpty()) return null
        val name = parts[2].trim().ifEmpty { "No Name" }
        val rssi = parts[3].trim().toIntOrNull() ?: -100
        return BleScanDeviceUi(
            address = address,
            name = name,
            rssi = rssi
        )
    }
}

@Composable
fun BleScanPanel(
    state: BleScanUiState,
    onStartScan: () -> Unit,
    onClearResults: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDevice by remember { mutableStateOf<BleScanDeviceUi?>(null) }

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
                    selectedDevice = null
                    onStartScan()
                },
                enabled = !state.isScanning,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (state.isScanning) "Escaneando..." else "Escanear BLE")
            }
            OutlinedButton(
                onClick = {
                    selectedDevice = null
                    onClearResults()
                },
                enabled = !state.isScanning && state.devices.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Text("Limpiar")
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                val statusText = when {
                    state.isScanning -> "Estado: Escaneando dispositivos BLE..."
                    state.isScanComplete -> "Estado: Escaneo completo (${state.devices.size} encontrados)"
                    else -> "Estado: Listo (${state.devices.size} dispositivos)"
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
            items(state.devices, key = { it.address }) { device ->
                val isSelected = selectedDevice?.address == device.address
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedDevice = if (isSelected) null else device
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
                            Text(device.name, style = MaterialTheme.typography.titleSmall)
                            Text("${device.address} | RSSI: ${device.rssi} dBm")
                        }
                        Text(
                            text = if (isSelected) "Ocultar" else "Detalles",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        val activeSelectedDevice = selectedDevice?.let { sel ->
            state.devices.find { it.address == sel.address } ?: sel
        }

        activeSelectedDevice?.let { dev ->
            BleScanDetailsCard(
                device = dev,
                onClose = { selectedDevice = null }
            )
        }
    }
}

@Composable
private fun BleScanDetailsCard(
    device: BleScanDeviceUi,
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
                Text("Detalles del dispositivo", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = onClose) {
                    Text("Volver")
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text("Nombre: ${device.name}")
            Text("Dirección: ${device.address}")
            Text("RSSI: ${device.rssi} dBm")
        }
    }
}