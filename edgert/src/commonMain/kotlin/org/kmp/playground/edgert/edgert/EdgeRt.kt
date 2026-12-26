package org.kmp.playground.edgert.edgert

import org.kmp.playground.edgert.delegation.*
import org.kmp.playground.edgert.interpreter.*
import org.kmp.playground.edgert.edgert.*
import org.kmp.playground.edgert.model.*
import org.kmp.playground.edgert.tensor.*

object EdgeRt {
    var interpreter: Interpreter? = null

    val isInitialized: Boolean
        get() = interpreter != null

    /**
     * Entry point to the fluent builder API:
     *
     * ```kotlin
     * val result = EdgeRt
     *     .load("files/model.tflite")
     *     .input(inputData)
     *     .output()
     *     .run()
     * ```
     */
    fun load(resourcePath: String): EdgeRtBuilder =
        EdgeRtBuilder(EdgeRtModel.fromResource(resourcePath))

    fun load(modelSource: ModelSource): EdgeRtBuilder =
        EdgeRtBuilder(modelSource)

    fun load(modelBytes: ByteArray): EdgeRtBuilder =
        EdgeRtBuilder(EdgeRtModel.fromBytes(modelBytes))

    fun init(model: ByteArray, options: InterpreterOptions = InterpreterOptions()) {
        init(EdgeRtModel.fromBytes(model), options)
    }

    fun init(modelSource: ModelSource, options: InterpreterOptions = InterpreterOptions()) {
        interpreter?.close()
        interpreter = Interpreter(modelSource, options)
    }

    fun getInputTensorCount(): Int =
        interpreterOrThrow().getInputTensorCount()

    fun getOutputTensorCount(): Int =
        interpreterOrThrow().getOutputTensorCount()

    fun getInputTensor(index: Int): Tensor =
        interpreterOrThrow().getInputTensor(index)

    fun getOutputTensor(index: Int): Tensor =
        interpreterOrThrow().getOutputTensor(index)

    fun resizeInput(index: Int, shape: TensorShape) =
        interpreterOrThrow().resizeInput(index, shape)

    fun run(inputs: List<Any>, outputs: Map<Int, Any>) =
        interpreterOrThrow().run(inputs, outputs)

    fun warmUp(config: WarmUpConfig) =
        interpreterOrThrow().warmUp(config)

    fun wakeUp() =
        interpreterOrThrow().wakeUp()

    fun getMetadata(): ModelMetadata =
        interpreterOrThrow().getMetadata()

    fun close() {
        interpreter?.close()
        interpreter = null
    }

    private fun interpreterOrThrow(): Interpreter =
        interpreter ?: error("Interpreter not initialized. Call EdgeRt.init() first.")
}





