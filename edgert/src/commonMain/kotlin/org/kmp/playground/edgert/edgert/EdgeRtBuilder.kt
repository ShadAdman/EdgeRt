package org.kmp.playground.edgert.edgert

import org.kmp.playground.edgert.delegation.DelegateType
import org.kmp.playground.edgert.interpreter.InputProvider
import org.kmp.playground.edgert.interpreter.Interpreter
import org.kmp.playground.edgert.interpreter.InterpreterOptions
import org.kmp.playground.edgert.interpreter.RuntimeType
import org.kmp.playground.edgert.interpreter.TFLiteInferencePreference
import org.kmp.playground.edgert.interpreter.WarmUpConfig
import org.kmp.playground.edgert.interpreter.ZeroInputProvider
import org.kmp.playground.edgert.model.ModelMetadata
import org.kmp.playground.edgert.model.ModelSource
import org.kmp.playground.edgert.tensor.Tensor
import org.kmp.playground.edgert.tensor.TensorShape

/**
 * Fluent builder that turns running any ML model on EdgeRt into four words:
 *
 * ```kotlin
 * val result = EdgeRt
 *     .load("files/model.tflite")
 *     .input(inputData)
 *     .output()
 *     .run()
 * ```
 *
 * Calling [run] executes inference immediately and closes the temporary interpreter by default
 * (pass `autoClose = false` or call [build] to obtain a reusable [EdgeRtRunner]).
 */
class EdgeRtBuilder(
    private val modelSource: ModelSource
) {
    private var numThreads: Int = 4
    private var delegateType: DelegateType = DelegateType.CPU
    private var inferencePreferenceType: TFLiteInferencePreference =
        TFLiteInferencePreference.PLATFORM_DEFAULT
    private var allowQuantizedModels: Boolean = true
    private var allowFp16PrecisionForFp32: Boolean = false
    private var runtime: RuntimeType = RuntimeType.TFLITE
    private var allowBufferHandleOutput: Boolean = true
    private var explicitOptions: InterpreterOptions? = null

    private var shouldWakeUp: Boolean = false
    private var warmUpConfig: WarmUpConfig? = null

    private val requestConfig = InferenceRequestConfig()

    // --- Optional Runtime Configuration ---

    fun runtime(type: RuntimeType): EdgeRtBuilder = apply {
        runtime = type
        explicitOptions = null
    }

    fun delegate(type: DelegateType): EdgeRtBuilder = apply {
        delegateType = type
        explicitOptions = null
    }

    fun threads(count: Int): EdgeRtBuilder = apply {
        require(count > 0) { "Thread count must be positive, got $count." }
        numThreads = count
        explicitOptions = null
    }

    fun allowFp16(enabled: Boolean = true): EdgeRtBuilder = apply {
        allowFp16PrecisionForFp32 = enabled
        explicitOptions = null
    }

    fun allowQuantized(enabled: Boolean = true): EdgeRtBuilder = apply {
        allowQuantizedModels = enabled
        explicitOptions = null
    }

    fun inferencePreference(preference: TFLiteInferencePreference): EdgeRtBuilder = apply {
        inferencePreferenceType = preference
        explicitOptions = null
    }

    fun allowBufferHandleOutput(enabled: Boolean = true): EdgeRtBuilder = apply {
        allowBufferHandleOutput = enabled
        explicitOptions = null
    }

    fun options(options: InterpreterOptions): EdgeRtBuilder = apply {
        explicitOptions = options
    }

    fun wakeUp(enabled: Boolean = true): EdgeRtBuilder = apply {
        shouldWakeUp = enabled
    }

    fun warmUp(
        iterations: Int = 1,
        inputProvider: InputProvider = ZeroInputProvider,
        runDummyInference: Boolean = false
    ): EdgeRtBuilder = apply {
        warmUpConfig = WarmUpConfig(
            iterations = iterations,
            inputProvider = inputProvider,
            closeInterpreter = false,
            runDummyInference = runDummyInference
        )
    }

    // --- Input Preparation ---

    fun input(vararg data: Any): EdgeRtBuilder = apply {
        requestConfig.addInputs(data.toList())
    }

    fun input(inputs: List<Any>): EdgeRtBuilder = apply {
        requestConfig.addInputs(inputs)
    }

    fun input(provider: (tensor: Tensor) -> Any): EdgeRtBuilder = apply {
        requestConfig.setInputProvider(provider)
    }

    fun input(index: Int, provider: (tensor: Tensor) -> Any): EdgeRtBuilder = apply {
        requestConfig.setInputProviderAt(index, provider)
    }

    // --- Output Preparation ---

    /**
     * Automatically allocates an appropriately sized typed array for every output tensor
     * based on the model's reported shape and data type.
     */
    fun output(): EdgeRtBuilder = apply {
        requestConfig.enableAutoOutput()
    }

    fun output(vararg containers: Any): EdgeRtBuilder = apply {
        containers.forEachIndexed { index, container ->
            requestConfig.putOutput(index, container)
        }
    }

    fun output(outputs: Map<Int, Any>): EdgeRtBuilder = apply {
        requestConfig.putOutputs(outputs)
    }

    fun output(index: Int, container: Any): EdgeRtBuilder = apply {
        requestConfig.putOutput(index, container)
    }

    fun output(provider: (index: Int, tensor: Tensor) -> Any): EdgeRtBuilder = apply {
        requestConfig.setOutputProvider(provider)
    }

    // --- Execution & Lifecycle ---

    /**
     * Initializes the underlying runtime and returns a reusable, [AutoCloseable] [EdgeRtRunner]
     * for running inference repeatedly (for example, on live camera frames).
     */
    fun build(): EdgeRtRunner {
        val resolvedOptions = explicitOptions ?: InterpreterOptions(
            numThreads = numThreads,
            delegateType = delegateType,
            inferencePreferenceType = inferencePreferenceType,
            allowQuantizedModels = allowQuantizedModels,
            allowFp16PrecisionForFp32 = allowFp16PrecisionForFp32,
            runtime = runtime,
            allowBufferHandleOutput = allowBufferHandleOutput
        )
        val interpreter = Interpreter(modelSource, resolvedOptions)
        if (shouldWakeUp) {
            interpreter.wakeUp()
        }
        warmUpConfig?.let { interpreter.warmUp(it) }
        return EdgeRtRunner(interpreter)
    }

    /**
     * Builds the model, prepares inputs and outputs, executes inference, and returns the
     * [EdgeRtResult]. Closes the temporary interpreter automatically unless [autoClose] is `false`.
     */
    fun run(autoClose: Boolean = true): EdgeRtResult {
        val runner = build()
        return if (autoClose) {
            runner.use { it.execute(requestConfig) }
        } else {
            runner.execute(requestConfig)
        }
    }
}

