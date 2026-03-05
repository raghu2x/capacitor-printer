import Foundation
import ExternalAccessory
import CoreBluetooth

public typealias PrintCallback = (Result<Void, Error>) -> Void

@objc public class ThermalPrinter: NSObject {

    private var pendingNetworkOperations: [String: [(command: Data, callback: PrintCallback)]] = [:]
    private var activeNetworkConnections: [String: XWIFIManager] = [:]
    private let queueProcessingQueue = DispatchQueue(label: "printer.queue.processing", attributes: .concurrent)
    private let operationLock = NSLock()

    public override init() {
        super.init()
    }

    // MARK: - Print Text

    @objc public func printText(printerInfo: [String: Any], text: String, callback: @escaping PrintCallback) {
        let posCmd = XPOSCommand()
        posCmd.initializePrinter()
        posCmd.addText(text)
        posCmd.lineFeed()

        guard let commandData = posCmd.getCommand() else {
            callback(.failure(PrinterError.commandGenerationFailed))
            return
        }

        executeWithConnection(printerInfo: printerInfo, data: commandData, callback: callback)
    }

    // MARK: - Print Formatted Text

    @objc public func printFormattedText(printerInfo: [String: Any], text: String, alignment: Int, attribute: Int, textSize: Int, callback: @escaping PrintCallback) {
        let posCmd = XPOSCommand()
        posCmd.initializePrinter()

        let posAlignment: POSAlignment
        switch alignment {
        case 1: posAlignment = .center
        case 2: posAlignment = .right
        default: posAlignment = .left
        }

        let fontType: POSFontType = attribute == 8 ? .bold : .default

        posCmd.addText(text, alignment: posAlignment, attribute: fontType, textSize: Int32(textSize))
        posCmd.lineFeed()

        guard let commandData = posCmd.getCommand() else {
            callback(.failure(PrinterError.commandGenerationFailed))
            return
        }

        executeWithConnection(printerInfo: printerInfo, data: commandData, callback: callback)
    }

    // MARK: - Print Base64 Image

    @objc public func printBase64Image(printerInfo: [String: Any], base64Image: String, alignment: Int, width: Int, callback: @escaping PrintCallback) {
        var imageString = base64Image
        if let commaIndex = imageString.firstIndex(of: ",") {
            imageString = String(imageString[imageString.index(after: commaIndex)...])
        }

        guard let imageData = Data(base64Encoded: imageString, options: .ignoreUnknownCharacters),
              let image = UIImage(data: imageData) else {
            callback(.failure(PrinterError.invalidImageData))
            return
        }

        let posCmd = XPOSCommand()
        posCmd.initializePrinter()
        posCmd.printImage(image, type: .threshold, mode: .normal)
        posCmd.lineFeed()
        posCmd.printAndFeedLines(3)
        posCmd.cutPaper(with: .partialCut)

        guard let commandData = posCmd.getCommand() else {
            callback(.failure(PrinterError.commandGenerationFailed))
            return
        }

        executeWithConnection(printerInfo: printerInfo, data: commandData, callback: callback)
    }

    // MARK: - Print Barcode

    @objc public func printBarcode(printerInfo: [String: Any], data: String, barcodeType: Int, callback: @escaping PrintCallback) {
        let posCmd = XPOSCommand()
        posCmd.initializePrinter()

        let type: BarcodeType
        switch barcodeType {
        case 65: type = .UPCA
        case 66: type = .UPCE
        case 67: type = .JAN8_EAN8
        case 68: type = .JAN13_EAN13
        case 73: type = .code39
        case 74: type = .code93
        case 75: type = .code128
        default: type = .code128
        }

        posCmd.printBarcode(with: type, andContent: data)
        posCmd.lineFeed()

        guard let commandData = posCmd.getCommand() else {
            callback(.failure(PrinterError.commandGenerationFailed))
            return
        }

        executeWithConnection(printerInfo: printerInfo, data: commandData, callback: callback)
    }

    // MARK: - Print QR Code

    @objc public func printQRCode(printerInfo: [String: Any], data: String, size: Int, callback: @escaping PrintCallback) {
        let posCmd = XPOSCommand()
        posCmd.initializePrinter()
        posCmd.printQRCode(withContent: data, moduleSize: Int32(size), ecLevel: .L)
        posCmd.lineFeed()

        guard let commandData = posCmd.getCommand() else {
            callback(.failure(PrinterError.commandGenerationFailed))
            return
        }

        executeWithConnection(printerInfo: printerInfo, data: commandData, callback: callback)
    }

