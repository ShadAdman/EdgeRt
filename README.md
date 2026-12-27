[![License](https://img.shields.io/badge/License-0BSD-informational.svg)](https://opensource.org/licenses/0BSD)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-blue.svg?style=flat-square&logo=kotlin)](https://kotlinlang.org/)
[![Gradle](https://img.shields.io/badge/Gradle-8.x-green.svg?style=flat-square&logo=gradle)](https://gradle.org/)

![](edgert.jpg)

## Load. Input. Output. Run.

On-device ML in Kotlin Multiplatform shouldn't take 40 lines of tensor boilerplate. With EdgeRt's builder API, running any model is four words:

```kotlin
val result = EdgeRt
    .load("files/model.tflite")
    .input(inputData)
    .output()
    .run()
```

- **`.load(...)`** — initialize any model from a resource path, `ModelSource`, or `ByteArray`
- **`.input(...)`** — pass your input buffer/array directly, or inspect the model's input `Tensor` in a lambda
- **`.output(...)`** — call `.output()` to auto-allocate every output tensor, or pass your own containers
- **`.run()`** — execute inference and return a typed `EdgeRtResult` (auto-closing one-shot runs automatically)

Every section in this README and in our docs follows the same simple 3-question philosophy: **What?** · **Where?** · **How?**

---

## Two Inference Worlds. One API.

EdgeRt is built around the two workloads mobile developers ship most:

| Workload | Models | Engine(s) |
| --- | --- | --- |
| **On-Device LLMs (Text)** | **Qwen, Gemma** *(and other open-weight LLMs)* | **SKaiNET** *(pure Kotlin Multiplatform)* |
| **Detection & Segmentation** | Detection & segmentation models (`.tflite`, `.pte`) | **TFLite**, **LiteRT**, **ExecuTorch** |

### **On-Device LLMs (Text) — Qwen & Gemma with SKaiNET**

**Run Qwen and Gemma right on the device in pure Kotlin Multiplatform — no C++ wrapper headaches.**

```kotlin
// Load once, run across every prompt/token step
val llm = EdgeRt
    .load("files/qwen-2.5.onnx") // or "files/gemma-2b.onnx"
    .runtime(RuntimeType.SKAINET)
    .threads(4)
    .delegate(DelegateType.CPU)
    .build()

llm.use { model ->
    val logits = model
        .input(promptTokenIds)
        .output()
        .run()
        .floatArray(0)
    // Pick the next token (argmax / sampling) and decode with your tokenizer
}
```

> [!TIP]
> **SKaiNET** supports pure Kotlin Multiplatform execution on Android, `iosArm64`, and `iosSimulatorArm64` (`iosX64` is not supported). Place your exported **Qwen** or **Gemma** model under `composeResources/files/` and feed tokenized input IDs (`LongArray`) or embeddings (`FloatArray`).

### Detection & Segmentation — TFLite, LiteRT & ExecuTorch

Run detection and segmentation models using the exact same 4-call builder flow:

```kotlin
val result = EdgeRt
    .load("files/segmentation.tflite")
    .runtime(RuntimeType.LITERT) // TFLITE, LITERT, or EXECUTORCH (.pte)
    .input(scaledImageBuffer)
    .output()
    .run()

val mask = result.floatArray(0)
```

---

## About

### What?

`EdgeRt` runs **on-device LLMs (Qwen, Gemma)** and **detection & segmentation models** natively on mobile devices with Kotlin Multiplatform. It abstracts platform differences (JNI on Android, C/ObjC/Swift on iOS) behind one unified builder API without sacrificing native performance.

`EdgeRt` is split into 3 focused artifacts so you only pull in what you need:
- **`edgert`**: The core runtime, builder API, and model management.
- **`preprocessing`**: Image preprocessing utilities for detection & segmentation (Text/Audio helpers coming soon).
- **`postprocessing`**: Output reshaping, bounding-box/mask normalization, COCO helpers, and NMS.

### Where?

Use `EdgeRt` in any Kotlin Multiplatform or Compose Multiplatform project targeting Android and iOS when you want to run:
- **Text / LLM inference** (**Qwen**, **Gemma**) via **SKaiNET**
- **Detection & Segmentation inference** via **TFLite**, **LiteRT**, or **ExecuTorch**

—all side by side with `composeResources` and one consistent API.

### How?

Start with the 4-call builder API for one-shot inference, or call `.build()` to keep a model loaded across frames or token generation steps. Key capabilities:

- Works with Compose Multiplatform `composeResources`
- No more 16kb page-size issues on Android
- **Featured: Pure Kotlin Multiplatform LLMs (Qwen / Gemma) via SKaiNET** ([SKaiNET-developers/skainet](https://github.com/SKaiNET-developers/skainet)) on Android, `iosArm64`, and `iosSimulatorArm64` (`iosX64` is not supported)
- **Detection & Segmentation** across **TFLite**, **LiteRT**, and **ExecuTorch** (PyTorch Mobile successor — [Export PyTorch / LLMs to `.pte`](https://github.com/pytorch/executorch#quick-start))
- Built-in output reshaping, normalization (`YOLO`, `COCO`, `PascalVOC`, `TF`), and NMS via `postprocessing`
- Built-in image preprocessing via `preprocessing`
- Hardware acceleration (`.delegate(...)`): GPU and NNAPI on Android, Metal and CoreML on iOS
- Precision and quantization controls: `.allowFp16(...)`, `.allowQuantized(...)`
- Inference preference controls: `SUSTAINED_SPEED`, `FAST_SINGLE_ANSWER`

Quick example links:
- **LLM (Qwen & Gemma) — SKaiNET sample**: [SkainetExample.kt](sample/src/commonMain/kotlin/org/kmp/playground/edgert/sample/skainet/SkainetExample.kt)
- **Image / Vision — TFLite sample**: [TFLiteObjectDetectionExample.kt](sample/src/commonMain/kotlin/org/kmp/playground/edgert/sample/object_detection/tflite/TFLiteObjectDetectionExample.kt)
- **Image / Vision — LiteRT sample**: [LiteRTObjectDetectionExample.kt](sample/src/commonMain/kotlin/org/kmp/playground/edgert/sample/object_detection/litert/LiteRTObjectDetectionExample.kt)
- **Image / Vision — ExecuTorch sample**: [UltraNetExample.kt](sample/src/commonMain/kotlin/org/kmp/playground/edgert/sample/face_detection/executorch/UltraNetExample.kt)
- **Live Detection (Kamera library)**: [Util.mobile.kt](https://github.com/Kashif-E/Kamera/blob/main/Sample/src/mobileMain/kotlin/org/company/app/Util.mobile.kt)

---

## Supported Engines

### What?

EdgeRt supports four native inference engines behind the same builder API:

| Engine | Primary Workload | Model Format(s) | What It's For |
| --- | --- | --- | --- |
| **SKaiNET** *(Featured for LLMs)* | **LLMs / Text (Qwen, Gemma)** | `.safetensors`, `.gguf` *(and `.onnx`)* | A **pure Kotlin Multiplatform** AI engine and tensor runtime. Built to run **Qwen**, **Gemma**, and other quantized open-weight LLMs directly inside KMP without native C++ runtime wrappers. |
| **TFLite** | **Detection & Segmentation** | `.tflite` | The classic, battle-tested runtime for **TensorFlow Lite** detection and segmentation models. Broad compatibility, mature delegates (GPU/NNAPI on Android, Metal/CoreML on iOS), and fine-grained options (`.allowFp16()`, `.allowQuantized()`, `.inferencePreference()`). |
| **LiteRT** | **Detection & Segmentation** | `.tflite` | Google's **next-generation successor to TensorFlow Lite**. Runs the same `.tflite` detection & segmentation models with modern optimizations—a great default for new Android projects. |
| **ExecuTorch** | **Detection & Segmentation** | `.pte` (PyTorch) | Meta's **official on-device runtime for PyTorch** (replacing deprecated PyTorch Mobile). Run PyTorch detection & segmentation models natively with `.pte`. |

### Where?

There is no single universal AI model format—different ecosystems export models differently, and each engine runs its own format natively and efficiently:
- **LLMs (Qwen, Gemma — `.onnx` / `.safetensors` / `.gguf`)** → **SKaiNET**
- **Detection & Segmentation (`.tflite`)** → **TFLite** or **LiteRT**
- **Detection & Segmentation (`.pte`)** → **ExecuTorch**

You can run an on-device **Qwen/Gemma LLM** and a **detection & segmentation model** side by side in the same KMP app through one API.

### How?

Swap engines with a single `.runtime(...)` call:

```kotlin
// LLM (Qwen / Gemma) with SKaiNET
val llmResult = EdgeRt
    .load("files/qwen-2.5.onnx")
    .runtime(RuntimeType.SKAINET)
    .input(promptTokenIds)
    .output()
    .run()

// Detection & Segmentation with LiteRT (or TFLITE / EXECUTORCH)
val segResult = EdgeRt
    .load("files/segmentation.tflite")
    .runtime(RuntimeType.LITERT)
    .input(imageBuffer)
    .output()
    .run()
```

---

## Installation

### What?

Gradle artifacts for the core runtime and optional preprocessing/postprocessing utilities, plus CocoaPods setup for iOS TFLite/LiteRT support.

### Where?

Add dependencies in your shared `commonMain.dependencies` block. On iOS, add the CocoaPods entries inside `iosApp/Podfile` only if you use **TFLite** or **LiteRT**.

### How?

```gradle
implementation("io.github.shadadman:edgert-core:$version")
implementation("io.github.shadadman:edgert-preprocessing:$version")
implementation("io.github.shadadman:edgert-postprocessing:$version")
```

#### iOS Setup *(only for TFLite & LiteRT — SPM removes this requirement)*

Create or update `iosApp/Podfile`:

```ruby
target 'iosApp' do
  use_frameworks!
  platform :ios, '17.0'
  pod 'TensorFlowLiteObjC'
  pod 'TensorFlowLiteObjC/Metal'
  pod 'TensorFlowLiteObjC/CoreML'
end
```

---

## Loading a Model (`.load()`)

### What?

Loading reads your model file into the chosen runtime and configures execution options such as CPU threads, hardware delegation, and precision.

### Where?

Place your model file (e.g., `.tflite`, `.pte`, `.onnx`) in `composeResources/files/` so Compose Multiplatform exposes it on every target. Use `EdgeRtModel.fromFile(path)` instead when loading large models from disk to avoid copying the entire file into RAM (uses memory-mapping on Android/JVM and native file loading on iOS).

### How?

```kotlin
// From composeResources (standard)
EdgeRt
    .load("files/efficientdet-lite2.tflite")
    .runtime(RuntimeType.LITERT)
    .threads(4)
    .delegate(DelegateType.NNAPI_COREML)
    .allowFp16(true)
    .input(inputData)
    .output()
    .run()

// From a file path (memory-mapped / high performance)
EdgeRt
    .load(EdgeRtModel.fromFile(modelPath))
    .runtime(RuntimeType.TFLITE)
    .input(inputData)
    .output()
    .run()
```

Available builder configuration methods:
- `.runtime(...)`: `TFLITE`, `LITERT`, `EXECUTORCH`, or `SKAINET`
- `.threads(count)`: number of CPU threads (default `4`)
- `.delegate(...)`: hardware acceleration (`CPU`, `GPU_METAL`, `NNAPI_COREML`)
- `.allowFp16(enabled)`: allow FP16 precision for FP32 models when supported by hardware
- `.inferencePreference(...)`: speed vs accuracy (`FAST_SINGLE_ANSWER`, `SUSTAINED_SPEED`, `PLATFORM_DEFAULT`)
- `.allowQuantized(enabled)`: enable or disable quantized model inference

> [!IMPORTANT]
> The following options are not customizable in **LiteRT (Android)**, so setting them has no effect there:
> - `.inferencePreference(...)`
> - `.allowQuantized(...)`
> - `.allowFp16(...)`

---

## Preparing Input & Sizes (`.input()`)

### What?

ML models do not accept raw images or arbitrary objects—they expect **tensors** with a fixed shape and data type (for example, `[1, 448, 448, 3]` for batch size `1`, width `448`, height `448`, and `3` RGB color channels).

To calculate the byte size of an image input buffer:
- **Unnormalized (`UINT8`, 1 byte per channel):** `batch * width * height * channels * 1`
- **Normalized (`FLOAT32`, 4 bytes per channel):** `batch * width * height * channels * 4`

> [!IMPORTANT]
> When `normalize = true` in `preprocessing`, pixels are converted from 8-bit integers (`[0, 255]`) to 32-bit floats (`[0.0, 1.0]`). This quadruples the buffer size from 1 byte per channel to **4 bytes per channel**. Only set `normalize = true` for models that expect float inputs in `[0.0, 1.0]`.

### Where?

You need input preparation before every inference call. Use [Netron](https://netron.app/) (or inspect `tensor.shape` and `tensor.dataType` inside `.input { tensor -> ... }`) to check your model's exact input dimensions and data type.

> [!TIP]
> If your model's input shape is fixed and you already know the dimensions, you can store them as constants instead of querying them on every frame.

### How?

#### TFLite, LiteRT, and ExecuTorch *(Detection & Segmentation — same `ByteBuffer` flow)*

These three engines share the same image preprocessing workflow using the **`preprocessing`** module. Pass a prepared buffer directly, or use a lambda to read the model's `tensor.shape` automatically:

```kotlin
val inputImage = imageResource(Res.drawable.example_model_input)

val result = EdgeRt
    .load("files/segmentation.tflite")
    .runtime(RuntimeType.LITERT) // or TFLITE / EXECUTORCH (.pte)
    .input { tensor ->
        val width = tensor.shape[1]
        val height = tensor.shape[2]
        val channels = tensor.shape[3] // usually 3 (RGB)
        val bytesPerChannel = 1 // use 4 when normalize = true (FLOAT32)
        val modelInputSize = width * height * channels * bytesPerChannel

        inputImage.imageToScaledByteBuffer(
            inputWidth = width,
            inputHeight = height,
            inputAllocateSize = modelInputSize,
            normalize = false
        )
    }
    .output()
    .run()
```

For cropping, rotating, and resizing in one step, use the `preprocess` DSL:

```kotlin
val inputBuffer = inputImage.preprocess(allocateSize = 640 * 640 * 3 * 4) {
    rotate(90f)
    crop(x = 0, y = 0, width = 300, height = 300)
    resize(width = 640, height = 640)
    normalize = true
}
```

#### **SKaiNET *(LLMs: Qwen & Gemma — token IDs / typed arrays)***

**For LLMs like Qwen and Gemma, pass tokenized input IDs (`LongArray`) — or embeddings (`FloatArray`) matching the model's input tensor shape:**

```kotlin
// Qwen / Gemma tokenized prompt IDs from your tokenizer
val promptTokenIds: LongArray = tokenizer.encode("Explain Kotlin Multiplatform in one line.")

val result = EdgeRt
    .load("files/qwen-2.5.onnx") // or "files/gemma-2b.onnx"
    .runtime(RuntimeType.SKAINET)
    .input(promptTokenIds)
    .output()
    .run()
```

---

## Preparing Output & Sizes (`.output()`)

### What?

Every ML model writes its predictions into one or more output tensors with a specific shape and data type:
- **LLMs (Qwen, Gemma via SKaiNET):** Output **logits** (scores over the vocabulary) so you can pick the next token ID via `argMax` or sampling and decode it back to text.
- **Detection & Segmentation (TFLite, LiteRT, ExecuTorch):** Output **segmentation masks** (e.g., `[1, 256, 256, numClasses]`) or bounding boxes (e.g., `[1, 25, 4]`).

### Where?

Every inference needs a container for each output tensor:
- Use **`.output()`** when you want EdgeRt to auto-allocate correctly sized typed arrays from the model's output tensor metadata—zero boilerplate.
- Use **`.output(container)`** when you want to pre-allocate and reuse your own nested or flat arrays across frames (for example, to avoid extra allocations in live camera detection).

### How?

#### Option A: Auto-allocate (works identically on all 4 engines)

```kotlin
val result = EdgeRt
    .load("files/efficientdet-lite2.tflite")
    .input(inputBuffer)
    .output()
    .run()

val predictions = result.floatArray(0)
val shape = result.shapeOf(0)
```

#### Option B: Custom pre-allocated containers

```kotlin
// Single output container matching [1, 25, 4]
val modelOutput = Array(1) { Array(25) { FloatArray(4) } }

EdgeRt
    .load("files/efficientdet-lite2.tflite")
    .input(inputBuffer)
    .output(modelOutput)
    .run()

// Multiple outputs (e.g., ExecuTorch UltraNet with scores + boxes)
val scores = FloatArray(4420 * 2)
val boxes = FloatArray(4420 * 4)

EdgeRt
    .load("files/ultranet.pt")
    .runtime(RuntimeType.EXECUTORCH)
    .input(inputBuffer)
    .output(scores, boxes)
    .run()
```

> [!TIP]
> You can inspect every output tensor's shape in [Netron](https://netron.app/) or via `runner.getOutputTensor(index).shape`. For SKaiNET, `.output()` automatically creates the right `FloatArray` / typed array size from the ONNX graph's output metadata.

---

## Running Inference & Reusing Models (`.run()` & `.build()`)

### What?

`.run()` executes inference and returns an `EdgeRtResult` containing all outputs and their shapes. `.build()` initializes the runtime once and returns a reusable `AutoCloseable` `EdgeRtRunner`.

### Where?

- Use the one-shot **`.load(...).input(...).output().run()`** chain for single predictions—EdgeRt automatically closes the temporary interpreter so you never leak memory.
- Use **`.build()`** for live camera streams, loops, or screens that run the same model repeatedly without paying model-loading overhead on every frame.

### How?

#### One-shot inference (auto-closes)

```kotlin
val result = EdgeRt
    .load("files/model.tflite")
    .input(inputBuffer)
    .output()
    .run()

val firstOutput = result.floatArray(0)
```

#### Reusable runner (multiple inferences)

```kotlin
val runner = EdgeRt
    .load("files/efficientdet-lite2.tflite")
    .runtime(RuntimeType.LITERT)
    .delegate(DelegateType.NNAPI_COREML)
    .threads(4)
    .build()

runner.use { model ->
    val result = model
        .input(frameBuffer)
        .output()
        .run()
    val detections = result.floatArray(0)
}
```

Multiple inputs and outputs work the same way:

```kotlin
val result = EdgeRt
    .load("files/multi-io-model.tflite")
    .input(inputA, inputB)
    .output(outputA, outputB)
    .run()
```

> [!NOTE]
> The legacy `EdgeRt.init(...)` / `EdgeRt.run(...)` / `EdgeRt.close()` and `EdgeRtClass` methods remain available for backwards compatibility.

---

## Warm-Up & Wake-Up

### What?

Many ML runtimes and hardware delegates initialize heavy math kernels lazily on the **first** inference, causing a slow "cold start".
- **`.wakeUp()`** triggers lightweight delegate initialization and pre-touches tensors without running full inference.
- **`.warmUp(iterations, inputProvider)`** runs dry-run inferences to prime execution paths and memory caches.

### Where?

Use `.wakeUp()` when opening a screen before the user starts capturing. Use `.warmUp()` before real-time experiences (like live camera detection) where the very first frame should feel as fast as the hundredth.

### How?

```kotlin
val runner = EdgeRt
    .load("files/efficientdet-lite2.tflite")
    .runtime(RuntimeType.LITERT)
    .wakeUp()
    .warmUp(
        iterations = 5,
        inputProvider = ImageInputProvider(inputBuffer)
    )
    .build()
```

---

## Reshaping Output

### What?

Reshaping (permuting axes) reorganizes a multi-dimensional output tensor without changing its underlying values—for example, transposing `[1, 84, 8400]` into `[1, 8400, 84]`.

### Where?

Use reshaping when a model (commonly **YOLOv8** and similar detectors) outputs data in a channel-first/transposed layout where iterating over each detection box directly would otherwise be awkward or slow.

### How?

Use `ReshapePostProcessing` from the **`postprocessing`** module:

```kotlin
val reshaper = ReshapePostProcessing(
    originalShape = intArrayOf(1, 84, 8400),
    targetShape = intArrayOf(1, 8400, 84)
)
val reshaped = reshaper.permute(rawOutput, intArrayOf(0, 2, 1))
```

---

## Quantization

### What?

[Quantization](https://huggingface.co/docs/optimum/en/concept_guides/quantization) compresses a model's weights and/or activations from high-precision 32-bit floats (`FP32`) down to smaller formats like `FP16`, `INT8`, or `UINT8`.

### Where?

Quantized models are ideal on mobile and edge devices because they take up less disk space, use less RAM, and run noticeably faster on CPUs and NPUs—at the cost of a small, usually negligible drop in accuracy. Keep in mind:
- **Quantized models** often expect `UINT8` inputs (`[0, 255]`, `normalize = false`, 1 byte per channel).
- **Float models** often expect `FLOAT32` inputs (`[0.0, 1.0]`, `normalize = true`, 4 bytes per channel).

### How?

Control quantization and FP16 precision directly in the builder *(supported on TFLite)*:

```kotlin
val result = EdgeRt
    .load("files/model.tflite")
    .runtime(RuntimeType.TFLITE)
    .allowQuantized(true)
    .allowFp16(true) // Allow FP16 math for FP32 models if hardware supports it
    .input(inputBuffer)
    .output()
    .run()
```

---

## Normalization (Bounding-Box Rescaling)

### What?

Normalization in postprocessing rescales bounding-box coordinates produced in **model input space** (e.g., `448 × 448` or `[0, 1]`) back into the **original image pixel coordinates** (e.g., `1920 × 1080`).

### Where?

You need this whenever you draw detection boxes or crop regions on the original image whose dimensions differ from the resized image you passed into the model.

### How?

Use `Normalization` from the **`postprocessing`** module:

```kotlin
val normalizedBox = Normalization(
    originalImageHeight = 1080f,
    originalImageWidth = 2010f,
    modelImagWidth = 448f,
    modelImageHeight = 448f
).YOLO(
    center_x = 20f,
    center_y = 20f,
    width = 100f,
    height = 120f
)
```

Other supported formats:
- `Normalization.pascalVOC(x_min, y_min, x_max, y_max)`
- `Normalization.coco(x, y, width, height)`
- `Normalization.yolo(cx, cy, width, height)`
- `Normalization.tfObjectDetection(top, left, bottom, right)`
- `Normalization.tfRecordVariant(x_min, y_min, x_max, y_max)`

---

## What's Next

- Support for NLP and Audio preprocessing
- Support Kotlin/Native

## License

```
Copyright (c) 2025 EdgeRt

Permission to use, copy, modify, and/or distribute this software for any purpose
with or without fee is hereby granted.

THE SOFTWARE IS PROVIDED "AS IS" AND THE AUTHOR DISCLAIMS ALL WARRANTIES
WITH REGARD TO THIS SOFTWARE INCLUDING ALL IMPLIED WARRANTIES OF
MERCHANTABILITY AND FITNESS. IN NO EVENT SHALL THE AUTHOR BE LIABLE FOR
ANY SPECIAL, DIRECT, INDIRECT, OR CONSEQUENTIAL DAMAGES OR ANY DAMAGES
WHATSOEVER RESULTING FROM LOSS OF USE, DATA OR PROFITS, WHETHER IN AN
ACTION OF CONTRACT, NEGLIGENCE OR OTHER TORTIOUS ACTION, ARISING OUT OF
OR IN CONNECTION WITH THE USE OR PERFORMANCE OF THIS SOFTWARE.
```
