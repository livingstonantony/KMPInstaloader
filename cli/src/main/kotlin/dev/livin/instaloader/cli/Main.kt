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
    val urlsToProcess = mutableListOf<String>()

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
            arg == "-f" || arg == "--file" -> {
                if (i + 1 < args.size) {
                    val filePath = args[++i]
                    val loadedUrls = readUrlsFromFile(filePath)
                    if (loadedUrls != null) {
                        urlsToProcess.addAll(loadedUrls)
                    } else {
                        return
                    }
                } else {
                    println("Error: Missing file path after $arg")
                    return
                }
            }
            arg.startsWith("--file=") -> {
                val filePath = arg.substringAfter("=")
                val loadedUrls = readUrlsFromFile(filePath)
                if (loadedUrls != null) {
                    urlsToProcess.addAll(loadedUrls)
                } else {
                    return
                }
            }
            !arg.startsWith("-") -> {
                urlsToProcess.add(arg)
            }
            else -> {
                println("Unknown option: $arg")
                printHelp()
                return
            }
        }
        i++
    }

    val distinctUrls = urlsToProcess.map { it.trim().removeSurrounding("\"").removeSurrounding("'") }
        .filter { it.isNotBlank() }
        .distinct()

    if (distinctUrls.isEmpty()) {
        println("Error: No Instagram URL or input file provided.")
        printHelp()
        return
    }

    println("==========================================")
    println("          KMP InstaLoader CLI             ")
    println("==========================================")
    println("Total posts to process: ${distinctUrls.size}")

    runBlocking {
        var successCount = 0
        var failCount = 0
        var totalSavedFiles = 0

        try {
            distinctUrls.forEachIndexed { postIndex, url ->
                println("\n------------------------------------------")
                println("[Post ${postIndex + 1}/${distinctUrls.size}] Fetching: $url")
                println("------------------------------------------")

                try {
                    val post = InstaScraper.fetchPostData(url)

                    println("[POST DETAILS]")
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
                        println("Warning: No media items found in post.")
                        failCount++
                        return@forEachIndexed
                    }

                    println("Found ${mediaItems.size} media item(s). Downloading...")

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
                        println("Error: Failed to download media files for $url")
                        failCount++
                        return@forEachIndexed
                    }

                    val savedPaths = saveFilesToDirectory(filesWithIndex, post.shortcode, outputDir)
                    totalSavedFiles += savedPaths.size
                    successCount++

                    println("Saved ${savedPaths.size} file(s):")
                    savedPaths.forEachIndexed { idx, path ->
                        println("  [${idx + 1}] $path")
                    }

                } catch (e: Exception) {
                    println("Error processing post ($url): ${e.message}")
                    failCount++
                }
            }

            println("\n==========================================")
            println("            DOWNLOAD SUMMARY              ")
            println("==========================================")
            println("Total posts processed: ${distinctUrls.size}")
            println("Successful: $successCount")
            println("Failed: $failCount")
            println("Total files saved: $totalSavedFiles")
            println("Saved to: ${File(outputDir).absolutePath}")

        } finally {
            InstaScraper.close()
        }
    }
}

private fun readUrlsFromFile(filePath: String): List<String>? {
    val file = File(filePath)
    if (!file.exists()) {
        println("Error: File not found: $filePath")
        return null
    }

    return try {
        file.readLines()
            .map { it.trim().removeSurrounding("\"").removeSurrounding("'") }
            .filter { it.isNotBlank() && !it.startsWith("#") }
    } catch (e: Exception) {
        println("Error reading file '$filePath': ${e.message}")
        null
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
    println("Usage: java -jar kmpinstaloader.jar [OPTIONS] <INSTAGRAM_URL1> [INSTAGRAM_URL2 ...]")
    println()
    println("Options:")
    println("  -f, --file <file_path>     Read list of Instagram URLs from a text file (one URL per line)")
    println("  -nw, --no-watermark        Disable watermark on downloaded images (enabled by default)")
    println("  -w, --watermark <handle>   Override default watermark with custom username handle")
    println("  -o, --output <dir>         Save media files to specified directory (default: current directory)")
    println("  -h, --help                 Show this help message")
    println()
    println("Examples:")
    println("  # Single post download:")
    println("  java -jar kmpinstaloader.jar https://www.instagram.com/p/C_1234567/")
    println()
    println("  # Multiple posts download:")
    println("  java -jar kmpinstaloader.jar https://www.instagram.com/p/URL1 https://www.instagram.com/p/URL2")
    println()
    println("  # Download posts listed in a text file:")
    println("  java -jar kmpinstaloader.jar -f urls.txt")
    println()
    println("  # Combine file and options:")
    println("  java -jar kmpinstaloader.jar -f urls.txt -w custom_handle -o ./downloads")
}
