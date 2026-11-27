package com.example.jammer

object SerialConfig {
    // TODO [FIRMWARE]: Reemplazar por el baudrate real del firmware ESP32 (ej. 115200, 921600)
    const val BAUD_RATE: Int = 115200

    // TODO [FIRMWARE]: Reemplazar por el terminador que espera el firmware ("\n" o "\r\n")
    const val LINE_ENDING: String = "\n"

    // Parámetros estándar UART 8N1 (ajustar solo si el firmware usa otro esquema)
    const val DATA_BITS: Int = 8
    const val STOP_BITS: Int = 1
    const val PARITY: Int = 0
}