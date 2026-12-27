package org.kmp.playground.edgert.doc

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.ComposeViewport
import edgertlib.doc.generated.resources.Res
import edgertlib.doc.generated.resources.edgert
import kotlinx.browser.document
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.painterResource

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val body = document.getElementById("compose-receiver") ?: return
    ComposeViewport(body) {
        DocApp()
    }
}

sealed class NavItem(val title: String, val icon: ImageVector) {
    data object Intro : NavItem("Introduction", Icons.Default.Home)
    data object PreparingInput : NavItem("Preparing Input", Icons.AutoMirrored.Filled.ArrowForward)
    data object PreparingOutput : NavItem("Preparing Output", Icons.AutoMirrored.Filled.ArrowBack)
    data object TFLite : NavItem("TFLite Runtime", Icons.Default.Settings)
    data object LiteRT : NavItem("LiteRT Runtime", Icons.Default.Bolt)
    data object ExecuTorch : NavItem("ExecuTorch Runtime", Icons.Default.Star)
    data object SKaiNET : NavItem("SKaiNET Runtime", Icons.Default.Memory)
    data object Quantization : NavItem("Quantization", Icons.Default.Tune)
    data object WarmingUp : NavItem("Warming Up", Icons.Default.Refresh)

    sealed class PostProcessing(title: String) : NavItem(title, Icons.Default.Build) {
        data object Reshaping : PostProcessing("Reshaping")
        data object Normalization : PostProcessing("Normalization")
    }

    sealed class PreProcessing(title: String) : NavItem(title, Icons.Default.Image) {
        data object Image : PreProcessing("Image")
    }
}

@Composable
fun DocApp() {
    var currentItem by remember { mutableStateOf<NavItem>(NavItem.Intro) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFBB86FC),
            secondary = Color(0xFF03DAC6),
            background = Color(0xFF121212),
            surface = Color(0xFF1E1E1E),
            onSurface = Color(0xFFE0E0E0),
            primaryContainer = Color(0xFF3700B3),
            onPrimaryContainer = Color.White
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Sidebar
                Surface(
                    modifier = Modifier.width(300.dp).fillMaxHeight(),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    Sidebar(currentItem) { currentItem = it }
                }

                // Content Area
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 32.dp)) {
                    ContentArea(currentItem)
                }
            }
        }
    }
}

@Composable
fun Sidebar(selectedItem: NavItem, onItemSelected: (NavItem) -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(vertical = 24.dp)) {
        Text(
            "EdgeRt Documentation",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            color = MaterialTheme.colorScheme.primary
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color.DarkGray)

        LazySidebarContent(selectedItem, onItemSelected)
    }
}

@Composable
fun LazySidebarContent(selectedItem: NavItem, onItemSelected: (NavItem) -> Unit) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        SidebarItem(NavItem.Intro, selectedItem == NavItem.Intro) { onItemSelected(NavItem.Intro) }

        SectionLabel("Core Pipeline")
        SidebarItem(NavItem.PreparingInput, selectedItem == NavItem.PreparingInput) { onItemSelected(NavItem.PreparingInput) }
        SidebarItem(NavItem.PreparingOutput, selectedItem == NavItem.PreparingOutput) { onItemSelected(NavItem.PreparingOutput) }
        SidebarItem(NavItem.Quantization, selectedItem == NavItem.Quantization) { onItemSelected(NavItem.Quantization) }
        SidebarItem(NavItem.WarmingUp, selectedItem == NavItem.WarmingUp) { onItemSelected(NavItem.WarmingUp) }

        SectionLabel("Runtimes")
        SidebarItem(NavItem.TFLite, selectedItem == NavItem.TFLite) { onItemSelected(NavItem.TFLite) }
        SidebarItem(NavItem.LiteRT, selectedItem == NavItem.LiteRT) { onItemSelected(NavItem.LiteRT) }
        SidebarItem(NavItem.ExecuTorch, selectedItem == NavItem.ExecuTorch) { onItemSelected(NavItem.ExecuTorch) }
        SidebarItem(NavItem.SKaiNET, selectedItem == NavItem.SKaiNET) { onItemSelected(NavItem.SKaiNET) }

        SectionLabel("Preprocessing")
        SidebarItem(NavItem.PreProcessing.Image, selectedItem == NavItem.PreProcessing.Image, indent = 16) {
            onItemSelected(NavItem.PreProcessing.Image)
        }

        SectionLabel("Postprocessing")
        SidebarItem(NavItem.PostProcessing.Reshaping, selectedItem == NavItem.PostProcessing.Reshaping, indent = 16) {
            onItemSelected(NavItem.PostProcessing.Reshaping)
        }
        SidebarItem(NavItem.PostProcessing.Normalization, selectedItem == NavItem.PostProcessing.Normalization, indent = 16) {
            onItemSelected(NavItem.PostProcessing.Normalization)
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(start = 24.dp, top = 24.dp, bottom = 8.dp),
        fontWeight = FontWeight.Bold
    )
}