/**
 * Reusable model handle returned by [EdgeRtBuilder.build].
 * Keeps the interpreter alive across multiple inferences until [close] is called.
 */
class EdgeRtRunner internal constructor(
    private var interpreter: Interpreter?
) : AutoCloseable {

    val isClosed: Boolean
        get() = interpreter == null

    fun input(vararg data: Any): EdgeRtRunBuilder =
        EdgeRtRunBuilder(this).input(*data)

    fun input(inputs: List<Any>): EdgeRtRunBuilder =
        EdgeRtRunBuilder(this).input(inputs)

    fun input(provider: (tensor: Tensor) -> Any): EdgeRtRunBuilder =
        EdgeRtRunBuilder(this).input(provider)

    fun input(index: Int, provider: (tensor: Tensor) -> Any): EdgeRtRunBuilder =
        EdgeRtRunBuilder(this).input(index, provider)

    fun output(): EdgeRtRunBuilder =
        EdgeRtRunBuilder(this).output()

    fun output(vararg containers: Any): EdgeRtRunBuilder =
        EdgeRtRunBuilder(this).output(*containers)

    fun output(outputs: Map<Int, Any>): EdgeRtRunBuilder =
        EdgeRtRunBuilder(this).output(outputs)

    fun output(index: Int, container: Any): EdgeRtRunBuilder =
        EdgeRtRunBuilder(this).output(index, container)

    fun output(provider: (index: Int, tensor: Tensor) -> Any): EdgeRtRunBuilder =
        EdgeRtRunBuilder(this).output(provider)

    fun getInputTensorCount(): Int = interpreterOrThrow().getInputTensorCount()
    fun getOutputTensorCount(): Int = interpreterOrThrow().getOutputTensorCount()
    fun getInputTensor(index: Int): Tensor = interpreterOrThrow().getInputTensor(index)
    fun getOutputTensor(index: Int): Tensor = interpreterOrThrow().getOutputTensor(index)
    fun resizeInput(index: Int, shape: TensorShape) = interpreterOrThrow().resizeInput(index, shape)
    fun warmUp(config: WarmUpConfig) = interpreterOrThrow().warmUp(config)
    fun wakeUp() = interpreterOrThrow().wakeUp()
    fun getMetadata(): ModelMetadata = interpreterOrThrow().getMetadata()

    internal fun execute(config: InferenceRequestConfig): EdgeRtResult {
        val active = interpreterOrThrow()
        val resolvedInputs = config.resolveInputs(active)
        val (resolvedOutputs, outputShapes) = config.resolveOutputs(active)
        active.run(resolvedInputs, resolvedOutputs)
        return EdgeRtResult(
            outputs = resolvedOutputs,
            outputShapes = outputShapes
        )
    }

    override fun close() {
        interpreter?.close()
        interpreter = null
    }

    private fun interpreterOrThrow(): Interpreter =
        interpreter ?: error("EdgeRtRunner has already been closed.")
}

/**
 * Per-inference builder created from an already-loaded [EdgeRtRunner].
 * Shares the exact same `input(...) -> output(...) -> run()` flow without reloading the model.
 */
