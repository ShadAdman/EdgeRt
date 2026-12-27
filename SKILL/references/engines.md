# Supported Engines & Caveats

Package for `RuntimeType`: `org.kmp.playground.edgert.interpreter.RuntimeType`  
Package for `DelegateType`: `org.kmp.playground.edgert.delegation.DelegateType`

## Engine Overview

### `RuntimeType.SKAINET` — On-Device LLMs (Qwen, Gemma)
- **Formats**: `.onnx` (primary importer in EdgeRt), plus `.safetensors` / `.gguf` ecosystem models.
- **Execution**: Pure Kotlin Multiplatform via SKaiNET (`DirectCpuExecutionContext`).
- **Targets**: Android, `iosArm64`, `iosSimulatorArm64`. **Not supported on `iosX64`** (throws `UnsupportedOperationException`).
- **Delegate**: Use `DelegateType.CPU`.
- **Typical I/O**: Input is tokenized prompt IDs (`LongArray`) or embeddings (`FloatArray`). Output is logits (`result.floatArray(0)`), from which you pick the next token (`argMax` or sampling) and decode using your tokenizer.
- **Tip**: Use `EdgeRtModel.fromFile(modelPath)` and `.build()` to keep the LLM loaded across token generation steps.

### `RuntimeType.LITERT` — Detection & Segmentation (`.tflite`)
- **Format**: `.tflite`
- **Role**: Google's modern successor to TensorFlow Lite (`com.google.ai.edge.litert.CompiledModel`).
- **Delegate mapping on Android**:
  - `DelegateType.CPU` → `Accelerator.CPU`
  - `DelegateType.GPU_METAL` → `Accelerator.GPU`
  - `DelegateType.NNAPI_COREML` → `Accelerator.NPU`
- **Android caveats**:
  - `.inferencePreference(...)`, `.allowQuantized(...)`, and `.allowFp16(...)` are not customizable on LiteRT Android `CompiledModel` options and have no effect there.
  - `resizeInput(...)` is not supported in the LiteRT `CompiledModel` wrapper yet (logs a warning).
- **iOS behavior**: Delegates to `TFLiteInterpreterWrapper` via `TensorFlowLiteObjC`.

### `RuntimeType.TFLITE` — Detection & Segmentation (`.tflite`)
- **Format**: `.tflite`
- **Role**: Classic TensorFlow Lite runtime. Default when `.runtime(...)` is omitted.
- **Android caveat**: In the current `InterpreterOptions.Android.kt`, only `setNumThreads(numThreads)` is actively wired to `PlatformTFLiteInterpreterOptions` (delegate/precision configuration blocks are commented out).
- **iOS behavior**: Uses `TFLTensorFlowLite` with `TFLMetalDelegate` (`GPU_METAL`) or `TFLCoreMLDelegate` (`NNAPI_COREML`).

### `RuntimeType.EXECUTORCH` — PyTorch On-Device (`.pte`)
- **Format**: `.pte` (exported via Meta ExecuTorch).
- **Typical I/O**: Multiple outputs are common (e.g., UltraNet outputs scores `[1, 4420, 2]` at index `0` and boxes `[1, 4420, 4]` at index `1`). Pass multiple pre-allocated arrays via `.output(scores, boxes)` or use `.output()` to auto-allocate.
- **Delegate**: Typically `DelegateType.CPU`.

## Current Source Caveats to Know

- **iOS TFLite/LiteRT `run()` and `resizeInput()`**: Check the current version of `Interpreter.iOS.kt` if targeting iOS TFLite/LiteRT execution — in this snapshot, `TFLiteInterpreterWrapper.run` and `resizeInput` contain placeholder bodies (`/* Logic */`).
- **Android `ResourceSource` / `AssetSource`**: Both open from `context.assets` via `openFd(path)`. Large or compressed assets that cannot be opened with `openFd` should be copied to disk and loaded via `EdgeRtModel.fromFile(path)`.
