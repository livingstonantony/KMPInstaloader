package dev.livin.instaloader.utils

// desktopMain

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.imageio.ImageIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual fun getCurrentDateTimeString(): String {
    val sdf = SimpleDateFormat("yyyy_MM_dd HH_mm_ss", Locale.getDefault())
    return sdf.format(Date())
}

/**
 * Returns:
 * Pictures/InstaLoader
 *
 * Works on macOS / Linux / Windows
 */
private fun getPicturesDirectory(): File {
    val home = System.getProperty("user.home")
    val picturesDir = File(home, "Pictures/InstaLoader")

    if (!picturesDir.exists()) {
        picturesDir.mkdirs()
    }

    return picturesDir
}

private fun removeExistingFiles(dir: File, fileName: String) {
    dir.listFiles()?.forEach { file ->
        if (file.isFile && (file.name == fileName || file.name.startsWith("${fileName}."))) {
            runCatching { file.delete() }
        }
    }
}

/**
 * Saves image bytes into:
 * Pictures/InstaLoader
 *
 * Returns absolute file path
 */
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
    val dir = getPicturesDirectory()
    removeExistingFiles(dir, fileName)

    val extension = bytes.detectImageExtension()

    val file = File(
        dir,
        "$fileName.$extension"
    )

    file.writeBytes(bytes)

    return file.absolutePath
}

/**
 * Saves video bytes into:
 * Pictures/InstaLoader
 *
 * Returns absolute file path
 */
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
    val dir = getPicturesDirectory()
    removeExistingFiles(dir, fileName)

    val file = File(
        dir,
        "$fileName.mp4"
    )

    file.writeBytes(bytes)
    return file.absolutePath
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
        val original = ImageIO.read(ByteArrayInputStream(bytes)) ?: return bytes
        val width = original.width
        val height = original.height
        if (width <= 0 || height <= 0) return bytes

        val watermarked = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val g = watermarked.createGraphics()
        g.drawImage(original, 0, 0, null)

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)

        val handle = if (profileId.startsWith("@")) profileId else "@$profileId"
        val fontSize = (height * 0.032f).coerceIn(16f, 60f)
        val font = Font("SansSerif", Font.BOLD, fontSize.toInt())
        g.font = font

        val metrics = g.fontMetrics
        val textWidth = metrics.stringWidth(handle)
        val textHeight = metrics.height

        val iconSize = (fontSize * 1.1f).toInt()
        val padding = (fontSize * 0.4f).toInt()
        val totalWidth = iconSize + padding + textWidth + (padding * 2)
        val totalHeight = maxOf(iconSize, textHeight) + (padding * 2)

        val margin = (height * 0.03f).toInt()
        val x = width - totalWidth - margin
        val y = height - totalHeight - margin

        g.color = Color(0, 0, 0, 160)
        g.fillRoundRect(x, y, totalWidth, totalHeight, 18, 18)

        val iconX = x + padding
        val iconY = y + (totalHeight - iconSize) / 2
        g.color = Color.WHITE
        g.stroke = BasicStroke((fontSize * 0.08f).coerceAtLeast(2f))
        g.drawRoundRect(iconX, iconY, iconSize, iconSize, (iconSize * 0.25f).toInt(), (iconSize * 0.25f).toInt())
        g.drawOval(iconX + iconSize / 4, iconY + iconSize / 4, iconSize / 2, iconSize / 2)
        val dotSize = (iconSize * 0.15f).coerceAtLeast(2f).toInt()
        g.fillOval(iconX + (iconSize * 0.72f).toInt(), iconY + (iconSize * 0.18f).toInt(), dotSize, dotSize)

        val textX = iconX + iconSize + padding
        val textY = y + (totalHeight - textHeight) / 2 + metrics.ascent
        g.drawString(handle, textX, textY)

        g.dispose()

        val ext = bytes.detectImageExtension().lowercase()
        val format = if (ext == "png") "png" else "jpg"
        val baos = ByteArrayOutputStream()
        ImageIO.write(watermarked, format, baos)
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