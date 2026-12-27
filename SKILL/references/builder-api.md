# Fluent Builder & Core API Reference

All core entry points live under `org.kmp.playground.edgert.*`.

## Entry Point: `EdgeRt`

Package: `org.kmp.playground.edgert.edgert.EdgeRt`

```kotlin
EdgeRt.load(resourcePath: String): EdgeRtBuilder      // wraps EdgeRtModel.fromResource(...)
EdgeRt.load(modelSource: ModelSource): EdgeRtBuilder
EdgeRt.load(modelBytes: ByteArray): EdgeRtBuilder     // wraps EdgeRtModel.fromBytes(...)
```

### `ModelSource` Factories (`org.kmp.playground.edgert.model.EdgeRtModel`)

- `EdgeRtModel.fromResource(path: String): ModelSource` — Compose Multiplatform resource path (e.g. `"files/model.tflite"`).
- `EdgeRtModel.fromFile(path: String): ModelSource` — Filesystem path; memory-mapped on Android to avoid copying large models into RAM.
- `EdgeRtModel.fromAsset(path: String): ModelSource` — Android asset path (or iOS bundle resource).
- `EdgeRtModel.fromBytes(bytes: ByteArray): ModelSource` — Raw in-memory model bytes (written to a temp file on native backends that need a path).

## `EdgeRtBuilder`

Package: `org.kmp.playground.edgert.edgert.EdgeRtBuilder`

### Runtime Configuration (all optional)

| Method | Default | Description |
| :--- | :--- | :--- |
| `.runtime(type: RuntimeType)` | `RuntimeType.TFLITE` | `TFLITE`, `LITERT`, `EXECUTORCH`, or `SKAINET` |
| `.delegate(type: DelegateType)` | `DelegateType.CPU` | `CPU`, `GPU_METAL`, or `NNAPI_COREML` |
| `.threads(count: Int)` | `4` | Positive CPU thread count (`require(count > 0)`) |
| `.allowFp16(enabled: Boolean = true)` | `false` | Allow FP16 precision for FP32 models where supported |
| `.allowQuantized(enabled: Boolean = true)` | `true` | Allow quantized model execution where supported |
| `.inferencePreference(preference: TFLiteInferencePreference)` | `PLATFORM_DEFAULT` | `SUSTAINED_SPEED`, `FAST_SINGLE_ANSWER`, or `PLATFORM_DEFAULT` |
| `.allowBufferHandleOutput(enabled: Boolean = true)` | `true` | Buffer handle output flag |
| `.options(options: InterpreterOptions)` | `null` | Override all builder options above with an explicit `InterpreterOptions` instance |
| `.wakeUp(enabled: Boolean = true)` | `false` | Pre-touch tensors & initialize delegates when `.build()` runs |
| `.warmUp(iterations: Int = 1, inputProvider: InputProvider = ZeroInputProvider, runDummyInference: Boolean = false)` | `null` | Run dry-run inference(s) when `.build()` runs |

> Calling `.runtime(...)`, `.delegate(...)`, `.threads(...)`, `.allowFp16(...)`, `.allowQuantized(...)`, `.inferencePreference(...)`, or `.allowBufferHandleOutput(...)` clears any previously set `.options(...)`.

### Input Configuration

```kotlin
.input(vararg data: Any)
.input(inputs: List<Any>)
.input(provider: (tensor: Tensor) -> Any)            // invoked for any index without an explicit input/indexed provider
.input(index: Int, provider: (tensor: Tensor) -> Any) // per-index dynamic input provider
```

Resolution priority per tensor index: `indexedInputProviders[index]` → `inputs[index]` → `inputProvider`.

### Output Configuration

```kotlin
.output()                                            // auto-allocate typed arrays from tensor metadata
.output(vararg containers: Any)                      // assign containers starting at index 0
.output(outputs: Map<Int, Any>)                      // assign by explicit tensor index
.output(index: Int, container: Any)                  // assign single index
.output(provider: (index: Int, tensor: Tensor) -> Any)
```

### Execution & Lifecycle

- `.build(): EdgeRtRunner` — Creates the underlying `Interpreter`, optionally runs `wakeUp()` and `warmUp()`, and returns a reusable `AutoCloseable` handle.
- `.run(autoClose: Boolean = true): EdgeRtResult` — Builds the runner, executes inference once, and closes the interpreter automatically unless `autoClose = false`.

## `EdgeRtRunner` & `EdgeRtRunBuilder`

`EdgeRtRunner` implements `AutoCloseable` and exposes:
- `isClosed: Boolean`
- Same `.input(...)` and `.output(...)` overloads returning `EdgeRtRunBuilder` (ending in `.run(): EdgeRtResult`)
- `getInputTensorCount(): Int` / `getOutputTensorCount(): Int`
- `getInputTensor(index: Int): Tensor` / `getOutputTensor(index: Int): Tensor`
- `resizeInput(index: Int, shape: TensorShape)`
- `warmUp(config: WarmUpConfig)` / `wakeUp()`
- `getMetadata(): ModelMetadata`
- `close()`

Always dispose a runner created with `.build()` using `runner.use { ... }` or an explicit `runner.close()`.

## `EdgeRtResult`

Returned by `.run()`:

```kotlin
val outputs: Map<Int, Any>
val outputShapes: Map<Int, IntArray>
val outputCount: Int

fun getOrNull(index: Int = 0): Any?
fun raw(index: Int = 0): Any
inline fun <reified T> get(index: Int = 0): T
inline fun <reified T> first(): T
fun floatArray(index: Int = 0): FloatArray
fun intArray(index: Int = 0): IntArray
fun byteArray(index: Int = 0): ByteArray
fun longArray(index: Int = 0): LongArray
fun shapeOf(index: Int = 0): IntArray?
```

## Warm-Up Providers (`org.kmp.playground.edgert.interpreter`)

- `ZeroInputProvider` — Default; creates zero-filled arrays matching each tensor's `dataType` and `shape`.
- `ImageInputProvider(inputData: Any, targetIndex: Int = 0, tensorName: String? = null)` — Feeds real/prepared input to the matching tensor and zeros to any other inputs.
- `RandomInputProvider(seed: Int = 42)` — Creates deterministic random-filled arrays to wake up execution paths.
- `WarmUpConfig(iterations: Int = 1, inputProvider: InputProvider = ZeroInputProvider, closeInterpreter: Boolean = true, runDummyInference: Boolean = false)` — Note that `EdgeRtBuilder.warmUp(...)` always sets `closeInterpreter = false` so the returned runner stays usable.

## Tensor Types (`org.kmp.playground.edgert.tensor`)

- `Tensor`: `val dataType: TensorDataType`, `val name: String`, `val shape: IntArray`
- `TensorDataType`: `FLOAT32` (4 bytes), `INT32` (4 bytes), `UINT8` (1 byte), `INT64` (8 bytes); helper `.byteSize(): Int`
- `TensorShape(val dimensions: IntArray)` (`@JvmInline value class`) with `val rank: Int`

## Legacy API (Backwards Compatibility)

`EdgeRt` (singleton) and `EdgeRtClass` (instantiable) still expose `init(...)`, `getInputTensor(...)`, `getOutputTensor(...)`, `resizeInput(...)`, `run(inputs, outputs)`, `warmUp(...)`, `wakeUp()`, `getMetadata()`, and `close()`. Prefer the fluent builder API for all new code.
