package com.capacitor.printer

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.util.Base64
import android.util.Log
import com.getcapacitor.JSArray
import com.getcapacitor.JSObject
import com.capacitor.printer.connection.*
import com.capacitor.printer.escpos.BitmapConverter
import com.capacitor.printer.escpos.EscPosCommands
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

class ThermalPrinterKt(private val context: Context) {

    companion object {
        private const val TAG = "ThermalPrinterKt"
    }

    private val connectionManager = ConnectionManager()
    private val bitmapConverter = BitmapConverter()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var usbDisconnectReceiver: BroadcastReceiver? = null
    private var bluetoothDisconnectReceiver: BroadcastReceiver? = null

    /**
     * Callback interfaces
     */
    interface PrintCallback {
        fun onSuccess()
        fun onError(message: String)
    }

    /**
     * Initialize printer and setup disconnect listeners
     */
    fun initialize() {
        Log.d(TAG, "Initializing ThermalPrinterKt")
        setupUSBDisconnectListener()
        setupBluetoothDisconnectListener()
    }

    /**
     * Clean up resources
     */
    fun destroy() {
        Log.d(TAG, "Destroying ThermalPrinterKt")

        scope.launch {
            connectionManager.removeAllConnections()
        }

        usbDisconnectReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (e: Exception) {
                Log.e(TAG, "Error unregistering USB receiver: ${e.message}")
            }
        }

        bluetoothDisconnectReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (e: Exception) {
                Log.e(TAG, "Error unregistering Bluetooth receiver: ${e.message}")
            }
        }
    }

    // ===== Print Operations =====

    /**
     * Print plain text
     */
    fun printText(printerInfo: JSObject, text: String, callback: PrintCallback) {
        scope.launch {
            try {
                executeWithConnection(printerInfo) { connection ->
                    val data = text.toByteArray(StandardCharsets.UTF_8)
                    connection.send(data)
                }
                callback.onSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "printText failed: ${e.message}")
                callback.onError(e.message ?: "Failed to print text")
            }
        }
    }

    /**
     * Print formatted text with alignment, attributes, and size
     */
    fun printFormattedText(
        printerInfo: JSObject,
        text: String,
        alignment: String?,
        attribute: String?,
        textSize: String?,
        callback: PrintCallback
    ) {
        scope.launch {
            try {
                executeWithConnection(printerInfo) { connection ->
                    val commands = buildFormattedTextCommands(text, alignment, attribute, textSize)
                    connection.send(commands)
                }
                callback.onSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "printFormattedText failed: ${e.message}")
                callback.onError(e.message ?: "Failed to print formatted text")
            }
        }
    }

    /**
     * Print base64 encoded image
     */
    fun printBase64Image(
        printerInfo: JSObject,
        base64Image: String,
        alignment: String?,
        width: Int,
        callback: PrintCallback
    ) {
        scope.launch {
            try {
                executeWithConnection(printerInfo) { connection ->
                    val commands = buildImageCommands(base64Image, alignment, width)
                    connection.send(commands)

                    // Wait for image to complete printing
                    delay(2000)
                }
                callback.onSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "printBase64Image failed: ${e.message}")
                callback.onError(e.message ?: "Failed to print image")
            }
        }
    }

    /**
     * Print barcode
     */
    fun printBarcode(
        printerInfo: JSObject,
        data: String,
        barcodeType: String,
        width: Int,
        height: Int,
        alignment: String?,
        callback: PrintCallback
    ) {
        scope.launch {
            try {
                executeWithConnection(printerInfo) { connection ->
                    val commands = buildBarcodeCommands(data, barcodeType, width, height, alignment)
                    connection.send(commands)

                    // Wait for barcode to complete printing
                    delay(1000)
                }
                callback.onSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "printBarcode failed: ${e.message}")
                callback.onError(e.message ?: "Failed to print barcode")
            }
        }
    }

    /**
     * Print QR code
     */
    fun printQRCode(
        printerInfo: JSObject,
        data: String,
        size: Int,
        alignment: String?,
        errorCorrection: String?,
        callback: PrintCallback
    ) {
        scope.launch {
            try {
                executeWithConnection(printerInfo) { connection ->
                    val commands = buildQRCodeCommands(data, size, alignment, errorCorrection)
                    connection.send(commands)

                    // Wait for QR code to complete printing
                    delay(1500)
                }
                callback.onSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "printQRCode failed: ${e.message}")
                callback.onError(e.message ?: "Failed to print QR code")
            }
        }
    }

    /**
     * Feed paper by specified number of lines
     */
    fun feedLine(printerInfo: JSObject, lines: Int, callback: PrintCallback) {
        scope.launch {
            try {
                executeWithConnection(printerInfo) { connection ->
                    connection.send(EscPosCommands.feedLines(lines))
                }
                callback.onSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "feedLine failed: ${e.message}")
                callback.onError(e.message ?: "Failed to feed line")
            }
        }
    }

    /**
     * Cut paper
     */
    fun cutPaper(printerInfo: JSObject, callback: PrintCallback) {
        scope.launch {
            try {
                executeWithConnection(printerInfo) { connection ->
                    connection.send(EscPosCommands.CUT_PAPER)
                }
                callback.onSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "cutPaper failed: ${e.message}")
                callback.onError(e.message ?: "Failed to cut paper")
            }
        }
    }

    /**
     * Open cash drawer
     */
    fun openCashBox(printerInfo: JSObject, callback: PrintCallback) {
        scope.launch {
            try {
                executeWithConnection(printerInfo) { connection ->
                    connection.send(EscPosCommands.openCashDrawer())

                    // Wait for drawer to open
                    delay(500)
                }
                callback.onSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "openCashBox failed: ${e.message}")
                callback.onError(e.message ?: "Failed to open cash box")
            }
        }
    }

    // ===== Device Discovery =====

    /**
     * Get list of USB devices
     */
    fun getUsbDevices(): JSArray {
        val devices = JSArray()
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager

        usbManager.deviceList.values.forEach { device ->
            try {
                val obj = JSObject().apply {
                    put("id", formatUsbId(device))
                    put("name", device.productName ?: "USB Device")
                    put("type", "usb")
                }
                devices.put(obj)
            } catch (e: Exception) {
                Log.e(TAG, "Error adding USB device: ${e.message}")
            }
        }

        return devices
    }

    /**
     * Get list of paired Bluetooth devices
     */
    @SuppressLint("MissingPermission")
    fun getBluetoothDevices(): JSArray {
        val devices = JSArray()
        val adapter = BluetoothAdapter.getDefaultAdapter()

        if (adapter == null || !adapter.isEnabled) {
            return devices
        }

        try {
            adapter.bondedDevices.forEach { device ->
                try {
                    val obj = JSObject().apply {
                        put("id", device.address)
                        put("name", device.name ?: "Bluetooth Device")
                        put("type", "bluetooth")
                    }
                    devices.put(obj)
                } catch (e: Exception) {
                    Log.e(TAG, "Error adding Bluetooth device: ${e.message}")
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Bluetooth permissions not granted: ${e.message}")
        }

        return devices
    }

    // ===== Helper Methods =====

    /**
     * Execute operation with connection management
     */
    private suspend fun executeWithConnection(
        printerInfo: JSObject,
        operation: suspend (PrinterConnection) -> Unit
    ) {
        val type = printerInfo.getString("type") ?: throw Exception("Printer type not specified")
        val id = printerInfo.getString("id") ?: throw Exception("Printer id not specified")

        val shouldPool = shouldPoolConnection(type)
        val connectionFactory = { createConnection(type, id) }
        val connectionId = getConnectionId(type, id)

        connectionManager.executeWithConnection(
            connectionId,
            shouldPool,
            connectionFactory,
            operation
        )
    }

    /**
     * Create appropriate connection based on type
     */
    private fun createConnection(type: String, id: String): PrinterConnection {
        return when (type.lowercase()) {
            "usb" -> {
                val device = resolveUsbDevice(id)
                UsbPrinterConnection(context, device)
            }
            "bluetooth" -> {
                val device = resolveBluetoothDevice(id)
                BluetoothPrinterConnection(device)
            }
            "network", "wifi", "ethernet" -> {
                // Parse IP address and port from id
                // Format: "192.168.1.100" or "192.168.1.100:9100"
                val parts = id.split(":")
                val ipAddress = parts[0]
                val port = if (parts.size > 1) parts[1].toIntOrNull() ?: 9100 else 9100
                NetworkPrinterConnection(ipAddress, port)
            }
            else -> throw Exception("Unsupported printer type: $type")
        }
    }

    /**
     * Determine if connection should be pooled
     */
    private fun shouldPoolConnection(type: String): Boolean {
        return when (type.lowercase()) {
            "usb", "bluetooth" -> true
            "network", "wifi", "ethernet" -> false
            else -> false
        }
    }

    /**
     * Get unique connection identifier
     */
    private fun getConnectionId(type: String, id: String): String {
        return "${type.lowercase()}_$id"
    }

    /**
     * Resolve USB device from ID
     */
    private fun resolveUsbDevice(deviceId: String): UsbDevice {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager

        // If it's already a device path, find by path
        if (deviceId.startsWith("/dev/")) {
            return usbManager.deviceList.values.firstOrNull { it.deviceName == deviceId }
                ?: throw Exception("USB device not found: $deviceId")
        }

        // Otherwise, treat as VID:PID format
        return usbManager.deviceList.values.firstOrNull { formatUsbId(it) == deviceId }
            ?: throw Exception("USB device not found: $deviceId")
    }

    /**
     * Resolve Bluetooth device from MAC address
     */
    @SuppressLint("MissingPermission")
    private fun resolveBluetoothDevice(address: String): BluetoothDevice {
        val adapter = BluetoothAdapter.getDefaultAdapter()
            ?: throw Exception("Bluetooth adapter not available")

        return try {
            adapter.getRemoteDevice(address)
        } catch (e: Exception) {
            throw Exception("Invalid Bluetooth address: $address")
        }
    }

    /**
     * Format USB device ID as VID:PID
     */
    private fun formatUsbId(device: UsbDevice): String {
        return String.format("%04X:%04X", device.vendorId, device.productId)
    }

    /**
     * Build ESC/POS commands for formatted text
     */
    private fun buildFormattedTextCommands(
        text: String,
        alignment: String?,
        attribute: String?,
        textSize: String?
    ): ByteArray {
        val output = ByteArrayOutputStream()

        // Initialize
        output.write(EscPosCommands.INIT)

        // Set alignment
        alignment?.let {
            val align = when (it.lowercase()) {
                "center" -> EscPosCommands.Alignment.CENTER
                "right" -> EscPosCommands.Alignment.RIGHT
                else -> EscPosCommands.Alignment.LEFT
            }
            output.write(EscPosCommands.setAlignment(align))
        }

        // Set text attributes
        val isBold = attribute?.lowercase()?.contains("bold") == true
        val isUnderline = attribute?.lowercase()?.contains("underline") == true

        if (isBold) output.write(EscPosCommands.setBold(true))
        if (isUnderline) output.write(EscPosCommands.setUnderline(true))

        // Set text size
        textSize?.let {
            val size = when (it.lowercase()) {
                "wide" -> EscPosCommands.TextSize.WIDE
                "tall" -> EscPosCommands.TextSize.TALL
                "large" -> EscPosCommands.TextSize.LARGE
                else -> EscPosCommands.TextSize.NORMAL
            }
            output.write(EscPosCommands.setTextSize(size))
        }

        // Write text
        output.write(text.toByteArray(StandardCharsets.UTF_8))

        // Reset formatting
        if (isBold) output.write(EscPosCommands.setBold(false))
        if (isUnderline) output.write(EscPosCommands.setUnderline(false))
        output.write(EscPosCommands.setTextSize(EscPosCommands.TextSize.NORMAL))
        output.write(EscPosCommands.setAlignment(EscPosCommands.Alignment.LEFT))

        return output.toByteArray()
    }

    /**
     * Build ESC/POS commands for image printing
     */
    private fun buildImageCommands(
        base64Image: String,
        alignment: String?,
        width: Int
    ): ByteArray {
        val output = ByteArrayOutputStream()

        // Initialize
        output.write(EscPosCommands.INIT)

        // Set alignment
        alignment?.let {
            val align = when (it.lowercase()) {
                "center" -> EscPosCommands.Alignment.CENTER
                "right" -> EscPosCommands.Alignment.RIGHT
                else -> EscPosCommands.Alignment.LEFT
            }
            output.write(EscPosCommands.setAlignment(align))
        }

        // Decode base64
        val imageData = if (base64Image.contains(",")) {
            base64Image.split(",", limit = 2)[1]
        } else {
            base64Image
        }
        val imageBytes = Base64.decode(imageData, Base64.DEFAULT)
        val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)

        // Convert to raster format
        val rasterData = bitmapConverter.convertToRaster(bitmap, width)
        val widthBytes = (width + 7) / 8

        // Build raster bitmap command
        output.write(EscPosCommands.printRasterBitmap(widthBytes, bitmap.height, rasterData))

        // Feed lines and cut
        output.write(EscPosCommands.feedLines(3))
        output.write(EscPosCommands.CUT_PAPER)

        // Reset alignment
        output.write(EscPosCommands.setAlignment(EscPosCommands.Alignment.LEFT))

        bitmap.recycle()

        return output.toByteArray()
    }

    /**
     * Build ESC/POS commands for barcode printing
     */
    private fun buildBarcodeCommands(
        data: String,
        barcodeType: String,
        width: Int,
        height: Int,
        alignment: String?
    ): ByteArray {
        val output = ByteArrayOutputStream()

        // Initialize
        output.write(EscPosCommands.INIT)

        // Set alignment
        alignment?.let {
            val align = when (it.lowercase()) {
                "center" -> EscPosCommands.Alignment.CENTER
                "right" -> EscPosCommands.Alignment.RIGHT
                else -> EscPosCommands.Alignment.LEFT
            }
            output.write(EscPosCommands.setAlignment(align))
        }

        // Parse barcode type
        val type = when (barcodeType.uppercase()) {
            "UPC_A", "UPCA" -> EscPosCommands.BarcodeType.UPC_A
            "UPC_E", "UPCE" -> EscPosCommands.BarcodeType.UPC_E
            "EAN13" -> EscPosCommands.BarcodeType.EAN13
            "EAN8" -> EscPosCommands.BarcodeType.EAN8
            "CODE39" -> EscPosCommands.BarcodeType.CODE39
            "CODE93" -> EscPosCommands.BarcodeType.CODE93
            "CODE128" -> EscPosCommands.BarcodeType.CODE128
            "ITF" -> EscPosCommands.BarcodeType.ITF
            "CODABAR" -> EscPosCommands.BarcodeType.CODABAR
            else -> EscPosCommands.BarcodeType.CODE128  // Default to CODE128
        }

        // Print barcode
        output.write(EscPosCommands.printBarcode(data, type, width, height))

        // Feed lines and reset
        output.write(EscPosCommands.feedLines(2))
        output.write(EscPosCommands.setAlignment(EscPosCommands.Alignment.LEFT))

        return output.toByteArray()
    }

    /**
     * Build ESC/POS commands for QR code printing
     */
    private fun buildQRCodeCommands(
        data: String,
        size: Int,
        alignment: String?,
        errorCorrection: String?
    ): ByteArray {
        val output = ByteArrayOutputStream()

        // Initialize
        output.write(EscPosCommands.INIT)

        // Set alignment
        alignment?.let {
            val align = when (it.lowercase()) {
                "center" -> EscPosCommands.Alignment.CENTER
                "right" -> EscPosCommands.Alignment.RIGHT
                else -> EscPosCommands.Alignment.LEFT
            }
            output.write(EscPosCommands.setAlignment(align))
        }

        // Parse error correction level
        val errorLevel = when (errorCorrection?.uppercase()) {
            "L", "LOW" -> EscPosCommands.QRErrorCorrection.LOW
            "M", "MEDIUM" -> EscPosCommands.QRErrorCorrection.MEDIUM
            "Q", "QUARTILE" -> EscPosCommands.QRErrorCorrection.QUARTILE
            "H", "HIGH" -> EscPosCommands.QRErrorCorrection.HIGH
            else -> EscPosCommands.QRErrorCorrection.MEDIUM  // Default
        }

        // Print QR code
        output.write(EscPosCommands.printQRCode(data, size, errorLevel))

        // Feed lines and reset
        output.write(EscPosCommands.feedLines(2))
        output.write(EscPosCommands.setAlignment(EscPosCommands.Alignment.LEFT))

        return output.toByteArray()
    }

    // ===== Disconnect Listeners =====

    private fun setupUSBDisconnectListener() {
        usbDisconnectReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (UsbManager.ACTION_USB_DEVICE_DETACHED == intent.action) {
                    val device = intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE)
                    device?.let {
                        val connectionId = "usb_${formatUsbId(it)}"
                        scope.launch {
                            connectionManager.removeConnection(connectionId)
                            Log.d(TAG, "USB device disconnected: ${it.deviceName}")
                        }
                    }
                }
            }
        }

        val filter = IntentFilter(UsbManager.ACTION_USB_DEVICE_DETACHED)
        context.registerReceiver(usbDisconnectReceiver, filter)
    }

    private fun setupBluetoothDisconnectListener() {
        bluetoothDisconnectReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (BluetoothDevice.ACTION_ACL_DISCONNECTED == intent.action) {
                    val device = intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
                    device?.let {
                        val connectionId = "bluetooth_${it.address}"
                        scope.launch {
                            connectionManager.removeConnection(connectionId)
                            Log.d(TAG, "Bluetooth device disconnected: ${it.address}")
                        }
                    }
                }
            }
        }

        val filter = IntentFilter(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        context.registerReceiver(bluetoothDisconnectReceiver, filter)
    }
}
