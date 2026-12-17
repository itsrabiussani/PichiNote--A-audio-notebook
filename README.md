# PichiNote — Private Offline Audio Notebook

<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="96" alt="PichiNote App Icon"/>
</p>

PichiNote is an offline-first Android audio notebook built with Kotlin and Jetpack Compose. It captures voice recordings, memos, and meetings locally on-device using AES-256-GCM encryption, without accounts, cloud sync, analytics, or internet permissions.

---

## Overview

PichiNote is designed around strict local data ownership. The `INTERNET` permission is intentionally omitted from `AndroidManifest.xml`, automatic cloud backups are disabled (`android:allowBackup="false"`), and recorded audio files are encrypted at rest using keys managed by the Android Keystore.

---

## Key Features

### Recording
- Foreground recording service (`RecordingService`) with `PARTIAL_WAKE_LOCK` for continued recording when the screen is off or the app is backgrounded
- Pause and resume support on Android 7.0+
- Real-time amplitude sampling and live waveform visualization
- Optional pre-recording countdown timer
- `VOICE_COMMUNICATION` audio source with toggles for noise suppression, automatic gain control, and acoustic echo cancellation
- Five configurable audio quality presets

### Audio Quality Presets

Configured in `AudioQuality.kt`:

| Preset | Format | Bitrate | Sample Rate | Channels |
|--------|--------|---------|-------------|----------|
| Economy | M4A (AAC) | 48 kbps | 22,050 Hz | Mono |
| Standard | M4A (AAC) | 128 kbps | 44,100 Hz | Mono |
| MP3-Quality AAC | M4A (AAC) | 192 kbps | 44,100 Hz | Stereo |
| High Quality | M4A (AAC) | 320 kbps | 48,000 Hz | Stereo |
| Lossless PCM (High-Bitrate AAC Proxy) | M4A (AAC) | 384 kbps | 48,000 Hz | Stereo |

### Playback
- Full-screen playback screen powered by Media3 / ExoPlayer
- Interactive static waveform seekbar supporting tap-to-seek and drag scrubbing
- Live playhead position tracking
- Variable playback speed (`0.75x`, `1.0x`, `1.25x`, `1.5x`, `2.0x`)
- Single-track loop mode and 15-second skip forward/back controls
- Sleep timer (`15 min`, `30 min`, `1 hr`, `2 hr`) with live countdown

### Security and Privacy
- AES-256-GCM file encryption (`EncryptedFileHelper` + `CryptoManager`) backed by Android Keystore
- 4–6 digit PIN app lock stored as a SHA-256 hash inside `EncryptedSharedPreferences` (`PinManager`)
- Optional biometric unlock (fingerprint or face) via AndroidX Biometric
- Configurable auto-lock delay
- Zero network permissions, zero telemetry, and zero third-party tracking SDKs
- Local backup and restore via Android Storage Access Framework (SAF)

### Organization and Export
- Room database (`PichiNoteDatabase`) with categories, tags, favorites, and archive status
- Full-text `LIKE` search across recording titles, notes, and transcript fields
- Six sort modes: Newest, Oldest, Longest, Shortest, Largest, Recently Modified
- Per-recording notes and renaming
- Export recordings to M4A or MP3 via SAF

### User Interface
- Animated splash screen and onboarding flow
- Home screen with live 12-hour clock, time-aware greeting, and recording stats
- Local user profile with display name and private avatar image
- Material 3 theming with dark-mode support

---

## Technology Stack

- **Language:** Kotlin 2.0.21
- **UI:** Jetpack Compose (BOM `2024.12.01`), Material 3, Navigation Compose
- **Persistence:** Room `2.6.1` with KSP, Jetpack DataStore Preferences `1.1.1`
- **Audio & Media:** Android `MediaRecorder`, `LifecycleService`, Media3 ExoPlayer `1.4.1`
- **Security:** Android Keystore (AES-256-GCM), AndroidX Security Crypto (`EncryptedSharedPreferences`), AndroidX Biometric `1.1.0`
- **Build System:** Gradle `8.9`, Android Gradle Plugin `8.5.2`, Kotlin Version Catalog (`gradle/libs.versions.toml`)