    // MARK: - Feed Line

    @objc public func feedLine(printerInfo: [String: Any], lines: Int, callback: @escaping PrintCallback) {
        let posCmd = XPOSCommand()
        posCmd.initializePrinter()
        posCmd.printAndFeedLines(Int32(lines))

        guard let commandData = posCmd.getCommand() else {
            callback(.failure(PrinterError.commandGenerationFailed))
            return
        }

        executeWithConnection(printerInfo: printerInfo, data: commandData, callback: callback)
    }

    // MARK: - Cut Paper

    @objc public func cutPaper(printerInfo: [String: Any], callback: @escaping PrintCallback) {
        let posCmd = XPOSCommand()
        posCmd.initializePrinter()
        posCmd.cutPaper(with: .partialCut)

        guard let commandData = posCmd.getCommand() else {
            callback(.failure(PrinterError.commandGenerationFailed))
            return
        }

        executeWithConnection(printerInfo: printerInfo, data: commandData, callback: callback)
    }

    // MARK: - Open Cash Box

    @objc public func openCashBox(printerInfo: [String: Any], callback: @escaping PrintCallback) {
        let posCmd = XPOSCommand()
        posCmd.initializePrinter()
        posCmd.openCashBox(with: .pin2)

        guard let commandData = posCmd.getCommand() else {
            callback(.failure(PrinterError.commandGenerationFailed))
            return
        }

        executeWithConnection(printerInfo: printerInfo, data: commandData, callback: callback)
    }

    // MARK: - Get USB Devices

    @objc public func getUsbDevices() -> [[String: Any]] {
        var devices: [[String: Any]] = []

        let accessories = EAAccessoryManager.shared().connectedAccessories

        for accessory in accessories {
            for protocolString in accessory.protocolStrings {
                if protocolString.contains("com.") || protocolString.contains("printer") ||
                   protocolString.hasPrefix("jp.star-m") || protocolString.hasPrefix("com.zebra") {
                    let deviceInfo: [String: Any] = [
                        "name": accessory.name,
                        "id": "\(accessory.connectionID)",
                        "type": "usb",
                        "protocol": protocolString
                    ]
                    devices.append(deviceInfo)
                    break
                }
            }
        }

        return devices
    }

    // MARK: - Get Bluetooth Devices

    @objc public func getBluetoothDevices(completion: @escaping ([[String: Any]]) -> Void) {
        // BLE device discovery requires scanning
        // For now, return empty array - full implementation would use XBLEManager
        completion([])
    }

    // MARK: - Connection Management

    private func executeWithConnection(printerInfo: [String: Any], data: Data, callback: @escaping PrintCallback) {
        guard let type = printerInfo["type"] as? String else {
            callback(.failure(PrinterError.invalidPrinterInfo))
            return
        }

        switch type.lowercased() {
        case "usb":
            executeUSBOperation(printerInfo: printerInfo, data: data, callback: callback)
        case "bluetooth":
            executeBLEOperation(printerInfo: printerInfo, data: data, callback: callback)
        case "network", "wifi", "ethernet":
            executeNetworkOperation(printerInfo: printerInfo, data: data, callback: callback)
        default:
            callback(.failure(PrinterError.unsupportedPrinterType(type)))
        }
    }

    private func executeUSBOperation(printerInfo: [String: Any], data: Data, callback: @escaping PrintCallback) {
        guard let accessoryId = printerInfo["id"] as? String,
              let protocolString = printerInfo["protocol"] as? String else {
            callback(.failure(PrinterError.invalidPrinterInfo))
            return
        }

        let accessories = EAAccessoryManager.shared().connectedAccessories
        var targetAccessory: EAAccessory?

        for accessory in accessories {
            if "\(accessory.connectionID)" == accessoryId {
                targetAccessory = accessory
                break
            }
        }

        guard let accessory = targetAccessory else {
            callback(.failure(PrinterError.deviceNotFound))
            return
        }

        let accessoryManager = XAccessory()
        accessoryManager.setupController(for: accessory, withProtocolString: protocolString)

        if accessoryManager.openSession() {
            accessoryManager.writeData(data)
            accessoryManager.closeSession()
            callback(.success(()))
        } else {
            callback(.failure(PrinterError.connectionFailed))
        }
    }

