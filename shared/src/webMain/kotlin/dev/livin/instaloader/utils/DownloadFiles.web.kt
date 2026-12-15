package dev.livin.instaloader.utils

actual suspend fun saveImageToFile(bytes: ByteArray, fileName: String): String {
    TODO("Not yet implemented")
}

actual suspend fun saveVideoToFile(bytes: ByteArray, fileName: String): String {
    TODO("Not yet implemented")
}

actual fun getCurrentDateTimeString(): String {
    TODO("Not yet implemented")
}

actual suspend fun applyWatermarkToImage(bytes: ByteArray, profileId: String): ByteArray {
    return bytes
}

actual suspend fun applyWatermarkToVideo(bytes: ByteArray, profileId: String): ByteArray {
    return bytes
}