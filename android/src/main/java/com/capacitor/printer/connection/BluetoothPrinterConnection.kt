package com.capacitor.printer.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.util.UUID

/**
 * Bluetooth printer connection implementation
 * Uses Bluetooth Classic SPP (Serial Port Profile)
 */
class BluetoothPrinterConnection(
    private val device: BluetoothDevice
) : PrinterConnection {

    companion object {
        private const val TAG = "BluetoothPrinterConn"
        // Standard SPP UUID
        private val SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private var socket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null

    @SuppressLint("MissingPermission")
    override suspend fun connect(): Unit = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Connecting to Bluetooth device: ${device.address}")

            // Cancel discovery to improve connection speed
            BluetoothAdapter.getDefaultAdapter()?.cancelDiscovery()

            // Create RFCOMM socket
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)

            // Connect (blocking call)
            socket?.connect()

            // Get output stream
            outputStream = socket?.outputStream

            Log.d(TAG, "Bluetooth connected: ${device.address}")
        } catch (e: Exception) {
            Log.e(TAG, "Standard connection failed, trying fallback method: ${e.message}")

            // Fallback: use reflection to create insecure RFCOMM socket
            // Some devices require this method
            try {
                socket = createFallbackSocket()
                socket?.connect()
                outputStream = socket?.outputStream
                Log.d(TAG, "Bluetooth connected via fallback: ${device.address}")
            } catch (fallbackException: Exception) {
                disconnect()
                Log.e(TAG, "Bluetooth connection failed: ${fallbackException.message}")
                throw Exception("Failed to connect to Bluetooth printer at ${device.address} - ${fallbackException.message}")
            }
        }
    }

    override suspend fun disconnect(): Unit = withContext(Dispatchers.IO) {
        try {
            outputStream?.close()
            socket?.close()
            Log.d(TAG, "Bluetooth disconnected: ${device.address}")
        } catch (e: Exception) {
            Log.e(TAG, "Error during Bluetooth disconnect: ${e.message}")
        } finally {
            outputStream = null
            socket = null
        }
    }

    override suspend fun send(data: ByteArray): Unit = withContext(Dispatchers.IO) {
        try {
            if (!isConnected()) {
                throw Exception("Bluetooth not connected")
            }

            outputStream?.write(data)
            outputStream?.flush()

            Log.d(TAG, "Sent ${data.size} bytes via Bluetooth")
        } catch (e: Exception) {
            Log.e(TAG, "Bluetooth send failed: ${e.message}")
            throw Exception("Failed to send data via Bluetooth - ${e.message}")
        }
    }

    override fun isConnected(): Boolean {
        return socket?.isConnected == true
    }

    override fun getConnectionId(): String {
        return "bluetooth_${device.address}"
    }

    /**
     * Fallback socket creation using reflection
     * Some Bluetooth devices require insecure connection
     */
    @SuppressLint("MissingPermission")
    private fun createFallbackSocket(): BluetoothSocket? {
        return try {
            val method = device.javaClass.getMethod(
                "createInsecureRfcommSocketToServiceRecord",
                UUID::class.java
            )
            method.invoke(device, SPP_UUID) as BluetoothSocket
        } catch (e: Exception) {
            Log.e(TAG, "Fallback socket creation failed: ${e.message}")
            null
        }
    }
}
