package dev.livin.instaloader.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.livin.instaloader.model.InstaMediaItem
import dev.livin.instaloader.model.InstaPost
import dev.livin.instaloader.repository.InstaScraper
import dev.livin.instaloader.datastore.WatermarkPreferences
import dev.livin.instaloader.utils.applyWatermarkToImage
import dev.livin.instaloader.utils.applyWatermarkToVideo
import dev.livin.instaloader.utils.getCurrentDateTimeString
import dev.livin.instaloader.utils.saveImageToFile
import dev.livin.instaloader.utils.saveTypedFiles
import dev.livin.instaloader.utils.saveVideoToFile
import dev.livin.instaloader.utils.isValidInstagramUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FileType {
    Image, Video
}

data class InstaUiState(
    val post: InstaPost? = null,
    val isFetchingPost: Boolean = false,
    val isDownloadingFile: Boolean = false,
    val isDownloadingFiles: Boolean = false,
    val postError: String? = null,
    val lastSavedPath: String? = null
)

sealed interface InstaIntent {

    data class FetchPost(
        val url: String
    ) : InstaIntent

    data class DownloadFile(
        val url: String, val type: FileType
    ) : InstaIntent

    data class DownloadMediaItems(
        val items: List<InstaMediaItem>
    ) : InstaIntent

    data class DownloadFiles(
        val urls: List<String>
    ) : InstaIntent

    data object Reset : InstaIntent
}

sealed interface InstaEffect {

    data class ShowMessage(
        val message: String
    ) : InstaEffect
}

