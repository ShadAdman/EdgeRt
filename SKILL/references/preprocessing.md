# Preprocessing (`edgert-preprocessing`)

Package: `org.kmp.playground.edgert.preprocessing.image`

## Available API

```kotlin
typealias TensorBuffer = Any

class ImageProcessorConfig {
    var resizeWidth: Int? = null
    var resizeHeight: Int? = null
    var cropX: Int? = null
    var cropY: Int? = null
    var cropWidth: Int? = null
    var cropHeight: Int? = null
    var rotationDegrees: Float? = null
    var normalize: Boolean = false

    fun resize(width: Int, height: Int)
    fun crop(x: Int, y: Int, width: Int, height: Int)
    fun rotate(degrees: Float)
}

expect fun ImageBitmap.preprocess(
    allocateSize: Int,
    block: ImageProcessorConfig.() -> Unit
): TensorBuffer

expect fun ByteArray.preprocess(
    allocateSize: Int,
    block: ImageProcessorConfig.() -> Unit
): TensorBuffer

expect fun ImageBitmap.imageToScaledByteBuffer(
    inputWidth: Int,
    inputHeight: Int,
    inputAllocateSize: Int,
    normalize: Boolean = false
): TensorBuffer

expect fun ByteArray.bytesToScaledByteBuffer(
    inputWidth: Int,
    inputHeight: Int,
    inputAllocateSize: Int,
    normalize: Boolean = false
): TensorBuffer
```

## Buffer Size Formula (Critical)

Always match `inputAllocateSize` / `allocateSize` to the model's expected input tensor data type:

```text
size = width * height * channels * bytesPerChannel
```

- **`normalize = false` (`UINT8`, `[0, 255]`)**: `bytesPerChannel = 1`
  - Example: `448 × 448 × 3 × 1 = 602,112` bytes
- **`normalize = true` (`FLOAT32`, `[0.0, 1.0]`)**: `bytesPerChannel = 4`
  - Example: `320 × 240 × 3 × 4 = 921,600` bytes

Setting `normalize = true` without multiplying by `4` causes a buffer overflow or shape mismatch. You can read the exact shape and byte size dynamically inside `.input { tensor -> ... }`:

```kotlin
.input { tensor ->
    val width = tensor.shape[1]
    val height = tensor.shape[2]
    val channels = tensor.shape[3]
    val bytesPerChannel = tensor.dataType.byteSize() // 1 for UINT8, 4 for FLOAT32
    val size = width * height * channels * bytesPerChannel

    imageBitmap.imageToScaledByteBuffer(
        inputWidth = width,
        inputHeight = height,
        inputAllocateSize = size,
        normalize = bytesPerChannel == 4
    )
}
```

## DSL Example (Rotate + Crop + Resize + Normalize)

```kotlin
import org.kmp.playground.edgert.preprocessing.image.preprocess

val inputBuffer = imageBitmap.preprocess(allocateSize = 640 * 640 * 3 * 4) {
    rotate(90f)
    crop(x = 0, y = 0, width = 300, height = 300)
    resize(width = 640, height = 640)
    normalize = true
}
```

## Placeholder Modules

The following objects currently exist as empty placeholders (`TODO`) and are **not implemented yet**:
- `org.kmp.playground.edgert.preprocessing.text.TextPreprocessing`
- `org.kmp.playground.edgert.preprocessing.audio.AudioPreprocessing`

For LLMs (SKaiNET), use your own tokenizer to produce `LongArray` token IDs and pass them directly to `.input(promptTokenIds)`.