    private func executeBLEOperation(printerInfo: [String: Any], data: Data, callback: @escaping PrintCallback) {
        callback(.failure(PrinterError.bleNotImplemented))
    }

    private func executeNetworkOperation(printerInfo: [String: Any], data: Data, callback: @escaping PrintCallback) {
        guard let host = printerInfo["id"] as? String else {
            callback(.failure(PrinterError.invalidPrinterInfo))
            return
        }

        // Simple socket-based network printing
        DispatchQueue.global(qos: .userInitiated).async {
            self.sendToNetworkPrinter(host: host, port: 9100, data: data, callback: callback)
        }
    }

    private func sendToNetworkPrinter(host: String, port: Int, data: Data, callback: @escaping PrintCallback) {
        var inputStream: InputStream?
        var outputStream: OutputStream?

        Stream.getStreamsToHost(withName: host, port: port, inputStream: &inputStream, outputStream: &outputStream)

        guard let output = outputStream else {
            DispatchQueue.main.async {
                callback(.failure(PrinterError.connectionFailed))
            }
            return
        }

        output.open()

        // Wait for connection
        var retries = 0
        while output.streamStatus == .opening && retries < 50 {
            Thread.sleep(forTimeInterval: 0.1)
            retries += 1
        }

        guard output.streamStatus == .open else {
            output.close()
            DispatchQueue.main.async {
                callback(.failure(PrinterError.connectionFailed))
            }
            return
        }

        let bytesWritten = data.withUnsafeBytes { buffer -> Int in
            guard let pointer = buffer.baseAddress?.assumingMemoryBound(to: UInt8.self) else { return -1 }
            return output.write(pointer, maxLength: data.count)
        }

        output.close()
        inputStream?.close()

        DispatchQueue.main.async {
            if bytesWritten == data.count {
                callback(.success(()))
            } else {
                callback(.failure(PrinterError.writeFailed))
            }
        }
    }

    // MARK: - Helper Methods

    @objc public func convertAlignment(_ alignment: String?) -> Int {
        guard let alignment = alignment else { return 0 }
        switch alignment.lowercased() {
        case "center": return 1
        case "right": return 2
        default: return 0
        }
    }

    @objc public func convertAttribute(_ attribute: String?) -> Int {
        guard let attribute = attribute else { return 0 }
        switch attribute.lowercased() {
        case "bold": return 8
        case "underline": return 128
        case "bold_underline": return 136
        default: return 0
        }
    }

    @objc public func convertTextSize(_ textSize: String?) -> Int {
        guard let textSize = textSize else { return 0x00 }
        switch textSize.lowercased() {
        case "wide": return 0x10
        case "tall": return 0x01
        case "large": return 0x11
        default: return 0x00
        }
    }

    @objc public func convertBarcodeType(_ barcodeType: String?) -> Int {
        guard let barcodeType = barcodeType else { return 75 }
        switch barcodeType.uppercased() {
        case "UPC_A": return 65
        case "UPC_E": return 66
        case "EAN8": return 67
        case "EAN13": return 68
        case "CODE39": return 73
        case "CODE93": return 74
        case "CODE128": return 75
        default: return 75
        }
    }
}

// MARK: - Printer Errors

enum PrinterError: LocalizedError {
    case invalidPrinterInfo
    case unsupportedPrinterType(String)
    case deviceNotFound
    case connectionFailed
    case commandGenerationFailed
    case invalidImageData
    case writeFailed
    case bleNotImplemented

    var errorDescription: String? {
        switch self {
        case .invalidPrinterInfo:
            return "Invalid printer info provided"
        case .unsupportedPrinterType(let type):
            return "Unsupported printer type: \(type)"
        case .deviceNotFound:
            return "Printer device not found"
        case .connectionFailed:
            return "Failed to connect to printer"
        case .commandGenerationFailed:
            return "Failed to generate print command"
        case .invalidImageData:
            return "Invalid image data"
        case .writeFailed:
            return "Failed to write data to printer"
        case .bleNotImplemented:
            return "BLE printing requires device discovery first"
        }
    }
}
