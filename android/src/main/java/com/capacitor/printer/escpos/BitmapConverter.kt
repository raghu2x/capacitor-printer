package com.capacitor.printer.escpos

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import kotlin.math.min

/**
 * Converts Android Bitmap to ESC/POS compatible raster format
 * Applies Floyd-Steinberg dithering for better print quality
 */
class BitmapConverter {

    companion object {
        private const val TAG = "BitmapConverter"
        private const val DEFAULT_PRINTER_WIDTH_PX = 384 // 58mm printer at 203dpi
        private const val MAX_PRINTER_WIDTH_PX = 576 // 80mm printer at 203dpi
    }

    /**
     * Convert bitmap to ESC/POS raster format
     * @param bitmap Source bitmap
     * @param maxWidth Maximum width in pixels (default 384 for 58mm printers)
     * @return Byte array containing raster image data
     */
    fun convertToRaster(bitmap: Bitmap, maxWidth: Int = DEFAULT_PRINTER_WIDTH_PX): ByteArray {
        Log.d(TAG, "Converting bitmap ${bitmap.width}x${bitmap.height} to raster, maxWidth=$maxWidth")

        // Step 1: Resize if necessary
        val resized = resizeBitmap(bitmap, maxWidth)
        Log.d(TAG, "Resized to ${resized.width}x${resized.height}")

        // Step 2: Convert to grayscale and apply dithering
        val monochrome = applyFloydSteinbergDithering(resized)
        Log.d(TAG, "Dithering complete")

        // Step 3: Pack pixels into bytes (8 pixels per byte)
        val rasterData = packPixelsToBytes(monochrome)
        Log.d(TAG, "Packed ${rasterData.size} bytes of raster data")

        // Recycle temporary bitmaps
        if (resized != bitmap) {
            resized.recycle()
        }

        return rasterData
    }

    /**
     * Resize bitmap to fit printer width while maintaining aspect ratio
     */
    private fun resizeBitmap(bitmap: Bitmap, maxWidth: Int): Bitmap {
        if (bitmap.width <= maxWidth) {
            return bitmap
        }

        val aspectRatio = bitmap.height.toFloat() / bitmap.width.toFloat()
        val newWidth = min(bitmap.width, maxWidth)
        val newHeight = (newWidth * aspectRatio).toInt()

        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, false)
    }

    /**
     * Apply Floyd-Steinberg dithering algorithm
     * Converts grayscale image to monochrome (black & white)
     */
    private fun applyFloydSteinbergDithering(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        // Create mutable copy
        val result = bitmap.copy(Bitmap.Config.ARGB_8888, true)

        // Create grayscale array
        val grayscale = Array(height) { IntArray(width) }

        // Convert to grayscale
        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = bitmap.getPixel(x, y)
                val gray = toGrayscale(pixel)
                grayscale[y][x] = gray
            }
        }

        // Apply Floyd-Steinberg dithering
        for (y in 0 until height) {
            for (x in 0 until width) {
                val oldPixel = grayscale[y][x]
                val newPixel = if (oldPixel < 128) 0 else 255
                grayscale[y][x] = newPixel

                val error = oldPixel - newPixel

                // Distribute error to neighboring pixels
                if (x + 1 < width) {
                    grayscale[y][x + 1] = clamp(grayscale[y][x + 1] + (error * 7 / 16))
                }
                if (y + 1 < height) {
                    if (x > 0) {
                        grayscale[y + 1][x - 1] = clamp(grayscale[y + 1][x - 1] + (error * 3 / 16))
                    }
                    grayscale[y + 1][x] = clamp(grayscale[y + 1][x] + (error * 5 / 16))
                    if (x + 1 < width) {
                        grayscale[y + 1][x + 1] = clamp(grayscale[y + 1][x + 1] + (error * 1 / 16))
                    }
                }
            }
        }

        // Convert back to bitmap
        for (y in 0 until height) {
            for (x in 0 until width) {
                val value = grayscale[y][x]
                val color = if (value < 128) Color.BLACK else Color.WHITE
                result.setPixel(x, y, color)
            }
        }

        return result
    }

    /**
     * Pack monochrome pixels into bytes (8 pixels = 1 byte)
     * Black pixel = 1, White pixel = 0
     */
    private fun packPixelsToBytes(bitmap: Bitmap): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val bytesPerLine = (width + 7) / 8 // Round up to nearest byte

        val data = ByteArray(bytesPerLine * height)
        var byteIndex = 0

        for (y in 0 until height) {
            var x = 0
            while (x < width) {
                var byte = 0

                // Pack 8 pixels into one byte
                for (bit in 7 downTo 0) {
                    if (x < width) {
                        val pixel = bitmap.getPixel(x, y)
                        // Black pixel = 1 bit
                        if (isBlack(pixel)) {
                            byte = byte or (1 shl bit)
                        }
                    }
                    x++
                }

                data[byteIndex++] = byte.toByte()
            }
        }

        return data
    }

    /**
     * Convert RGB pixel to grayscale using standard luminosity formula
     */
    private fun toGrayscale(pixel: Int): Int {
        val r = Color.red(pixel)
        val g = Color.green(pixel)
        val b = Color.blue(pixel)
        // Standard luminosity formula
        return (0.299 * r + 0.587 * g + 0.114 * b).toInt()
    }

    /**
     * Check if pixel is black (or close to black)
     */
    private fun isBlack(pixel: Int): Boolean {
        return toGrayscale(pixel) < 128
    }

    /**
     * Clamp value to 0-255 range
     */
    private fun clamp(value: Int): Int {
        return when {
            value < 0 -> 0
            value > 255 -> 255
            else -> value
        }
    }

    /**
     * Get recommended printer width based on paper size
     */
    fun getRecommendedWidth(paperSizeMm: Int = 58): Int {
        return when (paperSizeMm) {
            58 -> 384   // 58mm @ 203dpi
            80 -> 576   // 80mm @ 203dpi
            else -> 384 // Default to 58mm
        }
    }
}
