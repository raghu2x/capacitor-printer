package com.capacitor.printer.connection

import android.content.Context
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * USB printer connection implementation
 * Uses Android USB Host API for communication
 */
class UsbPrinterConnection(
    private val context: Context,
    private val device: UsbDevice
) : PrinterConnection {

    companion object {
        private const val TAG = "UsbPrinterConnection"
        private const val TRANSFER_TIMEOUT = 5000 // 5 seconds
    }

    private var connection: UsbDeviceConnection? = null
    private var usbInterface: UsbInterface? = null
    private var endpoint: UsbEndpoint? = null

    override suspend fun connect(): Unit = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Connecting to USB device: ${device.deviceName}")

            val manager = context.getSystemService(Context.USB_SERVICE) as UsbManager

            // Open device connection
            connection = manager.openDevice(device)
                ?: throw Exception("Failed to open USB device. Check permissions.")

            // Find printer interface (class 7 = printer)
            usbInterface = findPrinterInterface()
                ?: throw Exception("No printer interface found on device")

            // Claim interface
            if (!connection!!.claimInterface(usbInterface, true)) {
                throw Exception("Failed to claim USB interface")
            }

            // Find bulk OUT endpoint
            endpoint = findBulkOutEndpoint()
                ?: throw Exception("No bulk OUT endpoint found")

            Log.d(TAG, "USB connection established: ${device.deviceName}")
        } catch (e: Exception) {
            disconnect()
            Log.e(TAG, "USB connection failed: ${e.message}")
            throw Exception("Failed to connect to USB printer - ${e.message}")
        }
    }

    override suspend fun disconnect(): Unit = withContext(Dispatchers.IO) {
        try {
            usbInterface?.let { connection?.releaseInterface(it) }
            connection?.close()
            Log.d(TAG, "USB device disconnected: ${device.deviceName}")
        } catch (e: Exception) {
            Log.e(TAG, "Error during USB disconnect: ${e.message}")
        } finally {
            endpoint = null
            usbInterface = null
            connection = null
        }
    }

    override suspend fun send(data: ByteArray): Unit = withContext(Dispatchers.IO) {
        try {
            if (!isConnected()) {
                throw Exception("USB device not connected")
            }

            val bytesTransferred = connection!!.bulkTransfer(
                endpoint,
                data,
                data.size,
                TRANSFER_TIMEOUT
            )

            if (bytesTransferred < 0) {
                throw Exception("USB bulk transfer failed with code: $bytesTransferred")
            }

            Log.d(TAG, "Sent $bytesTransferred bytes via USB")
        } catch (e: Exception) {
            Log.e(TAG, "USB send failed: ${e.message}")
            throw Exception("Failed to send data via USB - ${e.message}")
        }
    }

    override fun isConnected(): Boolean {
        return connection != null && endpoint != null
    }

    override fun getConnectionId(): String {
        return "usb_${device.vendorId}_${device.productId}_${device.deviceName}"
    }

    /**
     * Find printer interface (USB class 7)
     * Falls back to first interface if no printer class found
     */
    private fun findPrinterInterface(): UsbInterface? {
        for (i in 0 until device.interfaceCount) {
            val intf = device.getInterface(i)
            // USB printer class = 7
            if (intf.interfaceClass == 7) {
                return intf
            }
        }
        // Fallback: use first interface if no printer class found
        return if (device.interfaceCount > 0) device.getInterface(0) else null
    }

    /**
     * Find bulk OUT endpoint for data transfer
     */
    private fun findBulkOutEndpoint(): UsbEndpoint? {
        usbInterface?.let { intf ->
            for (i in 0 until intf.endpointCount) {
                val ep = intf.getEndpoint(i)
                if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK &&
                    ep.direction == UsbConstants.USB_DIR_OUT
                ) {
                    return ep
                }
            }
        }
        return null
    }
}
