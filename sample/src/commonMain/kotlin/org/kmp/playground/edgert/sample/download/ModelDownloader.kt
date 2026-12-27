package org.kmp.playground.edgert.sample.download

/**
 * Remote URLs for sample models so they are downloaded on demand instead of
 * bundled directly inside the library or app source.
 *
 * Replace any URL with your own hosted model endpoint as needed.
 */
object SampleModels {
    const val EFFICIENTDET_LITE2_URL =
        "https://storage.googleapis.com/download.tensorflow.org/models/tflite/task_library/object_detection/android/lite-model_efficientdet_lite2_detection_metadata_1.tflite"
    const val EFFICIENTDET_LITE2_FILE = "efficientdet-lite2.tflite"

    const val ULTRANET_URL =
        "https://github.com/ShadAdman/EdgeRt/raw/main/sample/src/commonMain/composeResources/files/ultranet.pt"
    const val ULTRANET_FILE = "ultranet.pt"

    const val QWEN_2_5_URL =
        "https://huggingface.co/onnx-community/Qwen2.5-0.5B-Instruct/resolve/main/onnx/model_quantized.onnx"
    const val QWEN_2_5_FILE = "qwen-2.5.onnx"

    const val GEMMA_2B_URL =
        "https://huggingface.co/onnx-community/gemma-2-2b-it-ONNX/resolve/main/onnx/model_quantized.onnx"
    const val GEMMA_2B_FILE = "gemma-2b.onnx"
}

/**
 * Downloads [url] to a local cache file named [fileName] (reusing it if already downloaded)
 * and returns the absolute file path to pass to `EdgeRtModel.fromFile(path)`.
 */
expect suspend fun downloadModelToFile(
    url: String,
    fileName: String,
    onProgress: (Float) -> Unit = {}
): String
