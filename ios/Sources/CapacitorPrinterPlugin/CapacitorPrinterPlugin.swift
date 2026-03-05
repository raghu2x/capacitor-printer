import Foundation
import Capacitor

@objc(CapacitorPrinterPlugin)
public class CapacitorPrinterPlugin: CAPPlugin, CAPBridgedPlugin {
    public let identifier = "CapacitorPrinterPlugin"
    public let jsName = "CapacitorPrinter"
    public let pluginMethods: [CAPPluginMethod] = [
        CAPPluginMethod(name: "printText", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "printFormattedText", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "printBase64Image", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "printBarcode", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "printQRCode", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "feedLine", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "cutPaper", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "openCashBox", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "printBatch", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getUsbDevices", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getBluetoothDevices", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getPrinters", returnType: CAPPluginReturnPromise)
    ]

    private let implementation = ThermalPrinter()

    @objc func printText(_ call: CAPPluginCall) {
        guard let printer = call.getObject("printer"),
              let text = call.getString("text") else {
            call.reject("Missing required parameters: printer, text")
            return
        }

        implementation.printText(printerInfo: printer, text: text) { result in
            switch result {
            case .success:
                call.resolve()
            case .failure(let error):
                call.reject(error.localizedDescription)
            }
        }
    }

    @objc func printFormattedText(_ call: CAPPluginCall) {
        guard let printer = call.getObject("printer"),
              let text = call.getString("text") else {
            call.reject("Missing required parameters: printer, text")
            return
        }

        let alignment = implementation.convertAlignment(call.getString("alignment"))
        let attribute = implementation.convertAttribute(call.getString("attribute"))
        let textSize = implementation.convertTextSize(call.getString("textSize"))

        implementation.printFormattedText(printerInfo: printer, text: text, alignment: alignment, attribute: attribute, textSize: textSize) { result in
            switch result {
            case .success:
                call.resolve()
            case .failure(let error):
                call.reject(error.localizedDescription)
            }
        }
    }

    @objc func printBase64Image(_ call: CAPPluginCall) {
        guard let printer = call.getObject("printer"),
              let base64Image = call.getString("base64Image") else {
            call.reject("Missing required parameters: printer, base64Image")
            return
        }

        let alignment = implementation.convertAlignment(call.getString("alignment"))
        let width = call.getInt("width") ?? 384

        implementation.printBase64Image(printerInfo: printer, base64Image: base64Image, alignment: alignment, width: width) { result in
            switch result {
            case .success:
                call.resolve()
            case .failure(let error):
                call.reject(error.localizedDescription)
            }
        }
    }

    @objc func printBarcode(_ call: CAPPluginCall) {
        guard let printer = call.getObject("printer"),
              let data = call.getString("data") else {
            call.reject("Missing required parameters: printer, data")
            return
        }

        let barcodeType = implementation.convertBarcodeType(call.getString("barcodeType"))

        implementation.printBarcode(printerInfo: printer, data: data, barcodeType: barcodeType) { result in
            switch result {
            case .success:
                call.resolve()
            case .failure(let error):
                call.reject(error.localizedDescription)
            }
        }
    }

    @objc func printQRCode(_ call: CAPPluginCall) {
        guard let printer = call.getObject("printer"),
              let data = call.getString("data") else {
            call.reject("Missing required parameters: printer, data")
            return
        }

        let size = call.getInt("size") ?? 6

        implementation.printQRCode(printerInfo: printer, data: data, size: size) { result in
            switch result {
            case .success:
                call.resolve()
            case .failure(let error):
                call.reject(error.localizedDescription)
            }
        }
    }

    @objc func feedLine(_ call: CAPPluginCall) {
        guard let printer = call.getObject("printer") else {
            call.reject("Missing required parameter: printer")
            return
        }

        let lines = call.getInt("lines") ?? 1

        implementation.feedLine(printerInfo: printer, lines: lines) { result in
            switch result {
            case .success:
                call.resolve()
            case .failure(let error):
                call.reject(error.localizedDescription)
            }
        }
    }

    @objc func cutPaper(_ call: CAPPluginCall) {
        guard let printer = call.getObject("printer") else {
            call.reject("Missing required parameter: printer")
            return
        }

        implementation.cutPaper(printerInfo: printer) { result in
            switch result {
            case .success:
                call.resolve()
            case .failure(let error):
                call.reject(error.localizedDescription)
            }
        }
    }

    @objc func openCashBox(_ call: CAPPluginCall) {
        guard let printer = call.getObject("printer") else {
            call.reject("Missing required parameter: printer")
            return
        }

        implementation.openCashBox(printerInfo: printer) { result in
            switch result {
            case .success:
                call.resolve()
            case .failure(let error):
                call.reject(error.localizedDescription)
            }
        }
    }

    @objc func printBatch(_ call: CAPPluginCall) {
        guard let printer = call.getObject("printer"),
              let items = call.getArray("items") as? [[String: Any]] else {
            call.reject("Missing required parameters: printer, items")
            return
        }

        executeBatchItem(printer: printer, items: items, index: 0, call: call)
    }

    private func executeBatchItem(printer: [String: Any], items: [[String: Any]], index: Int, call: CAPPluginCall) {
        guard index < items.count else {
            call.resolve()
            return
        }

        let item = items[index]
        guard let type = item["type"] as? String else {
            call.reject("Batch item \(index) missing type")
            return
        }

        let batchCallback: PrintCallback = { [weak self] result in
            switch result {
            case .success:
                self?.executeBatchItem(printer: printer, items: items, index: index + 1, call: call)
            case .failure(let error):
                call.reject("Batch item \(index) failed: \(error.localizedDescription)")
            }
        }

        switch type {
        case "text":
            guard let text = item["text"] as? String else {
                call.reject("Batch item \(index) missing text")
                return
            }
            implementation.printText(printerInfo: printer, text: text, callback: batchCallback)

        case "formattedText":
            guard let text = item["text"] as? String else {
                call.reject("Batch item \(index) missing text")
                return
            }
            let alignment = implementation.convertAlignment(item["alignment"] as? String)
            let attribute = implementation.convertAttribute(item["attribute"] as? String)
            let textSize = implementation.convertTextSize(item["textSize"] as? String)
            implementation.printFormattedText(printerInfo: printer, text: text, alignment: alignment, attribute: attribute, textSize: textSize, callback: batchCallback)

        case "image":
            guard let base64Image = item["base64Image"] as? String else {
                call.reject("Batch item \(index) missing base64Image")
                return
            }
            let alignment = implementation.convertAlignment(item["alignment"] as? String)
            let width = item["width"] as? Int ?? 384
            implementation.printBase64Image(printerInfo: printer, base64Image: base64Image, alignment: alignment, width: width, callback: batchCallback)

        case "barcode":
            guard let data = item["data"] as? String else {
                call.reject("Batch item \(index) missing data")
                return
            }
            let barcodeType = implementation.convertBarcodeType(item["barcodeType"] as? String)
            implementation.printBarcode(printerInfo: printer, data: data, barcodeType: barcodeType, callback: batchCallback)

        case "qrcode":
            guard let data = item["data"] as? String else {
                call.reject("Batch item \(index) missing data")
                return
            }
            let size = item["size"] as? Int ?? 6
            implementation.printQRCode(printerInfo: printer, data: data, size: size, callback: batchCallback)

        case "feedLine":
            let lines = item["lines"] as? Int ?? 1
            implementation.feedLine(printerInfo: printer, lines: lines, callback: batchCallback)

        case "cutPaper":
            implementation.cutPaper(printerInfo: printer, callback: batchCallback)

        default:
            call.reject("Unknown batch item type: \(type)")
        }
    }

    @objc func getUsbDevices(_ call: CAPPluginCall) {
        let devices = implementation.getUsbDevices()
        call.resolve(["devices": devices])
    }

    @objc func getBluetoothDevices(_ call: CAPPluginCall) {
        implementation.getBluetoothDevices { devices in
            call.resolve(["devices": devices])
        }
    }

    @objc func getPrinters(_ call: CAPPluginCall) {
        var allDevices: [[String: Any]] = []

        allDevices.append(contentsOf: implementation.getUsbDevices())

        implementation.getBluetoothDevices { bluetoothDevices in
            allDevices.append(contentsOf: bluetoothDevices)
            call.resolve(["devices": allDevices])
        }
    }
}
