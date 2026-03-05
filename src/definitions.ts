export type ConnectionType = 'usb' | 'bluetooth' | 'network';

export interface PrinterInfo {
  /** Connection type: 'usb', 'bluetooth', or 'network' */
  type: ConnectionType;
  /**
   * Device identifier:
   * - USB: VID:PID format (e.g., '0416:5011') or device path
   * - Bluetooth: MAC address (e.g., '12:34:56:78:9A:BC')
   * - Network: IP address (e.g., '192.168.1.100')
   */
  id: string;
}

export type TextAlignment = 'left' | 'center' | 'right';
export type TextAttribute = 'normal' | 'bold' | 'underline' | 'bold_underline';
export type TextSize = 'normal' | 'wide' | 'tall' | 'large';
export type BarcodeType = 'UPC_A' | 'UPC_E' | 'EAN8' | 'EAN13' | 'CODE39' | 'CODE93' | 'CODE128';

export interface PrintTextOptions {
  printer: PrinterInfo;
  text: string;
}

export interface PrintFormattedTextOptions {
  printer: PrinterInfo;
  text: string;
  alignment?: TextAlignment;
  attribute?: TextAttribute;
  textSize?: TextSize;
}

export interface PrintImageOptions {
  printer: PrinterInfo;
  /** Base64 encoded image data */
  base64Image: string;
  alignment?: TextAlignment;
  /** Image width in pixels (default: 384) */
  width?: number;
}

export interface PrintBarcodeOptions {
  printer: PrinterInfo;
  data: string;
  barcodeType?: BarcodeType;
  alignment?: TextAlignment;
  /** Barcode width (2-6, default: 3) */
  width?: number;
  /** Barcode height in dots (1-255, default: 162) */
  height?: number;
}

export interface PrintQRCodeOptions {
  printer: PrinterInfo;
  data: string;
  /** QR code module size (1-16, default: 8) */
  size?: number;
  alignment?: TextAlignment;
}

export interface FeedLineOptions {
  printer: PrinterInfo;
  lines: number;
}

export interface CutPaperOptions {
  printer: PrinterInfo;
}

export interface OpenCashBoxOptions {
  printer: PrinterInfo;
}

export type PrintItemType =
  | { type: 'text'; text: string }
  | { type: 'formattedText'; text: string; alignment?: TextAlignment; attribute?: TextAttribute; textSize?: TextSize }
  | { type: 'image'; base64Image: string; alignment?: TextAlignment; width?: number }
  | { type: 'barcode'; data: string; barcodeType?: BarcodeType; alignment?: TextAlignment; width?: number; height?: number }
  | { type: 'qrcode'; data: string; size?: number; alignment?: TextAlignment }
  | { type: 'feedLine'; lines: number }
  | { type: 'cutPaper' };

export interface PrintBatchOptions {
  printer: PrinterInfo;
  items: PrintItemType[];
}

export interface DeviceInfo {
  /** Device identifier (varies by connection type) */
  id: string;
  /** Device display name */
  name: string;
  /** Connection type */
  type: ConnectionType;
}

export interface GetDevicesResult {
  devices: DeviceInfo[];
}

export interface CapacitorPrinterPlugin {
  /**
   * Print plain text
   * @param options Print text options
   */
  printText(options: PrintTextOptions): Promise<void>;

  /**
   * Print formatted text with alignment, attributes, and size
   * @param options Print formatted text options
   */
  printFormattedText(options: PrintFormattedTextOptions): Promise<void>;

  /**
   * Print a base64 encoded image
   * @param options Print image options
   */
  printBase64Image(options: PrintImageOptions): Promise<void>;

  /**
   * Print a barcode
   * @param options Print barcode options
   */
  printBarcode(options: PrintBarcodeOptions): Promise<void>;

  /**
   * Print a QR code
   * @param options Print QR code options
   */
  printQRCode(options: PrintQRCodeOptions): Promise<void>;

  /**
   * Feed paper by specified number of lines
   * @param options Feed line options
   */
  feedLine(options: FeedLineOptions): Promise<void>;

  /**
   * Cut paper (partial cut)
   * @param options Cut paper options
   */
  cutPaper(options: CutPaperOptions): Promise<void>;

  /**
   * Open the cash drawer
   * @param options Open cash box options
   */
  openCashBox(options: OpenCashBoxOptions): Promise<void>;

  /**
   * Execute multiple print operations in sequence
   * @param options Batch print options
   */
  printBatch(options: PrintBatchOptions): Promise<void>;

  /**
   * Get list of available USB printers
   */
  getUsbDevices(): Promise<GetDevicesResult>;

  /**
   * Get list of paired Bluetooth printers
   * Note: On Android 12+, this will automatically request Bluetooth permissions if needed
   */
  getBluetoothDevices(): Promise<GetDevicesResult>;

  /**
   * Get all available printers (USB and Bluetooth)
   * Note: On Android 12+, this will automatically request Bluetooth permissions if needed
   */
  getPrinters(): Promise<GetDevicesResult>;
}