class EdgeRtRunBuilder internal constructor(
    private val runner: EdgeRtRunner
) {
    private val requestConfig = InferenceRequestConfig()

    fun input(vararg data: Any): EdgeRtRunBuilder = apply {
        requestConfig.addInputs(data.toList())
    }

    fun input(inputs: List<Any>): EdgeRtRunBuilder = apply {
        requestConfig.addInputs(inputs)
    }

    fun input(provider: (tensor: Tensor) -> Any): EdgeRtRunBuilder = apply {
        requestConfig.setInputProvider(provider)
    }

    fun input(index: Int, provider: (tensor: Tensor) -> Any): EdgeRtRunBuilder = apply {
        requestConfig.setInputProviderAt(index, provider)
    }

    fun output(): EdgeRtRunBuilder = apply {
        requestConfig.enableAutoOutput()
    }

    fun output(vararg containers: Any): EdgeRtRunBuilder = apply {
        containers.forEachIndexed { index, container ->
            requestConfig.putOutput(index, container)
        }
    }

    fun output(outputs: Map<Int, Any>): EdgeRtRunBuilder = apply {
        requestConfig.putOutputs(outputs)
    }

    fun output(index: Int, container: Any): EdgeRtRunBuilder = apply {
        requestConfig.putOutput(index, container)
    }

    fun output(provider: (index: Int, tensor: Tensor) -> Any): EdgeRtRunBuilder = apply {
        requestConfig.setOutputProvider(provider)
    }

    fun run(): EdgeRtResult = runner.execute(requestConfig)
}

/**
 * Result returned by [EdgeRtBuilder.run] and [EdgeRtRunBuilder.run].
 */
class EdgeRtResult(
    val outputs: Map<Int, Any>,
    val outputShapes: Map<Int, IntArray> = emptyMap()
) {
    val outputCount: Int
        get() = outputs.size

    fun getOrNull(index: Int = 0): Any? = outputs[index]

    fun raw(index: Int = 0): Any =
        outputs[index] ?: error("No output found at index $index. Available indices: ${outputs.keys}")

    inline fun <reified T> get(index: Int = 0): T {
        val value = raw(index)
        return value as? T
            ?: error("Output at index $index is ${value::class.simpleName}, cannot cast to ${T::class.simpleName}.")
    }

    inline fun <reified T> first(): T = get(0)

    fun floatArray(index: Int = 0): FloatArray = get(index)
    fun intArray(index: Int = 0): IntArray = get(index)
    fun byteArray(index: Int = 0): ByteArray = get(index)
    fun longArray(index: Int = 0): LongArray = get(index)

    fun shapeOf(index: Int = 0): IntArray? = outputShapes[index]
}

internal class InferenceRequestConfig {
    private val inputs = mutableListOf<Any>()
    private var inputProvider: ((Tensor) -> Any)? = null
    private val indexedInputProviders = mutableMapOf<Int, (Tensor) -> Any>()

    private val outputs = mutableMapOf<Int, Any>()
    private var outputProvider: ((Int, Tensor) -> Any)? = null
    private var autoOutputRequested = false

    fun addInputs(values: List<Any>) {
        inputs.addAll(values)
    }

    fun setInputProvider(provider: (Tensor) -> Any) {
        inputProvider = provider
    }

    fun setInputProviderAt(index: Int, provider: (Tensor) -> Any) {
        indexedInputProviders[index] = provider
    }

    fun enableAutoOutput() {
        autoOutputRequested = true
    }

    fun putOutput(index: Int, container: Any) {
        outputs[index] = container
    }

    fun putOutputs(values: Map<Int, Any>) {
        outputs.putAll(values)
    }

    fun setOutputProvider(provider: (Int, Tensor) -> Any) {
        outputProvider = provider
    }

    fun resolveInputs(interpreter: Interpreter): List<Any> {
        if (inputProvider == null && indexedInputProviders.isEmpty()) {
            return inputs.toList()
        }

        val inputCount = interpreter.getInputTensorCount()
        return (0 until inputCount).map { index ->
            val tensor by lazy { interpreter.getInputTensor(index) }
            indexedInputProviders[index]?.invoke(tensor)
                ?: inputs.getOrNull(index)
                ?: inputProvider?.invoke(tensor)
                ?: error("Missing input for tensor index $index.")
        }
    }

    fun resolveOutputs(interpreter: Interpreter): Pair<Map<Int, Any>, Map<Int, IntArray>> {
        val outputCount = interpreter.getOutputTensorCount()
        val resolved = linkedMapOf<Int, Any>()
        val shapes = linkedMapOf<Int, IntArray>()

        // Preserve any explicit containers first
        resolved.putAll(outputs)

        val shouldPopulateMissing =
            outputs.isEmpty() || autoOutputRequested || outputProvider != null

        if (shouldPopulateMissing) {
            for (index in 0 until outputCount) {
                val tensor = interpreter.getOutputTensor(index)
                shapes[index] = tensor.shape.copyOf()
                if (!resolved.containsKey(index)) {
                    resolved[index] = outputProvider?.invoke(index, tensor)
                        ?: ZeroInputProvider.createDummyData(tensor.dataType, tensor.shape)
                }
            }
        } else {
            for (index in resolved.keys) {
                if (index in 0 until outputCount) {
                    shapes[index] = interpreter.getOutputTensor(index).shape.copyOf()
                }
            }
        }

        return resolved to shapes
    }
}
