package com.example.jammer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp

data class AnalyzerUiState(
    val isActive: Boolean = false,
    val channels: List<Int> = List(128) { 0 }
)

object AnalyzerParser {
    fun parseLine(line: String): List<Int>? {
        if (!line.startsWith("ANALYZER|")) return null
        val parsed = line.removePrefix("ANALYZER|")
            .split(",")
            .mapNotNull { it.trim().toIntOrNull()?.coerceAtLeast(0) }
        return if (parsed.size == 128) parsed else null

    }
}

@Composable
fun AnalyzerPanel(
    state: AnalyzerUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val maxVal = (state.channels.maxOrNull() ?: 1).coerceAtLeast(1)
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onStart,
                enabled = !state.isActive,
                modifier = Modifier.weight(1f)
            ) {
                Text("Iniciar Analyzer")
            }
            OutlinedButton(
                onClick = onStop,
                enabled = state.isActive,
                modifier = Modifier.weight(1f)
            ) {
                Text("Detener")
            }
        }

        Text(
            text = if (state.isActive) "Estado: ACTIVO" else "Estado: DETENIDO",
            style = MaterialTheme.typography.labelMedium
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Espectro 2.4 GHz (Canales 0 - 127)",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(8.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val count = state.channels.size.coerceAtLeast(1)
                    val barWidth = size.width / count

                    state.channels.forEachIndexed { index, value ->
                        val clamped = value.coerceAtLeast(0)
                        val ratio = (clamped.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                        val barHeight = ratio * size.height
                        val topY = size.height - barHeight

                        drawRect(
                            color = if (clamped > 0) activeColor else inactiveColor,
                            topLeft = Offset(x = index * barWidth, y = topY),
                            size = Size(
                                width = (barWidth * 0.8f).coerceAtLeast(1f),
                                height = barHeight
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Ch 0", style = MaterialTheme.typography.labelSmall)
                    Text("Ch 64", style = MaterialTheme.typography.labelSmall)
                    Text("Ch 127", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}