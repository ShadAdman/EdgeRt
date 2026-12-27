package org.kmp.playground.edgert.sample.object_detection.tflite

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import edgertlib.sample.generated.resources.Res
import edgertlib.sample.generated.resources.example_model_input
import org.jetbrains.compose.resources.imageResource
import org.kmp.playground.edgert.delegation.DelegateType
import org.kmp.playground.edgert.edgert.EdgeRt
import org.kmp.playground.edgert.interpreter.RuntimeType
import org.kmp.playground.edgert.model.EdgeRtModel
import org.kmp.playground.edgert.preprocessing.image.imageToScaledByteBuffer
import org.kmp.playground.edgert.sample.download.SampleModels
import org.kmp.playground.edgert.sample.download.downloadModelToFile

@Composable
fun TFLiteRunModelWithImageSample(
    modelUrl: String = SampleModels.EFFICIENTDET_LITE2_URL
) {
    val inputImage = imageResource(Res.drawable.example_model_input)
    LaunchedEffect(modelUrl) {
        val modelPath = downloadModelToFile(
            url = modelUrl,
            fileName = SampleModels.EFFICIENTDET_LITE2_FILE
        )

        val result = EdgeRt
            .load(EdgeRtModel.fromFile(modelPath))
            .runtime(RuntimeType.TFLITE)
            .threads(4)
            .delegate(DelegateType.NNAPI_COREML)
            .allowFp16(true)
            .input { tensor ->
                val width = tensor.shape[1]
                val height = tensor.shape[2]
                val modelInputSize = FLOAT_TYPE_SIZE * width * height * PIXEL_SIZE
                inputImage.imageToScaledByteBuffer(
                    inputWidth = width,
                    inputHeight = height,
                    inputAllocateSize = modelInputSize
                )
            }
            .output()
            .run()

        val detections = result.floatArray(0)
        println("Output of first detection: ${detections.take(4).joinToString()}")
    }
}

@Composable
fun MemoryMappedRunModelWithImageSample(modelPath: String) {
    val inputImage = imageResource(Res.drawable.example_model_input)
    val inputImageSize = 448
    LaunchedEffect(modelPath) {
        val modelInputSize = FLOAT_TYPE_SIZE * inputImageSize * inputImageSize * PIXEL_SIZE
        val modelOutput = Array(1) { Array(25) { FloatArray(4) } }

        // Load model directly from file path without copying to memory
        EdgeRt
            .load(EdgeRtModel.fromFile(modelPath))
            .runtime(RuntimeType.TFLITE)
            .threads(4)
            .delegate(DelegateType.NNAPI_COREML)
            .input(inputImage.imageToScaledByteBuffer(inputImageSize, inputImageSize, modelInputSize))
            .output(modelOutput)
            .run()

        println("Output of first detection: ${modelOutput[0][0].joinToString()}")
    }
}

private const val FLOAT_TYPE_SIZE = 3
private const val PIXEL_SIZE = 1
