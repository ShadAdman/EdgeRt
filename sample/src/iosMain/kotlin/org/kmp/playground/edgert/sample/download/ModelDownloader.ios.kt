package org.kmp.playground.edgert.sample.download

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSUserDomainMask
import platform.Foundation.downloadTaskWithURL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@OptIn(ExperimentalForeignApi::class)
actual suspend fun downloadModelToFile(
    url: String,
    fileName: String,
    onProgress: (Float) -> Unit
): String = suspendCancellableCoroutine { continuation ->
    val fileManager = NSFileManager.defaultManager
    val cachesUrl = fileManager.URLsForDirectory(NSCachesDirectory, NSUserDomainMask)
        .firstOrNull() as? NSURL
        ?: run {
            continuation.resumeWithException(IllegalStateException("Unable to locate iOS caches directory."))
            return@suspendCancellableCoroutine
        }

    val modelsDir = cachesUrl.URLByAppendingPathComponent("models")!!
    val modelsDirPath = modelsDir.path
        ?: run {
            continuation.resumeWithException(IllegalStateException("Unable to resolve models cache path."))
            return@suspendCancellableCoroutine
        }

    if (!fileManager.fileExistsAtPath(modelsDirPath)) {
        fileManager.createDirectoryAtURL(
            modelsDir,
            withIntermediateDirectories = true,
            attributes = null,
            error = null
        )
    }

    val targetUrl = modelsDir.URLByAppendingPathComponent(fileName)!!
    val targetPath = targetUrl.path!!
    if (fileManager.fileExistsAtPath(targetPath)) {
        onProgress(1f)
        continuation.resume(targetPath)
        return@suspendCancellableCoroutine
    }

    val nsUrl = NSURL.URLWithString(url)
        ?: run {
            continuation.resumeWithException(IllegalArgumentException("Invalid model URL: $url"))
            return@suspendCancellableCoroutine
        }

    val task = NSURLSession.sharedSession.downloadTaskWithURL(nsUrl) { tempLocation, _, error ->
        if (error != null) {
            continuation.resumeWithException(RuntimeException("Model download failed: ${error.localizedDescription}"))
            return@downloadTaskWithURL
        }
        if (tempLocation == null) {
            continuation.resumeWithException(RuntimeException("Model download returned no file location."))
            return@downloadTaskWithURL
        }

        val moved = fileManager.moveItemAtURL(tempLocation, targetUrl, null)
        if (moved) {
            onProgress(1f)
            continuation.resume(targetPath)
        } else {
            continuation.resumeWithException(RuntimeException("Failed to move downloaded model to $targetPath"))
        }
    }

    continuation.invokeOnCancellation { task.cancel() }
    task.resume()
}
