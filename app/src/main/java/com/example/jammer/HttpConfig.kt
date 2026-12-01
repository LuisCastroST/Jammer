package com.example.jammer

object HttpConfig {
    const val BASE_URL = "http://192.168.4.1"
    const val CONNECT_TIMEOUT_MS = 4_000L
    const val READ_TIMEOUT_MS = 3_000L
    const val SCAN_READ_TIMEOUT_MS = 7_500L

    const val PATH_JAMMER_START = "/api/jammer/start"
    const val PATH_JAMMER_STOP = "/api/jammer/stop"
    const val PATH_BLE_JAMMER_START = "/api/blejammer/start"
    const val PATH_ANALYZER_START = "/api/analyzer/start"
    const val PATH_ANALYZER_DATA = "/api/analyzer/data"
    const val PATH_BLE_SCAN = "/api/blescan"
    const val PATH_WIFI_SCAN = "/api/wifiscan"
    const val PATH_BLACKOUT_START = "/api/blackout/start"
    const val PATH_SPOOFER_START = "/api/spoofer/start"
    const val PATH_SOUR_APPLE_START = "/api/sourapple/start"
    const val PATH_STOP = "/api/stop"
    const val PATH_STATUS = "/api/status"

    const val PATH_SCANNER_START = "/api/scanner/start"

    const val PATH_SCANNER_DATA = "/api/scanner/data"
}