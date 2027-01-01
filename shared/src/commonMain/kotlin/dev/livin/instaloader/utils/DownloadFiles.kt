package dev.livin.instaloader.utils

// commonMain

import dev.livin.instaloader.ioDispatcher
import kotlinx.coroutines.withContext

expect suspend fun saveImageToFile(
    bytes: ByteArray,
    fileName: String
): String

expect suspend fun saveVideoToFile(
    bytes: ByteArray,
    fileName: String
): String

expect suspend fun applyWatermarkToImage(
    bytes: ByteArray,
    profileId: String
): ByteArray

expect suspend fun applyWatermarkToVideo(
    bytes: ByteArray,
    profileId: String
): ByteArray

expect fun getCurrentDateTimeString(): String


suspend fun saveVideosToFile(files: List<ByteArray?>): List<String> = withContext(ioDispatcher) {
    val savedPaths = mutableListOf<String>()
    val baseName = getCurrentDateTimeString() // SAME format, single call
    files.forEachIndexed { index, bytes ->
        if (bytes != null) {
            val fileName = "${baseName}_${index + 1}"
            val path = saveVideoToFile(bytes, fileName)
            savedPaths.add(path)
        }
    }
    savedPaths
}

suspend fun saveImagesToFiles(files: List<ByteArray?>): List<String> = withContext(ioDispatcher) {
    val savedPaths = mutableListOf<String>()
    val baseName = getCurrentDateTimeString() // SAME format, single call

    files.forEachIndexed { index, bytes ->
        if (bytes != null) {
            val fileName = "${baseName}_${index + 1}"
            val path = saveImageToFile(bytes, fileName)
            savedPaths.add(path)
        }
    }

    savedPaths
}


suspend fun saveTypedFiles(
    files: List<Triple<ByteArray?, Boolean, Int>>,
    shortcode: String
): List<String> = withContext(ioDispatcher) {
    val savedPaths = mutableListOf<String>()

    files.forEach { (bytes, isVideo, index) ->
        if (bytes != null && bytes.isNotEmpty()) {
            val fileName = "KMPI_${shortcode}_${index}"

            val path = if (isVideo) {
                saveVideoToFile(bytes, fileName)
            } else {
                saveImageToFile(bytes, fileName)
            }

            savedPaths.add(path)
        }
    }

    savedPaths
}