@Composable
fun SidebarItem(item: NavItem, isSelected: Boolean, indent: Int = 0, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(8.dp)),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).padding(start = indent.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                item.icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else Color.Gray
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                item.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
fun ContentArea(item: NavItem) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        when (item) {
            is NavItem.Intro -> IntroPage()

            is NavItem.PreparingInput -> DetailPage(
                title = "Preparing Input & Sizes",
                what = "ML models do not accept raw images or arbitrary objects. They expect tensors with a fixed shape and data type—for example, [1, 448, 448, 3] for batch 1, width 448, height 448, and 3 RGB channels.\n\nBuffer byte size formula:\n• Unnormalized (UINT8, 1 byte/channel): batch * width * height * channels * 1\n• Normalized (FLOAT32, 4 bytes/channel): batch * width * height * channels * 4\n\nSetting normalize = true converts pixels from 8-bit integers [0, 255] to 32-bit floats [0.0, 1.0], quadrupling the buffer size.",
                where = "Before every inference call. Inspect your model's input shape and data type with Netron (https://netron.app/) or directly inside .input { tensor -> ... }.\n\n• TFLite, LiteRT, and ExecuTorch share the same image ByteBuffer flow via the preprocessing module.\n• SKaiNET runs ONNX graphs in pure Kotlin and expects flat typed arrays such as FloatArray sized to the product of the tensor's dimensions.",
                how = """
// TFLite, LiteRT, and ExecuTorch (same image ByteBuffer flow)
val result = EdgeRt
    .load("files/efficientdet-lite2.tflite")
    .runtime(RuntimeType.LITERT) // or TFLITE / EXECUTORCH
    .input { tensor ->
        val width = tensor.shape[1]
        val height = tensor.shape[2]
        val channels = tensor.shape[3]
        val bytesPerChannel = 1 // use 4 when normalize = true
        val modelInputSize = width * height * channels * bytesPerChannel

        bitmap.imageToScaledByteBuffer(
            inputWidth = width,
            inputHeight = height,
            inputAllocateSize = modelInputSize,
            normalize = false
        )
    }
    .output()
    .run()

// SKaiNET (pure Kotlin FloatArray)
val skainetResult = EdgeRt
    .load("files/model.onnx")
    .runtime(RuntimeType.SKAINET)
    .input { tensor ->
        val count = tensor.shape
            .takeIf { it.isNotEmpty() && it.all { d -> d > 0 } }
            ?.fold(1) { acc, dim -> acc * dim }
            ?: 1
        FloatArray(count)
    }
    .output()
    .run()
                """.trimIndent()
            )

            is NavItem.PreparingOutput -> DetailPage(
                title = "Preparing Output & Sizes",
                what = "Every model writes predictions into one or more output tensors with a fixed shape and data type. For example, shape [1, 25, 4] represents 1 batch of 25 detections, each with 4 box coordinates (x, y, w, h).",
                where = "Every time you run inference:\n• Call .output() for zero-boilerplate auto-allocation from the model's output tensor metadata (works on all 4 engines, including SKaiNET).\n• Call .output(container) when you want to reuse pre-allocated arrays across frames in live camera pipelines.\n\nInspect output shapes with Netron (https://netron.app/) or runner.getOutputTensor(index).shape.",
                how = """
// Option A: Auto-allocate (works identically on all 4 engines)
val result = EdgeRt
    .load("files/efficientdet-lite2.tflite")
    .input(inputBuffer)
    .output()
    .run()
val predictions = result.floatArray(0)
val shape = result.shapeOf(0)

// Option B: Pre-allocated custom containers
val outputContainer = Array(1) { Array(25) { FloatArray(4) } }
EdgeRt
    .load("files/efficientdet-lite2.tflite")
    .input(inputBuffer)
    .output(outputContainer)
    .run()

// Multiple outputs (e.g., ExecuTorch UltraNet)
val scores = FloatArray(4420 * 2)
val boxes = FloatArray(4420 * 4)
EdgeRt
    .load("files/ultranet.pt")
    .runtime(RuntimeType.EXECUTORCH)
    .input(inputBuffer)
    .output(scores, boxes)
    .run()
                """.trimIndent()
            )

            is NavItem.TFLite -> DetailPage(
                title = "TFLite Runtime",
                what = "The classic, battle-tested runtime for TensorFlow Lite (.tflite) models. It offers broad operator compatibility, mature hardware delegates (GPU/NNAPI on Android, Metal/CoreML on iOS), and fine-grained options like allowFp16(), allowQuantized(), and inferencePreference().",
                where = "Use TFLite when you already have a .tflite model and need full access to legacy delegate, quantization, FP16, or inference preference controls.",
                how = """
val result = EdgeRt
    .load("files/model.tflite")
    .runtime(RuntimeType.TFLITE)
    .threads(4)
    .delegate(DelegateType.NNAPI_COREML)
    .allowFp16(true)
    .allowQuantized(true)
    .input(inputBuffer)
    .output()
    .run()
                """.trimIndent()
            )

            is NavItem.LiteRT -> DetailPage(
                title = "LiteRT Runtime",
                what = "Google's next-generation successor to TensorFlow Lite. It runs the same .tflite models with modern optimizations and active development. Note: on Android, inferencePreference, allowQuantized, and allowFp16 are not customizable in LiteRT.",
                where = "Choose LiteRT as the default for new projects running .tflite models when you don't need TFLite-only options.",
                how = """
val result = EdgeRt
    .load("files/model.tflite")
    .runtime(RuntimeType.LITERT)
    .threads(4)
    .delegate(DelegateType.NNAPI_COREML)
    .input(inputBuffer)
    .output()
    .run()
                """.trimIndent()
            )

            is NavItem.ExecuTorch -> DetailPage(
                title = "ExecuTorch Runtime",
                what = "Meta's official on-device runtime for PyTorch (.pte) models, replacing the deprecated PyTorch Mobile. Learn more at executorch.ai and convert models via the PyTorch Quick Start Guide.",
                where = "Use ExecuTorch whenever your model is trained in PyTorch—including modern vision models and LLMs—and exported to .pte format.",
                how = """
val result = EdgeRt
    .load("files/ultranet.pt")
    .runtime(RuntimeType.EXECUTORCH)
    .threads(4)
    .delegate(DelegateType.CPU)
    .input(inputBuffer)
    .output()
    .run()
                """.trimIndent()
            )

            is NavItem.SKaiNET -> DetailPage(
                title = "SKaiNET Runtime — LLMs (Qwen & Gemma)",
                what = "A pure Kotlin Multiplatform AI engine and tensor runtime built for on-device LLMs such as Qwen and Gemma (plus ONNX, Safetensors, and GGUF workflows) without native C++ runtime wrappers.",
                where = "Choose SKaiNET for pure Kotlin text/LLM inference on Android, iosArm64, and iosSimulatorArm64. Note: iosX64 (Intel Simulator) is not supported by SKaiNET artifacts.",
                how = """
// Load once, run across prompt/token steps
val llm = EdgeRt
    .load("files/qwen-2.5.onnx") // or "files/gemma-2b.onnx"
    .runtime(RuntimeType.SKAINET)
    .threads(4)
    .delegate(DelegateType.CPU)
    .build()

llm.use { model ->
    val logits = model
        .input(promptTokenIds)
        .output()
        .run()
        .floatArray(0)
    // Pick the next token (argmax / sampling) and decode with your tokenizer
}
                """.trimIndent()
            )

            is NavItem.Quantization -> DetailPage(
                title = "Quantization",
                what = "Quantization compresses a model's weights and/or activations from 32-bit floats (FP32) down to smaller types like FP16, INT8, or UINT8.",
                where = "Needed on mobile and edge devices to shrink model size, reduce RAM usage, and accelerate CPU/NPU inference with minimal accuracy loss.\n\n• Quantized models often expect UINT8 inputs ([0, 255], normalize = false, 1 byte/channel).\n• Float models often expect FLOAT32 inputs ([0.0, 1.0], normalize = true, 4 bytes/channel).",
                how = """
// Control quantization & FP16 precision (supported on TFLite)
val result = EdgeRt
    .load("files/model.tflite")
    .runtime(RuntimeType.TFLITE)
    .allowQuantized(true)
    .allowFp16(true)
    .input(inputBuffer)
    .output()
    .run()
                """.trimIndent()
            )

            is NavItem.WarmingUp -> WarmingUpPage()

            is NavItem.PostProcessing.Reshaping -> DetailPage(
                title = "Postprocessing: Reshaping",
                what = "Reshaping (permuting axes) reorganizes a multi-dimensional output tensor without changing its data—for example, transposing [1, 84, 8400] into [1, 8400, 84].",
                where = "Needed when a model (commonly YOLOv8 and similar detectors) outputs tensors in a transposed/channel-first layout that makes iterating over detections slow or awkward.",
                how = """
val reshaper = ReshapePostProcessing(
    originalShape = intArrayOf(1, 84, 8400),
    targetShape = intArrayOf(1, 8400, 84)
)
val reshaped = reshaper.permute(rawOutput, intArrayOf(0, 2, 1))
                """.trimIndent()
            )

            is NavItem.PostProcessing.Normalization -> DetailPage(
                title = "Postprocessing: Normalization",
                what = "Normalization in postprocessing rescales relative or model-space bounding-box coordinates (e.g., 448×448 or [0, 1]) back to the original image pixel dimensions (e.g., 1920×1080).",
                where = "Needed whenever you draw detection boxes or crop regions on an original image whose size differs from the resized input image fed into the model.",
                how = """
val norm = Normalization(
    originalImageHeight = 1080f,
    originalImageWidth = 1920f,
    modelImageHeight = 640f,
    modelImageWidth = 640f
)

// Supported formats: YOLO, pascalVOC, coco, tfObjectDetection, tfRecordVariant
val originalBox = norm.YOLO(cx, cy, w, h)
                """.trimIndent()
            )

            is NavItem.PreProcessing.Image -> DetailPage(
                title = "Preprocessing: Image",
                what = "Image preprocessing resizes, crops, rotates, and converts raw image pixels into a ByteBuffer tensor format matching your model's input expectations.",
                where = "Use before image-based inference on TFLite, LiteRT, and ExecuTorch. Remember: normalize = true switches the buffer from UINT8 (1 byte/channel) to FLOAT32 (4 bytes/channel).",
                how = """
// Simple scaling shorthand
val buffer = bitmap.imageToScaledByteBuffer(
    inputWidth = 640,
    inputHeight = 640,
    inputAllocateSize = 640 * 640 * 3 * 4,
    normalize = true
)

// Flexible DSL for rotate + crop + resize + normalize
val dslBuffer = bitmap.preprocess(allocateSize = 640 * 640 * 3 * 4) {
    rotate(90f)
    crop(x = 0, y = 0, width = 300, height = 300)
    resize(width = 640, height = 640)
    normalize = true
}
                """.trimIndent()
            )
        }
        Spacer(modifier = Modifier.height(64.dp))
    }
}

