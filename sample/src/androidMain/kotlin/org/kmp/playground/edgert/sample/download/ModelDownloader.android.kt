package org.kmp.playground.edgert.sample.download

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object SampleModelCache {
    lateinit var cacheDir: File

    fun init(directory: File) {
        cacheDir = File(directory, "models").apply { mkdirs() }
    }
}

actual suspend fun downloadModelToFile(
    url: String,
    fileName: String,
    onProgress: (Float) -> Unit
): String = withContext(Dispatchers.IO) {
    val modelsDir = try {
        SampleModelCache.cacheDir
    } catch (_: UninitializedPropertyAccessException) {
        error("SampleModelCache.init(context.filesDir) must be called before downloading models.")
    }

    val targetFile = File(modelsDir, fileName)
    if (targetFile.exists() && targetFile.length() > 0L) {
        onProgress(1f)
        return@withContext targetFile.absolutePath
    }

    val tempFile = File(modelsDir, "$fileName.tmp")
    var connection: HttpURLConnection? = null
    try {
        connection = (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 60_000
            connect()
        }

        val status = connection.responseCode
        if (status !in 200..299) {
            error("Failed to download model from $url (HTTP $status).")
        }

        val totalBytes = connection.contentLengthLong
        var downloadedBytes = 0L

        connection.inputStream.use { input ->
            tempFile.outputStream().use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    downloadedBytes += read
                    if (totalBytes > 0L) {
                        onProgress((downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f))
                    }
                }
            }
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }

        onProgress(1f)
        targetFile.absolutePath
    } catch (t: Throwable) {
        if (tempFile.exists()) tempFile.delete()
        throw t
    } finally {
        connection?.disconnect()
    }
}
