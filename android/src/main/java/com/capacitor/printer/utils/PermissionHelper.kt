package com.capacitor.printer.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Helper class for managing Bluetooth and USB permissions
 */
object PermissionHelper {

    /**
     * Get required Bluetooth permissions based on Android version
     */
    fun getRequiredBluetoothPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+ (API 31+)
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE
            )
        } else {
            // Android 11 and below
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN
            )
        }
    }

    /**
     * Check if all required Bluetooth permissions are granted
     */
    fun hasBluetoothPermissions(context: Context): Boolean {
        val requiredPermissions = getRequiredBluetoothPermissions()
        return requiredPermissions.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Get list of missing Bluetooth permissions
     */
    fun getMissingBluetoothPermissions(context: Context): List<String> {
        val requiredPermissions = getRequiredBluetoothPermissions()
        return requiredPermissions.filter { permission ->
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Check if specific permission is granted
     */
    fun hasPermission(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Get permission explanation message for user
     */
    fun getPermissionExplanation(permissions: List<String>): String {
        val explanations = mutableListOf<String>()

        permissions.forEach { permission ->
            when (permission) {
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.BLUETOOTH_CONNECT ->
                    explanations.add("connect to Bluetooth printers")

                Manifest.permission.BLUETOOTH_SCAN ->
                    explanations.add("discover Bluetooth printers")

                Manifest.permission.BLUETOOTH_ADVERTISE ->
                    explanations.add("make device discoverable via Bluetooth")
            }
        }

        return when {
            explanations.isEmpty() -> "access printer features"
            explanations.size == 1 -> explanations[0]
            else -> explanations.joinToString(" and ")
        }
    }
}
