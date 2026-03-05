package com.capacitor.printer.connection

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Network printer connection implementation
 * Connects to printers via TCP/IP (typically port 9100)
 */
class NetworkPrinterConnection(
    private val ipAddress: String,
    private val port: Int = 9100
) : PrinterConnection {

    companion object {
        private const val TAG = "NetworkPrinterConn"
        private const val SOCKET_TIMEOUT = 5000 // 5 seconds
        private const val CONNECTION_TIMEOUT = 10000 // 10 seconds
    }

    private var socket: Socket? = null
    private var outputStream: OutputStream? = null

    override suspend fun connect(): Unit = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Attempting to connect to $ipAddress:$port")
            Log.d(TAG, "Socket timeout: ${SOCKET_TIMEOUT}ms, Connection timeout: ${CONNECTION_TIMEOUT}ms")

            // Create unconnected socket
            socket = Socket()

            // Set socket options before connecting
            socket?.apply {
                soTimeout = SOCKET_TIMEOUT
                tcpNoDelay = true // Disable Nagle's algorithm for better performance
                keepAlive = true
                reuseAddress = true
            }

            // Create address and connect
            val address = InetSocketAddress(ipAddress, port)
            Log.d(TAG, "Resolved address: ${address.address?.hostAddress}:${address.port}")

            socket?.connect(address, CONNECTION_TIMEOUT)

            if (socket?.isConnected == true) {
                outputStream = socket?.getOutputStream()
                Log.d(TAG, "Successfully connected to $ipAddress:$port")
                Log.d(TAG, "Local address: ${socket?.localAddress}, Local port: ${socket?.localPort}")
                Log.d(TAG, "Remote address: ${socket?.inetAddress}, Remote port: ${socket?.port}")
            } else {
                throw Exception("Socket connection failed")
            }
        } catch (e: Exception) {
            disconnect()
            Log.e(TAG, "Connection failed to $ipAddress:$port")
            Log.e(TAG, "Error type: ${e.javaClass.simpleName}")
            Log.e(TAG, "Error message: ${e.message}")
            e.printStackTrace()
            throw Exception("Failed to connect to network printer at $ipAddress:$port - ${e.message}")
        }
    }

    override suspend fun disconnect(): Unit = withContext(Dispatchers.IO) {
        try {
            outputStream?.close()
            socket?.close()
            Log.d(TAG, "Disconnected from $ipAddress:$port")
        } catch (e: Exception) {
            Log.e(TAG, "Error during disconnect: ${e.message}")
        } finally {
            outputStream = null
            socket = null
        }
    }

    override suspend fun send(data: ByteArray): Unit = withContext(Dispatchers.IO) {
        try {
            if (!isConnected()) {
                throw Exception("Not connected to printer")
            }

            outputStream?.write(data)
            outputStream?.flush()

            Log.d(TAG, "Sent ${data.size} bytes to $ipAddress:$port")
        } catch (e: Exception) {
            Log.e(TAG, "Send failed: ${e.message}")
            throw Exception("Failed to send data to network printer - ${e.message}")
        }
    }

    override fun isConnected(): Boolean {
        return socket?.isConnected == true && socket?.isClosed == false
    }

    override fun getConnectionId(): String {
        return "network_${ipAddress}_${port}"
    }
}
