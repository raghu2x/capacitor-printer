package com.capacitor.printer.escpos

import java.io.ByteArrayOutputStream

/**
 * ESC/POS command constants and builders
 * Based on ESC/POS standard protocol (EPSON, Star, Citizen compatible)
 */
object EscPosCommands {
    // ===== Control Commands =====

    /** ESC @ - Initialize printer */
    val INIT = byteArrayOf(0x1B, 0x40)

    /** LF - Line feed */
    val LF = byteArrayOf(0x0A)

    /** CR - Carriage return */
    val CR = byteArrayOf(0x0D)

    /** ESC d n - Feed n lines */
    fun feedLines(lines: Int): ByteArray {
        return byteArrayOf(0x1B, 0x64, lines.toByte())
    }

    // ===== Text Alignment =====

    /** ESC a n - Set alignment */
    fun setAlignment(alignment: Alignment): ByteArray {
        return byteArrayOf(0x1B, 0x61, alignment.value.toByte())
    }

    enum class Alignment(val value: Int) {
        LEFT(0),
        CENTER(1),
        RIGHT(2)
    }

    // ===== Text Formatting =====

    /** ESC E n - Bold on/off */
    fun setBold(enabled: Boolean): ByteArray {
        return byteArrayOf(0x1B, 0x45, if (enabled) 1 else 0)
    }

    /** ESC - n - Underline on/off */
    fun setUnderline(enabled: Boolean): ByteArray {
        return byteArrayOf(0x1B, 0x2D, if (enabled) 1 else 0)
    }

    /** GS ! n - Set text size (width and height) */
    fun setTextSize(size: TextSize): ByteArray {
        return byteArrayOf(0x1D, 0x21, size.value.toByte())
    }

    enum class TextSize(val value: Int) {
        NORMAL(0x00),           // 1x width, 1x height
        WIDE(0x10),             // 2x width, 1x height
        TALL(0x01),             // 1x width, 2x height
        LARGE(0x11)             // 2x width, 2x height
    }

    // ===== Paper Control =====

    /** GS V m - Cut paper (partial cut) */
    val CUT_PAPER = byteArrayOf(0x1D, 0x56, 0x01)

    /** GS V m - Full cut (if supported) */
    val CUT_PAPER_FULL = byteArrayOf(0x1D, 0x56, 0x00)

    // ===== Cash Drawer =====

    /** ESC p m t1 t2 - Generate pulse on pin 2 (cash drawer) */
    fun openCashDrawer(pin: Int = 0): ByteArray {
        // pin: 0 = pin 2, 1 = pin 5
        // t1: ON time (50ms units)
        // t2: OFF time (50ms units)
        return byteArrayOf(
            0x1B, 0x70,
            pin.toByte(),
            0x32.toByte(),  // 100ms on time
            0x32.toByte()   // 100ms off time
        )
    }

    // ===== Image Printing =====

    /**
     * GS v 0 - Print raster bitmap
     * @param width Width in bytes (each byte = 8 pixels)
     * @param height Height in dots
     * @param data Bitmap data (1 bit per pixel, packed into bytes)
     */
    fun printRasterBitmap(width: Int, height: Int, data: ByteArray): ByteArray {
        val widthL = (width and 0xFF).toByte()
        val widthH = ((width shr 8) and 0xFF).toByte()
        val heightL = (height and 0xFF).toByte()
        val heightH = ((height shr 8) and 0xFF).toByte()

        val command = ByteArray(8 + data.size)
        command[0] = 0x1D  // GS
        command[1] = 0x76  // v
        command[2] = 0x30  // 0 (normal mode)
        command[3] = 0x00  // m (mode)
        command[4] = widthL
        command[5] = widthH
        command[6] = heightL
        command[7] = heightH
        System.arraycopy(data, 0, command, 8, data.size)

        return command
    }

    // ===== Character Set =====

    /** ESC t n - Select character code table */
    fun setCharacterCodeTable(codeTable: Int = 0): ByteArray {
        // 0 = PC437 (USA), 1 = Katakana, 16 = WPC1252, etc.
        return byteArrayOf(0x1B, 0x74, codeTable.toByte())
    }

    /** Set UTF-8 encoding (for international characters) */
    fun setInternationalCharset(): ByteArray {
        return byteArrayOf(0x1B, 0x74, 0x10) // WPC1252
    }

    // ===== Barcode Printing =====

