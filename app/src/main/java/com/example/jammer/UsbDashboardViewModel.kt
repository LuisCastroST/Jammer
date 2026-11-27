package com.example.jammer

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import com.hoho.android.usbserial.util.SerialInputOutputManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

data class JammerUiState(
    val isUsbConnected: Boolean = false,
    val usbStatusText: String = "Desconectado",
    val blockedMac: String? = null,
    val devices: List<BleDeviceUi> = emptyList()
)

class UsbDashboardViewModel : ViewModel(), SerialInputOutputManager.Listener {

    private val _uiState = MutableStateFlow(JammerUiState())
    val uiState: StateFlow<JammerUiState> = _uiState.asStateFlow()

    private var serialPort: UsbSerialPort? = null
    private var ioManager: SerialInputOutputManager? = null
    private val rxBuffer = StringBuilder()
    private val foundDevices = linkedMapOf<String, BleDeviceUi>()

    fun toggleUsb(context: Context) {
        if (_uiState.value.isUsbConnected) {
            disconnectUsb("Desconectado")
        } else {
            connectUsb(context)
        }
    }

    fun connectUsb(context: Context) {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val drivers = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)
        if (drivers.isEmpty()) {
            _uiState.value = _uiState.value.copy(usbStatusText = "Sin dispositivo USB serie")
            return
        }

        val driver = drivers.first()
        if (!usbManager.hasPermission(driver.device)) {
            val pi = PendingIntent.getBroadcast(
                context,
                0,
                Intent("com.example.jammer.USB_PERM").apply { setPackage(context.packageName) },
                PendingIntent.FLAG_IMMUTABLE
            )
            usbManager.requestPermission(driver.device, pi)
            _uiState.value = _uiState.value.copy(usbStatusText = "Pidiendo permiso USB...")
            return
        }

        val conn = usbManager.openDevice(driver.device) ?: run {
            _uiState.value = _uiState.value.copy(usbStatusText = "Error abriendo USB")
            return
        }

        val port = driver.ports.firstOrNull() ?: return
        try {
            port.open(conn)
            port.setParameters(115200, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
            serialPort = port
            ioManager = SerialInputOutputManager(port, this).apply { start() }
            _uiState.value = _uiState.value.copy(
                isUsbConnected = true,
                usbStatusText = "Conectado · 115200"
            )
        } catch (e: IOException) {
            disconnectUsb("Fallo USB: ${e.message}")
        }
    }

    fun blockDevice(mac: String) {
        val cleanMac = mac.trim().uppercase()
        send("BLOCK:$cleanMac")
        publishDevices(cleanMac)
    }

    fun unblockDevice() {
        send("UNBLOCK")
        publishDevices(null)
    }

    private fun send(cmd: String) {
        val port = serialPort ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                port.write("$cmd\n".toByteArray(Charsets.UTF_8), 1000)
            } catch (_: IOException) {
                _uiState.value = _uiState.value.copy(usbStatusText = "Error enviando comando")
            }
        }
    }

    override fun onNewData(data: ByteArray) {
        rxBuffer.append(String(data, Charsets.UTF_8))
        var idx = rxBuffer.indexOf("\n")
        while (idx != -1) {
            val line = rxBuffer.substring(0, idx).trim()
            rxBuffer.delete(0, idx + 1)
            if (line.isNotEmpty()) parseLine(line)
            idx = rxBuffer.indexOf("\n")
        }
    }

    private fun parseLine(line: String) {
        val parts = line.split("|")
        when (parts.firstOrNull()) {
            "DEV" -> {
                if (parts.size < 4) return
                val mac = parts[1].trim().uppercase()
                val name = parts[2].ifBlank { "Sin nombre" }
                val rssi = parts[3].toIntOrNull() ?: -100
                val addrType = parts.getOrNull(4)?.ifBlank { "Desconocido" } ?: "Desconocido"
                val manufacturer = parts.getOrNull(5)?.ifBlank { "N/D" } ?: "N/D"
                val services = parts.getOrNull(6)?.ifBlank { "Ninguno" } ?: "Ninguno"
                val extraInfo = parts.getOrNull(7)?.trim() ?: ""
                val activeBlocked = _uiState.value.blockedMac

                foundDevices[mac] = BleDeviceUi(
                    mac = mac,
                    name = name,
                    rssi = rssi,
                    addrType = addrType,
                    manufacturer = manufacturer,
                    services = services,
                    extraInfo = extraInfo,
                    isBlocked = mac == activeBlocked
                )
                publishDevices(activeBlocked)
            }
            "STATE" -> {
                when (parts.getOrNull(1)) {
                    "BLOCKED" -> publishDevices(parts.getOrNull(2)?.trim()?.uppercase())
                    "SCAN" -> publishDevices(null)
                }
            }
        }
    }

    private fun publishDevices(blockedMac: String?) {
        val updated = foundDevices.mapValues { (mac, dev) ->
            dev.copy(isBlocked = mac == blockedMac)
        }
        foundDevices.clear()
        foundDevices.putAll(updated)
        _uiState.value = _uiState.value.copy(
            blockedMac = blockedMac,
            devices = foundDevices.values.sortedByDescending { it.rssi }
        )
    }

    override fun onRunError(e: Exception) {
        disconnectUsb("USB desconectado")
    }

    fun disconnectUsb(reason: String = "Desconectado") {
        ioManager?.stop()
        ioManager = null
        try {
            serialPort?.close()
        } catch (_: Exception) {
        }
        serialPort = null
        _uiState.value = _uiState.value.copy(
            isUsbConnected = false,
            usbStatusText = reason
        )
    }

    override fun onCleared() {
        disconnectUsb()
        super.onCleared()
    }
}