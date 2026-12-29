<img width="1920" height="937" alt="Screenshot 2025-08-14 181802" src="https://github.com/user-attachments/assets/f61ab093-ed22-4b8a-a0ce-a2bd81760068" />

## Android App (`android/`)

MS_Player is now available as a native Android app built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Jetpack Media3 (ExoPlayer + MediaSessionService)**.

### Features
- **100% Offline Playback** — Bundles all 11 songs and cover artwork straight from `Music_player/` (no duplication in Git)
- **Background Playback & Notification Controls** — Play/pause, skip, seek, and artwork on the lock screen and media notification
- **Live Search** — Filter tracks instantaneously by song title or artist
- **Full-Screen Now Playing Sheet** — Large album art, interactive seek bar with elapsed/total duration, Shuffle, and Repeat (Off / All / One)
- **Real Track Durations** — Dynamically read from the bundled audio files via `MediaMetadataRetriever`
- **Dark Material 3 UI** — Animated equalizer bars, persistent mini-player bar, About dialog, and adaptive launcher icon

### Download & Install
- Download [MS_Player.apk](MS_Player.apk) (`v1.0.0`, debug-signed, Android 7.0+) directly onto your Android device and install it, **or** install via ADB:
  ```bash
  adb install -r MS_Player.apk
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
