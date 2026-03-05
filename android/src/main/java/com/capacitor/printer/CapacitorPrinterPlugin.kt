package com.capacitor.printer

import com.getcapacitor.JSArray
import com.getcapacitor.JSObject
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import com.getcapacitor.annotation.Permission
import com.getcapacitor.annotation.PermissionCallback
import com.capacitor.printer.utils.PermissionHelper

@CapacitorPlugin(
    name = "CapacitorPrinter",
    permissions = [
        // Legacy Bluetooth (Android 11 and below)
        Permission(
            strings = [android.Manifest.permission.BLUETOOTH, android.Manifest.permission.BLUETOOTH_ADMIN],
            alias = "bluetooth_legacy"
        ),
        // New Bluetooth (Android 12+)
        Permission(
            strings = [
                android.Manifest.permission.BLUETOOTH_CONNECT,
                android.Manifest.permission.BLUETOOTH_SCAN,
                android.Manifest.permission.BLUETOOTH_ADVERTISE
            ],
            alias = "bluetooth"
        )
    ]
)
class CapacitorPrinterPlugin : Plugin() {
    private lateinit var implementation: ThermalPrinterKt

    override fun load() {
        implementation = ThermalPrinterKt(context)
        implementation.initialize()
    }

    override fun handleOnDestroy() {
        implementation.destroy()
    }

    @PluginMethod
    fun printText(call: PluginCall) {
        val printer = call.getObject("printer")
        val text = call.getString("text")

        if (printer == null || text == null) {
            call.reject("Missing required parameters: printer, text")
            return
        }

        implementation.printText(printer, text, object : ThermalPrinterKt.PrintCallback {
            override fun onSuccess() {
                call.resolve()
            }

            override fun onError(message: String) {
                call.reject(message)
            }
        })
    }

    @PluginMethod
    fun printFormattedText(call: PluginCall) {
        val printer = call.getObject("printer")
        val text = call.getString("text")
        val alignment = call.getString("alignment") ?: "left"
        val attribute = call.getString("attribute") ?: "normal"
        val textSize = call.getString("textSize") ?: "normal"

        if (printer == null || text == null) {
            call.reject("Missing required parameters: printer, text")
            return
        }

        implementation.printFormattedText(
            printer,
            text,
            alignment,
            attribute,
            textSize,
            object : ThermalPrinterKt.PrintCallback {
                override fun onSuccess() {
                    call.resolve()
                }

                override fun onError(message: String) {
                    call.reject(message)
                }
            }
        )
    }

    @PluginMethod
    fun printBase64Image(call: PluginCall) {
        val printer = call.getObject("printer")
        val base64Image = call.getString("base64Image")
        val alignment = call.getString("alignment") ?: "center"
        val width = call.getInt("width") ?: 384

        if (printer == null || base64Image == null) {
            call.reject("Missing required parameters: printer, base64Image")
            return
        }

        implementation.printBase64Image(
            printer,
            base64Image,
            alignment,
            width,
            object : ThermalPrinterKt.PrintCallback {
                override fun onSuccess() {
                    call.resolve()
                }

                override fun onError(message: String) {
                    call.reject(message)
                }
            }
        )
    }

    @PluginMethod
    fun printBarcode(call: PluginCall) {
        val printer = call.getObject("printer")
        val data = call.getString("data")
        val barcodeType = call.getString("barcodeType") ?: "CODE128"
        val alignment = call.getString("alignment") ?: "center"
        val width = call.getInt("width") ?: 3
        val height = call.getInt("height") ?: 162

        if (printer == null || data == null) {
            call.reject("Missing required parameters: printer, data")
            return
        }

        implementation.printBarcode(
            printer,
            data,
            barcodeType,
            width,
            height,
            alignment,
            object : ThermalPrinterKt.PrintCallback {
                override fun onSuccess() {
                    call.resolve()
                }

                override fun onError(message: String) {
                    call.reject(message)
                }
            }
        )
    }

    @PluginMethod
    fun printQRCode(call: PluginCall) {
        val printer = call.getObject("printer")
        val data = call.getString("data")
        val size = call.getInt("size") ?: 8
        val alignment = call.getString("alignment") ?: "center"
        val errorCorrection = call.getString("errorCorrection") ?: "M"

        if (printer == null || data == null) {
            call.reject("Missing required parameters: printer, data")
            return
        }

        implementation.printQRCode(
            printer,
            data,
            size,
            alignment,
            errorCorrection,
            object : ThermalPrinterKt.PrintCallback {
                override fun onSuccess() {
                    call.resolve()
                }

                override fun onError(message: String) {
                    call.reject(message)
                }
            }
        )
    }

    @PluginMethod
    fun feedLine(call: PluginCall) {
        val printer = call.getObject("printer")
        val lines = call.getInt("lines") ?: 1

        if (printer == null) {
            call.reject("Missing required parameter: printer")
            return
        }

        implementation.feedLine(printer, lines, object : ThermalPrinterKt.PrintCallback {
            override fun onSuccess() {
                call.resolve()
            }

            override fun onError(message: String) {
                call.reject(message)
            }
        })
    }

    @PluginMethod
    fun cutPaper(call: PluginCall) {
        val printer = call.getObject("printer")

        if (printer == null) {
            call.reject("Missing required parameter: printer")
            return
        }

        implementation.cutPaper(printer, object : ThermalPrinterKt.PrintCallback {
            override fun onSuccess() {
                call.resolve()
            }

            override fun onError(message: String) {
                call.reject(message)
            }
        })
    }