    /**
     * GS k m n d1...dn - Print 1D barcode
     * Supports: CODE39, CODE93, CODE128, EAN8, EAN13, UPC_A, UPC_E, ITF, CODABAR
     * Uses Function Type B (length-prefixed) for better compatibility
     */
    fun printBarcode(
        data: String,
        type: BarcodeType,
        width: Int = 3,          // Width: 2-6 (thin-thick ratio)
        height: Int = 162,       // Height: 1-255 dots
        hriPosition: HRIPosition = HRIPosition.BELOW  // HRI text position
    ): ByteArray {
        val output = ByteArrayOutputStream()

        // Set barcode width (GS w n)
        output.write(byteArrayOf(0x1D, 0x77, width.coerceIn(2, 6).toByte()))

        // Set barcode height (GS h n)
        output.write(byteArrayOf(0x1D, 0x68, height.coerceIn(1, 255).toByte()))

        // Set HRI character position (GS H n)
        output.write(byteArrayOf(0x1D, 0x48, hriPosition.value.toByte()))

        // Print barcode using Function Type B: GS k m n d1...dn
        // Function B is more widely supported than Function A
        val dataBytes = data.toByteArray(Charsets.US_ASCII)
        output.write(0x1D)  // GS
        output.write(0x6B)  // k
        output.write(type.valueFunctionB)  // m (barcode type for Function B)
        output.write(dataBytes.size)  // n (data length)
        output.write(dataBytes, 0, dataBytes.size)  // data

        return output.toByteArray()
    }

    /**
     * Barcode types supported by ESC/POS
     * Each type has two values:
     * - value: for Function Type A (NUL-terminated)
     * - valueFunctionB: for Function Type B (length-prefixed)
     */
    enum class BarcodeType(val value: Int, val valueFunctionB: Int) {
        UPC_A(0, 65),       // UPC-A: 11-12 digits
        UPC_E(1, 66),       // UPC-E: 6-8 digits
        EAN13(2, 67),       // EAN13: 12-13 digits
        EAN8(3, 68),        // EAN8: 7-8 digits
        CODE39(4, 69),      // CODE39: variable length
        ITF(5, 70),         // ITF (Interleaved 2 of 5): variable, even number of digits
        CODABAR(6, 71),     // CODABAR: variable length
        CODE93(7, 72),      // CODE93: variable length
        CODE128(8, 73)      // CODE128: variable length (most versatile)
    }

    /**
     * HRI (Human Readable Interpretation) text position
     */
    enum class HRIPosition(val value: Int) {
        NONE(0),        // No HRI text
        ABOVE(1),       // Above barcode
        BELOW(2),       // Below barcode
        BOTH(3)         // Both above and below
    }

    // ===== QR Code Printing =====

    /**
     * Print QR Code using ESC/POS QR code model 2
     * @param data QR code data (max ~7000 characters depending on error correction)
     * @param size Module size: 1-16 (larger = bigger QR code)
     * @param errorCorrection Error correction level
     */
    fun printQRCode(
        data: String,
        size: Int = 8,
        errorCorrection: QRErrorCorrection = QRErrorCorrection.MEDIUM
    ): ByteArray {
        val output = ByteArrayOutputStream()

        // Select QR code model (GS ( k pL pH cn fn n1 n2)
        // Model 2 is the standard QR code
        output.write(byteArrayOf(0x1D, 0x28, 0x6B, 0x04, 0x00, 0x31, 0x41, 0x32, 0x00))

        // Set module size (GS ( k pL pH cn fn n)
        val moduleSize = size.coerceIn(1, 16).toByte()
        output.write(byteArrayOf(0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x43, moduleSize))

        // Set error correction level (GS ( k pL pH cn fn n)
        output.write(byteArrayOf(0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x45, errorCorrection.value.toByte()))

        // Store QR code data (GS ( k pL pH cn fn m d1...dk)
        val dataBytes = data.toByteArray(Charsets.UTF_8)
        val dataLength = dataBytes.size + 3  // +3 for cn, fn, m
        val pL = (dataLength and 0xFF).toByte()
        val pH = ((dataLength shr 8) and 0xFF).toByte()

        output.write(0x1D)  // GS
        output.write(0x28)  // (
        output.write(0x6B)  // k
        output.write(pL.toInt() and 0xFF)    // pL (data length low byte)
        output.write(pH.toInt() and 0xFF)    // pH (data length high byte)
        output.write(0x31)  // cn (function code)
        output.write(0x50)  // fn (store data)
        output.write(0x30)  // m (store to symbol storage area)
        output.write(dataBytes, 0, dataBytes.size)  // QR data

        // Print QR code (GS ( k pL pH cn fn m)
        output.write(byteArrayOf(0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x51, 0x30))

        return output.toByteArray()
    }

    /**
     * QR Code error correction levels
     * Higher levels = more error tolerance but larger code
     */
    enum class QRErrorCorrection(val value: Int) {
        LOW(48),        // L: ~7% error recovery
        MEDIUM(49),     // M: ~15% error recovery (default)
        QUARTILE(50),   // Q: ~25% error recovery
        HIGH(51)        // H: ~30% error recovery
    }
}
