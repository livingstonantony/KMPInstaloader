package dev.livin.instaloader.utils

// androidMain

import android.content.Context
import java.text.SimpleDateFormat
import java.util.*

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.provider.MediaStore
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

actual suspend fun saveImageToFile(
    bytes: ByteArray,
    fileName: String
): String = withContext(Dispatchers.IO) {
    saveImageToFileBlocking(bytes, fileName)
}

private fun saveImageToFileBlocking(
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

        return "Pictures/InstaLoader/$displayName"
    }

    throw Exception("Failed to save image")
}
// androidMain


actual fun getCurrentDateTimeString(): String {
    val sdf = SimpleDateFormat("yyyy_MM_dd HH_mm_ss", Locale.getDefault())
    return sdf.format(Date())
}

actual suspend fun saveVideoToFile(
    bytes: ByteArray,
    fileName: String
): String = withContext(Dispatchers.IO) {
    saveVideoToFileBlocking(bytes, fileName)
}

private fun saveVideoToFileBlocking(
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

        return "Pictures/InstaLoader/$displayName"
    }

    throw Exception("Failed to save video")
}

actual suspend fun applyWatermarkToImage(
    bytes: ByteArray,
    profileId: String
): ByteArray = withContext(Dispatchers.Default) {
    applyWatermarkToImageBlocking(bytes, profileId)
}

private fun applyWatermarkToImageBlocking(
    bytes: ByteArray,
    profileId: String
): ByteArray {
    if (bytes.isEmpty() || profileId.isBlank()) return bytes
    return runCatching {
        val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return bytes
        val mutableBitmap = original.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutableBitmap)

        val width = canvas.width
        val height = canvas.height

        val handle = if (profileId.startsWith("@")) profileId else "@$profileId"
        val fontSize = (height * 0.032f).coerceIn(24f, 72f)

        val paint = Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = fontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val textBounds = Rect()
        paint.getTextBounds(handle, 0, handle.length, textBounds)
        val textWidth = paint.measureText(handle)
        val textHeight = textBounds.height().toFloat()

        val iconSize = fontSize * 1.1f
        val padding = fontSize * 0.4f
        val totalWidth = iconSize + padding + textWidth + (padding * 2)
        val totalHeight = maxOf(iconSize, textHeight) + (padding * 2)

        val margin = height * 0.03f
        val x = width - totalWidth - margin
        val y = height - totalHeight - margin

        val bgPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#99000000")
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val rect = RectF(x, y, x + totalWidth, y + totalHeight)
        canvas.drawRoundRect(rect, 20f, 20f, bgPaint)

        val iconX = x + padding
        val iconY = y + (totalHeight - iconSize) / 2f
        val strokePaint = Paint().apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = (fontSize * 0.08f).coerceAtLeast(3f)
            isAntiAlias = true
        }
        canvas.drawRoundRect(RectF(iconX, iconY, iconX + iconSize, iconY + iconSize), iconSize * 0.25f, iconSize * 0.25f, strokePaint)
        canvas.drawCircle(iconX + iconSize / 2f, iconY + iconSize / 2f, iconSize / 4f, strokePaint)
        val dotPaint = Paint().apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawCircle(iconX + iconSize * 0.75f, iconY + iconSize * 0.25f, (fontSize * 0.06f).coerceAtLeast(2f), dotPaint)

        val textX = iconX + iconSize + padding
        val textY = y + (totalHeight + textHeight) / 2f - 4f
        canvas.drawText(handle, textX, textY, paint)

        val baos = ByteArrayOutputStream()
        val format = if (bytes.detectImageExtension() == "png") Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        mutableBitmap.compress(format, 95, baos)
        val result = baos.toByteArray()
        if (result.isNotEmpty()) result else bytes
    }.getOrDefault(bytes)
}

actual suspend fun applyWatermarkToVideo(
    bytes: ByteArray,
    profileId: String
): ByteArray {
    return bytes
}