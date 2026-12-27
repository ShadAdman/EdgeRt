package org.kmp.playground.edgert.sample.object_detection.litert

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
fun LitertRunModelWithImageSample(
    modelUrl: String = SampleModels.EFFICIENTDET_LITE2_URL
) {
    val inputImage = imageResource(Res.drawable.example_model_input)
    val inputImageSize = 448
    LaunchedEffect(modelUrl) {
        val modelPath = downloadModelToFile(
            url = modelUrl,
            fileName = SampleModels.EFFICIENTDET_LITE2_FILE
        )
        val modelInputSize = FLOAT_TYPE_SIZE * inputImageSize * inputImageSize * PIXEL_SIZE
        val modelOutput = Array(1) { Array(25) { FloatArray(4) } }

        val result = EdgeRt
            .load(EdgeRtModel.fromFile(modelPath))
            .runtime(RuntimeType.LITERT)
            .threads(4)
            .delegate(DelegateType.NNAPI_COREML)
            .allowFp16(true)
            .input(
                inputImage.imageToScaledByteBuffer(
                    inputWidth = inputImageSize,
                    inputHeight = inputImageSize,
                    inputAllocateSize = modelInputSize
                )
            )
            .output(modelOutput)
            .run()

        println("Output count: ${result.outputCount}")
        println("Output of first detection: ${modelOutput[0][0].joinToString()}")
    }
}

@Composable
fun ResourceRunModelSample(
    modelUrl: String = SampleModels.EFFICIENTDET_LITE2_URL,
    fileName: String = SampleModels.EFFICIENTDET_LITE2_FILE
) {
    val inputImage = imageResource(Res.drawable.example_model_input)
    val inputImageSize = 448
    LaunchedEffect(modelUrl, fileName) {
        val modelPath = downloadModelToFile(url = modelUrl, fileName = fileName)
        val modelInputSize = FLOAT_TYPE_SIZE * inputImageSize * inputImageSize * PIXEL_SIZE

        // Load downloaded model from file and auto-allocate outputs
        val result = EdgeRt
            .load(EdgeRtModel.fromFile(modelPath))
            .runtime(RuntimeType.LITERT)
            .threads(4)
            .delegate(DelegateType.NNAPI_COREML)
            .input(inputImage.imageToScaledByteBuffer(inputImageSize, inputImageSize, modelInputSize))
            .output()
            .run()

        println("Output of first detection: ${result.floatArray(0).take(4).joinToString()}")
    }
}

private const val FLOAT_TYPE_SIZE = 3
private const val PIXEL_SIZE = 1
