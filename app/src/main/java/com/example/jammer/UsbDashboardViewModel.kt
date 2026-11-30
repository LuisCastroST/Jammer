package com.example.jammer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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
    val isConnected: Boolean = false,
    val statusText: String = "Listo (HTTP)",
    val lastError: String? = null,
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

class UsbDashboardViewModel(
    private val httpClient: JammerHttpClient = JammerHttpClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(UsbUiState())
    val uiState: StateFlow<UsbUiState> = _uiState.asStateFlow()

    private val devicesMap = linkedMapOf<String, BleDeviceUi>()
    private val bleScanDevicesMap = linkedMapOf<String, BleScanDeviceUi>()
    private val wifiScanNetworksMap = linkedMapOf<String, WifiScanNetworkUi>()

    private var analyzerPollJob: Job? = null

    fun refreshStatus() {
        viewModelScope.launch {
            httpClient.get(HttpConfig.PATH_STATUS)
                .onSuccess { body ->
                    val estado = body.substringAfter("\"estado\":\"", "")
                        .substringBefore("\"", "")
                        .ifEmpty { "CONECTADO" }
                    _uiState.update {
                        it.copy(
                            isConnected = true,
                            statusText = "ESP32: $estado",
                            lastError = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isConnected = false,
                            statusText = "Sin conexión HTTP",
                            lastError = err.message
                        )
                    }
                }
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
        sendRequest(HttpConfig.PATH_ANALYZER_START) {
            startAnalyzerPolling()
        }
    }

    fun stopAnalyzer() {
        analyzerPollJob?.cancel()
        analyzerPollJob = null
        _uiState.update {
            it.copy(analyzer = it.analyzer.copy(isActive = false))
        }
        sendRequest(HttpConfig.PATH_STOP)
    }

    private fun startAnalyzerPolling() {
        analyzerPollJob?.cancel()
        analyzerPollJob = viewModelScope.launch {
            while (isActive && _uiState.value.analyzer.isActive) {
                httpClient.get(HttpConfig.PATH_ANALYZER_DATA)
                    .onSuccess { body ->
                        markConnected()
                        body.lineSequence().forEach { line ->
                            processIncomingLine(line)
                        }
                    }
                    .onFailure { err ->
                        markError(err.message)
                    }
                delay(250L)
            }
        }
    }

    // --- BLACKOUT ---
    fun selectBlackoutProtocol(protocol: BlackoutProtocol) {
        val current = _uiState.value.blackout
        _uiState.update { it.copy(blackout = current.copy(protocol = protocol)) }
        if (current.isActive) {
            sendRequest(
                path = HttpConfig.PATH_BLACKOUT_START,
                queryParams = mapOf("protocol" to protocol.wireName)
            )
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
        sendRequest(
            path = HttpConfig.PATH_BLACKOUT_START,
            queryParams = mapOf("protocol" to proto.wireName)
        )
    }

    fun stopBlackout() {
        _uiState.update {
            it.copy(blackout = it.blackout.copy(isActive = false))
        }
        sendRequest(HttpConfig.PATH_STOP)
    }

    // --- BLE LEGACY MAC BLOCK ---
    fun blockDevice(mac: String) {
        _uiState.update { it.copy(blockedMac = mac) }
    }

    fun unblockDevice() {
        _uiState.update { it.copy(blockedMac = null) }
    }

    // --- BLE SCAN (Experimental en ESP8266-MOD) ---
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
        processIncomingLine("STATE|BLESCAN|SCANNING")

        viewModelScope.launch {
            httpClient.get(HttpConfig.PATH_BLE_SCAN, longTimeout = true)
                .onSuccess { body ->
                    markConnected()
                    body.lineSequence().forEach { line ->
                        processIncomingLine(line)
                    }
                    _uiState.update {
                        it.copy(
                            bleScan = it.bleScan.copy(
                                isScanning = false,
                                isScanComplete = true
                            )
                        )
                    }
                }
                .onFailure { err ->
                    markError(err.message)
                    _uiState.update {
                        it.copy(
                            bleScan = it.bleScan.copy(
                                isScanning = false,
                                isScanComplete = false
                            )
                        )
                    }
                }
        }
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
                sendRequest(HttpConfig.PATH_STOP)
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
            }

            AppMode.JAMMER -> if (_uiState.value.jammer.isActive) stopJammer()
            AppMode.BLE_JAMMER -> if (_uiState.value.bleJammer.isActive) stopBleJammer()
            AppMode.SCANNER -> if (_uiState.value.scanner.isScanning) stopScanner()
            AppMode.SOUR_APPLE -> if (_uiState.value.sourApple.isActive) stopSourApple()
            AppMode.SPOOFER -> if (_uiState.value.spoofer.isActive) stopSpoofer()
        }
    }

    // --- WIFI SCAN (Experimental en ESP8266-MOD) ---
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

        viewModelScope.launch {
            httpClient.get(HttpConfig.PATH_WIFI_SCAN, longTimeout = true)
                .onSuccess { jsonBody ->
                    markConnected()
                    val parsed = parseWifiJsonArray(jsonBody)
                    wifiScanNetworksMap.clear()
                    parsed.forEach { net ->
                        wifiScanNetworksMap[net.bssid] = net
                    }
                    val sorted = wifiScanNetworksMap.values.sortedByDescending { it.rssi }
                    _uiState.update {
                        it.copy(
                            wifiScan = it.wifiScan.copy(
                                isScanning = false,
                                isScanComplete = true,
                                networks = sorted
                            )
                        )
                    }
                }
                .onFailure { err ->
                    markError(err.message)
                    _uiState.update {
                        it.copy(
                            wifiScan = it.wifiScan.copy(
                                isScanning = false,
                                isScanComplete = false
                            )
                        )
                    }
                }
        }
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

    // --- JAMMER ---
    fun setJammerChannel(channel: Int) {
        val clamped = channel.coerceIn(1, 14)
        val current = _uiState.value.jammer
        _uiState.update { it.copy(jammer = current.copy(channel = clamped)) }
    }

    fun selectJammerDataRate(dataRate: JammerDataRate) {
        val current = _uiState.value.jammer
        _uiState.update { it.copy(jammer = current.copy(dataRate = dataRate)) }
    }

    fun selectJammerPaLevel(paLevel: JammerPaLevel) {
        val current = _uiState.value.jammer
        _uiState.update { it.copy(jammer = current.copy(paLevel = paLevel)) }
    }

    fun startJammer() {
        val j = _uiState.value.jammer
        _uiState.update {
            it.copy(
                activeMode = AppMode.JAMMER,
                jammer = j.copy(isActive = true)
            )
        }
        sendRequest(HttpConfig.PATH_JAMMER_START)
    }

    fun stopJammer() {
        _uiState.update {
            it.copy(jammer = it.jammer.copy(isActive = false))
        }
        sendRequest(HttpConfig.PATH_JAMMER_STOP)
    }

    // --- BLE JAMMER ---
    fun selectBleJammerTarget(target: BleJammerTarget) {
        val current = _uiState.value.bleJammer
        _uiState.update { it.copy(bleJammer = current.copy(target = target)) }
    }

    fun startBleJammer() {
        val target = _uiState.value.bleJammer.target
        _uiState.update {
            it.copy(
                activeMode = AppMode.BLE_JAMMER,
                bleJammer = it.bleJammer.copy(isActive = true, target = target)
            )
        }
        sendRequest(HttpConfig.PATH_BLE_JAMMER_START)
    }

    fun stopBleJammer() {
        _uiState.update {
            it.copy(bleJammer = it.bleJammer.copy(isActive = false))
        }
        sendRequest(HttpConfig.PATH_STOP)
    }

    // --- SCANNER ---
    fun startScanner() {
        _uiState.update {
            it.copy(
                activeMode = AppMode.SCANNER,
                scanner = it.scanner.copy(isScanning = true)
            )
        }
        sendRequest(HttpConfig.PATH_ANALYZER_START)
    }

    fun stopScanner() {
        _uiState.update {
            it.copy(scanner = it.scanner.copy(isScanning = false))
        }
        sendRequest(HttpConfig.PATH_STOP)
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

    // --- SOUR APPLE (Ruta expuesta sin lógica en ESP32 actual) ---
    fun startSourApple() {
        _uiState.update {
            it.copy(
                activeMode = AppMode.SOUR_APPLE,
                sourApple = it.sourApple.copy(isActive = true)
            )
        }
        sendRequest(HttpConfig.PATH_SOUR_APPLE_START)
    }

    fun stopSourApple() {
        _uiState.update {
            it.copy(sourApple = it.sourApple.copy(isActive = false))
        }
        sendRequest(HttpConfig.PATH_STOP)
    }

    fun clearSourAppleLogs() {
        _uiState.update {
            it.copy(sourApple = it.sourApple.copy(logs = emptyList()))
        }
    }

    // --- SPOOFER (Ruta expuesta sin lógica en ESP32 actual) ---
    fun selectSpooferDevice(device: SpooferDeviceType) {
        val current = _uiState.value.spoofer
        _uiState.update { it.copy(spoofer = current.copy(deviceType = device)) }
    }

    fun selectSpooferAdvType(advType: SpooferAdvType) {
        val current = _uiState.value.spoofer
        _uiState.update { it.copy(spoofer = current.copy(advType = advType)) }
    }

    fun startSpoofer() {
        val s = _uiState.value.spoofer
        _uiState.update {
            it.copy(
                activeMode = AppMode.SPOOFER,
                spoofer = s.copy(isActive = true)
            )
        }
        sendRequest(HttpConfig.PATH_SPOOFER_START)
    }

    fun stopSpoofer() {
        _uiState.update {
            it.copy(spoofer = it.spoofer.copy(isActive = false))
        }
        sendRequest(HttpConfig.PATH_STOP)
    }

    fun processIncomingLine(rawLine: String) {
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

    private fun sendRequest(
        path: String,
        queryParams: Map<String, String> = emptyMap(),
        longTimeout: Boolean = false,
        onSuccess: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            httpClient.get(path, queryParams, longTimeout)
                .onSuccess { body ->
                    markConnected()
                    onSuccess(body)
                }
                .onFailure { err ->
                    markError(err.message)
                }
        }
    }

    private fun parseWifiJsonArray(rawJson: String): List<WifiScanNetworkUi> {
        val entryRegex = Regex("""\{\s*"ssid"\s*:\s*"([^"]*)"\s*,\s*"rssi"\s*:\s*(-?\d+)\s*}""")
        return entryRegex.findAll(rawJson).mapIndexed { idx, match ->
            val ssid = match.groupValues[1].ifBlank { "<Oculta>" }
            val rssi = match.groupValues[2].toIntOrNull() ?: -100
            WifiScanNetworkUi(
                ssid = ssid,
                bssid = "WIFI_${idx}_$ssid",
                rssi = rssi,
                channel = 0
            )
        }.toList()
    }

    private fun markConnected() {
        _uiState.update {
            it.copy(
                isConnected = true,
                statusText = "Conectado (${HttpConfig.BASE_URL})",
                lastError = null
            )
        }
    }

    private fun markError(message: String?) {
        _uiState.update {
            it.copy(
                isConnected = false,
                statusText = "Error de red",
                lastError = message ?: "Error HTTP"
            )
        }
    }

    override fun onCleared() {
        analyzerPollJob?.cancel()
        httpClient.close()
        super.onCleared()
    }
}