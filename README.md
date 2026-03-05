# cap-printer-plugin

Capacitor plugin for thermal printers (ESC/POS) supporting USB, Bluetooth, and Network connections.

## Install

```bash
npm install cap-printer-plugin
npx cap sync
```

## API

<docgen-index>

* [`printText(...)`](#printtext)
* [`printFormattedText(...)`](#printformattedtext)
* [`printBase64Image(...)`](#printbase64image)
* [`printBarcode(...)`](#printbarcode)
* [`printQRCode(...)`](#printqrcode)
* [`feedLine(...)`](#feedline)
* [`cutPaper(...)`](#cutpaper)
* [`openCashBox(...)`](#opencashbox)
* [`printBatch(...)`](#printbatch)
* [`getUsbDevices()`](#getusbdevices)
* [`getBluetoothDevices()`](#getbluetoothdevices)
* [`getPrinters()`](#getprinters)
* [Interfaces](#interfaces)
* [Type Aliases](#type-aliases)

</docgen-index>

<docgen-api>
<!--Update the source file JSDoc comments and rerun docgen to update the docs below-->

### printText(...)

```typescript
printText(options: PrintTextOptions) => Promise<void>
```

Print plain text

| Param         | Type                                                          | Description        |
| ------------- | ------------------------------------------------------------- | ------------------ |
| **`options`** | <code><a href="#printtextoptions">PrintTextOptions</a></code> | Print text options |

--------------------


### printFormattedText(...)

```typescript
printFormattedText(options: PrintFormattedTextOptions) => Promise<void>
```

Print formatted text with alignment, attributes, and size

| Param         | Type                                                                            | Description                  |
| ------------- | ------------------------------------------------------------------------------- | ---------------------------- |
| **`options`** | <code><a href="#printformattedtextoptions">PrintFormattedTextOptions</a></code> | Print formatted text options |

--------------------


### printBase64Image(...)

```typescript
printBase64Image(options: PrintImageOptions) => Promise<void>
```

Print a base64 encoded image

| Param         | Type                                                            | Description         |
| ------------- | --------------------------------------------------------------- | ------------------- |
| **`options`** | <code><a href="#printimageoptions">PrintImageOptions</a></code> | Print image options |

--------------------


### printBarcode(...)

```typescript
printBarcode(options: PrintBarcodeOptions) => Promise<void>
```

Print a barcode

| Param         | Type                                                                | Description           |
| ------------- | ------------------------------------------------------------------- | --------------------- |
| **`options`** | <code><a href="#printbarcodeoptions">PrintBarcodeOptions</a></code> | Print barcode options |

--------------------


### printQRCode(...)

```typescript
printQRCode(options: PrintQRCodeOptions) => Promise<void>
```

Print a QR code

| Param         | Type                                                              | Description           |
| ------------- | ----------------------------------------------------------------- | --------------------- |
| **`options`** | <code><a href="#printqrcodeoptions">PrintQRCodeOptions</a></code> | Print QR code options |

--------------------


### feedLine(...)

```typescript
feedLine(options: FeedLineOptions) => Promise<void>
```

Feed paper by specified number of lines

| Param         | Type                                                        | Description       |
| ------------- | ----------------------------------------------------------- | ----------------- |
| **`options`** | <code><a href="#feedlineoptions">FeedLineOptions</a></code> | Feed line options |

--------------------


### cutPaper(...)

```typescript
cutPaper(options: CutPaperOptions) => Promise<void>
```

Cut paper (partial cut)

| Param         | Type                                                        | Description       |
| ------------- | ----------------------------------------------------------- | ----------------- |
| **`options`** | <code><a href="#cutpaperoptions">CutPaperOptions</a></code> | Cut paper options |

--------------------


### openCashBox(...)

```typescript
openCashBox(options: OpenCashBoxOptions) => Promise<void>
```

Open the cash drawer

| Param         | Type                                                              | Description           |
| ------------- | ----------------------------------------------------------------- | --------------------- |
| **`options`** | <code><a href="#opencashboxoptions">OpenCashBoxOptions</a></code> | Open cash box options |

--------------------


### printBatch(...)

```typescript
printBatch(options: PrintBatchOptions) => Promise<void>
```

Execute multiple print operations in sequence

| Param         | Type                                                            | Description         |
| ------------- | --------------------------------------------------------------- | ------------------- |
| **`options`** | <code><a href="#printbatchoptions">PrintBatchOptions</a></code> | Batch print options |

--------------------


### getUsbDevices()

```typescript
getUsbDevices() => Promise<GetDevicesResult>
```

Get list of available USB printers

**Returns:** <code>Promise&lt;<a href="#getdevicesresult">GetDevicesResult</a>&gt;</code>

--------------------


### getBluetoothDevices()

```typescript
getBluetoothDevices() => Promise<GetDevicesResult>
```

Get list of paired Bluetooth printers
Note: On Android 12+, this will automatically request Bluetooth permissions if needed

**Returns:** <code>Promise&lt;<a href="#getdevicesresult">GetDevicesResult</a>&gt;</code>

--------------------


### getPrinters()

```typescript
getPrinters() => Promise<GetDevicesResult>
```

Get all available printers (USB and Bluetooth)
Note: On Android 12+, this will automatically request Bluetooth permissions if needed

**Returns:** <code>Promise&lt;<a href="#getdevicesresult">GetDevicesResult</a>&gt;</code>

--------------------


### Interfaces


#### PrintTextOptions

| Prop          | Type                                                |
| ------------- | --------------------------------------------------- |
| **`printer`** | <code><a href="#printerinfo">PrinterInfo</a></code> |
| **`text`**    | <code>string</code>                                 |


#### PrinterInfo

| Prop       | Type                                                      | Description                                                                                                                                                                    |
| ---------- | --------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **`type`** | <code><a href="#connectiontype">ConnectionType</a></code> | Connection type: 'usb', 'bluetooth', or 'network'                                                                                                                              |
| **`id`**   | <code>string</code>                                       | Device identifier: - USB: VID:PID format (e.g., '0416:5011') or device path - Bluetooth: MAC address (e.g., '12:34:56:78:9A:BC') - Network: IP address (e.g., '192.168.1.100') |


#### PrintFormattedTextOptions

| Prop            | Type                                                    |
| --------------- | ------------------------------------------------------- |
| **`printer`**   | <code><a href="#printerinfo">PrinterInfo</a></code>     |
| **`text`**      | <code>string</code>                                     |
| **`alignment`** | <code><a href="#textalignment">TextAlignment</a></code> |
| **`attribute`** | <code><a href="#textattribute">TextAttribute</a></code> |
| **`textSize`**  | <code><a href="#textsize">TextSize</a></code>           |


#### PrintImageOptions

| Prop              | Type                                                    | Description                          |
| ----------------- | ------------------------------------------------------- | ------------------------------------ |
| **`printer`**     | <code><a href="#printerinfo">PrinterInfo</a></code>     |                                      |
| **`base64Image`** | <code>string</code>                                     | Base64 encoded image data            |
| **`alignment`**   | <code><a href="#textalignment">TextAlignment</a></code> |                                      |
| **`width`**       | <code>number</code>                                     | Image width in pixels (default: 384) |


#### PrintBarcodeOptions

| Prop              | Type                                                    | Description                                  |
| ----------------- | ------------------------------------------------------- | -------------------------------------------- |
| **`printer`**     | <code><a href="#printerinfo">PrinterInfo</a></code>     |                                              |
| **`data`**        | <code>string</code>                                     |                                              |
| **`barcodeType`** | <code><a href="#barcodetype">BarcodeType</a></code>     |                                              |
| **`alignment`**   | <code><a href="#textalignment">TextAlignment</a></code> |                                              |
| **`width`**       | <code>number</code>                                     | Barcode width (2-6, default: 3)              |
| **`height`**      | <code>number</code>                                     | Barcode height in dots (1-255, default: 162) |


#### PrintQRCodeOptions

| Prop            | Type                                                    | Description                            |
| --------------- | ------------------------------------------------------- | -------------------------------------- |
| **`printer`**   | <code><a href="#printerinfo">PrinterInfo</a></code>     |                                        |
| **`data`**      | <code>string</code>                                     |                                        |
| **`size`**      | <code>number</code>                                     | QR code module size (1-16, default: 8) |
| **`alignment`** | <code><a href="#textalignment">TextAlignment</a></code> |                                        |


#### FeedLineOptions

| Prop          | Type                                                |
| ------------- | --------------------------------------------------- |
| **`printer`** | <code><a href="#printerinfo">PrinterInfo</a></code> |
| **`lines`**   | <code>number</code>                                 |


#### CutPaperOptions

| Prop          | Type                                                |
| ------------- | --------------------------------------------------- |
| **`printer`** | <code><a href="#printerinfo">PrinterInfo</a></code> |


#### OpenCashBoxOptions

| Prop          | Type                                                |
| ------------- | --------------------------------------------------- |
| **`printer`** | <code><a href="#printerinfo">PrinterInfo</a></code> |


#### PrintBatchOptions

| Prop          | Type                                                |
| ------------- | --------------------------------------------------- |
| **`printer`** | <code><a href="#printerinfo">PrinterInfo</a></code> |
| **`items`**   | <code>PrintItemType[]</code>                        |


#### GetDevicesResult

| Prop          | Type                      |
| ------------- | ------------------------- |
| **`devices`** | <code>DeviceInfo[]</code> |


#### DeviceInfo

| Prop       | Type                                                      | Description                                   |
| ---------- | --------------------------------------------------------- | --------------------------------------------- |
| **`id`**   | <code>string</code>                                       | Device identifier (varies by connection type) |
| **`name`** | <code>string</code>                                       | Device display name                           |
| **`type`** | <code><a href="#connectiontype">ConnectionType</a></code> | Connection type                               |


### Type Aliases


#### ConnectionType

<code>'usb' | 'bluetooth' | 'network'</code>


#### TextAlignment

<code>'left' | 'center' | 'right'</code>


#### TextAttribute

<code>'normal' | 'bold' | 'underline' | 'bold_underline'</code>


#### TextSize

<code>'normal' | 'wide' | 'tall' | 'large'</code>


#### BarcodeType

<code>'UPC_A' | 'UPC_E' | 'EAN8' | 'EAN13' | 'CODE39' | 'CODE93' | 'CODE128'</code>


#### PrintItemType

<code>{ type: 'text'; text: string } | { type: 'formattedText'; text: string; alignment?: <a href="#textalignment">TextAlignment</a>; attribute?: <a href="#textattribute">TextAttribute</a>; textSize?: <a href="#textsize">TextSize</a> } | { type: 'image'; base64Image: string; alignment?: <a href="#textalignment">TextAlignment</a>; width?: number } | { type: 'barcode'; data: string; barcodeType?: <a href="#barcodetype">BarcodeType</a>; alignment?: <a href="#textalignment">TextAlignment</a>; width?: number; height?: number } | { type: 'qrcode'; data: string; size?: number; alignment?: <a href="#textalignment">TextAlignment</a> } | { type: 'feedLine'; lines: number } | { type: 'cutPaper' }</code>

</docgen-api>

## Usage Examples

### Print Text to Network Printer

```typescript
import { CapacitorPrinter } from 'cap-printer-plugin';

await CapacitorPrinter.printText({
  printer: { type: 'network', id: '192.168.1.100' },
  text: 'Hello, World!\n'
});
```

### Print Formatted Receipt

```typescript
await CapacitorPrinter.printFormattedText({
  printer: { type: 'network', id: '192.168.1.100' },
  text: 'RECEIPT',
  alignment: 'center',
  attribute: 'bold',
  textSize: 'large'
});
```

### Print QR Code

```typescript
await CapacitorPrinter.printQRCode({
  printer: { type: 'usb', id: '0416:5011' },
  data: 'https://example.com',
  size: 8
});
```

### Batch Printing

```typescript
await CapacitorPrinter.printBatch({
  printer: { type: 'bluetooth', id: '12:34:56:78:9A:BC' },
  items: [
    { type: 'formattedText', text: 'STORE NAME', alignment: 'center', attribute: 'bold' },
    { type: 'feedLine', lines: 1 },
    { type: 'text', text: 'Item 1         $10.00\n' },
    { type: 'text', text: 'Item 2         $15.00\n' },
    { type: 'feedLine', lines: 1 },
    { type: 'qrcode', data: 'RECEIPT-12345' },
    { type: 'cutPaper' }
  ]
});
```

### Discover Printers

```typescript
const result = await CapacitorPrinter.getPrinters();
console.log('Available printers:', result.devices);
```

## Android Setup

Add the following permissions to your `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.BLUETOOTH" />
<uses-permission android:name="android.permission.BLUETOOTH_ADMIN" />
<uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />
<uses-permission android:name="android.permission.BLUETOOTH_SCAN" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
```

## iOS Setup

Add the following to your `Info.plist`:

```xml
<key>NSBluetoothAlwaysUsageDescription</key>
<string>This app uses Bluetooth to connect to printers</string>
<key>NSLocalNetworkUsageDescription</key>
<string>This app uses local network to connect to network printers</string>
<key>UISupportedExternalAccessoryProtocols</key>
<array>
    <string>com.yourprotocol.printer</string>
</array>
```

## License

MIT
