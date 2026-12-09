# Library Documentation

This document describes the core features and utilities available in the KMPInstaloader project.

## InstaRepository
`dev.livin.instaloader.repository.InstaRepository`

The primary repository for interacting with Instagram's GraphQL API and handling file downloads.

### Features
- **`getPost(url: String): InstaPost`**: 
  - Extracts the shortcode from a given Instagram URL.
  - Fetches post metadata (caption, image URLs, video URLs) using Instagram's GraphQL query endpoint.
  - Supports sidecar posts (carousel) and single media posts.
- **`downloadFile(url: String): ByteArray`**: 
  - Downloads a single file from a given URL and returns it as a `ByteArray`.
- **`downloadFiles(urls: List<String>): List<ByteArray?>`**: 
  - Downloads multiple files concurrently using Coroutines (`async`/`awaitAll`).
  - Gracefully handles individual download failures by returning `null` for failed items.

---

## DownloadFiles Utility
`dev.livin.instaloader.utils.DownloadFiles`

Platform-specific utilities for saving media files to the local file system.

### Platform-Specific (Expect)
- **`saveImageToFile(bytes: ByteArray, fileName: String): String`**: 
  - Saves a byte array as an image file on the target platform. Returns the absolute path of the saved file.
- **`saveVideoToFile(bytes: ByteArray, fileName: String): String`**: 
  - Saves a byte array as a video file on the target platform. Returns the absolute path of the saved file.
- **`getCurrentDateTimeString(): String`**: 
  - Returns a formatted timestamp string used for generating unique filenames.

### Common Implementation
- **`saveImagesToFiles(files: List<ByteArray?>): List<String>`**: 
  - Takes a list of image byte arrays.
  - Generates filenames using a single timestamp base (e.g., `TIMESTAMP_1`, `TIMESTAMP_2`).
  - Calls `saveImageToFile` for each valid byte array.
  - Returns a list of paths for all successfully saved images.
