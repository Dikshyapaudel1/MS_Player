<img width="1920" height="937" alt="Screenshot 2025-08-14 181802" src="https://github.com/user-attachments/assets/f61ab093-ed22-4b8a-a0ce-a2bd81760068" />

## P&D mp3 player (`android/`)

**P&D mp3 player** is a native Android music player built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Jetpack Media3 (ExoPlayer + MediaSessionService)**, featuring a custom cartoonized app icon & logo.

### Features
- **Play Local Music Files** — Scan your entire device library via `MediaStore` (`READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE`) **or** pick individual MP3, M4A, WAV, FLAC, OGG, or AAC files from anywhere on your phone with persistent access (`OpenMultipleDocuments`)
- **All / Built-in / Local Tabs** — Switch seamlessly between all tracks, the 11 curated built-in songs, or your local audio files
- **100% Offline Built-in Playlist** — Bundles all 11 songs and cover artwork straight from `Music_player/` (no duplication in Git)
- **Background Playback & Notification Controls** — Play/pause, skip, seek, and artwork on the lock screen and media notification
- **Live Search** — Filter bundled and local tracks instantaneously by song title or artist
- **Full-Screen Now Playing Sheet** — Large album art (with custom P&D cartoon fallback artwork), interactive seek bar with elapsed/total duration, Shuffle, and Repeat (Off / All / One)
- **Custom Cartoonized App Icon & Logo** — Adaptive and legacy launcher icons, header logo, and About dialog (`v1.1.0`)

### Download & Install
- Download [P&D_mp3_player.apk](P&D_mp3_player.apk) (`v1.1.0`, debug-signed, Android 7.0+) directly onto your Android device and install it, **or** install via ADB:
  ```bash
  adb install -r "P&D_mp3_player.apk"
  ```

### Build & Run
1. Open the `android/` directory in **Android Studio** (JDK 17+), or build from the command line:
   ```bash
   cd android
   ./gradlew assembleDebug
   ```
2. Install on a connected Android device:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
