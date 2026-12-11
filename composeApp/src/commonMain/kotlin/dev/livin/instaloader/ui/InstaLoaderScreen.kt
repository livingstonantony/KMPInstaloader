package dev.livin.instaloader.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.livin.instaloader.viewmodel.InstaIntent
import dev.livin.instaloader.viewmodel.InstaEffect
import dev.livin.instaloader.viewmodel.InstaViewModel
import kmpinstaloader.composeapp.generated.resources.Res
import kmpinstaloader.composeapp.generated.resources.download_2
import org.jetbrains.compose.resources.painterResource

@Composable
fun InstaLoaderScreen(
    postUrl: String?,
    viewModel: InstaViewModel = viewModel {
        InstaViewModel()
    }
) {

    var shortcode by remember { mutableStateOf(postUrl.orEmpty()) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val keyboardController =
        androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    val snackbarHostState = remember {
        SnackbarHostState()
    }


    // Handle shared URL
    LaunchedEffect(postUrl) {
        println("Post URL: $postUrl")
        postUrl?.let { url ->
            shortcode = url
            viewModel.onIntent(
                InstaIntent.FetchPost(url)
            )
        }
    }

    // Collect one-shot effects
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            println("Effect: $effect")
            when (effect) {
                is InstaEffect.ShowMessage -> {
                    snackbarHostState.showSnackbar(message = effect.message)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Text(
                    text = "KMP Instaloader",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(
                        top = 16.dp,
                        bottom = 24.dp
                    )
                )

                // URL Input
                OutlinedTextField(
                    value = shortcode,
                    onValueChange = { shortcode = it },
                    label = {
                        Text("Instagram post URL")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            keyboardController?.hide()
                            viewModel.onIntent(
                                InstaIntent.FetchPost(shortcode)
                            )
                        }
                    ),
                    trailingIcon = {
                        Box(
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable {
                                    keyboardController?.hide()
                                    viewModel.onIntent(
                                        InstaIntent.FetchPost(shortcode)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.download_2),
                                contentDescription = "Fetch",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Fetching post
                if (uiState.isFetchingPost) {
                    CircularProgressIndicator()
                    Text(
                        text = "Fetching post...",
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                // Fetch error
                uiState.postError?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                // Post content
                uiState.post?.let { post ->
                    PostDetails(
                        post = post,
                        isDownloading = uiState.isDownloadingFile,
                        isDownloadAllLoading = uiState.isDownloadingFiles,
                        downloadAll = { mediaItems ->
                            viewModel.onIntent(
                                InstaIntent.DownloadMediaItems(
                                    mediaItems
                                )
                            )
                        },
                        downloadFile = { file, type, index ->
                            viewModel.onIntent(
                                InstaIntent.DownloadFile(url = file, type = type, index = index)
                            )
                        }
                    )
                }

                // Saved location scrolls with the post details.
                uiState.lastSavedPath?.let { path ->
                    Text(
                        text = buildAnnotatedString {
                            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                                append("Saved Location: ")
                            }
                            if (path.contains("Pictures", ignoreCase = true)) {
                                val index = path.indexOf("Pictures", ignoreCase = true)
                                val prefix = path.substring(0, index).trimEnd('/')
                                if (prefix.isNotEmpty()) {
                                    append(prefix)
                                }
                                append("/Pictures/")
                                val remainder = path.substring(index + "Pictures".length).trimStart('/')
                                append(remainder)
                            } else {
                                append(path)
                            }
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )
                }

                // Single download status
                if (uiState.isDownloadingFile) {
                    Text(
                        text = "Downloading...",
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }

                // Multiple download status
                if (uiState.isDownloadingFiles) {
                    Text(
                        text = "Downloading all media...",
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

}