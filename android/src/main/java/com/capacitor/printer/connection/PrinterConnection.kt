package com.capacitor.printer.connection

/**
 * Interface for printer connection implementations
 * Supports USB, Bluetooth, and Network connections
 */
interface PrinterConnection {
    /**
     * Establish connection to the printer
     * @throws Exception if connection fails
     */
    suspend fun connect()

    /**
     * Close the connection to the printer
     */
    suspend fun disconnect()

    /**
     * Send raw data to the printer
     * @param data Byte array to send (typically ESC/POS commands)
     * @throws Exception if send fails
     */
    suspend fun send(data: ByteArray)

    /**
     * Check if connection is currently active
     * @return true if connected, false otherwise
     */
    fun isConnected(): Boolean

    /**
     * Get unique identifier for this connection
     * Used for connection pooling
     */
    fun getConnectionId(): String
}
