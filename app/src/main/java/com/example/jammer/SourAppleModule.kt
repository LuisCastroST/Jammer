package com.example.jammer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class SourApplePacketLog(
    val id: Int,
    val raw: String
)

data class SourAppleUiState(
    val isActive: Boolean = false,
    val sentCount: Int = 0,
    val logs: List<SourApplePacketLog> = emptyList()
)

object SourAppleParser {
    fun parseStateLine(line: String, current: SourAppleUiState): SourAppleUiState? {
        return when (line.trim()) {
            "STATE|SOURAPPLE|ON", "STATE|SOURAPPLE|ACTIVE" -> current.copy(isActive = true)
            "STATE|SOURAPPLE|OFF", "STATE|SOURAPPLE|INACTIVE" -> current.copy(isActive = false)
            else -> null
        }
    }

    fun parsePacketLine(line: String, current: SourAppleUiState): SourAppleUiState? {
        if (!line.startsWith("SOURAPPLE|")) return null
        val payload = line.removePrefix("SOURAPPLE|").trim()
        if (payload.isEmpty()) return null
        val nextCount = current.sentCount + 1
        val entry = SourApplePacketLog(id = nextCount, raw = payload)
        val nextLogs = (listOf(entry) + current.logs).take(40)
        return current.copy(
            sentCount = nextCount,
            logs = nextLogs
        )
    }
}

@Composable
fun SourApplePanel(
    state: SourAppleUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Sour Apple BLE Advertisements",
            style = MaterialTheme.typography.titleMedium
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (state.isActive) "Estado: TRANSMITIENDO" else "Estado: DETENIDO",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Paquetes enviados: ${state.sentCount}",
                    style = MaterialTheme.typography.titleSmall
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
                Text("Iniciar")
            }
            OutlinedButton(
                onClick = onStop,
                enabled = state.isActive,
                modifier = Modifier.weight(1f)
            ) {
                Text("Detener")
            }
            OutlinedButton(
                onClick = onClearLogs,
                enabled = !state.isActive && state.logs.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Text("Limpiar")
            }
        }


        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(state.logs, key = { it.id }) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "#${item.id}: ${item.raw}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}