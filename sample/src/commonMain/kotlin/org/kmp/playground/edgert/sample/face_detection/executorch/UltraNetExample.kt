package org.kmp.playground.edgert.sample.face_detection.executorch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import edgertlib.sample.generated.resources.Res
import edgertlib.sample.generated.resources.largest_selfie
import org.jetbrains.compose.resources.imageResource
import org.kmp.playground.edgert.delegation.DelegateType
import org.kmp.playground.edgert.edgert.EdgeRt
import org.kmp.playground.edgert.interpreter.RuntimeType
import org.kmp.playground.edgert.model.EdgeRtModel
import org.kmp.playground.edgert.preprocessing.image.imageToScaledByteBuffer
import org.kmp.playground.edgert.sample.download.SampleModels
import org.kmp.playground.edgert.sample.download.downloadModelToFile

/**
 * UltraNet Face Detection Example using PyTorch (ExecuTorch) runtime.
 * Downloads the model on demand instead of bundling it inside the repository.
 */
@Composable
fun UltraNetPyTorchSample(
    modelUrl: String = SampleModels.ULTRANET_URL
) {
    val inputImage = imageResource(Res.drawable.largest_selfie)
    val inputWidth = 320
    val inputHeight = 240

    LaunchedEffect(modelUrl) {
        val modelPath = downloadModelToFile(
            url = modelUrl,
            fileName = SampleModels.ULTRANET_FILE
        )

        // UltraNet (UltraFace variant) output shapes for 320x240:
        // Output 0 (Scores): [1, 4420, 2]
        // Output 1 (Boxes): [1, 4420, 4]
        val numAnchors = 4420
        val scores = FloatArray(numAnchors * 2)
        val boxes = FloatArray(numAnchors * 4)

        val modelInputSize = 3 * inputWidth * inputHeight * 4 // 3 channels * float32

        EdgeRt
            .load(EdgeRtModel.fromFile(modelPath))
            .runtime(RuntimeType.EXECUTORCH)
            .threads(4)
            .delegate(DelegateType.CPU)
            .input(
                inputImage.imageToScaledByteBuffer(
                    inputWidth = inputWidth,
                    inputHeight = inputHeight,
                    inputAllocateSize = modelInputSize,
                    normalize = true
                )
            )
            .output(scores, boxes)
            .run()

        println("UltraNet (PyTorch) execution completed.")
        println("Sample scores: ${scores.take(5).joinToString()}")
        println("Sample boxes: ${boxes.take(4).joinToString()}")
    }
}
