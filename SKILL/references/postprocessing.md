# Postprocessing (`edgert-postprocessing`)

## Tensor Reshaping (`ReshapePostProcessing`)

Package: `org.kmp.playground.edgert.postprocessing.reshape.ReshapePostProcessing`

Permutes/transposes N-dimensional model output arrays without copying through an external tensor library (commonly used to convert channel-first YOLO outputs such as `[1, 84, 8400]` into `[1, 8400, 84]`).

```kotlin
class ReshapePostProcessing(
    val originalShape: IntArray,
    val targetShape: IntArray
) {
    fun permute(input: FloatArray, permuteAxes: IntArray): FloatArray
    fun permute(input: Array<Array<FloatArray>>, permuteAxes: IntArray): Array<Array<FloatArray>>
}
```

The constructor enforces that the total element count of `originalShape` equals `targetShape`.

### Example

```kotlin
import org.kmp.playground.edgert.postprocessing.reshape.ReshapePostProcessing

val reshaper = ReshapePostProcessing(
    originalShape = intArrayOf(1, 84, 8400),
    targetShape = intArrayOf(1, 8400, 84)
)
val transposed: FloatArray = reshaper.permute(rawOutput, intArrayOf(0, 2, 1))
```

## Bounding-Box Normalization

Data classes live in `org.kmp.playground.edgert.model`:

```kotlin
data class Normalization(
    val originalImageHeight: Float,
    val originalImageWidth: Float,
    val modelImagWidth: Float,      // Note exact spelling: modelImagWidth (no 'e')
    val modelImageHeight: Float
)

data class Box(
    val cx: Float,
    val cy: Float,
    val w: Float,
    val h: Float
)
```

Extension functions live in `org.kmp.playground.edgert.postprocessing.image`:

| Function (exact casing) | Input Coordinates |
| :--- | :--- |
| `Normalization.YOLO(center_x: Float, center_y: Float, width: Float, height: Float): Box` | Center + width/height in model space |
| `Normalization.COCO(x: Float, y: Float, width: Float, height: Float): Box` | Top-left + width/height in model space |
| `Normalization.PascalVOC(x_min: Float, y_min: Float, x_max: Float, y_max: Float): Box` | Corner coords in model space |
| `Normalization.TFObjectDetection(top: Float, left: Float, bottom: Float, right: Float): Box` | `[top, left, bottom, right]` in model space |
| `Normalization.TFRecordVariant(x_min: Float, y_min: Float, x_max: Float, y_max: Float): Box` | Corner coords in model space |

All five return a `Box(cx, cy, w, h)` rescaled to original image coordinates (`originalImageWidth` × `originalImageHeight`).

### Example

```kotlin
import org.kmp.playground.edgert.model.Normalization
import org.kmp.playground.edgert.postprocessing.image.YOLO

val box = Normalization(
    originalImageHeight = 1080f,
    originalImageWidth = 1920f,
    modelImagWidth = 448f,
    modelImageHeight = 448f
).YOLO(
    center_x = 20f,
    center_y = 20f,
    width = 100f,
    height = 120f
)
```

> **Watch out for exact names:** The README shows lowercase names like `.yolo(...)`, but the actual Kotlin extension functions are `.YOLO(...)`, `.COCO(...)`, `.PascalVOC(...)`, `.TFObjectDetection(...)`, and `.TFRecordVariant(...)`, and the constructor parameter is spelled `modelImagWidth`.

## Placeholder Modules

The following objects currently exist as empty placeholders (`TODO`) and are **not implemented yet**:
- `org.kmp.playground.edgert.postprocessing.coco.CocoPostprocessing`
- `org.kmp.playground.edgert.postprocessing.nms.NmsPostprocessing`

Implement your own NMS or COCO label mapping when needed.