@OptIn(ExperimentalResourceApi::class)
@Composable
fun IntroPage() {
    Column {
        Text("EdgeRt", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
        Text(
            "Load. Input. Output. Run.",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Featured LLM spotlight card
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    "ON-DEVICE LLMs — QWEN & GEMMA (SKaiNET)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Run Qwen and Gemma locally in pure Kotlin Multiplatform alongside Detection & Segmentation models (TFLite, LiteRT, ExecuTorch) — all with one 4-call builder API.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        DetailSection(
            header = "The 4-Call Builder API",
            content = """
val result = EdgeRt
    .load("files/qwen-2.5.onnx") // or "files/segmentation.tflite"
    .input(inputData)
    .output()
    .run()
            """.trimIndent(),
            isCode = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth().height(360.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.DarkGray)
        ) {
            Image(
                painter = painterResource(Res.drawable.edgert),
                contentDescription = "EdgeRt Poster",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(modifier = Modifier.height(48.dp))

        DetailSection(
            header = "What?",
            content = "EdgeRt runs two core workloads natively on mobile with Kotlin Multiplatform:\n• LLMs (Text): Qwen & Gemma via SKaiNET (pure Kotlin Multiplatform)\n• Detection & Segmentation: vision models via TFLite, LiteRT, and ExecuTorch"
        )

        DetailSection(
            header = "Where?",
            content = "Use EdgeRt in Kotlin Multiplatform or Compose Multiplatform apps targeting Android and iOS—especially with composeResources or when combining on-device LLMs (Qwen / Gemma) with detection & segmentation models in the same app."
        )

        DetailSection(
            header = "How?",
            content = """
// On-Device LLM (Qwen / Gemma) with SKaiNET
val llm = EdgeRt
    .load("files/qwen-2.5.onnx") // or "files/gemma-2b.onnx"
    .runtime(RuntimeType.SKAINET)
    .build()

llm.use { model ->
    val logits = model.input(promptTokenIds).output().run().floatArray(0)
}

// Detection & Segmentation with LiteRT (or TFLITE / EXECUTORCH)
val mask = EdgeRt
    .load("files/segmentation.tflite")
    .runtime(RuntimeType.LITERT)
    .input(imageBuffer)
    .output()
    .run()
    .floatArray(0)
            """.trimIndent(),
            isCode = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        SectionHeader("Features")
        BulletPoint("Native performance with one unified KMP builder API")
        BulletPoint("No more 16kb page-size issues on Android")
        BulletPoint("Switch between TFLite, LiteRT, ExecuTorch, and SKaiNET")
        BulletPoint("Official ExecuTorch support (PyTorch Mobile successor)")
        BulletPoint("Pure Kotlin Multiplatform ONNX execution via SKaiNET")
        BulletPoint("Built-in Preprocessing (image scaling, crop, rotate, normalize)")
        BulletPoint("Built-in Postprocessing (reshaping, box normalization, NMS)")
        BulletPoint("Hardware acceleration (GPU, NNAPI, Metal, CoreML)")

        Spacer(modifier = Modifier.height(32.dp))

        SectionHeader("Installation")
        DetailSection("Gradle", "implementation(\"io.github.shadadman:edgert-core:\$version\")", isCode = true)
    }
}

@Composable
fun DetailPage(title: String, what: String, where: String, how: String) {
    Column {
        Text(title, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(40.dp))

        DetailSection("What?", what)
        DetailSection("Where?", where)
        DetailSection("How?", how, isCode = true)
    }
}

@Composable
fun WarmingUpPage() {
    DetailPage(
        title = "Warming Up & Wake-Up",
        what = "Many runtimes and hardware delegates initialize heavy math kernels lazily on the first inference, causing a slow 'cold start'.\n\n• wakeUp() triggers lightweight delegate initialization and pre-touches tensors without running full inference.\n• warmUp() runs dry-run inferences to prime execution paths and memory caches.",
        where = "Use wakeUp() when entering a screen before the user triggers inference. Use warmUp() before real-time pipelines (like live camera detection) so the very first frame is as fast as the hundredth.",
        how = """
val runner = EdgeRt
    .load("files/efficientdet-lite2.tflite")
    .runtime(RuntimeType.LITERT)
    .wakeUp()
    .warmUp(
        iterations = 5,
        inputProvider = ImageInputProvider(inputBuffer)
    )
    .build()
        """.trimIndent()
    )
}

@Composable
fun DetailSection(header: String, content: String, isCode: Boolean = false) {
    Column(modifier = Modifier.padding(bottom = 36.dp)) {
        Text(
            header,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (isCode) {
            Surface(
                color = Color(0xFF1E1E1E),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color.DarkGray)
            ) {
                Text(
                    content,
                    modifier = Modifier.padding(20.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    color = Color(0xFFB0BEC5)
                )
            }
        } else {
            Text(
                content,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 12.dp),
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
fun BulletPoint(text: String) {
    Row(modifier = Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Text("•", modifier = Modifier.padding(end = 12.dp), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
    }
}
