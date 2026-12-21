package org.kmp.playground.edgert.interpreter

import kotlinx.cinterop.ExperimentalForeignApi
import onnx.ModelProto
import org.kmp.playground.edgert.edgert.toByteArray
import org.kmp.playground.edgert.edgert.toFloatArray
import org.kmp.playground.edgert.model.AssetSource
import org.kmp.playground.edgert.model.ByteArraySource
import org.kmp.playground.edgert.model.FileSource
import org.kmp.playground.edgert.model.ModelMetadata
import org.kmp.playground.edgert.model.ModelSource
import org.kmp.playground.edgert.model.ResourceSource
import org.kmp.playground.edgert.model.TensorMetadata
import org.kmp.playground.edgert.tensor.Tensor
import org.kmp.playground.edgert.tensor.TensorDataType
import pbandk.decodeFromByteArray
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile
import sk.ainet.context.DirectCpuExecutionContext
import sk.ainet.io.onnx.OnnxModelMetadata
import sk.ainet.io.onnx.OnnxToComputeGraphImporter
import sk.ainet.io.onnx.OnnxValueInfoView
import sk.ainet.io.onnx.toGraphView
import sk.ainet.lang.graph.exec.ComputeGraphExecutor
import sk.ainet.lang.tensor.Shape
import sk.ainet.lang.tensor.Tensor as SkainetTensor
import sk.ainet.lang.tensor.VoidOpsTensor
import sk.ainet.lang.tensor.data.FloatArrayTensorData
import sk.ainet.lang.tensor.data.IntArrayTensorData
import sk.ainet.lang.types.DType
import sk.ainet.lang.types.FP32
import sk.ainet.lang.types.Int32

internal actual fun createSkainetInterpreterWrapper(
    modelSource: ModelSource,
    options: InterpreterOptions
): PlatformInterpreterWrapper = SkainetInterpreterWrapper(modelSource, options)

