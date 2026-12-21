package org.kmp.playground.edgert.interpreter

import org.kmp.playground.edgert.model.ModelSource

internal actual fun createSkainetInterpreterWrapper(
    modelSource: ModelSource,
    options: InterpreterOptions
): PlatformInterpreterWrapper {
    throw UnsupportedOperationException(
        "SKaiNET runtime is not supported on iosX64 (Intel Simulator). Use iosArm64 or iosSimulatorArm64."
    )
}
