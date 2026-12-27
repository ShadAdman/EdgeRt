package org.kmp.playground.edgert.sample.skainet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import org.kmp.playground.edgert.delegation.DelegateType
import org.kmp.playground.edgert.edgert.EdgeRt
import org.kmp.playground.edgert.interpreter.RuntimeType
import org.kmp.playground.edgert.model.EdgeRtModel
import org.kmp.playground.edgert.sample.download.SampleModels
import org.kmp.playground.edgert.sample.download.downloadModelToFile

/**
 * **On-Device LLM Inference (Qwen / Gemma) with SKaiNET.**
 *
 * Models are downloaded on demand instead of being bundled inside the library source.
 * SKaiNET supports Android, `iosArm64`, and `iosSimulatorArm64` (`iosX64` is not supported).
 */
@Composable
fun SkainetQwenLlmSample(
    promptTokenIds: LongArray = longArrayOf(151644L, 872L, 198L, 9707L, 11L, 358L, 1079L, 369L, 311L),
    modelUrl: String = SampleModels.QWEN_2_5_URL
) {
    LaunchedEffect(modelUrl) {
        val modelPath = downloadModelToFile(
            url = modelUrl,
            fileName = SampleModels.QWEN_2_5_FILE
        )

        // Reuse the loaded LLM across multiple token/prompt steps with .build()
        val runner = EdgeRt
            .load(EdgeRtModel.fromFile(modelPath))
            .runtime(RuntimeType.SKAINET)
            .threads(4)
            .delegate(DelegateType.CPU)
            .build()

        runner.use { llm ->
            val result = llm
                .input(promptTokenIds)
                .output()
                .run()

            val logits = result.floatArray(0)
            val nextTokenId = argMax(logits)
            println("Qwen (SKaiNET) predicted next token ID: $nextTokenId")
        }
    }
}

/**
 * **Gemma LLM Inference Example with SKaiNET.**
 *
 * Replace [promptTokenIds] with IDs produced by your Gemma tokenizer and map
 * the predicted token ID back to text with your tokenizer's decoder.
 */
@Composable
fun SkainetGemmaLlmSample(
    promptTokenIds: LongArray = longArrayOf(2L, 105L, 2364L, 107L, 9419L, 577L, 692L, 106L),
    modelUrl: String = SampleModels.GEMMA_2B_URL
) {
    LaunchedEffect(modelUrl) {
        val modelPath = downloadModelToFile(
            url = modelUrl,
            fileName = SampleModels.GEMMA_2B_FILE
        )

        val result = EdgeRt
            .load(EdgeRtModel.fromFile(modelPath))
            .runtime(RuntimeType.SKAINET)
            .threads(4)
            .delegate(DelegateType.CPU)
            .input(promptTokenIds)
            .output()
            .run()

        val logits = result.floatArray(0)
        val nextTokenId = argMax(logits)
        println("Gemma (SKaiNET) predicted next token ID: $nextTokenId")
    }
}

/**
 * Default entry point showcasing SKaiNET LLM inference.
 */
@Composable
fun SkainetSample(
    modelUrl: String = SampleModels.QWEN_2_5_URL,
    fileName: String = SampleModels.QWEN_2_5_FILE
) {
    LaunchedEffect(modelUrl, fileName) {
        val modelPath = downloadModelToFile(url = modelUrl, fileName = fileName)

        val result = EdgeRt
            .load(EdgeRtModel.fromFile(modelPath))
            .runtime(RuntimeType.SKAINET)
            .threads(4)
            .delegate(DelegateType.CPU)
            .input { tensor ->
                val count = tensor.shape
                    .takeIf { it.isNotEmpty() && it.all { d -> d > 0 } }
                    ?.fold(1) { acc, dim -> acc * dim }
                    ?: 1
                FloatArray(count)
            }
            .output()
            .run()

        val outputData = result.floatArray(0)
        println("SKaiNET LLM/ONNX execution completed.")
        println("Sample logits: ${outputData.take(5).joinToString()}")
    }
}

private fun argMax(values: FloatArray): Int {
    if (values.isEmpty()) return -1
    var bestIndex = 0
    var bestValue = values[0]
    for (i in 1 until values.size) {
        if (values[i] > bestValue) {
            bestValue = values[i]
            bestIndex = i
        }
    }
    return bestIndex
}
