package com.example.jammer

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppMode(val wireName: String, val label: String) {
    BLE_SCAN("BLE_SCAN", "BLE"),
    ANALYZER("ANALYZER", "Analyzer"),
    BLACKOUT("BLACKOUT", "Blackout")
}

data class UsbUiState(
    val isUsbConnected: Boolean = false,
    val usbStatusText: String = "Desconectado",
    val blockedMac: String? = null,
    val foundDevices: List<BleDeviceUi> = emptyList(),
    val activeMode: AppMode = AppMode.BLE_SCAN,
    val analyzer: AnalyzerUiState = AnalyzerUiState(),
    val blackout: BlackoutUiState = BlackoutUiState()
)

class UsbDashboardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(UsbUiState())
    val uiState: StateFlow<UsbUiState> = _uiState.asStateFlow()

    private val devicesMap = linkedMapOf<String, BleDeviceUi>()

    fun toggleUsbConnection() {
        val nextConnected = !_uiState.value.isUsbConnected
        _uiState.update {
            it.copy(
                isUsbConnected = nextConnected,
                usbStatusText = if (nextConnected) "Conectado" else "Desconectado"
            )
        }
    }

    fun setMode(mode: AppMode) {
        _uiState.update { it.copy(activeMode = mode) }
        sendSerialLine("MODE:${mode.wireName}")
    }

    fun startAnalyzer() {
        _uiState.update {
            it.copy(
                activeMode = AppMode.ANALYZER,
                analyzer = it.analyzer.copy(isActive = true)
            )
        }
        sendSerialLine("MODE:ANALYZER")
    }

    fun stopAnalyzer() {
        _uiState.update {
            it.copy(analyzer = it.analyzer.copy(isActive = false))
        }
        sendSerialLine("STOP")
    }

    fun selectBlackoutProtocol(protocol: BlackoutProtocol) {
        val current = _uiState.value.blackout
        _uiState.update { it.copy(blackout = current.copy(protocol = protocol)) }
        if (current.isActive) {
            sendSerialLine("BLACKOUT|ON|${protocol.wireName}")
        }
    }

    fun startBlackout() {
        val proto = _uiState.value.blackout.protocol
        _uiState.update {
            it.copy(
                activeMode = AppMode.BLACKOUT,
                blackout = it.blackout.copy(isActive = true)
            )
        }
        sendSerialLine("BLACKOUT|ON|${proto.wireName}")
    }

    fun stopBlackout() {
        _uiState.update {
            it.copy(blackout = it.blackout.copy(isActive = false))
        }
        sendSerialLine("BLACKOUT|OFF")
    }

    fun blockDevice(mac: String) {
        sendSerialLine("BLOCK:$mac")
    }

    fun unblockDevice() {
        sendSerialLine("UNBLOCK")
    }

    fun onSerialLineReceived(rawLine: String) {
        val line = rawLine.trim()
        if (line.isEmpty()) return

        AnalyzerParser.parseLine(line)?.let { channels ->
            _uiState.update {
                it.copy(
                    activeMode = AppMode.ANALYZER,
                    analyzer = AnalyzerUiState(isActive = true, channels = channels)
                )
            }
            return
        }

        BlackoutParser.parseStateLine(line, _uiState.value.blackout)?.let { nextBlackout ->
            _uiState.update { it.copy(blackout = nextBlackout) }
            return
        }

        BleParser.parseDeviceLine(line)?.let { device ->
            devicesMap[device.mac] = device
            val sorted = devicesMap.values.sortedByDescending { it.rssi }
            _uiState.update { it.copy(foundDevices = sorted) }
            return
        }

        BleParser.parseBlockedStateLine(line, _uiState.value.blockedMac)?.let { nextBlocked ->
            _uiState.update { it.copy(blockedMac = nextBlocked) }
        }
    }

    private fun sendSerialLine(command: String) {
    }
}