---
name: edgert
description: >-
  Guide for integrating and using EdgeRt, a Kotlin Multiplatform (Android & iOS)
  on-device ML inference library with a unified fluent builder API supporting
  SKaiNET (LLMs like Qwen/Gemma), TFLite, LiteRT, and ExecuTorch, plus image
  preprocessing and output postprocessing. Use when adding EdgeRt dependencies,
  loading ML models, running inference, preprocessing images, reshaping outputs,
  or normalizing bounding boxes in a KMP or Compose Multiplatform project.
---

# EdgeRt Agent Skill

EdgeRt wraps four native on-device ML runtimes behind one Kotlin Multiplatform fluent builder API:

```kotlin
val result = EdgeRt
    .load("files/model.tflite")
    .input(inputData)
    .output()
    .run()
```

## Quick Setup

Add only the artifacts you need to `commonMain.dependencies`:

```kotlin
implementation("io.github.shadadman:edgert-core:$version")
implementation("io.github.shadadman:edgert-preprocessing:$version")
implementation("io.github.shadadman:edgert-postprocessing:$version")
```

For iOS CocoaPods/SPM setup, AndroidX Startup notes, and platform caveats, read [setup-and-platforms.md](./references/setup-and-platforms.md).

## Choose the Right Engine

| Workload | Model Format | `RuntimeType` | Notes |
| :--- | :--- | :--- | :--- |
| On-device LLMs (Qwen, Gemma) | `.onnx` (`.safetensors`/`.gguf`) | `RuntimeType.SKAINET` | Pure KMP; Android, `iosArm64`, `iosSimulatorArm64` (`iosX64` unsupported) |
| Detection & Segmentation | `.tflite` | `RuntimeType.LITERT` | Google's successor to TFLite; default recommendation for new Android projects |
| Detection & Segmentation | `.tflite` | `RuntimeType.TFLITE` | Classic TFLite runtime; default when `.runtime(...)` is omitted |
| Detection & Segmentation | `.pte` | `RuntimeType.EXECUTORCH` | Meta's PyTorch on-device runtime |

See [engines.md](./references/engines.md) for engine-specific patterns, delegates, and known caveats.

## Standard Integration Workflow

1. **Add dependencies** from `commonMain.dependencies` (and iOS Podfile if using TFLite/LiteRT).
2. **Choose model loading strategy**:
   - `EdgeRt.load("files/model.tflite")` for Compose Multiplatform `composeResources/files/`
   - `EdgeRt.load(EdgeRtModel.fromFile(path))` for large models on disk (memory-mapped on Android, avoids RAM copy)
   - `EdgeRt.load(EdgeRtModel.fromAsset(path))` for Android assets
   - `EdgeRt.load(modelBytes)` for in-memory `ByteArray`
3. **Prepare inputs**:
   - **Vision (TFLite / LiteRT / ExecuTorch)**: Use `edgert-preprocessing` (`imageToScaledByteBuffer`, `bytesToScaledByteBuffer`, or `preprocess { ... }`). Always match `allocateSize` to `width * height * channels * bytesPerChannel` (`1` for `UINT8` when `normalize = false`, `4` for `FLOAT32` when `normalize = true`).
   - **LLMs (SKaiNET)**: Pass tokenized IDs (`LongArray`) or embeddings (`FloatArray`).
   - See [preprocessing.md](./references/preprocessing.md).
4. **Configure outputs**:
   - Call `.output()` to auto-allocate typed arrays from tensor metadata.
   - Or pass pre-allocated containers (`.output(bufferA, bufferB)`) for zero-allocation loops (e.g., live camera).
5. **Run once or reuse**:
   - **One-shot**: Call `.run()` — executes and auto-closes the interpreter.
   - **Repeated inference (camera, token loop)**: Call `.build()` to get a reusable `AutoCloseable` `EdgeRtRunner`, optionally with `.wakeUp()` and `.warmUp(...)`. Always close it via `.use { ... }` or `close()`.
   - See [builder-api.md](./references/builder-api.md).