---

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts                      # App module configuration and dependencies
│   ├── proguard-rules.pro                    # R8/ProGuard keep rules for release builds
│   ├── schemas/                              # Exported Room database schemas
│   └── src/main/
│       ├── AndroidManifest.xml               # Permissions, MainActivity, RecordingService, FileProvider
│       ├── java/com/pichipie/pichinote/
│       │   ├── PichiNoteApp.kt               # Application class and manual DI container
│       │   ├── MainActivity.kt               # Single-activity host and lifecycle lock observer
│       │   ├── data/
│       │   │   ├── crypto/                   # CryptoManager, EncryptedFileHelper
│       │   │   ├── db/                       # Room database and DAOs
│       │   │   ├── model/                    # Entities and relations
│       │   │   ├── preferences/              # DataStore AppPreferences
│       │   │   └── repository/               # RecordingRepository, CategoryRepository
│       │   ├── domain/usecase/
│       │   │   ├── backup/                   # CreateBackupUseCase, RestoreBackupUseCase
│       │   │   └── export/                   # ExportRecordingUseCase
│       │   ├── security/                     # AppLockManager, BiometricHelper, PinManager
│       │   ├── service/                      # RecordingService (foreground + WakeLock)
│       │   ├── ui/
│       │   │   ├── ViewModelFactory.kt
│       │   │   ├── components/               # WaveformVisualizer, RecordButton, RecordingCard, etc.
│       │   │   ├── navigation/               # Screen, PichiNoteNavGraph, MainScaffold
│       │   │   ├── screen/                   # splash, onboarding, lock, home, library, recording, save, detail, search, profile, settings
│       │   │   └── theme/                    # Color, Theme, Typography
│       │   └── util/                         # AudioQuality, DateFormatter, FileSizeFormatter, PermissionHelper
│       └── res/                              # Drawables, mipmap icons, strings, themes, XML rules
├── gradle/
│   ├── libs.versions.toml                    # Centralized dependency version catalog
│   └── wrapper/                              # Gradle wrapper JAR and properties
├── build.gradle.kts                          # Top-level plugin declarations
├── gradle.properties                         # Gradle JVM & Android build flags
├── gradlew.bat                               # Windows Gradle wrapper script
├── keystore.properties.example               # Template for release signing configuration
├── settings.gradle.kts                       # Repository and module configuration
├── update.json                               # Release metadata manifest
├── CHANGELOG.md
├── PRIVACY_POLICY.md
├── RELEASE_NOTES.md
├── TECHNICAL_DOCS.md
└── USER_GUIDE.md
```

---

## Requirements

- **Android Device / Emulator:** Android 8.0 Oreo (API 26) or higher (Target SDK 35)
- **Development Environment:**
  - JDK 17
  - Android SDK with Build-Tools and Platform API 35
  - Android Studio (Flamingo or newer recommended) or Gradle 8.9 via the included wrapper

---

## Setup and Configuration

1. **Clone the repository:**
   ```bash
   git clone https://github.com/itsrabiussani/PichiNote--A-audio-notebook.git
   cd PichiNote--A-audio-notebook
   ```

2. **Configure Android SDK location:**
   Create a `local.properties` file in the project root (ignored by Git) pointing to your local Android SDK:
   ```properties
   sdk.dir=C\:\\Users\\YourUser\\AppData\\Local\\Android\\Sdk
   ```
   *(On macOS/Linux, use `/Users/youruser/Library/Android/sdk` or `~/Android/Sdk`.)*

3. **Configure Release Signing (optional, required only for signed release APKs):**
   Copy `keystore.properties.example` to `keystore.properties` (ignored by Git) and fill in your keystore path and credentials:
   ```bash
   cp keystore.properties.example keystore.properties
   ```
   Alternatively, provide the credentials via environment variables:
   - `PICHINOTE_KEYSTORE_PATH`
   - `PICHINOTE_KEYSTORE_PASSWORD`
   - `PICHINOTE_KEY_ALIAS`
   - `PICHINOTE_KEY_PASSWORD`

   If no signing configuration is supplied, debug builds work normally and release builds produce an unsigned APK.

---

## Building and Running

### Windows (PowerShell / CMD)
- **Build Debug APK:**
  ```powershell
  .\gradlew.bat assembleDebug
  ```
  Output: `app\build\outputs\apk\debug\app-debug.apk`

- **Build Release APK:**
  ```powershell
  .\gradlew.bat assembleRelease
  ```
  Output: `app\build\outputs\apk\release\app-release-unsigned.apk` (or `app-release.apk` when signing is configured)

### Android Studio
1. Open the project directory in Android Studio.
2. Allow Gradle sync to complete.
3. Select the `app` run configuration and run on a connected device or emulator (API 26+).

---

## Testing and Verification

Test dependencies (`JUnit`, `kotlinx-coroutines-test`, Compose UI Test, Room Testing) are configured in `app/build.gradle.kts` and `gradle/libs.versions.toml`. No automated unit or instrumented test suites are currently implemented under `app/src/test` or `app/src/androidTest`.

Run Gradle lint or unit test tasks with:
```powershell
.\gradlew.bat lintDebug
.\gradlew.bat testDebugUnitTest
```

---

## Documentation

- [User Guide](USER_GUIDE.md) — End-user walkthrough for recording, playback, security, and backups
- [Technical Documentation](TECHNICAL_DOCS.md) — Architecture, Room schema, encryption format, and pipelines
- [Privacy Policy](PRIVACY_POLICY.md) — Offline data handling and permissions overview
- [Changelog](CHANGELOG.md) — Detailed feature additions for v1.0.0
- [Release Notes](RELEASE_NOTES.md) — Release summary and known limitations

---

## Troubleshooting

- **`JAVA_HOME is not set`:** Ensure JDK 17 is installed and `JAVA_HOME` points to it before running `gradlew.bat`.
- **SDK location not found:** Verify `local.properties` exists at the repository root with a valid `sdk.dir` path.
- **Non-ASCII directory path errors on Windows:** `gradle.properties` includes `android.overridePathCheck=true` to support non-ASCII characters in the folder path.

---

## Author

- **Rabius Sani** — Owner & CEO, PichiPie Lab

---

## License

Copyright © 2026 **PichiPie Lab**. All rights reserved.

This software is proprietary and confidential. Unauthorized copying, distribution, modification, or use of this software, via any medium, is strictly prohibited without explicit written permission from PichiPie Lab.
