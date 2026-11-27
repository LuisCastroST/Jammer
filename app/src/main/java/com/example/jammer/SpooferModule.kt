package com.example.jammer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class SpooferDeviceType(val id: Int, val label: String) {
    AIRPODS(1, "AirPods"),
    AIRPODS_PRO(2, "AirPods Pro"),
    AIRPODS_MAX(3, "AirPods Max"),
    AIRPODS_GEN_2(4, "AirPods Gen 2"),
    AIRPODS_GEN_3(5, "AirPods Gen 3"),
    AIRPODS_PRO_GEN_2(6, "AirPods Pro Gen 2"),
    POWER_BEATS(7, "PowerBeats"),
    POWER_BEATS_PRO(8, "PowerBeats Pro"),
    BEATS_SOLO_PRO(9, "Beats Solo Pro"),
    BEATS_STUDIO_BUDS(10, "Beats Studio Buds"),
    BEATS_FLEX(11, "Beats Flex"),
    BEATS_X(12, "BeatsX"),
    BEATS_SOLO_3(13, "Beats Solo 3"),
    BEATS_STUDIO_3(14, "Beats Studio 3"),
    BEATS_STUDIO_PRO(15, "Beats Studio Pro"),
    BEATS_FIT_PRO(16, "Beats Fit Pro"),
    BEATS_STUDIO_BUDS_PLUS(17, "Beats Studio Buds+")
}

enum class SpooferAdvType(val id: Int, val wireName: String, val label: String) {
    IND(1, "IND", "IND"),
    DIRECT_HIGH(2, "DIRECT_HIGH", "Direct High"),
    SCAN(3, "SCAN", "Scan"),
    NONCONN(4, "NONCONN", "Nonconn"),
    DIRECT_LOW(5, "DIRECT_LOW", "Direct Low")
}

data class SpooferUiState(
    val isActive: Boolean = false,
    val deviceType: SpooferDeviceType = SpooferDeviceType.AIRPODS,
    val advType: SpooferAdvType = SpooferAdvType.IND
)

object SpooferParser {
    fun parseStateLine(line: String, current: SpooferUiState): SpooferUiState? {
        if (!line.startsWith("STATE|SPOOFER|")) return null
        val parts = line.split("|")
        val isActive = when (parts.getOrNull(2)?.trim()) {
            "ON", "ACTIVE" -> true
            "OFF", "INACTIVE" -> false
            else -> current.isActive
        }


        val deviceId = parts.getOrNull(3)?.trim()?.toIntOrNull()
        val deviceType = SpooferDeviceType.entries.firstOrNull { it.id == deviceId }
            ?: current.deviceType

        val advToken = parts.getOrNull(4)?.trim()
        val advType = SpooferAdvType.entries.firstOrNull {
            it.wireName == advToken || it.id.toString() == advToken
        } ?: current.advType

        return current.copy(
            isActive = isActive,
            deviceType = deviceType,
            advType = advType
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpooferPanel(
    state: SpooferUiState,
    onDeviceSelect: (SpooferDeviceType) -> Unit,
    onAdvTypeSelect: (SpooferAdvType) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "BLE Spoofer",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = if (state.isActive) "Estado: ACTIVO" else "Estado: DETENIDO",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Dispositivo (${state.deviceType.label})",
            style = MaterialTheme.typography.labelLarge
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SpooferDeviceType.entries.forEach { dev ->
                FilterChip(
                    selected = state.deviceType == dev,
                    onClick = { onDeviceSelect(dev) },
                    label = { Text(dev.label) }
                )
            }
        }

        Text(
            text = "Tipo de anuncio (Adv Type)",
            style = MaterialTheme.typography.labelLarge
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SpooferAdvType.entries.forEach { adv ->
                FilterChip(
                    selected = state.advType == adv,
                    onClick = { onAdvTypeSelect(adv) },
                    label = { Text(adv.label) }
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