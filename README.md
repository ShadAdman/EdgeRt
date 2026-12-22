[![License](https://img.shields.io/badge/License-0BSD-informational.svg)](https://opensource.org/licenses/0BSD)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-blue.svg?style=flat-square&logo=kotlin)](https://kotlinlang.org/)
[![Gradle](https://img.shields.io/badge/Gradle-8.x-green.svg?style=flat-square&logo=gradle)](https://gradle.org/)

![](edgert.jpg)

## About

`EdgeRt` runs ml models such as TensorFlow, PyTorch, and JAX models on mobile device (support for all edge devices is the goal) with help of Kotlin Multiplatform.
It abstracts platform differences, and manages model loading, tensor creation, and inference through
a unified API without any performance change & completely native. 

`EdgeRt` is now split into 4 main artifacts for better flexibility:
- **`edgert`**: The main runtime and model management.
- **`preprocessing`**: Image preprocessing utilities (Audio and Text coming soon).
- **`postprocessing`**: NMS, COCO helpers, and image normalization.

Key features:

- Works with Compose Multiplatform `composeResources`
- No more 16kb issues on Android
- Ability to switch between TFLite, LiteRT, ExecuTorch, and SKaiNET runtimes
- Official support for **ExecuTorch** (PyTorch Mobile is deprecated and replaced by ExecuTorch)
[How to convert LLM to ExecuTorch (.pte) format](https://github.com/pytorch/executorch#quick-start)
- Support for **SKaiNET** ([SKaiNET-developers/skainet](https://github.com/SKaiNET-developers/skainet)) — pure Kotlin Multiplatform ONNX execution on Android, `iosArm64`, and `iosSimulatorArm64` (`iosX64` is not supported)
- Supports model normalization (`YOLO`, `COCO`, `PascalVOC`, `TF formats`) via the `postprocessing` module
- Supports reshaping model output via `postprocessing` module
- Enable/Disable
  quantization <a href="https://huggingface.co/docs/optimum/en/concept_guides/quantization">What's
  quantization?</a>
- Image preprocessing via the `preprocessing` module (Audio and Text support are on the way)
- Select Delegation (GPU and NNAPI on Android, METAL and CoreML on iOS) 
- Whether to allow inference with float16 precision for FP32 models. `allowFp16PrecisionForFp32`
- Change preference for inference speed and accuracy. `SUSTAINED_SPEED` `FAST_SINGLE_ANSWER`

## Why So Many Engines?

You might wonder why we support multiple engines instead of just one. The short answer is that **there is no single universal AI model format**—different ecosystems train and export models differently, and each engine is built to run its own format natively and efficiently.

Instead of forcing you to convert every model (or pull in a different library for each one), **EdgeRt** gives you **one unified Kotlin Multiplatform API** and lets you pick the right engine for the model you already have. You might even have multiple models in your project, each in a different format—EdgeRt is the best fit for that scenario, letting you run them all side by side through the same API.

| Engine | Model Format(s) | What It's For |
| --- | --- | --- |
| **TFLite** | `.tflite` | The classic, battle-tested runtime for **TensorFlow Lite** models. Great for broad compatibility, mature delegate support (GPU/NNAPI on Android, Metal/CoreML on iOS), and fine-grained interpreter options like `allowFp16PrecisionForFp32`, `allowQuantizedModels`, and `inferencePreferenceType`. |
| **LiteRT** | `.tflite` | Google's **next-generation successor to TensorFlow Lite**. It runs the same `.tflite` models with modern optimizations and active ongoing development—making it a great default choice for new Android projects that don't need legacy TFLite-only options. |
| **ExecuTorch** | `.pte` (PyTorch) | Meta's **official on-device runtime for PyTorch** (replacing the deprecated PyTorch Mobile). If your model is trained in PyTorch—including modern vision models and LLMs—export it to `.pte` and run it natively with ExecuTorch. |
| **SKaiNET** | `.safetensors`, `.gguf` *(and `.onnx`)* | A **pure Kotlin Multiplatform** AI engine and tensor runtime. Ideal for running **Safetensors** and **GGUF** models (commonly used across Hugging Face and quantized open-weights/LLM workflows) right inside KMP without heavy platform-specific bindings. *(Note: the current wrapper in this repo also supports `.onnx` compute graphs.)* |

> [!TIP]
> Pick the engine that matches your model file—if you already have a `.tflite` model, use **TFLite** or **LiteRT**; if you're coming from PyTorch, use **ExecuTorch**; and if you want pure Kotlin execution for **Safetensors** / **GGUF** (or **ONNX**) models, use **SKaiNET**.

## Quick Intro

[For a Compose example to run with TFLite checkout here](https://github.com/ShadAdman/kflite-sample/blob/fc6bf39ce51928ee2e89480ad31b441fba9c296f/composeApp/src/commonMain/kotlin/org/kmp/playground/kflite/sample/RunModelWithInputImageExample.kt#L72)


[For a Compose example to run with LiteRT checkout here](https://github.com/ShadAdman/kflite-sample/blob/fc6bf39ce51928ee2e89480ad31b441fba9c296f/composeApp/src/commonMain/kotlin/org/kmp/playground/kflite/sample/RunModelWithInputImageExample.kt#L17)

[For a Compose example to run with SKaiNET checkout here](sample/src/commonMain/kotlin/org/kmp/playground/edgert/sample/skainet/SkainetExample.kt)

[For a Live Detection example checkout the kamera library](https://github.com/Kashif-E/Kamera/blob/main/Sample/src/mobileMain/kotlin/org/company/app/Util.mobile.kt)

## Installation

### Add dependencies

Include the required dependencies in your shared `commonMain.dependencies`. You can choose only what you need:

``` gradle
val version = "3.4.0-alpha"
implementation("io.github.shadadman:edgert-core:$version")
implementation("io.github.shadadman:edgert-preprocessing:$version")
implementation("io.github.shadadman:edgert-postprocessing:$version")
```

#### Configure for iOS (Using SPM should remove this necesserity)

Since KMP doesn’t automatically include CocoaPods dependencies in the consumer's `iosApp`, you need to manually add TensorFlow
Lite for iOS.
Create a `Podfile` inside your `iosApp` with following pods:

```
target 'iosApp' do
  use_frameworks!
  platform :ios, '16.0'
  pod 'TensorFlowLiteObjC'
  pod 'TensorFlowLiteObjC/Metal'
  pod 'TensorFlowLiteObjC/CoreML'
end
```

## Run a Model

### Step 1 - Place the model

Put your `.tflite` model file in `composeResources/files`
You can view an example model placement on [EdgeRt Sample](https://github.com/shadmanadman/kflite-sample/tree/main/composeApp/src/commonMain/composeResources/files).

EdgeRt uses `Compose Resources` to manage assets in a platform independent way.Your model becomes
available to all targets by converting it into a byte array.

### Step 2 - init the model

`EdgeRt` can be used via a global singleton (`EdgeRt`) for simple use cases or by instantiating a Class (`EdgeRtClass`) when you need to manage multiple models simultaneously or control their lifecycles independently.

#### Load from Bytes (Standard)
``` kotlin
EdgeRt.init(
    model = Res.readBytes("files/efficientdet-lite2.tflite"),
    options = InterpreterOptions(...)
)
```

#### Load from File (Memory Mapped / High Performance)
To avoid reading large models into memory, you can load them directly from a file path. This uses memory-mapping on Android/JVM and native file-based loading on iOS.

``` kotlin
EdgeRt.init(
    modelSource = EdgeRtModel.fromFile(modelPath),
    options = InterpreterOptions(...)
)
```

- `numThreads`: number of threads allocate to CPU. Defualt is 4
- `delegateType`: selects hardware acceleration backend.(GPU and NNAPI on Android, METAL and CoreML
  on iOS)
- `allowFp16PrecisionForFp32`: speeds up inference if supported by hardware
- `inferencePreferenceType` The preference for inference speed and accuracy.(Platform default on
  Android is FAST_SINGLE_ANSWER and on iOS WaitTypePassive)
- `allowQuantizedModels` Whether to allow inference with quantized models.

> [!IMPORTANT]
> The following properties are not customizable in LiteRT(Android), so setting them will have no effect. Maybe in feature updates:
> - `inferencePreferenceType`
> - `allowQuantizedModels`
> - `allowFp16PrecisionForFp32`

### Step 3 - Prepare the input data

EdgeRt works with direct `ByteBuffer` as input, so you can feed preprocessed inputs or tensors
directly.</br>


> [!IMPORTANT]
> [Netron](https://netron.app/) is a great tool for visualizing your model. You can see your model
input/output details.

- You can see input tensor shape of your model by calling `getInputTensor` or Checkout your model
metadata or use [Netron](https://netron.app/) to check input dimensions and what each shape represents.

- To see the number of input tensor that your model has, you can call [`getInputTensorCount`](https://github.com/shadmanadman/kflite-sample/blob/8cb1175576a2b3dcf7bd30d400528c5a38e92714/composeApp/src/commonMain/kotlin/org/kmp/playground/kflite/sample/RunModelWithInputImageExample.kt#L30) or Checkout your model
  metadata or use [Netron](https://netron.app/) to check input dimensions.

Following example shows how to prepare input data for a model that takes an image as input.

Our model has 4 shape. The batch size,image width,
image height and the pixel size.

> [!IMPORTANT]
> If you know the amount of each shape, just hard code them in a const, since each shape is constant.

``` kotlin
val pixcelSize = EdgeRt.getInputTensor(0).shape[0] = 1
val inputImageWidth = EdgeRt.getInputTensor(0).shape[1] = 448
val inputImageHeight = EdgeRt.getInputTensor(0).shape[2] = 448
val floatTypeSize = EdgeRt.getInputTensor(0).shape[3] = 3
```

Calculate the input size.This will be used to allocate the size of input data.

``` kotlin
val modelInputSize =
    floatTypeSize * inputImageWidth * inputImageHeight * pixcelSize
```

Create a ByteBuffer from your input data.
This is for image inputs using the **`preprocessing`** module.
Following example scales an image to match model input size and converts it into a normalized float
array.</br>

> [!IMPORTANT]
> When the `normalize` is true, the code performs Image Normalization and Data Type Conversion on the
  pixel data before feeding it into the byte buffer.
  This changes the data type of the input in the buffer from an 8-bit integer to 32-bit floating
  point.True this only for models that supports input data in a range of [0.0,1.0].

``` kotlin
val inputImage =  imageResource(Res.drawable.example_model_input)
    .toScaledByteBuffer(
        inputWidth = inputImageWidth,
        inputHeight = inputImageHeight,
        inputAllocateSize = modelInputSize,
        normalize: Boolean = false
    )   
```

### Step 4 - Prepare the output data

Create a container that matches the model’s output tensor shape. This gives you a correctly sized
structure to hold the results.

- You can see output tensor shape of your model by calling `getOutputTensor` or Checkout your model
metadata or use [Netron](https://netron.app/)</br>

- To see the number of input tensor that your model has, you can call [`getOutputTensorCount`](https://github.com/shadmanadman/kflite-sample/blob/8cb1175576a2b3dcf7bd30d400528c5a38e92714/composeApp/src/commonMain/kotlin/org/kmp/playground/kflite/sample/RunModelWithInputImageExample.kt#L31) or Checkout your model
  metadata or use [Netron](https://netron.app/)</br>

Our example shows how to prepare output data for an object detection model that outputs a 3D matrix. 
Our example model has 3 shape. The batch size (number of input), number of results and the bounding box locations (x,y,w,h).</br>

> [!IMPORTANT]
> If you know the amount of each shape, just hard code them in a const, since each shape is constant.

``` kotlin
val batchSize = EdgeRt.getOutputTensor(0).shape[0] = 1
val numberOfResults = EdgeRt.getOutputTensor(0).shape[1] = 25
val detailsPerResult = EdgeRt.getOutputTensor(0).shape[2] = 4
```

We then create a matrix to hold the model output.

``` kotlin
val modelOutputContainer = Array(batchSize) {
    Array(numberOfResults) {
        FloatArray(detailsPerResult)
    }
}
```

> [!TIP]
> **Reshaping Output:** Some models (like YOLO) may output data in a layout that’s difficult to process directly (e.g., `[1, 40, 8400]`). You can use `ReshapePostProcessing` from the **`postprocessing`** module to easily transpose axes (e.g., to `[1, 8400, 40]`) for easier iteration.



### Step 5 - Running the model:

[`EdgeRt.run()`](https://github.com/shadmanadman/kflite-sample/blob/8cb1175576a2b3dcf7bd30d400528c5a38e92714/composeApp/src/commonMain/kotlin/org/kmp/playground/kflite/sample/RunModelWithInputImageExample.kt#L51) performs inference on the model. You feed it the inputs and provide a container for
outputs, and it returns predictions, detections, or classifications depending on your model type.

> [!IMPORTANT]
> By default we assume the model have multiple inputs and outputs.

- `inputs`: List of input tensors.
- `outputs`: A map linking output tensor indices to the containers you created earlier.

If your model supports multiple input/output, add them to the list. The example model supports only one input and one output.

``` kotlin
EdgeRt.run(
    inputs = listOf(inputImage), // The input made in step 3
    outputs = mapOf(Pair(0,modelOutputContainer)) // the output prepared in step 4
)
```

### Step 6: Close the model:

Once inference is complete, you call `close()` to free up resources and safely release the
interpreter to avoid memory leaks.

``` kotlin
EdgeRt.close()
```

## Normalizing Model Output

Most detection models output is in model scaled coordinates.</br>
When you resize your image to match the model input, you need to normalize the output data into the original size.</br>
This normalization is not necessary unless you want to match the original to the model output. For example putting a bounding box on the original image or</br>
modify the original data based on the model output.

You can use the normalizing extensions from the **`postprocessing`** module to rescale object detection bounding boxes into the original image.
The `normalizedBox` will be a data class contain the new ordinations.

``` kotlin
val normalizedBox = Normalization(
    originalImageHeight = 1080f, //Original input height
    originalImageWidth = 2010f, // Original input width
    modelImagWidth = 448f, //Model input width
    modelImageHeight = 448f //Model input height
).YOLO(
    center_x = 20f, //CenterX of Model Output From The Model
    center_y = 20f,//CenterY of Model Output From The Model
    width = 100f,  //Width of Model Output From The Model
    height = 120f //Height of Model Output From The Model
)
```

**Other supported normalizing:**

- `Normalization.pascalVOC(x_min, y_min, x_max, y_max)`
- `Normalization.coco(x, y, width, height)`
- `Normalization.yolo(cx, cy, width, height)`
- `Normalization.tfObjectDetection(top, left, bottom, right)`
- `Normalization.tfRecordVariant(x_min, y_min, x_max, y_max)`


## What's next

- Support for NLP models
- Model Warm-up (Cold Start)
- Support Kotlin/Native

## Licence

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


