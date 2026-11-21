package dev.livin.instaloader.utils

// androidMain

import android.content.Context
import java.text.SimpleDateFormat
import java.util.*

import android.content.ContentValues
import android.os.Build
import android.provider.MediaStore
import android.net.Uri

lateinit var appContext: Context

private fun deleteExistingMediaStoreFile(
    resolver: android.content.ContentResolver,
    collectionUri: Uri,
    fileName: String
) {
    runCatching {
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val selectionArgs = arrayOf("$fileName.%", "%Pictures/InstaLoader%")
        resolver.query(collectionUri, projection, selection, selectionArgs, null)?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIndex)
                val existingUri = android.content.ContentUris.withAppendedId(collectionUri, id)
                resolver.delete(existingUri, null, null)
            }
        }
    }
}

actual fun saveImageToFile(
    bytes: ByteArray,
    fileName: String
): String {

    val resolver = appContext.contentResolver
    val extension = bytes.detectImageExtension()
    val displayName = "$fileName.$extension"

    deleteExistingMediaStoreFile(
        resolver,
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        fileName
    )

    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/InstaLoader")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
    }

    val uri: Uri? = resolver.insert(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        contentValues
    )

    uri?.let {
        resolver.openOutputStream(it)?.use { stream ->
            stream.write(bytes)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            contentValues.clear()
            contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)
        }

        return uri.toString()
    }

    throw Exception("Failed to save image")
}
// androidMain


actual fun getCurrentDateTimeString(): String {
    val sdf = SimpleDateFormat("yyyy_MM_dd HH_mm_ss", Locale.getDefault())
    return sdf.format(Date())
}

actual fun saveVideoToFile(
    bytes: ByteArray,
    fileName: String
): String {

    val resolver = appContext.contentResolver
    val displayName = "$fileName.mp4"

    deleteExistingMediaStoreFile(
        resolver,
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        fileName
    )

    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
        put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
        put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/InstaLoader")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
    }

    val uri: Uri? = resolver.insert(
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        contentValues
    )

    uri?.let {
        resolver.openOutputStream(it)?.use { stream ->
            stream.write(bytes)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            contentValues.clear()
            contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)
        }

        return uri.toString()
    }

    throw Exception("Failed to save video")
}