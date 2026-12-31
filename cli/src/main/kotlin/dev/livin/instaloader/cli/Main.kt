package dev.livin.instaloader.cli

import dev.livin.instaloader.model.InstaMediaItem
import dev.livin.instaloader.repository.InstaScraper
import dev.livin.instaloader.utils.applyWatermarkToImage
import java.io.File
import kotlinx.coroutines.runBlocking

fun main(args: Array<String>) {
    if (args.isEmpty() || args.contains("--help") || args.contains("-h")) {
        printHelp()
        return
    }

    var isWatermarkEnabled = true
    var customWatermarkHandle: String? = null
    var outputDir = "."
    var url: String? = null

    var i = 0
    while (i < args.size) {
        val arg = args[i]
        when {
            arg == "-h" || arg == "--help" -> {
                printHelp()
                return
            }
            arg == "-nw" || arg == "--no-watermark" -> {
                isWatermarkEnabled = false
            }
            arg == "-w" || arg == "--watermark" -> {
                if (i + 1 < args.size) {
                    val valArg = args[++i]
                    if (valArg.equals("false", ignoreCase = true) || valArg.equals("off", ignoreCase = true)) {
                        isWatermarkEnabled = false
                    } else {
                        customWatermarkHandle = valArg
                        isWatermarkEnabled = true
                    }
                } else {
                    println("Error: Missing watermark handle after $arg")
                    return
                }
            }
            arg.startsWith("--watermark=") -> {
                val valArg = arg.substringAfter("=")
                if (valArg.equals("false", ignoreCase = true) || valArg.equals("off", ignoreCase = true)) {
                    isWatermarkEnabled = false
                } else {
                    customWatermarkHandle = valArg
                    isWatermarkEnabled = true
                }
            }
            arg == "-o" || arg == "--output" -> {
                if (i + 1 < args.size) {
                    outputDir = args[++i]
                } else {
                    println("Error: Missing output directory after $arg")
                    return
                }
            }
            arg.startsWith("--output=") -> {
                outputDir = arg.substringAfter("=")
            }
            !arg.startsWith("-") -> {
                url = arg
            }
            else -> {
                println("Unknown option: $arg")
                printHelp()
                return
            }
        }
        i++
    }

    if (url.isNullOrBlank()) {
        println("Error: No Instagram URL provided.")
        printHelp()
        return
    }

    println("==========================================")
    println("          KMP InstaLoader CLI             ")
    println("==========================================")
    println("Fetching post from: $url")

    runBlocking {
        try {
            val post = InstaScraper.fetchPostData(url)

            println("\n[POST DETAILS]")
            if (post.author.isNotBlank()) {
                println("Author: @${post.author}")
            }
            println("Shortcode: ${post.shortcode}")
            if (post.caption.isNotBlank()) {
                val captionPreview = if (post.caption.length > 80) {
                    post.caption.take(80).replace("\n", " ") + "..."
                } else {
                    post.caption.replace("\n", " ")
                }
                println("Caption: $captionPreview")
            }

            val mediaItems: List<InstaMediaItem> = if (post.mediaItems.isNotEmpty()) {
                post.mediaItems
            } else {
                val items = mutableListOf<InstaMediaItem>()
                post.images.forEach { imgUrl ->
                    items.add(InstaMediaItem(url = imgUrl, isVideo = false))
                }
                post.video?.let { vidUrl ->
                    items.add(InstaMediaItem(url = vidUrl, isVideo = true))
                }
                items
            }

            if (mediaItems.isEmpty()) {
                println("No media items found in post.")
                return@runBlocking
            }

            println("\nFound ${mediaItems.size} media item(s). Downloading...")

            val downloadUrls = mediaItems.map { it.url }
            val downloadedBytes = InstaScraper.downloadFiles(downloadUrls)

            val rawHandle = if (!customWatermarkHandle.isNullOrBlank()) {
                customWatermarkHandle
            } else {
                post.author
            }

            val effectiveWatermarkHandle = if (rawHandle.isNotBlank()) {
                rawHandle
            } else {
                "InstaLoader"
            }

            val filesWithIndex = mutableListOf<Triple<ByteArray?, Boolean, Int>>()

            downloadedBytes.forEachIndexed { index, bytes ->
                if (bytes != null && bytes.isNotEmpty()) {
                    val isVideo = mediaItems.getOrNull(index)?.isVideo == true
                    val processedBytes = if (!isVideo && isWatermarkEnabled) {
                        println("Applying watermark '@$effectiveWatermarkHandle' to image ${index + 1}...")
                        applyWatermarkToImage(bytes, effectiveWatermarkHandle)
                    } else {
                        bytes
                    }
                    filesWithIndex.add(Triple(processedBytes, isVideo, index + 1))
                }
            }

            if (filesWithIndex.isEmpty()) {
                println("Error: Failed to download any media files.")
                return@runBlocking
            }

            println("\nSaving files...")

            val savedPaths = saveFilesToDirectory(filesWithIndex, post.shortcode, outputDir)

            println("\nSUCCESS! Saved ${savedPaths.size} file(s):")
            savedPaths.forEachIndexed { idx, path ->
                println("  [${idx + 1}] $path")
            }

        } catch (e: Exception) {
            println("\nError: ${e.message}")
            e.printStackTrace()
        } finally {
            InstaScraper.close()
        }
    }
}

private fun saveFilesToDirectory(
    files: List<Triple<ByteArray?, Boolean, Int>>,
    shortcode: String,
    dirPath: String
): List<String> {
    val dir = File(dirPath)
    if (!dir.exists()) {
        dir.mkdirs()
    }

    val savedPaths = mutableListOf<String>()

    files.forEach { (bytes, isVideo, index) ->
        if (bytes != null && bytes.isNotEmpty()) {
            val ext = if (isVideo) "mp4" else "jpg"
            val file = File(dir, "KMPI_${shortcode}_${index}.$ext")
            file.writeBytes(bytes)
            savedPaths.add(file.absolutePath)
        }
    }

    return savedPaths
}

fun printHelp() {
    println("KMP InstaLoader CLI")
    println("Usage: java -jar kmpinstaloader.jar [OPTIONS] <INSTAGRAM_URL>")
    println()
    println("Options:")
    println("  -nw, --no-watermark        Disable watermark on downloaded images (watermark is enabled by default using post author)")
    println("  -w, --watermark <handle>   Override default watermark with custom username handle")
    println("  -o, --output <dir>         Save media files to specified directory (default: current directory)")
    println("  -h, --help                 Show this help message")
    println()
    println("Examples:")
    println("  java -jar kmpinstaloader.jar https://www.instagram.com/p/C_1234567/")
    println("  java -jar kmpinstaloader.jar -nw https://www.instagram.com/p/C_1234567/")
    println("  java -jar kmpinstaloader.jar -w custom_handle -o ./downloads https://www.instagram.com/p/C_1234567/")
}