class InstaViewModel(
    private val repository: InstaScraper = InstaScraper,
    private val watermarkPreferences: WatermarkPreferences = WatermarkPreferences()
) : ViewModel() {

    // State
    private val _uiState = MutableStateFlow(
        InstaUiState()
    )

    val uiState: StateFlow<InstaUiState> = _uiState.asStateFlow()

    // One-shot effects

    private val effectChannel = Channel<InstaEffect>(Channel.BUFFERED)

    val effects = effectChannel.receiveAsFlow()

    // Intent entry point

    fun onIntent(intent: InstaIntent) {

        println("Intent: $intent")
        when (intent) {

            is InstaIntent.FetchPost -> fetchPost(intent.url)

            is InstaIntent.DownloadFile -> downloadFile(intent.url, intent.type)

            is InstaIntent.DownloadMediaItems -> downloadMediaItems(intent.items)

            is InstaIntent.DownloadFiles -> downloadFiles(intent.urls)

            InstaIntent.Reset -> reduce { InstaUiState() }
        }
    }


    // Reducer

    private fun reduce(
        reducer: (InstaUiState) -> InstaUiState
    ) {
        _uiState.update(reducer)
    }


    // Fetch post

    private fun fetchPost(url: String) {

        val input = url.trim()

        when {

            input.isBlank() -> {
                reduce {
                    it.copy(postError = "URL cannot be empty")
                }
                return
            }

            !isValidInstagramUrl(input) -> {
                reduce {
                    it.copy(
                        postError = "Please use a valid Instagram URL"
                    )
                }
                return
            }
        }


        viewModelScope.launch {

            reduce {
                it.copy(
                    isFetchingPost = true,
                    postError = null,
                    post = null,
                    isDownloadingFile = false,
                    isDownloadingFiles = false,
                    lastSavedPath = null
                )
            }

            try {

                val post = repository.fetchPostData(input)

                reduce {
                    it.copy(
                        post = post, isFetchingPost = false
                    )
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                reduce {
                    it.copy(
                        isFetchingPost = false,
                        postError = "Unable to fetch post. " + "Please make sure it is public " + "and the URL is valid."
                    )
                }
            }
        }
    }


    // Download single file, process watermark and save

    private fun downloadFile(
        url: String, type: FileType
    ) {

        if (url.isBlank()) {
            sendEffect("File URL cannot be empty")
            return
        }

        viewModelScope.launch {
            reduce {
                it.copy(
                    isDownloadingFile = true
                )
            }

            try {
                val rawBytes = repository.downloadFile(url)
                if (rawBytes.isEmpty()) {
                    throw IllegalStateException(
                        "Received empty file data"
                    )
                }

                val post = _uiState.value.post

                val shortcode = post?.shortcode

                val author = post?.author?.ifBlank { shortcode.orEmpty() }.orEmpty()


                // Apply watermark when enabled

                val processedBytes =
                    if (watermarkPreferences.isWatermarkEnabled() && author.isNotBlank()) {

                        when (type) {

                            FileType.Image -> applyWatermarkToImage(
                                rawBytes, author
                            )

                            FileType.Video -> applyWatermarkToVideo(
                                rawBytes, author
                            )
                        }

                    } else {
                        rawBytes
                    }


                // File name

                val fileName = shortcode?.takeIf { it.isNotBlank() }?.let { "KMPI_${it}_1" }
                    ?: getCurrentDateTimeString()


                // Save file

                val savedPath = when (type) {

                    FileType.Image -> saveImageToFile(
                        processedBytes, fileName
                    )

                    FileType.Video -> saveVideoToFile(
                        processedBytes, fileName
                    )
                }

                reduce {
                    it.copy(
                        lastSavedPath = savedPath
                    )
                }

                val typeLabel = if (type == FileType.Image) "Image" else "Video"

                sendEffect("$typeLabel saved to: $savedPath")

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                sendEffect(
                    e.message ?: "Failed to download file"
                )

            } finally {

                reduce {
                    it.copy(
                        isDownloadingFile = false
                    )
                }
            }
        }
    }


    // Download carousel media

    private fun downloadMediaItems(
        items: List<InstaMediaItem>
    ) {

        if (items.isEmpty()) {
            sendEffect("No media items available")
            return
        }

        viewModelScope.launch {

            reduce {
                it.copy(
                    isDownloadingFiles = true
                )
            }

            try {

                val urls = items.map { it.url }

                val files = repository.downloadFiles(urls)

                val post = _uiState.value.post ?: throw IllegalStateException(
                    "Post details are not available"
                )

                val shortcode = post.shortcode

                val author = post.author.ifBlank { shortcode }


                val watermarkEnabled =
                    watermarkPreferences.isWatermarkEnabled() && author.isNotBlank()


                // Match downloaded bytes with media types

                val filesWithIndex = items.mapIndexedNotNull { index, item ->

                    val rawBytes = files.getOrNull(index)

                    if (rawBytes == null || rawBytes.isEmpty()) {
                        return@mapIndexedNotNull null
                    }


                    val processedBytes = if (watermarkEnabled) {

                        if (item.isVideo) {

                            applyWatermarkToVideo(
                                rawBytes, author
                            )

                        } else {

                            applyWatermarkToImage(
                                rawBytes, author
                            )
                        }

                    } else {
                        rawBytes
                    }


                    Triple(
                        processedBytes, item.isVideo, index + 1
                    )
                }


                if (filesWithIndex.isEmpty()) {
                    throw IllegalStateException(
                        "No valid media files downloaded"
                    )
                }


                val savedPaths = saveTypedFiles(
                    filesWithIndex, shortcode
                )

                val displayLocation = if (savedPaths.size == 1) {
                    savedPaths.first()
                } else if (savedPaths.isNotEmpty()) {
                    val firstPath = savedPaths.first()
                    val parentDir = if (firstPath.contains('/')) firstPath.substringBeforeLast('/') else ""
                    if (parentDir.isNotBlank()) parentDir else savedPaths.joinToString("\n")
                } else {
                    null
                }

                reduce {
                    it.copy(
                        lastSavedPath = displayLocation
                    )
                }

                sendEffect(
                    if (savedPaths.size == 1) {
                        "File saved to: ${savedPaths.first()}"
                    } else if (displayLocation != null) {
                        "Saved ${savedPaths.size} files to: $displayLocation"
                    } else {
                        "Saved ${filesWithIndex.size} files successfully"
                    }
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                sendEffect(
                    e.message ?: "Failed to download media files"
                )

            } finally {

                reduce {
                    it.copy(
                        isDownloadingFiles = false
                    )
                }
            }
        }
    }


    // Download a list of URLs without media item metadata

    private fun downloadFiles(
        urls: List<String>
    ) {

        if (urls.isEmpty()) {
            sendEffect("No URLs provided")
            return
        }

        viewModelScope.launch {

            reduce {
                it.copy(
                    isDownloadingFiles = true
                )
            }

            try {

                val files = repository.downloadFiles(urls)

                val post = _uiState.value.post ?: throw IllegalStateException(
                    "Post details are not available"
                )

                val shortcode = post.shortcode

                val author = post.author.ifBlank { shortcode }


                val watermarkEnabled =
                    watermarkPreferences.isWatermarkEnabled() && author.isNotBlank()


                val filesWithIndex = urls.mapIndexedNotNull { index, url ->

                    val rawBytes = files.getOrNull(index)

                    if (rawBytes == null || rawBytes.isEmpty()) {
                        return@mapIndexedNotNull null
                    }

                    val type = detectFileType(url)


                    val processedBytes = if (watermarkEnabled) {

                        when (type) {

                            FileType.Video -> applyWatermarkToVideo(
                                rawBytes, author
                            )

                            FileType.Image -> applyWatermarkToImage(
                                rawBytes, author
                            )
                        }

                    } else {
                        rawBytes
                    }


                    Triple(
                        processedBytes, type == FileType.Video, index + 1
                    )
                }


                if (filesWithIndex.isEmpty()) {
                    throw IllegalStateException(
                        "No valid media files downloaded"
                    )
                }


                val savedPaths = saveTypedFiles(
                    filesWithIndex, shortcode
                )

                val displayLocation = if (savedPaths.size == 1) {
                    savedPaths.first()
                } else if (savedPaths.isNotEmpty()) {
                    val firstPath = savedPaths.first()
                    val parentDir = if (firstPath.contains('/')) firstPath.substringBeforeLast('/') else ""
                    if (parentDir.isNotBlank()) parentDir else savedPaths.joinToString("\n")
                } else {
                    null
                }

                reduce {
                    it.copy(
                        lastSavedPath = displayLocation
                    )
                }

                sendEffect(
                    if (savedPaths.size == 1) {
                        "File saved to: ${savedPaths.first()}"
                    } else if (displayLocation != null) {
                        "Saved ${savedPaths.size} files to: $displayLocation"
                    } else {
                        "Saved ${filesWithIndex.size} files successfully"
                    }
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                sendEffect(
                    e.message ?: "Failed to download files"
                )

            } finally {

                reduce {
                    it.copy(
                        isDownloadingFiles = false
                    )
                }
            }
        }
    }


    // Detect file type for URLs without media metadata

    private fun detectFileType(
        url: String
    ): FileType {

        return when {

            url.contains(".mp4", ignoreCase = true) || url.contains(
                "/o1/v/t16/",
                ignoreCase = true
            ) || url.contains("/v/t50/", ignoreCase = true) || url.contains(
                "video",
                ignoreCase = true
            ) -> FileType.Video

            else -> FileType.Image
        }
    }


    // Emit one-shot UI effect

    private fun sendEffect(
        message: String
    ) {
        viewModelScope.launch {
            effectChannel.send(
                InstaEffect.ShowMessage(message)
            )
        }
    }
}