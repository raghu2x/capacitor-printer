# Printer Plugin Example App

This is an example Capacitor app demonstrating the usage of the thermal printer plugin.

## Features

- Connect to printers via USB, Bluetooth, or Network (WiFi/Ethernet)
- Print plain text
- Print formatted text (alignment, bold, size)
- Print QR codes
- Print barcodes (various formats)
- Control paper feed and cut
- Open cash drawer
- Print full receipts with batch operations
- Discover available printers

## Getting Started

### Install Dependencies

```bash
npm install
```

### Run in Browser (Limited Functionality)

```bash
npm run dev
```

Note: Printer functionality is only available on native platforms.

### Build for Android

```bash
npm run build
npx cap sync android
npx cap open android
```

Then build and run from Android Studio.

### Build for iOS

```bash
npm run build
npx cap sync ios
npx cap open ios
```

Then build and run from Xcode.

## Usage

1. Select the connection type (Network, USB, or Bluetooth)
2. Enter the printer ID or IP address
3. Use "Discover Printers" to find available devices
4. Test various print functions using the action buttons

## Network Printer Setup

For network printers, enter the IP address (e.g., `192.168.1.100`). The plugin uses port 9100 (standard ESC/POS port).

## Permissions

### Android

The following permissions are required and should be added to `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.BLUETOOTH" />
<uses-permission android:name="android.permission.BLUETOOTH_ADMIN" />
<uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />
<uses-permission android:name="android.permission.BLUETOOTH_SCAN" />
```

### iOS

Add the following to `Info.plist`:

```xml
<key>NSBluetoothAlwaysUsageDescription</key>
<string>This app uses Bluetooth to connect to printers</string>
<key>NSLocalNetworkUsageDescription</key>
<string>This app uses local network to connect to network printers</string>
```
