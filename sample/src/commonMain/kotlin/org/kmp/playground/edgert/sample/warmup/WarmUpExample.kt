package org.kmp.playground.edgert.sample.warmup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import edgertlib.sample.generated.resources.Res
import edgertlib.sample.generated.resources.example_model_input
import org.jetbrains.compose.resources.imageResource
import org.kmp.playground.edgert.edgert.EdgeRt
import org.kmp.playground.edgert.interpreter.ImageInputProvider
import org.kmp.playground.edgert.interpreter.RuntimeType
import org.kmp.playground.edgert.model.EdgeRtModel
import org.kmp.playground.edgert.preprocessing.image.imageToScaledByteBuffer
import org.kmp.playground.edgert.sample.download.SampleModels
import org.kmp.playground.edgert.sample.download.downloadModelToFile

@Composable
fun WarmUpModelWithImageSample(
    modelUrl: String = SampleModels.EFFICIENTDET_LITE2_URL
) {
    val inputImage = imageResource(Res.drawable.example_model_input)
    val inputImageSize = 448

    LaunchedEffect(modelUrl) {
        val modelPath = downloadModelToFile(
            url = modelUrl,
            fileName = SampleModels.EFFICIENTDET_LITE2_FILE
        )
        val modelInputSize = 3 * inputImageSize * inputImageSize * 1
        val inputBuffer = inputImage.imageToScaledByteBuffer(inputImageSize, inputImageSize, modelInputSize)

        // Build once with 5 warm-up iterations, then reuse for inference
        val runner = EdgeRt
            .load(EdgeRtModel.fromFile(modelPath))
            .runtime(RuntimeType.LITERT)
            .warmUp(
                iterations = 5,
                inputProvider = ImageInputProvider(inputBuffer)
            )
            .build()

        runner.use { model ->
            val result = model
                .input(inputBuffer)
                .output()
                .run()
            println("Model warmed up and ran! First output: ${result.floatArray(0).take(4).joinToString()}")
        }
    }
}

@Composable
fun WakeupModelWithImageSample(
    modelUrl: String = SampleModels.EFFICIENTDET_LITE2_URL
) {
    LaunchedEffect(modelUrl) {
        val modelPath = downloadModelToFile(
            url = modelUrl,
            fileName = SampleModels.EFFICIENTDET_LITE2_FILE
        )
        val runner = EdgeRt
            .load(EdgeRtModel.fromFile(modelPath))
            .runtime(RuntimeType.TFLITE)
            .wakeUp()
            .build()

        println("Model woken up!")
        runner.close()
    }
}
