package org.kmp.playground.edgert.sample.skainet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import org.kmp.playground.edgert.delegation.DelegateType
import org.kmp.playground.edgert.edgert.EdgeRt
import org.kmp.playground.edgert.interpreter.InterpreterOptions
import org.kmp.playground.edgert.interpreter.RuntimeType
import org.kmp.playground.edgert.model.EdgeRtModel

/**
 * Example showing how to run an ONNX model using the SKaiNET runtime.
 *
 * SKaiNET executes imported ONNX compute graphs in pure Kotlin Multiplatform
 * on Android, iosArm64, and iosSimulatorArm64 (iosX64 is not supported).
 *
 * Place your `.onnx` model file under:
 * `sample/src/commonMain/composeResources/files/model.onnx`
 */
@Composable
fun SkainetSample(
    modelResourcePath: String = "composeResources/edgertlib.sample.generated.resources/files/model.onnx"
) {
    val scope = rememberCoroutineScope()

    scope.launch {
        EdgeRt.init(
            modelSource = EdgeRtModel.fromResource(modelResourcePath),
            options = InterpreterOptions(
                runtime = RuntimeType.SKAINET,
                numThreads = 4,
                delegateType = DelegateType.CPU
            )
        )

        val metadata = EdgeRt.getMetadata()
        println("SKaiNET model loaded: ${metadata.name ?: "unknown"}")
        println("Inputs: ${metadata.inputs.joinToString { "${it.name}${it.shape.contentToString()}" }}")
        println("Outputs: ${metadata.outputs.joinToString { "${it.name}${it.shape.contentToString()}" }}")

        // Prepare input matching the first model input shape (replace with your model's input data).
        val inputElementCount = metadata.inputs.firstOrNull()?.shape
            ?.takeIf { it.isNotEmpty() && it.all { d -> d > 0 } }
            ?.fold(1) { acc, dim -> acc * dim }
            ?: 1
        val inputData = FloatArray(inputElementCount)

        // Prepare output container matching the first model output shape.
        val outputElementCount = metadata.outputs.firstOrNull()?.shape
            ?.takeIf { it.isNotEmpty() && it.all { d -> d > 0 } }
            ?.fold(1) { acc, dim -> acc * dim }
            ?: 1
        val outputData = FloatArray(outputElementCount)

        EdgeRt.run(
            inputs = listOf(inputData),
            outputs = mapOf(0 to outputData)
        )

        println("SKaiNET execution completed.")
        println("Sample output: ${outputData.take(5).joinToString()}")

        EdgeRt.close()
    }
}
