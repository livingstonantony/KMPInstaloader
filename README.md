# KMPInstaloader

[![Google Play](https://img.shields.io/badge/Google%20Play-Get%20it%20on%20Play%20Store-414141?logo=google-play&logoColor=white)](https://play.google.com/store/apps/details?id=dev.livin.instaloader) [![Android APK](https://img.shields.io/badge/Download-Android%20APK-3DDC84?logo=android&logoColor=white)](https://github.com/livingstonantony/KMPInstaloader/tree/master/doc/Android_KMP_Instaloader.apk) [![Discord](https://img.shields.io/badge/Discord-KMPInstaloader-5865F2?logo=discord&logoColor=white)](https://discord.com/channels/1491463417914069105/1491465908512751786)

Kotlin Multiplatform Instagram media downloader for Mobile, Desktop, and CLI.
Download images from public Instagram posts and videos from public Reels.
Built with KMP and Compose Multiplatform, with support for Android, Desktop, and Terminal CLI environments.

[<img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="75" alt="Get it on Google Play">](https://play.google.com/store/apps/details?id=dev.livin.instaloader)

Inspired by the Python [instaloader](https://github.com/instaloader/instaloader) library, this project aims to provide a similar capability for the Kotlin ecosystem, supporting Android, iOS, Desktop, Web, and CLI.

> **Note:** Currently, it supports downloading public posts, carousels, and reels; access to private posts is under development.

---

## Supported Platforms
- **Android** ([Google Play Store](https://play.google.com/store/apps/details?id=dev.livin.instaloader))
- **Desktop** (JVM / Compose Multiplatform)
- **CLI** (Command Line Interface - Executable Fat JAR)
- **iOS** (Under Development)
- **Web** (Kotlin/JS & WasmJS - Under Development)

---

## Command Line Interface (CLI)

KMPInstaloader includes a standalone CLI executable jar (`kmpinstaloader.jar`) for batch downloading public Instagram posts directly from the terminal.

### Building the CLI Executable Jar
```bash
./gradlew :cli:shadowJar
# Generated executable JAR will be at: cli/build/libs/kmpinstaloader.jar
```

### CLI Command Options

```text
Usage: java -jar kmpinstaloader.jar [OPTIONS] <INSTAGRAM_URL1> [INSTAGRAM_URL2 ...]

Options:
  -f, --file <file_path>     Read list of Instagram URLs from a text file (one URL per line)
  -w, --watermark <handle>   Override default watermark with custom username handle
  -nw, --no-watermark        Disable watermark overlay on downloaded images
  -o, --output <dir>         Save media files to specified directory (default: current directory)
  -h, --help                 Show help message
```

### CLI Usage Examples

#### 1. Download Single Post/Reel
```bash
java -jar kmpinstaloader.jar https://www.instagram.com/p/C_1234567/
```

#### 2. Download Multiple Posts at Once
```bash
java -jar kmpinstaloader.jar https://www.instagram.com/p/POST1/ https://www.instagram.com/p/POST2/
```

#### 3. Download Posts from a Text File (`urls.txt`)
Create a text file `urls.txt` containing one Instagram URL per line:
```text
# Instagram URL list
https://www.instagram.com/p/POST1/
https://www.instagram.com/reel/REEL1/
```
Then run:
```bash
java -jar kmpinstaloader.jar -f urls.txt
```

#### 4. Download with Custom Options (Output Directory & Watermark Override)
```bash
# Save to ./my_downloads with a custom watermark overlay
java -jar kmpinstaloader.jar -f urls.txt -o ./my_downloads -w custom_handle

# Download without any watermark
java -jar kmpinstaloader.jar -nw -o ./my_downloads https://www.instagram.com/p/POST1/
```

---

### UI Screenshots:

<img src="https://github.com/livingstonantony/KMPInstaloader/blob/master/docs/demo_01_home_light.png" width="350">  <img src="https://github.com/livingstonantony/KMPInstaloader/blob/master/docs/demo_01_settings_light.png" width="350"> 

<img src="https://github.com/livingstonantony/KMPInstaloader/blob/master/docs/demo_02_home_dark.png" width="350">   <img src="https://github.com/livingstonantony/KMPInstaloader/blob/master/docs/demo_02_settings_dark.png" width="350">

---

### Note ℹ️

🙌 Looking for contributors!

If you're interested in:
- Kotlin Multiplatform (KMP)
- Networking / APIs
- Reverse engineering / scraping
- Open source collaboration

You’re very welcome to contribute!

🛠️ Ways to help:
- Improve existing features
- Add new functionality
- Fix bugs
- Improve documentation
- Suggest ideas

Even small contributions are appreciated 💙

Let’s build something useful for the Kotlin community together!

⭐ Star the repo if you find it interesting!

**⚠️ Disclaimer:** This project is solely for educational purposes and to showcase Kotlin Multiplatform capabilities. The author is not responsible for any misuse of this tool. By using this software, you agree that you are doing so at your own risk and are responsible for complying with Instagram's Terms of Service and any applicable laws.

## License
This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
