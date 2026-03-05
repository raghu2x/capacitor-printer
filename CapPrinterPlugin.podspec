require 'json'

package = JSON.parse(File.read(File.join(__dir__, 'package.json')))

Pod::Spec.new do |s|
  s.name = 'CapPrinterPlugin'
  s.version = package['version']
  s.summary = package['description']
  s.license = package['license']
  s.homepage = package['repository']['url']
  s.author = package['author']
  s.source = { :git => package['repository']['url'], :tag => s.version.to_s }
  s.source_files = 'ios/Sources/**/*.{swift,h,m,c,cc,mm,cpp}'
  s.ios.deployment_target = '15.0'
  s.dependency 'Capacitor'
  s.swift_version = '5.1'
  s.vendored_libraries = 'ios/Sources/CapacitorPrinterPlugin/SDK/libPrinterSDK.a'
  s.preserve_paths = 'ios/Sources/CapacitorPrinterPlugin/SDK/Headers/*.h'
  s.pod_target_xcconfig = {
    'HEADER_SEARCH_PATHS' => '"$(PODS_TARGET_SRCROOT)/ios/Sources/CapacitorPrinterPlugin/SDK/Headers"',
    'OTHER_LDFLAGS' => '-ObjC'
  }
  s.frameworks = 'ExternalAccessory', 'CoreBluetooth'
end
