import './style.css';
import { CapacitorPrinter } from 'cap-printer-plugin';
import type {
  PrinterInfo,
  TextAlignment,
  TextAttribute,
  TextSize,
  BarcodeType,
} from 'cap-printer-plugin';

// Helper function to get printer info from form
function getPrinterInfo(): PrinterInfo {
  const type = (document.getElementById('connectionType') as HTMLSelectElement).value as 'usb' | 'bluetooth' | 'network';
  const id = (document.getElementById('printerId') as HTMLInputElement).value;
  return { type, id };
}

// Logging helper
function log(message: string, type: 'info' | 'success' | 'error' = 'info') {
  const logOutput = document.getElementById('logOutput')!;
  const timestamp = new Date().toLocaleTimeString();
  const entry = document.createElement('div');
  entry.className = `log-entry log-${type}`;
  entry.innerHTML = `<span class="timestamp">[${timestamp}]</span> ${message}`;
  logOutput.insertBefore(entry, logOutput.firstChild);
}

// Discover printers
async function discoverPrinters() {
  try {
    log('Discovering printers...');
    const result = await CapacitorPrinter.getPrinters();
    const container = document.getElementById('discoveredPrinters')!;

    if (result.devices.length === 0) {
      container.innerHTML = '<p class="no-devices">No printers found</p>';
      log('No printers found', 'info');
      return;
    }

    container.innerHTML = result.devices
      .map(
        (device) => `
        <div class="device-item" data-id="${device.id}" data-type="${device.type}">
          <span class="device-name">${device.name}</span>
          <span class="device-type">${device.type}</span>
          <button class="select-btn">Select</button>
        </div>
      `
      )
      .join('');

    // Add click handlers
    container.querySelectorAll('.select-btn').forEach((btn) => {
      btn.addEventListener('click', (e) => {
        const item = (e.target as HTMLElement).closest('.device-item') as HTMLElement;
        (document.getElementById('printerId') as HTMLInputElement).value = item.dataset.id!;
        (document.getElementById('connectionType') as HTMLSelectElement).value = item.dataset.type!;
        log(`Selected printer: ${item.dataset.id}`, 'success');
      });
    });

    log(`Found ${result.devices.length} printer(s)`, 'success');
  } catch (error: any) {
    log(`Discovery failed: ${error.message}`, 'error');
  }
}

// Print text
async function printText() {
  const text = (document.getElementById('textToPrint') as HTMLTextAreaElement).value;
  try {
    log('Printing text...');
    await CapacitorPrinter.printText({
      printer: getPrinterInfo(),
      text: text + '\n',
    });
    log('Text printed successfully', 'success');
  } catch (error: any) {
    log(`Print failed: ${error.message}`, 'error');
  }
}

// Print formatted text
async function printFormattedText() {
  const text = (document.getElementById('formattedText') as HTMLInputElement).value;
  const alignment = (document.getElementById('textAlignment') as HTMLSelectElement).value as TextAlignment;
  const attribute = (document.getElementById('textAttribute') as HTMLSelectElement).value as TextAttribute;
  const textSize = (document.getElementById('textSize') as HTMLSelectElement).value as TextSize;

  try {
    log('Printing formatted text...');
    await CapacitorPrinter.printFormattedText({
      printer: getPrinterInfo(),
      text: text + '\n',
      alignment,
      attribute,
      textSize,
    });
    log('Formatted text printed successfully', 'success');
  } catch (error: any) {
    log(`Print failed: ${error.message}`, 'error');
  }
}

// Print QR code
async function printQRCode() {
  const data = (document.getElementById('qrData') as HTMLInputElement).value;
  const alignment = (document.getElementById('qrAlignment') as HTMLSelectElement)?.value as TextAlignment || 'center';
  const size = parseInt((document.getElementById('qrSize') as HTMLInputElement)?.value || '8', 10);
  try {
    log('Printing QR code...');
    await CapacitorPrinter.printQRCode({
      printer: getPrinterInfo(),
      data,
      size,
      alignment,
    });
    log('QR code printed successfully', 'success');
  } catch (error: any) {
    log(`Print failed: ${error.message}`, 'error');
  }
}

// Print barcode
async function printBarcode() {
  const data = (document.getElementById('barcodeData') as HTMLInputElement).value;
  const barcodeType = (document.getElementById('barcodeType') as HTMLSelectElement).value as BarcodeType;
  const alignment = (document.getElementById('barcodeAlignment') as HTMLSelectElement)?.value as TextAlignment || 'center';
  const width = parseInt((document.getElementById('barcodeWidth') as HTMLInputElement)?.value || '3', 10);
  const height = parseInt((document.getElementById('barcodeHeight') as HTMLInputElement)?.value || '162', 10);
  try {
    log('Printing barcode...');
    await CapacitorPrinter.printBarcode({
      printer: getPrinterInfo(),
      data,
      barcodeType,
      alignment,
      width,
      height,
    });
    log('Barcode printed successfully', 'success');
  } catch (error: any) {
    log(`Print failed: ${error.message}`, 'error');
  }
}

// Handle image file selection and preview
let selectedImageBase64: string | null = null;