6. **Postprocess outputs (vision)**:
   - Transpose channel-first outputs (e.g., YOLO `[1, 84, 8400]` → `[1, 8400, 84]`) with `ReshapePostProcessing`.
   - Rescale bounding boxes to original image coordinates with `Normalization` extensions (exact casing: `.YOLO(...)`, `.COCO(...)`, `.PascalVOC(...)`, `.TFObjectDetection(...)`, `.TFRecordVariant(...)`).
   - See [postprocessing.md](./references/postprocessing.md).

## Copy-Paste Templates

### Reusable Vision Inference (LiteRT / TFLite)

```kotlin
import org.kmp.playground.edgert.delegation.DelegateType
import org.kmp.playground.edgert.edgert.EdgeRt
import org.kmp.playground.edgert.interpreter.RuntimeType
import org.kmp.playground.edgert.model.EdgeRtModel
import org.kmp.playground.edgert.preprocessing.image.imageToScaledByteBuffer

val runner = EdgeRt
    .load(EdgeRtModel.fromFile(modelPath))
    .runtime(RuntimeType.LITERT)
    .threads(4)
    .delegate(DelegateType.NNAPI_COREML)
    .build()

runner.use { model ->
    val result = model
        .input { tensor ->
            val w = tensor.shape[1]
            val h = tensor.shape[2]
            val channels = tensor.shape[3]
            val bytesPerChannel = tensor.dataType.byteSize()
            imageBitmap.imageToScaledByteBuffer(
                inputWidth = w,
                inputHeight = h,
                inputAllocateSize = w * h * channels * bytesPerChannel,
                normalize = bytesPerChannel == 4
            )
        }
        .output()
        .run()

    val output = result.floatArray(0)
    val shape = result.shapeOf(0)
}
```

### Reusable LLM Inference (SKaiNET)

```kotlin
import org.kmp.playground.edgert.delegation.DelegateType
import org.kmp.playground.edgert.edgert.EdgeRt
import org.kmp.playground.edgert.interpreter.RuntimeType
import org.kmp.playground.edgert.model.EdgeRtModel

val runner = EdgeRt
    .load(EdgeRtModel.fromFile(modelPath))
    .runtime(RuntimeType.SKAINET)
    .threads(4)
    .delegate(DelegateType.CPU)
    .build()

runner.use { llm ->
    val logits = llm
        .input(promptTokenIds) // LongArray
        .output()
        .run()
        .floatArray(0)
}
```

### Multi-Output ExecuTorch (`.pte`)

```kotlin
val scores = FloatArray(4420 * 2)
val boxes = FloatArray(4420 * 4)

EdgeRt
    .load(EdgeRtModel.fromFile(modelPath))
    .runtime(RuntimeType.EXECUTORCH)
    .threads(4)
    .delegate(DelegateType.CPU)
    .input(
        imageBitmap.imageToScaledByteBuffer(
            inputWidth = 320,
            inputHeight = 240,
            inputAllocateSize = 3 * 320 * 240 * 4,
            normalize = true
        )
    )
    .output(scores, boxes)
    .run()
```

## Reference Files

- [builder-api.md](./references/builder-api.md) — Complete `EdgeRt`, `EdgeRtBuilder`, `EdgeRtRunner`, `EdgeRtRunBuilder`, `EdgeRtResult`, `ModelSource`, and warm-up API reference.
- [engines.md](./references/engines.md) — Details and caveats for `SKAINET`, `TFLITE`, `LITERT`, and `EXECUTORCH`.
- [preprocessing.md](./references/preprocessing.md) — Image preprocessing API, DSL, and buffer sizing rules.
- [postprocessing.md](./references/postprocessing.md) — Tensor reshaping and bounding-box normalization (exact symbol names and parameter spelling).
- [setup-and-platforms.md](./references/setup-and-platforms.md) — Gradle artifacts, Android/iOS setup, target matrix, and current limitations.
