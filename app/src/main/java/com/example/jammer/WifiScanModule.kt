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
import androidx.compose.foundation.lazy.itemsIndexed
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
import org.json.JSONArray

/**
 * El firmware (servrt.ino) solo entrega ssid y rssi en /api/wifiscan.
 * No existe bssid ni channel en la respuesta, por lo que el modelo
 * se ajusta a lo que realmente envía el ESP.
 */
data class WifiScanNetworkUi(
    val ssid: String,
    val rssi: Int
)

data class WifiScanUiState(
    val isScanning: Boolean = false,
    val isScanComplete: Boolean = false,
    val networks: List<WifiScanNetworkUi> = emptyList()
)

/**
 * /api/wifiscan responde una sola vez con un JSON completo, por ejemplo:
 * [{"ssid":"red1","rssi":-45},{"ssid":"red2","rssi":-60}]
 * No hay streaming por líneas ni mensajes STATE|WIFISCAN|..., así que
 * isScanning / isScanComplete los debe manejar quien hace la petición HTTP
 * (true antes de llamar, false + networks al recibir la respuesta).
 */
object WifiScanParser {
    fun parseWifiScanJson(json: String): List<WifiScanNetworkUi>? {
        val trimmed = json.trim()
        if (trimmed.isEmpty()) return null

        return try {
            val array = JSONArray(trimmed)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val ssid = obj.optString("ssid").ifEmpty { "<Hidden SSID>" }
                    val rssi = if (obj.has("rssi")) obj.optInt("rssi", -100) else -100
                    add(WifiScanNetworkUi(ssid = ssid, rssi = rssi))
                }
            }
        } catch (e: Exception) {
            null
        }
    }
}

@Composable
fun WifiScanPanel(
    state: WifiScanUiState,
    onStartScan: () -> Unit,
    onClearResults: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember { mutableStateOf<Int?>(null) }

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
                    selectedIndex = null
                    onStartScan()
                },
                enabled = !state.isScanning,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (state.isScanning) "Escaneando..." else "Escanear Wi-Fi")
            }
            OutlinedButton(
                onClick = {
                    selectedIndex = null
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
            itemsIndexed(state.networks) { index, net ->
                val isSelected = selectedIndex == index
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedIndex = if (isSelected) null else index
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
                            Text("RSSI: ${net.rssi} dBm")
                        }
                        Text(
                            text = if (isSelected) "Ocultar" else "Detalles",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        val activeSelectedNetwork = selectedIndex?.let { idx -> state.networks.getOrNull(idx) }

        activeSelectedNetwork?.let { net ->
            WifiScanDetailsCard(
                network = net,
                onClose = { selectedIndex = null }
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
            Text("RSSI: ${network.rssi} dBm")
        }
    }
}