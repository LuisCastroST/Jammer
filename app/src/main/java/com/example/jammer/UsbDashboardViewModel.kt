package com.example.jammer

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppMode(val wireName: String, val label: String) {
    BLE_SCAN("BLE_SCAN", "BLE Scan"),
    WIFI_SCAN("WIFI_SCAN", "WiFi Scan"),
    ANALYZER("ANALYZER", "Analyzer"),
    SCANNER("SCANNER", "Scanner"),
    JAMMER("JAMMER", "Jammer"),
    BLE_JAMMER("BLE_JAMMER", "BLE Jammer"),
    BLACKOUT("BLACKOUT", "Blackout"),
    SOUR_APPLE("SOURAPPLE", "Sour Apple"),
    SPOOFER("SPOOFER", "Spoofer")
}

data class UsbUiState(
    val isUsbConnected: Boolean = false,
    val usbStatusText: String = "Desconectado",
    val blockedMac: String? = null,
    val foundDevices: List<BleDeviceUi> = emptyList(),
    val activeMode: AppMode = AppMode.BLE_SCAN,
    val analyzer: AnalyzerUiState = AnalyzerUiState(),
    val blackout: BlackoutUiState = BlackoutUiState(),
    val bleScan: BleScanUiState = BleScanUiState(),
    val wifiScan: WifiScanUiState = WifiScanUiState(),
    val jammer: JammerUiState = JammerUiState(),
    val bleJammer: BleJammerUiState = BleJammerUiState(),
    val scanner: ScannerUiState = ScannerUiState(),
    val sourApple: SourAppleUiState = SourAppleUiState(),
    val spoofer: SpooferUiState = SpooferUiState(),
    val availableModes: List<AppMode> = AppMode.entries
)

class UsbDashboardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(UsbUiState())
    val uiState: StateFlow<UsbUiState> = _uiState.asStateFlow()

    private val devicesMap = linkedMapOf<String, BleDeviceUi>()
    private val bleScanDevicesMap = linkedMapOf<String, BleScanDeviceUi>()
    private val wifiScanNetworksMap = linkedMapOf<String, WifiScanNetworkUi>()

    private val usbSerialManager = UsbSerialManager(
        onLineReceived = { rawLine ->
            onSerialLineReceived(rawLine)
        }
    )

    fun toggleUsbConnection() {
        val nextConnected = !_uiState.value.isUsbConnected
        if (!nextConnected) {
            usbSerialManager.closePort()
        }
        // TODO [USB]: Cuando se conecte el puerto real desde MainActivity / UsbSerialManager,
        // actualizar isUsbConnected y usbStatusText según el resultado real de apertura.
        _uiState.update {
            it.copy(
                isUsbConnected = nextConnected,
                usbStatusText = if (nextConnected) "Conectado" else "Desconectado"
            )
        }
    }

    fun setMode(newMode: AppMode) {
        val currentMode = _uiState.value.activeMode
        if (currentMode == newMode) return

        stopActiveModeIfRunning(currentMode)
        _uiState.update { it.copy(activeMode = newMode) }
    }

    // --- ANALYZER ---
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

    // --- BLACKOUT ---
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

    // --- BLE LEGACY MAC BLOCK ---
    fun blockDevice(mac: String) {
        sendSerialLine("BLOCK:$mac")
    }

    fun unblockDevice() {
        sendSerialLine("UNBLOCK")
    }

    // --- BLE SCAN ---
    fun startBleScan() {
        bleScanDevicesMap.clear()
        _uiState.update {
            it.copy(
                activeMode = AppMode.BLE_SCAN,
                bleScan = BleScanUiState(
                    isScanning = true,
                    isScanComplete = false,
                    devices = emptyList()
                )
            )
        }
        sendSerialLine("BLESCAN|START")
    }

    fun clearBleScanResults() {
        bleScanDevicesMap.clear()
        _uiState.update {
            it.copy(
                bleScan = it.bleScan.copy(
                    isScanComplete = false,
                    devices = emptyList()
                )
            )
        }
    }

    private fun stopActiveModeIfRunning(mode: AppMode) {
        when (mode) {
            AppMode.ANALYZER -> if (_uiState.value.analyzer.isActive) stopAnalyzer()
            AppMode.BLACKOUT -> if (_uiState.value.blackout.isActive) stopBlackout()
            AppMode.BLE_SCAN -> if (_uiState.value.bleScan.isScanning) {
                _uiState.update {
                    it.copy(
                        bleScan = it.bleScan.copy(
                            isScanning = false,
                            isScanComplete = false
                        )
                    )
                }
                sendSerialLine("BLESCAN|STOP")
            }

            AppMode.WIFI_SCAN -> if (_uiState.value.wifiScan.isScanning) {
                _uiState.update {
                    it.copy(
                        wifiScan = it.wifiScan.copy(
                            isScanning = false,
                            isScanComplete = false
                        )
                    )
                }
                sendSerialLine("WIFISCAN|STOP")
            }

            AppMode.JAMMER -> if (_uiState.value.jammer.isActive) stopJammer()
            AppMode.BLE_JAMMER -> if (_uiState.value.bleJammer.isActive) stopBleJammer()
            AppMode.SCANNER -> if (_uiState.value.scanner.isScanning) stopScanner()
            AppMode.SOUR_APPLE -> if (_uiState.value.sourApple.isActive) stopSourApple()
            AppMode.SPOOFER -> if (_uiState.value.spoofer.isActive) stopSpoofer()
        }
    }

    // --- WIFI SCAN ---
    fun startWifiScan() {
        wifiScanNetworksMap.clear()
        _uiState.update {
            it.copy(
                activeMode = AppMode.WIFI_SCAN,
                wifiScan = WifiScanUiState(
                    isScanning = true,
                    isScanComplete = false,
                    networks = emptyList()
                )
            )
        }
        sendSerialLine("WIFISCAN|START")
    }

    fun clearWifiScanResults() {
        wifiScanNetworksMap.clear()
        _uiState.update {
            it.copy(
                wifiScan = it.wifiScan.copy(
                    isScanComplete = false,
                    networks = emptyList()
                )
            )
        }
    }

    // --- JAMMER (WLAN 1-14) ---
    fun setJammerChannel(channel: Int) {
        val clamped = channel.coerceIn(1, 14)
        val current = _uiState.value.jammer
        _uiState.update { it.copy(jammer = current.copy(channel = clamped)) }
        sendSerialLine("JAMMER|CH|$clamped")
    }

    fun selectJammerDataRate(dataRate: JammerDataRate) {
        val current = _uiState.value.jammer
        _uiState.update { it.copy(jammer = current.copy(dataRate = dataRate)) }
        sendSerialLine("JAMMER|RATE|${dataRate.wireName}")
    }

    fun selectJammerPaLevel(paLevel: JammerPaLevel) {
        val current = _uiState.value.jammer
        _uiState.update { it.copy(jammer = current.copy(paLevel = paLevel)) }
        sendSerialLine("JAMMER|PA|${paLevel.wireName}")
    }

    fun startJammer() {
        val j = _uiState.value.jammer
        _uiState.update {
            it.copy(
                activeMode = AppMode.JAMMER,
                jammer = j.copy(isActive = true)
            )
        }
        sendSerialLine("JAMMER|ON|${j.channel}|${j.dataRate.wireName}|${j.paLevel.wireName}")
    }

    fun stopJammer() {
        _uiState.update {
            it.copy(jammer = it.jammer.copy(isActive = false))
        }
        sendSerialLine("JAMMER|OFF")
    }

    // --- BLE JAMMER ---
    fun selectBleJammerTarget(target: BleJammerTarget) {
        val current = _uiState.value.bleJammer
        _uiState.update { it.copy(bleJammer = current.copy(target = target)) }
        if (current.isActive) {
            sendSerialLine("BLEJAMMER|ON|${target.wireName}")
        }
    }

    fun startBleJammer() {
        val target = _uiState.value.bleJammer.target
        _uiState.update {
            it.copy(
                activeMode = AppMode.BLE_JAMMER,
                bleJammer = it.bleJammer.copy(isActive = true)
            )
        }
        sendSerialLine("BLEJAMMER|ON|${target.wireName}")
    }

    fun stopBleJammer() {
        _uiState.update {
            it.copy(bleJammer = it.bleJammer.copy(isActive = false))
        }
        sendSerialLine("BLEJAMMER|OFF")
    }

    // --- SCANNER  ---
    fun startScanner() {
        _uiState.update {
            it.copy(
                activeMode = AppMode.SCANNER,
                scanner = it.scanner.copy(isScanning = true)
            )
        }
        sendSerialLine("SCANNER|START")
    }

    fun stopScanner() {
        _uiState.update {
            it.copy(scanner = it.scanner.copy(isScanning = false))
        }
        sendSerialLine("SCANNER|STOP")
    }

    fun clearScannerHistory() {
        _uiState.update {
            it.copy(
                scanner = it.scanner.copy(
                    norm = 0,
                    history = List(128) { 0 },
                    channels = List(64) { 0 }
                )
            )
        }
    }

    // --- SOUR APPLE ---
    fun startSourApple() {
        _uiState.update {
            it.copy(
                activeMode = AppMode.SOUR_APPLE,
                sourApple = it.sourApple.copy(isActive = true)
            )
        }
        sendSerialLine("SOURAPPLE|ON")
    }

    fun stopSourApple() {
        _uiState.update {
            it.copy(sourApple = it.sourApple.copy(isActive = false))
        }
        sendSerialLine("SOURAPPLE|OFF")
    }

    fun clearSourAppleLogs() {
        _uiState.update {
            it.copy(sourApple = it.sourApple.copy(logs = emptyList()))
        }
    }

    // --- SPOOFER ---
    fun selectSpooferDevice(device: SpooferDeviceType) {
        val current = _uiState.value.spoofer
        _uiState.update { it.copy(spoofer = current.copy(deviceType = device)) }
        sendSerialLine("SPOOFER|DEV|${device.id}")
    }

    fun selectSpooferAdvType(advType: SpooferAdvType) {
        val current = _uiState.value.spoofer
        _uiState.update { it.copy(spoofer = current.copy(advType = advType)) }
        sendSerialLine("SPOOFER|ADV|${advType.wireName}")
    }

    fun startSpoofer() {
        val s = _uiState.value.spoofer
        _uiState.update {
            it.copy(
                activeMode = AppMode.SPOOFER,
                spoofer = s.copy(isActive = true)
            )
        }
        sendSerialLine("SPOOFER|ON|${s.deviceType.id}|${s.advType.wireName}")
    }

    fun stopSpoofer() {
        _uiState.update {
            it.copy(spoofer = it.spoofer.copy(isActive = false))
        }
        sendSerialLine("SPOOFER|OFF")
    }

    fun onSerialLineReceived(rawLine: String) {
        val line = rawLine.trim()
        if (line.isEmpty()) return

        AnalyzerParser.parseLine(line)?.let { channels ->
            _uiState.update { state ->
                state.copy(
                    analyzer = state.analyzer.copy(
                        isActive = true,
                        channels = channels
                    )
                )
            }
            return
        }

        BlackoutParser.parseStateLine(line, _uiState.value.blackout)?.let { nextBlackout ->
            _uiState.update { it.copy(blackout = nextBlackout) }
            return
        }

        BleScanParser.parseStateLine(line, _uiState.value.bleScan)?.let { nextBleScan ->
            _uiState.update { it.copy(bleScan = nextBleScan) }
            return
        }

        BleScanParser.parseDeviceLine(line)?.let { device ->
            bleScanDevicesMap[device.address] = device
            val sorted = bleScanDevicesMap.values.sortedByDescending { it.rssi }
            _uiState.update { it.copy(bleScan = it.bleScan.copy(devices = sorted)) }
            return
        }

        WifiScanParser.parseStateLine(line, _uiState.value.wifiScan)?.let { nextWifiScan ->
            _uiState.update { it.copy(wifiScan = nextWifiScan) }
            return
        }

        WifiScanParser.parseNetworkLine(line)?.let { net ->
            wifiScanNetworksMap[net.bssid] = net
            val sorted = wifiScanNetworksMap.values.sortedByDescending { it.rssi }
            _uiState.update { it.copy(wifiScan = it.wifiScan.copy(networks = sorted)) }
            return
        }

        JammerParser.parseStateLine(line, _uiState.value.jammer)?.let { nextJammer ->
            _uiState.update { it.copy(jammer = nextJammer) }
            return
        }

        BleJammerParser.parseStateLine(line, _uiState.value.bleJammer)?.let { nextBleJammer ->
            _uiState.update { it.copy(bleJammer = nextBleJammer) }
            return
        }

        ScannerParser.parseStateLine(line, _uiState.value.scanner)?.let { nextScanner ->
            _uiState.update { it.copy(scanner = nextScanner) }
            return
        }

        ScannerParser.parseScanLine(line, _uiState.value.scanner)?.let { nextScanner ->
            _uiState.update { it.copy(scanner = nextScanner) }
            return
        }

        SourAppleParser.parseStateLine(line, _uiState.value.sourApple)?.let { nextSourApple ->
            _uiState.update { it.copy(sourApple = nextSourApple) }
            return
        }

        SourAppleParser.parsePacketLine(line, _uiState.value.sourApple)?.let { nextSourApple ->
            _uiState.update { it.copy(sourApple = nextSourApple) }
            return
        }

        SpooferParser.parseStateLine(line, _uiState.value.spoofer)?.let { nextSpoofer ->
            _uiState.update { it.copy(spoofer = nextSpoofer) }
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
        if (!_uiState.value.isUsbConnected) return
        usbSerialManager.sendCommand(command)
    }

    override fun onCleared() {
        usbSerialManager.closePort()
        super.onCleared()
    }
}