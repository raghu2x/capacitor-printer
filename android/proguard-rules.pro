# ProGuard rules for CapacitorPrinter plugin

# Keep plugin class and methods (called from JavaScript bridge)
-keep class com.capacitor.printer.CapacitorPrinterPlugin { *; }
-keep @com.getcapacitor.annotation.CapacitorPlugin class * { *; }

# Keep Kotlin metadata for reflection
-keep class kotlin.Metadata { *; }

# Preserve line number information for debugging
-keepattributes SourceFile,LineNumberTable

# Keep coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Keep USB/Bluetooth classes used via reflection
-keep class android.hardware.usb.** { *; }
-keep class android.bluetooth.** { *; }

# Suppress warnings from Capacitor
-dontwarn com.getcapacitor.**
