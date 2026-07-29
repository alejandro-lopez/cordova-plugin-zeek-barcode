# Zeek Cordova barcode scanner

A source-only Cordova plugin preserving `cordova.plugins.barcodeScanner.scan(success, failure, options)`. Android uses Camera2 and the pure-Java ZXing core, so the plugin adds no ELF libraries. iOS uses AVFoundation and adds no third-party binary. A successful scan returns `{ text, format, cancelled: false }`; user cancellation returns `{ text: "", format: "", cancelled: true }`. Camera denial calls the failure callback.

## Supported contract

Formats: `QR_CODE`, `CODE_39`, `CODE_93`, and `CODE_128`. Options: `showTorchButton`, `preferFrontCamera`, `showFlipCameraButton`, `prompt`, `disableAnimations`, `disableSuccessBeep`, `resultDisplayDuration`, and comma-separated or array `formats`. Android and iOS both honor every option except Android's `disableSuccessBeep`, where no beep is emitted at all, and `disableAnimations`, because the Android Activity transition is controlled by Cordova/the host theme.

Set the camera permission message while installing:

```sh
cordova plugin add 'https://github.com/alejandro-lopez/cordova-plugin-zeek-barcode.git#REVISION' --variable CAMERA_USAGE_DESCRIPTION='Usamos la cámara para escanear códigos.'
```

`REVISION` must be a full commit SHA. Never deploy a branch or floating tag. Upgrade by removing the old revision, adding the new SHA, and preparing platforms again:

```sh
cordova plugin rm cordova-plugin-zeek-barcode
cordova plugin add 'https://github.com/alejandro-lopez/cordova-plugin-zeek-barcode.git#NEW_FULL_SHA' --variable CAMERA_USAGE_DESCRIPTION='Usamos la cámara para escanear códigos.'
cordova prepare
```

## Local gates

```sh
npm test
npm run eval
```

The eval reads the real `typescript/BarCodeScanner.ts` call, fails when an option or format is not implemented by the bridge, and prints the measured contract coverage. Native mapping suites live in `tests/android` and `tests/ios` for inclusion in the generated Cordova test projects.

## Bitrise build and diagnosis

Use Cordova Android 14+ and install Android SDK platform 36 before preparing the project. Use Xcode with iOS 13 support and Cordova iOS 7.1.1+.

```sh
npm ci
npx cordova telemetry off
npx cordova platform rm android ios || true
npx cordova platform add android@14
npx cordova platform add ios@7.1.1
npx cordova prepare
npx cordova build android --release -- --packageType=bundle
npx cordova build ios --release --device --buildFlag='IPHONEOS_DEPLOYMENT_TARGET=13.0' --buildFlag='CODE_SIGNING_ALLOWED=NO'
cordova-plugin-zeek-barcode/scripts/check-16k-alignment.sh platforms/android/app/build/outputs/bundle/release/app-release.aab
```

Useful Bitrise diagnostics:

```sh
npx cordova requirements
sdkmanager --list | grep 'platforms;android-36'
./platforms/android/gradlew -p platforms/android :app:dependencies
xcodebuild -version
unzip -l platforms/android/app/build/outputs/bundle/release/app-release.aab | grep 'lib/.*\.so'
llvm-readelf -l path/to/library.so | grep LOAD
```

For device acceptance, run the native suites and scan generated fixtures for each of the four formats. Verify cancel, denied permission, front/back selection, flip, and torch on physical devices because simulators cannot prove camera behavior. The scanner logs no barcode payload, keeping scanned identifiers out of CI output.
