package com.example.jammer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

enum class JammerDataRate(val wireName: String, val label: String) {
    RATE_250K("250KBPS", "250K"),
    RATE_1M("1MBPS", "1M"),
    RATE_2M("2MBPS", "2M")
}

enum class JammerPaLevel(val wireName: String, val label: String) {
    MIN("MIN", "MIN"),
    LOW("LOW", "LOW"),
    HIGH("HIGH", "HIGH"),
    MAX("MAX", "MAX")
}

data class JammerUiState(
    val isActive: Boolean = false,
    val channel: Int = 0,                                 // ★ 0 = barrido completo (máxima cobertura)
    val dataRate: JammerDataRate = JammerDataRate.RATE_2M,
    val paLevel: JammerPaLevel = JammerPaLevel.MAX        // ★ default PA_MAX
)

object JammerParser {
    fun parseStateLine(line: String, current: JammerUiState): JammerUiState? {
        if (!line.startsWith("STATE|JAMMER|")) return null
        val parts = line.split("|")
        val isActive = when (parts.getOrNull(2)?.trim()) {
            "ON", "ACTIVE" -> true
            "OFF", "INACTIVE" -> false
            else -> return null
        }
        val channel = parts.getOrNull(3)?.trim()?.toIntOrNull()?.coerceIn(0, 14) ?: current.channel
        val dataRate = JammerDataRate.entries.firstOrNull {
            it.wireName == parts.getOrNull(4)?.trim()
        } ?: current.dataRate
        val paLevel = JammerPaLevel.entries.firstOrNull {
            it.wireName == parts.getOrNull(5)?.trim()
        } ?: current.paLevel

        return current.copy(
            isActive = isActive,
            channel = channel,
            dataRate = dataRate,
            paLevel = paLevel
        )
    }
}

@Composable
fun JammerPanel(
    state: JammerUiState,
    onChannelChange: (Int) -> Unit,
    onDataRateSelect: (JammerDataRate) -> Unit,
    onPaLevelSelect: (JammerPaLevel) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val channelLabel = if (state.channel == 0)
        "Canal: AUTO — barrido completo 2–79 (máx. cobertura)"
    else
        "Canal WiFi: ${state.channel} (barrido ±8 nRF24)"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "RF24 Jammer (WLAN 1-14)",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = if (state.isActive) "Estado: ACTIVO" else "Estado: INACTIVO",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = channelLabel,
            style = MaterialTheme.typography.labelLarge
        )
        Slider(
            value = state.channel.toFloat(),
            onValueChange = { onChannelChange(it.roundToInt().coerceIn(0, 14)) },
            valueRange = 0f..14f,
            steps = 13
        )

        Text(
            text = "Data Rate",
            style = MaterialTheme.typography.labelLarge
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            JammerDataRate.entries.forEach { rate ->
                FilterChip(
                    selected = state.dataRate == rate,
                    onClick = { onDataRateSelect(rate) },
                    label = { Text(rate.label) }
                )
            }
        }

        Text(
            text = "PA Level",
            style = MaterialTheme.typography.labelLarge
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            JammerPaLevel.entries.forEach { pa ->
                FilterChip(
                    selected = state.paLevel == pa,
                    onClick = { onPaLevelSelect(pa) },
                    label = { Text(pa.label) }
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
        }
    }
}