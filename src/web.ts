import { WebPlugin } from '@capacitor/core';

import type {
  CapacitorPrinterPlugin,
  PrintTextOptions,
  PrintFormattedTextOptions,
  PrintImageOptions,
  PrintBarcodeOptions,
  PrintQRCodeOptions,
  FeedLineOptions,
  CutPaperOptions,
  OpenCashBoxOptions,
  PrintBatchOptions,
  GetDevicesResult,
} from './definitions';

export class CapacitorPrinterWeb extends WebPlugin implements CapacitorPrinterPlugin {
  async printText(_options: PrintTextOptions): Promise<void> {
    throw this.unavailable('Thermal printing is not available on web.');
  }

  async printFormattedText(_options: PrintFormattedTextOptions): Promise<void> {
    throw this.unavailable('Thermal printing is not available on web.');
  }

  async printBase64Image(_options: PrintImageOptions): Promise<void> {
    throw this.unavailable('Thermal printing is not available on web.');
  }

  async printBarcode(_options: PrintBarcodeOptions): Promise<void> {
    throw this.unavailable('Thermal printing is not available on web.');
  }

  async printQRCode(_options: PrintQRCodeOptions): Promise<void> {
    throw this.unavailable('Thermal printing is not available on web.');
  }

  async feedLine(_options: FeedLineOptions): Promise<void> {
    throw this.unavailable('Thermal printing is not available on web.');
  }

  async cutPaper(_options: CutPaperOptions): Promise<void> {
    throw this.unavailable('Thermal printing is not available on web.');
  }

  async openCashBox(_options: OpenCashBoxOptions): Promise<void> {
    throw this.unavailable('Thermal printing is not available on web.');
  }

  async printBatch(_options: PrintBatchOptions): Promise<void> {
    throw this.unavailable('Thermal printing is not available on web.');
  }

  async getUsbDevices(): Promise<GetDevicesResult> {
    throw this.unavailable('USB device discovery is not available on web.');
  }

  async getBluetoothDevices(): Promise<GetDevicesResult> {
    throw this.unavailable('Bluetooth device discovery is not available on web.');
  }

  async getPrinters(): Promise<GetDevicesResult> {
    throw this.unavailable('Printer discovery is not available on web.');
  }
}
