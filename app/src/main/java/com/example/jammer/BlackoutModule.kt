package com.example.jammer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class BlackoutProtocol(val wireName: String, val label: String) {
    WIFI("WIFI", "WiFi"),
    VIDEO_TX("VIDEO_TX", "Video TX"),
    RC("RC", "RC"),
    BLE("BLE", "BLE"),
    BLUETOOTH("BLUETOOTH", "Bluetooth"),
    USB_WIRELESS("USB_WIRELESS", "USB Wireless"),
    ZIGBEE("ZIGBEE", "Zigbee"),
    NRF24("NRF24", "NRF24")
}

data class BlackoutUiState(
    val isActive: Boolean = false,
    val protocol: BlackoutProtocol = BlackoutProtocol.WIFI
)

object BlackoutParser {
    fun parseStateLine(line: String, current: BlackoutUiState): BlackoutUiState? {
        if (!line.startsWith("STATE|BLACKOUT|")) return null
        val parts = line.split("|")
        val stateToken = parts.getOrNull(2)?.trim()
        val isActive = when (stateToken) {
            "ON", "ACTIVE" -> true
            "OFF", "INACTIVE" -> false
            else -> return null
        }
        val protoWire = parts.getOrNull(3)?.trim()
        val matchedProto = BlackoutProtocol.entries.firstOrNull { it.wireName == protoWire }
        return current.copy(
            isActive = isActive,
            protocol = matchedProto ?: current.protocol
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlackoutPanel(
    state: BlackoutUiState,
    onSelectProtocol: (BlackoutProtocol) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Blackout 2.4 GHz (3x RF24)",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (state.isActive) "Estado: ACTIVO (${state.protocol.label})" else "Estado: INACTIVO",
                    style = MaterialTheme.typography.bodyMedium
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BlackoutProtocol.entries.forEach { proto ->
                        FilterChip(
                            selected = state.protocol == proto,
                            onClick = { onSelectProtocol(proto) },
                            label = { Text(proto.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onStart,
                        enabled = !state.isActive,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Activar")
                    }
                    OutlinedButton(
                        onClick = onStop,
                        enabled = state.isActive,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Detener")
                    }
                }
            }
        }
    }
}