function handleImageSelection(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];

  if (!file) {
    return;
  }

  const reader = new FileReader();
  reader.onload = (e) => {
    const img = new Image();
    img.onload = () => {
      // Show canvas preview
      const canvas = document.getElementById('imagePreview') as HTMLCanvasElement;
      const ctx = canvas.getContext('2d')!;

      // Set canvas size to match image aspect ratio (max width 384px)
      const maxWidth = 384;
      const scale = Math.min(1, maxWidth / img.width);
      canvas.width = img.width * scale;
      canvas.height = img.height * scale;

      // Draw image on canvas
      ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
      canvas.style.display = 'block';

      // Convert to base64
      selectedImageBase64 = canvas.toDataURL('image/png');
      log(`Image loaded: ${file.name} (${img.width}x${img.height}px)`, 'info');
    };
    img.src = e.target?.result as string;
  };
  reader.readAsDataURL(file);
}

// Print image
async function printImage() {
  if (!selectedImageBase64) {
    log('Please select an image first', 'error');
    return;
  }

  const alignment = (document.getElementById('imageAlignment') as HTMLSelectElement).value as TextAlignment;
  const width = parseInt((document.getElementById('imageWidth') as HTMLInputElement).value, 10);

  try {
    log('Printing image...');
    await CapacitorPrinter.printBase64Image({
      printer: getPrinterInfo(),
      base64Image: selectedImageBase64,
      alignment,
      width,
    });
    log('Image printed successfully', 'success');
  } catch (error: any) {
    log(`Print failed: ${error.message}`, 'error');
  }
}

// Feed line
async function feedLine() {
  try {
    log('Feeding line...');
    await CapacitorPrinter.feedLine({
      printer: getPrinterInfo(),
      lines: 3,
    });
    log('Line fed successfully', 'success');
  } catch (error: any) {
    log(`Feed failed: ${error.message}`, 'error');
  }
}

// Cut paper
async function cutPaper() {
  try {
    log('Cutting paper...');
    await CapacitorPrinter.cutPaper({
      printer: getPrinterInfo(),
    });
    log('Paper cut successfully', 'success');
  } catch (error: any) {
    log(`Cut failed: ${error.message}`, 'error');
  }
}

// Open cash box
async function openCashBox() {
  try {
    log('Opening cash box...');
    await CapacitorPrinter.openCashBox({
      printer: getPrinterInfo(),
    });
    log('Cash box opened successfully', 'success');
  } catch (error: any) {
    log(`Open cash box failed: ${error.message}`, 'error');
  }
}

// Print sample receipt
async function printReceipt() {
  const printer = getPrinterInfo();
  try {
    log('Printing sample receipt...');
    await CapacitorPrinter.printBatch({
      printer,
      items: [
        { type: 'formattedText', text: 'SAMPLE STORE\n', alignment: 'center', attribute: 'bold', textSize: 'large' },
        { type: 'formattedText', text: '123 Main Street\n', alignment: 'center', attribute: 'normal', textSize: 'normal' },
        { type: 'formattedText', text: 'Tel: 555-1234\n', alignment: 'center', attribute: 'normal', textSize: 'normal' },
        { type: 'feedLine', lines: 1 },
        { type: 'text', text: '--------------------------------\n' },
        { type: 'text', text: 'Item 1              $10.00\n' },
        { type: 'text', text: 'Item 2              $15.50\n' },
        { type: 'text', text: 'Item 3               $8.99\n' },
        { type: 'text', text: '--------------------------------\n' },
        { type: 'formattedText', text: 'TOTAL: $34.49\n', alignment: 'right', attribute: 'bold', textSize: 'wide' },
        { type: 'feedLine', lines: 1 },
        { type: 'qrcode', data: 'RECEIPT-' + Date.now(), size: 8, alignment: 'center' },
        { type: 'feedLine', lines: 1 },
        { type: 'formattedText', text: 'Thank you!\n', alignment: 'center', attribute: 'normal', textSize: 'normal' },
        { type: 'feedLine', lines: 2 },
        { type: 'cutPaper' },
      ],
    });
    log('Receipt printed successfully', 'success');
  } catch (error: any) {
    log(`Print receipt failed: ${error.message}`, 'error');
  }
}

// Clear log
function clearLog() {
  document.getElementById('logOutput')!.innerHTML = '';
}

// Initialize event listeners
document.addEventListener('DOMContentLoaded', () => {
  document.getElementById('btnDiscover')?.addEventListener('click', discoverPrinters);
  document.getElementById('btnPrintText')?.addEventListener('click', printText);
  document.getElementById('btnPrintFormatted')?.addEventListener('click', printFormattedText);
  document.getElementById('btnPrintQR')?.addEventListener('click', printQRCode);
  document.getElementById('btnPrintBarcode')?.addEventListener('click', printBarcode);
  document.getElementById('imageFile')?.addEventListener('change', handleImageSelection);
  document.getElementById('btnPrintImage')?.addEventListener('click', printImage);
  document.getElementById('btnFeedLine')?.addEventListener('click', feedLine);
  document.getElementById('btnCutPaper')?.addEventListener('click', cutPaper);
  document.getElementById('btnOpenCashBox')?.addEventListener('click', openCashBox);
  document.getElementById('btnPrintReceipt')?.addEventListener('click', printReceipt);
  document.getElementById('btnClearLog')?.addEventListener('click', clearLog);

  log('App initialized', 'info');
});
