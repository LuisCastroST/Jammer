package com.example.jammer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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

enum class BleJammerTarget(val wireName: String, val label: String) {
    BLE("BLE", "BLE"),
    BLUETOOTH("BLUETOOTH", "Bluetooth")
}

data class BleJammerUiState(
    val isActive: Boolean = false,
    val target: BleJammerTarget = BleJammerTarget.BLE
)

object BleJammerParser {
    fun parseStateLine(line: String, current: BleJammerUiState): BleJammerUiState? {
        if (!line.startsWith("STATE|BLEJAMMER|")) return null
        val parts = line.split("|")
        val stateToken = parts.getOrNull(2)?.trim()
        val isActive = when (stateToken) {
            "ON", "ACTIVE" -> true
            "OFF", "INACTIVE" -> false
            else -> return null
        }
        val targetWire = parts.getOrNull(3)?.trim()
        val matchedTarget = BleJammerTarget.entries.firstOrNull { it.wireName == targetWire }
        return current.copy(
            isActive = isActive,
            target = matchedTarget ?: current.target
        )
    }
}

@Composable
fun BleJammerPanel(
    state: BleJammerUiState,
    onSelectTarget: (BleJammerTarget) -> Unit,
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
                    text = "BLE / BT Jammer (3x RF24)",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (state.isActive) "Estado: ACTIVO (${state.target.label})" else "Estado: INACTIVO",
                    style = MaterialTheme.typography.bodyMedium
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BleJammerTarget.entries.forEach { target ->
                        FilterChip(
                            selected = state.target == target,
                            onClick = { onSelectTarget(target) },
                            label = { Text(target.label) }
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