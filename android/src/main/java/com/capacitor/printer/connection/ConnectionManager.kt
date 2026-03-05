package com.capacitor.printer.connection

import android.util.Log
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages persistent printer connections
 * Implements connection pooling for USB and Bluetooth
 * Network connections are not pooled (reconnect each time)
 */
class ConnectionManager {

    companion object {
        private const val TAG = "ConnectionManager"
    }

    private val connections = ConcurrentHashMap<String, PrinterConnection>()

    /**
     * Get or create a connection
     * @param connectionId Unique identifier for the connection
     * @param connectionFactory Lambda to create connection if not exists
     * @param shouldPool Whether to pool this connection type
     */
    suspend fun getConnection(
        connectionId: String,
        shouldPool: Boolean,
        connectionFactory: () -> PrinterConnection
    ): PrinterConnection {
        // Check if pooled connection exists and is valid
        if (shouldPool) {
            connections[connectionId]?.let { existing ->
                if (existing.isConnected()) {
                    Log.d(TAG, "Reusing existing connection: $connectionId")
                    return existing
                } else {
                    // Remove stale connection
                    Log.d(TAG, "Removing stale connection: $connectionId")
                    connections.remove(connectionId)
                    try {
                        existing.disconnect()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error disconnecting stale connection: ${e.message}")
                    }
                }
            }
        }

        // Create new connection
        Log.d(TAG, "Creating new connection: $connectionId")
        val connection = connectionFactory()
        connection.connect()

        // Store if pooling is enabled
        if (shouldPool) {
            connections[connectionId] = connection
            Log.d(TAG, "Stored connection in pool: $connectionId")
        }

        return connection
    }

    /**
     * Execute operation with connection management
     * Handles connection lifecycle and pooling
     */
    suspend fun <T> executeWithConnection(
        connectionId: String,
        shouldPool: Boolean,
        connectionFactory: () -> PrinterConnection,
        operation: suspend (PrinterConnection) -> T
    ): T {
        val connection = getConnection(connectionId, shouldPool, connectionFactory)

        return try {
            operation(connection)
        } catch (e: Exception) {
            // On error, remove from pool and disconnect
            if (shouldPool) {
                connections.remove(connectionId)
                try {
                    connection.disconnect()
                } catch (disconnectError: Exception) {
                    Log.e(TAG, "Error disconnecting after failure: ${disconnectError.message}")
                }
            }
            throw e
        } finally {
            // Close non-pooled connections
            if (!shouldPool) {
                try {
                    connection.disconnect()
                } catch (e: Exception) {
                    Log.e(TAG, "Error disconnecting non-pooled connection: ${e.message}")
                }
            }
        }
    }

    /**
     * Remove and disconnect a specific connection
     */
    suspend fun removeConnection(connectionId: String) {
        connections.remove(connectionId)?.let { connection ->
            try {
                connection.disconnect()
                Log.d(TAG, "Removed connection: $connectionId")
            } catch (e: Exception) {
                Log.e(TAG, "Error removing connection: ${e.message}")
            }
        }
    }

    /**
     * Remove and disconnect all connections
     */
    suspend fun removeAllConnections() {
        Log.d(TAG, "Removing all connections (${connections.size})")
        connections.keys.forEach { key ->
            removeConnection(key)
        }
        connections.clear()
    }

    /**
     * Get count of active connections
     */
    fun getConnectionCount(): Int = connections.size

    /**
     * Check if a connection exists in the pool
     */
    fun hasConnection(connectionId: String): Boolean {
        return connections.containsKey(connectionId) &&
               connections[connectionId]?.isConnected() == true
    }
}