    @PluginMethod
    fun openCashBox(call: PluginCall) {
        val printer = call.getObject("printer")

        if (printer == null) {
            call.reject("Missing required parameter: printer")
            return
        }

        implementation.openCashBox(printer, object : ThermalPrinterKt.PrintCallback {
            override fun onSuccess() {
                call.resolve()
            }

            override fun onError(message: String) {
                call.reject(message)
            }
        })
    }

    @PluginMethod
    fun printBatch(call: PluginCall) {
        val printer = call.getObject("printer")
        val items = call.getArray("items")

        if (printer == null || items == null) {
            call.reject("Missing required parameters: printer, items")
            return
        }

        executeBatchItem(printer, items, 0, call)
    }

    private fun executeBatchItem(printer: JSObject, items: JSArray, index: Int, call: PluginCall) {
        if (index >= items.length()) {
            call.resolve()
            return
        }

        try {
            val item = items.getJSONObject(index)
            val type = item.getString("type")

            val batchCallback = object : ThermalPrinterKt.PrintCallback {
                override fun onSuccess() {
                    executeBatchItem(printer, items, index + 1, call)
                }

                override fun onError(message: String) {
                    call.reject("Batch item $index failed: $message")
                }
            }

            when (type) {
                "text" -> {
                    val text = item.optString("text", "")
                    implementation.printText(printer, text, batchCallback)
                }
                "formattedText" -> {
                    val text = item.optString("text", "")
                    val alignment = item.optString("alignment", "left")
                    val attribute = item.optString("attribute", "normal")
                    val textSize = item.optString("textSize", "normal")
                    implementation.printFormattedText(
                        printer,
                        text,
                        alignment,
                        attribute,
                        textSize,
                        batchCallback
                    )
                }
                "image" -> {
                    val base64Image = item.optString("base64Image", "")
                    val alignment = item.optString("alignment", "center")
                    val width = item.optInt("width", 384)
                    implementation.printBase64Image(
                        printer,
                        base64Image,
                        alignment,
                        width,
                        batchCallback
                    )
                }
                "barcode" -> {
                    val data = item.optString("data", "")
                    val barcodeType = item.optString("barcodeType", "CODE128")
                    val alignment = item.optString("alignment", "center")
                    val width = item.optInt("width", 3)
                    val height = item.optInt("height", 162)
                    implementation.printBarcode(
                        printer,
                        data,
                        barcodeType,
                        width,
                        height,
                        alignment,
                        batchCallback
                    )
                }
                "qrcode" -> {
                    val data = item.optString("data", "")
                    val size = item.optInt("size", 8)
                    val alignment = item.optString("alignment", "center")
                    val errorCorrection = item.optString("errorCorrection", "M")
                    implementation.printQRCode(
                        printer,
                        data,
                        size,
                        alignment,
                        errorCorrection,
                        batchCallback
                    )
                }
                "feedLine" -> {
                    val lines = item.optInt("lines", 1)
                    implementation.feedLine(printer, lines, batchCallback)
                }
                "cutPaper" -> {
                    implementation.cutPaper(printer, batchCallback)
                }
                else -> {
                    call.reject("Unknown batch item type: $type")
                }
            }
        } catch (e: Exception) {
            call.reject("Error processing batch item $index: ${e.message}")
        }
    }

    @PluginMethod
    fun getUsbDevices(call: PluginCall) {
        val devices = implementation.getUsbDevices()
        val result = JSObject()
        result.put("devices", devices as Any)
        call.resolve(result)
    }

    @PluginMethod
    fun getBluetoothDevices(call: PluginCall) {
        // Check Bluetooth permissions
        if (!PermissionHelper.hasBluetoothPermissions(context)) {
            // Request permissions
            val missingPermissions = PermissionHelper.getMissingBluetoothPermissions(context)
            val explanation = PermissionHelper.getPermissionExplanation(missingPermissions)

            requestPermissionForAlias("bluetooth", call, "bluetoothPermissionsCallback")
            return
        }

        val devices = implementation.getBluetoothDevices()
        val result = JSObject()
        result.put("devices", devices as Any)
        call.resolve(result)
    }

    @PermissionCallback
    private fun bluetoothPermissionsCallback(call: PluginCall) {
        if (!PermissionHelper.hasBluetoothPermissions(context)) {
            call.reject("Bluetooth permissions not granted. Please enable Bluetooth permissions in app settings to discover printers.")
            return
        }

        // Permissions granted, proceed with getting devices
        val devices = implementation.getBluetoothDevices()
        val result = JSObject()
        result.put("devices", devices as Any)
        call.resolve(result)
    }

    @PluginMethod
    fun getPrinters(call: PluginCall) {
        // Check Bluetooth permissions
        if (!PermissionHelper.hasBluetoothPermissions(context)) {
            requestPermissionForAlias("bluetooth", call, "getAllPrintersCallback")
            return
        }

        getAllPrintersInternal(call)
    }

    @PermissionCallback
    private fun getAllPrintersCallback(call: PluginCall) {
        getAllPrintersInternal(call)
    }

    private fun getAllPrintersInternal(call: PluginCall) {
        val allDevices = JSArray()

        val usbDevices = implementation.getUsbDevices()
        for (i in 0 until usbDevices.length()) {
            try {
                allDevices.put(usbDevices.get(i))
            } catch (ignored: Exception) {
            }
        }

        // Only get Bluetooth devices if we have permission
        if (PermissionHelper.hasBluetoothPermissions(context)) {
            val bluetoothDevices = implementation.getBluetoothDevices()
            for (i in 0 until bluetoothDevices.length()) {
                try {
                    allDevices.put(bluetoothDevices.get(i))
                } catch (ignored: Exception) {
                }
            }
        }

        val result = JSObject()
        result.put("devices", allDevices as Any)
        call.resolve(result)
    }

}
