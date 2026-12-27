# Setup & Platform Notes

## Gradle Dependencies

Add the artifacts you need in your shared `commonMain.dependencies` block:

```kotlin
val edgertVersion = "<latest-version>"

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.shadadman:edgert-core:$edgertVersion")
            implementation("io.github.shadadman:edgert-preprocessing:$edgertVersion")   // optional
            implementation("io.github.shadadman:edgert-postprocessing:$edgertVersion")  // optional
        }
    }
}
```

| Artifact | Purpose |
| :--- | :--- |
| `io.github.shadadman:edgert-core` | Core runtime, fluent builder API, `ModelSource`, `Tensor`, `WarmUpEngine`, engine wrappers |
| `io.github.shadadman:edgert-preprocessing` | `ImageBitmap` / `ByteArray` scaling, cropping, rotating, and normalization to `TensorBuffer` |
| `io.github.shadadman:edgert-postprocessing` | `ReshapePostProcessing` and `Normalization` bounding-box extensions |

## Supported Targets

| Target | `TFLITE` | `LITERT` | `EXECUTORCH` | `SKAINET` |
| :--- | :---: | :---: | :---: | :---: |
| Android (`minSdk 24+`) | Yes | Yes | Yes | Yes |
| iOS `iosArm64` | Yes | Yes | Yes | Yes |
| iOS `iosSimulatorArm64` | Yes | Yes | Yes | Yes |
| iOS `iosX64` (Intel Sim) | Yes | Yes | Yes | **No** (throws `UnsupportedOperationException`) |

## Android Setup

No manual initialization is required. `edgert-core` registers `org.kmp.playground.edgert.AppContextInject` via `androidx.startup.InitializationProvider` in its manifest, automatically supplying the Android `Context` needed for asset loading and temporary files.

If your app removes `androidx.startup.InitializationProvider` from its merged manifest, ensure `AppContext.setUp(context)` is handled before calling `EdgeRt`.

## iOS Setup

### TFLite & LiteRT (CocoaPods)

In `iosApp/Podfile`, include the TensorFlow Lite pods with deployment target `17.0`:

```ruby
target 'iosApp' do
  use_frameworks!
  platform :ios, '17.0'
  pod 'TensorFlowLiteObjC'
  pod 'TensorFlowLiteObjC/Metal'
  pod 'TensorFlowLiteObjC/CoreML'
end
```

### ExecuTorch (SwiftPM)

The library module declares the Swift Package dependency:
- URL: `https://github.com/pytorch/executorch.git`
- Branch: `swiftpm-1.3.1`
- Product: `executorch`
- Minimum iOS deployment target: `17.0`

### SKaiNET

No CocoaPods or SwiftPM entries are required; SKaiNET runs as pure Kotlin Multiplatform code on `android`, `iosArm64`, and `iosSimulatorArm64`.

## Verification Checklist for Consumer Apps

1. Confirm `edgert-core` is on `commonMain.dependencies` (plus `edgert-preprocessing` / `edgert-postprocessing` if used).
2. On iOS with `SKAINET`, ensure your Xcode/Gradle target is `iosArm64` or `iosSimulatorArm64`, not `iosX64`.
3. For model paths passed to `EdgeRt.load("files/...")`, verify the file exists under `composeResources/files/` (or use `EdgeRtModel.fromFile(path)` for downloaded/disk files).
4. Verify your Android build compiles with `minSdk >= 24` and JVM target `11` or higher.
