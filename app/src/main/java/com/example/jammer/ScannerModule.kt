package com.example.jammer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

data class ScannerUiState(
    val isScanning: Boolean = false,
    val norm: Int = 0,
    val history: List<Int> = List(128) { 0 },
    val channels: List<Int> = List(64) { 0 }
)

object ScannerParser {
    fun parseStateLine(line: String, current: ScannerUiState): ScannerUiState? {
        return when (line.trim()) {
            "STATE|SCANNER|ON", "STATE|SCANNER|ACTIVE" -> current.copy(isScanning = true)
            "STATE|SCANNER|OFF", "STATE|SCANNER|INACTIVE" -> current.copy(isScanning = false)
            else -> null
        }
    }

    fun parseScanLine(line: String, current: ScannerUiState): ScannerUiState? {
        if (!line.startsWith("SCANNER|")) return null
        val payload = line.removePrefix("SCANNER|").trim()
        val segments = payload.split("|")
        val norm = segments.firstOrNull()?.trim()?.toIntOrNull()?.coerceIn(0, 100) ?: current.norm

        val rawChannels = segments.getOrNull(1)
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull()?.coerceIn(0, 100) }
            .orEmpty()

        val updatedChannels = if (rawChannels.size == 64) {
            rawChannels
        } else if (rawChannels.isNotEmpty()) {
            List(64) { idx -> rawChannels.getOrElse(idx) { 0 } }
        } else {
            current.channels
        }

        val computedNorm = if (rawChannels.isNotEmpty()) {
            rawChannels.maxOrNull() ?: norm
        } else {
            norm
        }

        val maxLevel = 100
        val normalizedNorm = computedNorm.coerceIn(0, maxLevel)
        val nextHistory = buildList(128) {
            add(normalizedNorm)
            addAll(current.history.take(127))
        }

        return current.copy(
            norm = normalizedNorm,
            history = nextHistory,
            channels = updatedChannels

        )
    }
}

@Composable
fun ScannerPanel(
    state: ScannerUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "RF24 Scanner (64 Ch / RPD)",
            style = MaterialTheme.typography.titleMedium
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (state.isScanning) "Estado: ESCANEANDO" else "Estado: DETENIDO",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Pico: [${state.norm}]",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val w = size.width
                    val h = size.height

                    for (step in 1..4) {
                        val y = h * (step / 4f)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1f
                        )
                    }

                    val count = state.history.size.coerceAtLeast(1)
                    val stepX = w / count
                    for (i in state.history.indices) {
                        val level = state.history[i].coerceIn(0, 100) / 100f
                        val barHeight = level * h
                        val x = w - (i * stepX) - (stepX / 2f)
                        drawLine(
                            color = lineColor,
                            start = Offset(x, h),
                            end = Offset(x, (h - barHeight).coerceAtLeast(0f)),
                            strokeWidth = (stepX * 0.8f).coerceAtLeast(2f)
                        )
                    }
                }
            }
        }


        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onStart,
                enabled = !state.isScanning,
                modifier = Modifier.weight(1f)
            ) {
                Text("Iniciar")
            }
            OutlinedButton(
                onClick = onStop,
                enabled = state.isScanning,
                modifier = Modifier.weight(1f)
            ) {
                Text("Detener")
            }
            OutlinedButton(
                onClick = onClearHistory,
                modifier = Modifier.weight(1f)
            ) {
                Text("Limpiar")
            }
        }
    }
}