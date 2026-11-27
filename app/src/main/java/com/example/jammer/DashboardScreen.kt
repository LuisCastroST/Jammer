package com.example.jammer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class BleDeviceUi(
    val mac: String,
    val name: String,
    val rssi: Int,
    val addrType: String = "Desconocido",
    val manufacturer: String = "N/D",
    val services: String = "Ninguno",
    val extraInfo: String = "",
    val isBlocked: Boolean = false
)

private val BgDark = Color(0xFF0D1117)
private val CardDark = Color(0xFF161B22)
private val CardElevated = Color(0xFF1C222B)
private val CardBlocked = Color(0xFF2A1619)
private val AccentCyan = Color(0xFF38BDF8)
private val AccentGreen = Color(0xFF22C55E)
private val AccentRed = Color(0xFFEF4444)
private val TextPrimary = Color(0xFFF1F5F9)
private val TextMuted = Color(0xFF94A3B8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    isUsbConnected: Boolean,
    usbStatusText: String,
    blockedMac: String?,
    devices: List<BleDeviceUi>,
    onToggleUsb: () -> Unit,
    onBlockDevice: (String) -> Unit,
    onUnblockDevice: () -> Unit
) {
    var inspectedMac by remember { mutableStateOf<String?>(null) }
    val inspectedDevice = devices.find { it.mac == inspectedMac }

    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CardDark,
                    titleContentColor = TextPrimary
                ),
                title = {
                    Column {
                        Text(
                            text = "USB BLE Blocker",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isUsbConnected) AccentGreen else AccentRed)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = usbStatusText,
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                    }
                },
                actions = {
                    Button(
                        onClick = onToggleUsb,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isUsbConnected) Color(0xFF334155) else AccentCyan,
                            contentColor = if (isUsbConnected) TextPrimary else Color(0xFF0F172A)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = if (isUsbConnected) "Cortar USB" else "Conectar USB",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = CardDark,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (blockedMac != null) AccentRed else Color(0xFF30363D)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (blockedMac != null) "BLOQUEANDO OBJETIVO" else "SIN BLOQUEO ACTIVO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (blockedMac != null) AccentRed else TextMuted
                        )
                        Text(
                            text = blockedMac ?: "Elige un dispositivo",
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TextPrimary
                        )
                    }
                    if (blockedMac != null) {
                        Button(
                            onClick = onUnblockDevice,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentGreen,
                                contentColor = Color(0xFF052E16)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Desbloquear", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (inspectedDevice != null) {
                DeviceInfoPanel(
                    device = inspectedDevice,
                    onClose = { inspectedMac = null },
                    onToggleBlock = {
                        if (inspectedDevice.isBlocked) onUnblockDevice()
                        else onBlockDevice(inspectedDevice.mac)
                    }
                )
            }

            if (devices.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isUsbConnected) "Buscando dispositivos..." else "Conecta el dispositivo por USB",
                        color = TextMuted,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(devices, key = { it.mac }) { dev ->
                        val isInspected = dev.mac == inspectedMac
                        Surface(
                            color = if (dev.isBlocked) CardBlocked else CardDark,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    dev.isBlocked -> AccentRed
                                    isInspected -> AccentCyan
                                    else -> Color(0xFF30363D)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    inspectedMac = if (isInspected) null else dev.mac
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = dev.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${dev.mac} · ${dev.rssi} dBm",
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = TextMuted
                                    )
                                    Text(
                                        text = "Tipo: ${dev.addrType} · Fab: ${dev.manufacturer}",
                                        fontSize = 11.sp,
                                        color = AccentCyan
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Button(
                                    onClick = {
                                        if (dev.isBlocked) onUnblockDevice() else onBlockDevice(dev.mac)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (dev.isBlocked) Color(0xFF334155) else AccentRed,
                                        contentColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (dev.isBlocked) "Liberar" else "Bloquear",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceInfoPanel(
    device: BleDeviceUi,
    onClose: () -> Unit,
    onToggleBlock: () -> Unit
) {
    Surface(
        color = CardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AccentCyan),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "INFO DEL DISPOSITIVO",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentCyan
                )
                TextButton(
                    onClick = onClose,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text("Cerrar", fontSize = 12.sp, color = TextMuted)
                }
            }

            InfoRow("Nombre", device.name)
            InfoRow("MAC", device.mac)
            InfoRow("Señal (RSSI)", "${device.rssi} dBm")
            InfoRow("Tipo dirección", device.addrType)
            InfoRow("Fabricante / Mfg", device.manufacturer)
            InfoRow("Servicios / UUID", device.services)
            if (device.extraInfo.isNotBlank()) {
                InfoRow("Datos extra", device.extraInfo)
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onToggleBlock,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (device.isBlocked) Color(0xFF334155) else AccentRed,
                    contentColor = TextPrimary
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (device.isBlocked) "Desbloquear este dispositivo" else "Bloquear este dispositivo",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = "$label:", fontSize = 12.sp, color = TextMuted)
        Text(
            text = value,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            color = TextPrimary
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardPreview() {
    var blocked by remember { mutableStateOf<String?>("AA:BB:CC:11:22:33") }
    val sample = listOf(
        BleDeviceUi(
            mac = "AA:BB:CC:11:22:33",
            name = "Target_01",
            rssi = -52,
            addrType = "Random Static",
            manufacturer = "Apple / 0x004C",
            services = "0x180F, 0xFE9F",
            extraInfo = "TX:-4dBm",
            isBlocked = blocked == "AA:BB:CC:11:22:33"
        ),
        BleDeviceUi(
            mac = "DD:EE:FF:44:55:66",
            name = "Device_02",
            rssi = -74,
            addrType = "Public",
            manufacturer = "Nordic / 0x0059",
            services = "UART",
            extraInfo = "",
            isBlocked = blocked == "DD:EE:FF:44:55:66"
        )
    )
    DashboardScreen(
        isUsbConnected = true,
        usbStatusText = "USB listo · 115200",
        blockedMac = blocked,
        devices = sample,
        onToggleUsb = {},
        onBlockDevice = { blocked = it },
        onUnblockDevice = { blocked = null }
    )
}