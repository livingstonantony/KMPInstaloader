package dev.livin.instaloader.utils

// iosMain

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Photos.PHAssetChangeRequest
import platform.Photos.PHPhotoLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@OptIn(ExperimentalForeignApi::class)
actual suspend fun saveImageToFile(
    bytes: ByteArray,
    fileName: String
): String = withContext(Dispatchers.Default) {
    val data = bytes.toNSData()

    val dir = NSSearchPathForDirectoriesInDomains(
        NSDocumentDirectory,
        NSUserDomainMask,
        true
    ).first() as String

    val extension = bytes.detectImageExtension()
    val path = "$dir/$fileName.$extension"

    check(NSFileManager.defaultManager.createFileAtPath(
        path,
        data,
        null
    )) { "Failed to write image file: $path" }

    suspendCancellableCoroutine { continuation ->
        PHPhotoLibrary.sharedPhotoLibrary().performChanges({
            PHAssetChangeRequest.creationRequestForAssetFromImageAtFileURL(
                NSURL.fileURLWithPath(path)
            )
        }, completionHandler = { success, error ->
            if (success) {
                continuation.resume(path)
            } else {
                continuation.resumeWithException(
                    IllegalStateException(
                        error?.localizedDescription ?: "Failed to save image to Photos"
                    )
                )
            }
        })
    }
}

@OptIn(ExperimentalForeignApi::class)
actual suspend fun saveVideoToFile(
    bytes: ByteArray,
    fileName: String
): String = withContext(Dispatchers.Default) {
    val data = bytes.toNSData()

    val dir = NSSearchPathForDirectoriesInDomains(
        NSDocumentDirectory,
        NSUserDomainMask,
        true
    ).first() as String

    val path = "$dir/$fileName.mp4"

    check(NSFileManager.defaultManager.createFileAtPath(
        path,
        data,
        null
    )) { "Failed to write video file: $path" }

    suspendCancellableCoroutine { continuation ->
        PHPhotoLibrary.sharedPhotoLibrary().performChanges({
            PHAssetChangeRequest.creationRequestForAssetFromVideoAtFileURL(
                NSURL.fileURLWithPath(path)
            )
        }, completionHandler = { success, error ->
            if (success) {
                continuation.resume(path)
            } else {
                continuation.resumeWithException(
                    IllegalStateException(
                        error?.localizedDescription ?: "Failed to save video to Photos"
                    )
                )
            }
        })
    }
}


actual fun getCurrentDateTimeString(): String {
    val formatter = NSDateFormatter()
    formatter.dateFormat = "yyyy_MM_dd HH_mm_ss"
    return formatter.stringFromDate(NSDate())
}

actual suspend fun applyWatermarkToImage(
    bytes: ByteArray,
    profileId: String
): ByteArray {
    return bytes
}

actual suspend fun applyWatermarkToVideo(
    bytes: ByteArray,
    profileId: String
): ByteArray {
    return bytes
}