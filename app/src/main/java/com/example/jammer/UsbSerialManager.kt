package com.example.jammer

import android.hardware.usb.UsbDeviceConnection

class UsbSerialManager(
    private val onLineReceived: (String) -> Unit
) {
    private var isReading: Boolean = false

    fun openPort(/* connection: UsbDeviceConnection, port: Any */) {
        // TODO [USB]: Al obtener `port: UsbSerialPort` tras permiso USB:
        // port.open(connection)
        // port.setParameters(
        //     SerialConfig.BAUD_RATE,
        //     SerialConfig.DATA_BITS,
        //     SerialConfig.STOP_BITS,
        //     SerialConfig.PARITY
        // )

        startReadLoop()
    }

    fun sendCommand(command: String) {
        val payload = command + SerialConfig.LINE_ENDING
        // TODO [USB]: Escribir `payload.toByteArray(Charsets.UTF_8)` al puerto serie abierto
        // si existe y está conectado.
        val _unused = payload
    }

    fun closePort() {
        stopReadLoop()
        // TODO [USB]: Cerrar puerto serie (`port.close()`) y `connection.close()` si están abiertos.
    }

    private fun startReadLoop() {
        if (isReading) return
        isReading = true

        // TODO [USB]: Lanzar bucle en hilo/coroutine de background (Dispatchers.IO)
        // que lea bytes del puerto, acumule hasta '\n', limpie '\r' si viene CRLF,
        // y envíe cada línea no vacía con `onLineReceived(line)`.
    }

    private fun stopReadLoop() {
        isReading = false
        // TODO [USB]: Cancelar el job/hilo de lectura si está activo.
    }
}