@OptIn(ExperimentalForeignApi::class)
private class SkainetInterpreterWrapper(
    modelSource: ModelSource,
    options: InterpreterOptions
) : PlatformInterpreterWrapper {
    private val executionContext = DirectCpuExecutionContext()
    private val onnxMetadata: OnnxModelMetadata
    private val inputSpecs: List<OnnxValueInfoView>
    private val outputSpecs: List<OnnxValueInfoView>
    private var executor: ComputeGraphExecutor? = null

    init {
        val modelBytes = readModelBytes(modelSource)
        val modelProto = ModelProto.decodeFromByteArray(modelBytes)
        onnxMetadata = OnnxModelMetadata.from(modelProto)
        val graphView = modelProto.toGraphView()
        inputSpecs = graphView.inputs.filter { it.name !in graphView.initializers }
        outputSpecs = graphView.outputs
        val computeGraph = OnnxToComputeGraphImporter().import(graphView)
        executor = ComputeGraphExecutor(computeGraph, executionContext.ops)
    }

    override val inputTensorCount: Int get() = inputSpecs.size
    override val outputTensorCount: Int get() = outputSpecs.size

    override fun getInputTensor(index: Int): Tensor {
        throw UnsupportedOperationException(
            "SKaiNET iOS tensor inspection via Tensor(PlatformTensor) is not yet exposed. Use getMetadata() instead."
        )
    }

    override fun getOutputTensor(index: Int): Tensor {
        throw UnsupportedOperationException(
            "SKaiNET iOS tensor inspection via Tensor(PlatformTensor) is not yet exposed. Use getMetadata() instead."
        )
    }

    override fun resizeInput(index: Int, shape: IntArray) {
        println("Warning: resizeInput is not supported in SKaiNET runtime.")
    }

    @Suppress("UNCHECKED_CAST")
    override fun run(inputs: List<Any>, outputs: Map<Int, Any>) {
        val exec = checkNotNull(executor) { "SKaiNET interpreter has been closed." }
        val inputMap = mutableMapOf<String, SkainetTensor<DType, Any?>>()
        inputs.forEachIndexed { index, input ->
            val spec = inputSpecs.getOrNull(index)
                ?: throw IllegalArgumentException("Input index $index out of bounds for SKaiNET model with ${inputSpecs.size} inputs.")
            inputMap[spec.name] = toSkainetTensor(input, spec) as SkainetTensor<DType, Any?>
        }

        val results = exec.execute(inputMap)
        outputs.forEach { (index, outputContainer) ->
            val spec = outputSpecs.getOrNull(index)
                ?: throw IllegalArgumentException("Output index $index out of bounds for SKaiNET model with ${outputSpecs.size} outputs.")
            val tensor = results[spec.name]
                ?: results.values.elementAtOrNull(index)
                ?: throw IllegalStateException("SKaiNET model did not produce output '${spec.name}' (index $index).")
            copyFromSkainetTensor(tensor, outputContainer)
        }
    }

    override fun getMetadata(): ModelMetadata {
        val inputs = inputSpecs.map { TensorMetadata(it.name, it.toShapeArray(), it.toCoreDataType()) }
        val outputs = outputSpecs.map { TensorMetadata(it.name, it.toShapeArray(), it.toCoreDataType()) }
        return ModelMetadata(
            name = onnxMetadata.producerName,
            description = onnxMetadata.description,
            author = onnxMetadata.author,
            version = onnxMetadata.modelVersion.toString(),
            license = onnxMetadata.license,
            labels = onnxMetadata.classNames?.entries?.sortedBy { it.key }?.map { it.value },
            inputs = inputs,
            outputs = outputs
        )
    }

    override fun close() {
        executor = null
    }

    private fun readModelBytes(modelSource: ModelSource): ByteArray = when (modelSource) {
        is ByteArraySource -> modelSource.bytes
        is FileSource -> {
            val data = NSData.dataWithContentsOfFile(modelSource.path)
                ?: error("Could not read SKaiNET model file: ${modelSource.path}")
            data.toByteArray()
        }
        is ResourceSource, is AssetSource -> {
            val bundle = NSBundle.mainBundle
            val fullPath = (modelSource as? ResourceSource)?.path ?: (modelSource as AssetSource).path
            val fileName = fullPath.substringAfterLast("/")
            val resourceName = fileName.substringBeforeLast(".")
            val extension = fileName.substringAfterLast(".", "")
            val subDir = fullPath.substringBeforeLast("/", "").takeIf { it.isNotEmpty() }
            val path = bundle.pathForResource(resourceName, extension, subDir)
                ?: bundle.pathForResource(fileName, null)
                ?: error("Resource not found: $fullPath")
            val data = NSData.dataWithContentsOfFile(path)
                ?: error("Could not read SKaiNET model resource: $fullPath")
            data.toByteArray()
        }
    }

    private fun toSkainetTensor(input: Any, spec: OnnxValueInfoView): SkainetTensor<*, *> {
        val declaredShape = spec.toShapeArray()
        return when (input) {
            is FloatArray -> {
                val shape = resolveShape(declaredShape, input.size)
                VoidOpsTensor(
                    executionContext.tensorDataFactory.fromFloatArray<FP32, Float>(shape, FP32::class, input),
                    FP32::class
                )
            }
            is IntArray -> {
                val shape = resolveShape(declaredShape, input.size)
                VoidOpsTensor(
                    executionContext.tensorDataFactory.fromIntArray<Int32, Int>(shape, Int32::class, input),
                    Int32::class
                )
            }
            is NSData -> {
                val floats = input.toFloatArray()
                val shape = resolveShape(declaredShape, floats.size)
                VoidOpsTensor(
                    executionContext.tensorDataFactory.fromFloatArray<FP32, Float>(shape, FP32::class, floats),
                    FP32::class
                )
            }
            is Array<*> -> {
                val flat = flattenToFloatArray(input)
                val shape = resolveShape(declaredShape, flat.size)
                VoidOpsTensor(
                    executionContext.tensorDataFactory.fromFloatArray<FP32, Float>(shape, FP32::class, flat),
                    FP32::class
                )
            }
            else -> throw IllegalArgumentException("Unsupported input type for SKaiNET: ${input::class.simpleName}")
        }
    }

    private fun copyFromSkainetTensor(tensor: SkainetTensor<*, *>, output: Any) {
        val data = tensor.data
        when (output) {
            is FloatArray -> {
                val src = if (data is FloatArrayTensorData<*>) data.buffer else data.copyToFloatArray()
                src.copyInto(output, endIndex = minOf(src.size, output.size))
            }
            is IntArray -> {
                val src = if (data is IntArrayTensorData<*>) {
                    data.buffer
                } else {
                    val floats = data.copyToFloatArray()
                    IntArray(floats.size) { floats[it].toInt() }
                }
                src.copyInto(output, endIndex = minOf(src.size, output.size))
            }
            is Array<*> -> {
                val src = if (data is FloatArrayTensorData<*>) data.buffer else data.copyToFloatArray()
                unflattenFloatArray(src, output)
            }
            else -> throw IllegalArgumentException("Unsupported output type for SKaiNET: ${output::class.simpleName}")
        }
    }

    private fun resolveShape(declared: IntArray, elementCount: Int): Shape =
        if (declared.isNotEmpty() && declared.all { it > 0 } && declared.fold(1) { acc, d -> acc * d } == elementCount) {
            Shape(declared)
        } else {
            Shape(elementCount)
        }

    private fun flattenToFloatArray(input: Array<*>): FloatArray {
        val list = ArrayList<Float>()
        fun collect(obj: Any?) {
            when (obj) {
                is FloatArray -> obj.forEach { list.add(it) }
                is IntArray -> obj.forEach { list.add(it.toFloat()) }
                is Array<*> -> obj.forEach { collect(it) }
                is Number -> list.add(obj.toFloat())
            }
        }
        collect(input)
        return list.toFloatArray()
    }

    private fun unflattenFloatArray(src: FloatArray, dest: Any, offset: Int = 0): Int {
        var currentOffset = offset
        when (dest) {
            is FloatArray -> {
                val count = minOf(dest.size, src.size - currentOffset)
                if (count > 0) {
                    src.copyInto(dest, startIndex = currentOffset, endIndex = currentOffset + count)
                    currentOffset += count
                }
            }
            is Array<*> -> {
                for (item in dest) {
                    if (item != null) {
                        currentOffset = unflattenFloatArray(src, item, currentOffset)
                    }
                }
            }
        }
        return currentOffset
    }

    private fun OnnxValueInfoView.toShapeArray(): IntArray = shape?.toIntArray() ?: IntArray(0)

    private fun OnnxValueInfoView.toCoreDataType(): TensorDataType = when (dtype?.uppercase()) {
        "INT32" -> TensorDataType.INT32
        "INT64" -> TensorDataType.INT64
        "UINT8", "INT8" -> TensorDataType.UINT8
        else -> TensorDataType.FLOAT32
    }
}
