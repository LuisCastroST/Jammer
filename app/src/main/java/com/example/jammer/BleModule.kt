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

data class BleDeviceUi(
    val mac: String,
    val name: String,
    val rssi: Int,
    val addrType: String,
    val manufacturer: String,
    val services: String = "",
    val extra: String = ""
)

object BleParser {
    fun parseDeviceLine(line: String): BleDeviceUi? {
        if (!line.startsWith("DEV|")) return null
        val parts = line.split("|")
        if (parts.size < 6) return null
        val mac = parts[1].trim()
        if (mac.isEmpty()) return null
        return BleDeviceUi(
            mac = mac,
            name = parts[2].trim().ifEmpty { "Desconocido" },
            rssi = parts[3].trim().toIntOrNull() ?: -100,
            addrType = parts[4].trim(),
            manufacturer = parts[5].trim(),
            services = parts.getOrNull(6)?.trim().orEmpty(),
            extra = parts.getOrNull(7)?.trim().orEmpty()
        )
    }

    fun parseBlockedStateLine(line: String, currentBlocked: String?): String? {
        return when {
            line.startsWith("STATE|BLOCKED|") ->
                line.removePrefix("STATE|BLOCKED|").trim().ifEmpty { null }
            line == "STATE|SCAN" -> null
            else -> currentBlocked
        }
    }
}

@Composable
fun BleScanPanel(
    devices: List<BleDeviceUi>,
    blockedMac: String?,
    onBlockDevice: (String) -> Unit,
    onUnblockDevice: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDevice by remember { mutableStateOf<BleDeviceUi?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (blockedMac != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bloqueado: $blockedMac")
                    OutlinedButton(onClick = onUnblockDevice) {
                        Text("Desbloquear")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(devices, key = { it.mac }) { device ->
                val isBlocked = blockedMac == device.mac
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedDevice = if (selectedDevice?.mac == device.mac) null else device }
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
                            Text("${device.mac} | RSSI: ${device.rssi} dBm")
                            Text("${device.addrType} • ${device.manufacturer}")
                        }
                        Button(
                            onClick = {
                                if (isBlocked) onUnblockDevice()
                                else onBlockDevice(device.mac)
                            }
                        ) {
                            Text(if (isBlocked) "Liberar" else "Bloquear")
                        }
                    }
                }
            }
        }

        selectedDevice?.let { dev ->
            DeviceInfoPanel(device = dev)
        }
    }
}

@Composable
private fun DeviceInfoPanel(device: BleDeviceUi) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Detalle del objetivo", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Nombre: ${device.name}")
            Text("MAC: ${device.mac}")
            Text("Señal (RSSI): ${device.rssi} dBm")
            Text("Tipo dirección: ${device.addrType}")
            Text("Fabricante / Mfg: ${device.manufacturer}")
            if (device.services.isNotBlank()) Text("Servicios / UUID: ${device.services}")
            if (device.extra.isNotBlank()) Text("Datos extra: ${device.extra}")
        }
    }
}