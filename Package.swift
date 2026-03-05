// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "CapPrinterPlugin",
    platforms: [.iOS(.v15)],
    products: [
        .library(
            name: "CapPrinterPlugin",
            targets: ["CapacitorPrinterPluginPlugin"])
    ],
    dependencies: [
        .package(url: "https://github.com/ionic-team/capacitor-swift-pm.git", from: "8.0.0")
    ],
    targets: [
        .target(
            name: "CapacitorPrinterPluginPlugin",
            dependencies: [
                .product(name: "Capacitor", package: "capacitor-swift-pm"),
                .product(name: "Cordova", package: "capacitor-swift-pm")
            ],
            path: "ios/Sources/CapacitorPrinterPluginPlugin"),
        .testTarget(
            name: "CapacitorPrinterPluginPluginTests",
            dependencies: ["CapacitorPrinterPluginPlugin"],
            path: "ios/Tests/CapacitorPrinterPluginPluginTests")
    ]
)