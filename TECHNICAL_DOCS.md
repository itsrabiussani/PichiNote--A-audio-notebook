# PichiNote — Technical Documentation

**Version:** 1.0.0  
**Author:** Rabius Sani · PichiPie Lab  
**Min SDK:** 26 (Android 8.0 Oreo)  
**Target SDK:** 35 (Android 15)

---

## Table of Contents

1. [Project Structure](#project-structure)
2. [Architecture Overview](#architecture-overview)
3. [Database Schema](#database-schema)
4. [Data Flow](#data-flow)
5. [Recording Pipeline](#recording-pipeline)
6. [Playback Pipeline](#playback-pipeline)
7. [Encryption](#encryption)
8. [Navigation](#navigation)
9. [Preferences / Settings](#preferences--settings)
10. [Key Components](#key-components)

---

## Project Structure

```
app/src/main/java/com/pichipie/pichinote/
│
├── PichiNoteApp.kt                  Application class — DI root
├── MainActivity.kt                  Single activity host
│
├── data/
│   ├── db/
│   │   ├── PichiNoteDatabase.kt     Room database definition
│   │   ├── RecordingDao.kt          All recording queries (8 sort orders)
│   │   ├── CategoryDao.kt
│   │   └── TagDao.kt
│   ├── model/
│   │   ├── Recording.kt             Core entity
│   │   ├── Category.kt
│   │   ├── Tag.kt
│   │   ├── RecordingTag.kt          Join table
│   │   └── RecordingWithDetails.kt  Relation aggregate
│   ├── repository/
│   │   ├── RecordingRepository.kt   CRUD + sort + search flows
│   │   └── CategoryRepository.kt
│   ├── crypto/
│   │   └── EncryptedFileHelper.kt   AES-256 encrypt/decrypt for audio files
│   └── preferences/
│       └── AppPreferences.kt        DataStore — all user settings & profile
│
├── domain/
│   └── usecase/
│       ├── export/
│       │   └── ExportRecordingUseCase.kt   Decrypt → transcode → SAF output
│       └── backup/
│           ├── CreateBackupUseCase.kt
│           └── RestoreBackupUseCase.kt
│
├── service/
│   └── RecordingService.kt          Foreground service, WakeLock, amplitude
│
├── ui/
│   ├── components/
│   │   ├── WaveformVisualizer.kt    Live + Static waveform canvases
│   │   ├── RecordingCard.kt         List item card
│   │   ├── RecordButton.kt          Animated record button
│   │   ├── LocalAvatarImage.kt      BitmapFactory-based avatar (no Coil)
│   │   └── ConfirmDialog.kt
│   ├── navigation/
│   │   ├── Screen.kt                Sealed route definitions
│   │   ├── PichiNoteNavGraph.kt     NavHost wiring
│   │   └── MainScaffold.kt          Bottom nav + tab routing
│   ├── screen/
│   │   ├── splash/SplashScreen.kt
│   │   ├── onboarding/OnboardingScreen.kt
│   │   ├── lock/AppLockScreen.kt
│   │   ├── home/
│   │   │   ├── HomeScreen.kt
│   │   │   └── HomeViewModel.kt
│   │   ├── library/
│   │   │   ├── LibraryScreen.kt
│   │   │   └── LibraryViewModel.kt
│   │   ├── detail/
│   │   │   ├── RecordingDetailScreen.kt
│   │   │   └── RecordingDetailViewModel.kt
│   │   ├── recording/
│   │   │   ├── RecordingScreen.kt
│   │   │   └── RecordingViewModel.kt
│   │   ├── save/
│   │   │   ├── SaveRecordingScreen.kt
│   │   │   └── SaveRecordingViewModel.kt
│   │   ├── search/
│   │   │   ├── SearchScreen.kt
│   │   │   └── SearchViewModel.kt
│   │   ├── profile/ProfileScreen.kt
│   │   └── settings/
│   │       ├── SettingsScreen.kt
│   │       ├── SettingsViewModel.kt
│   │       ├── SecurityScreen.kt
│   │       ├── StorageScreen.kt
│   │       └── BackupRestoreScreen.kt
│   └── theme/
│       └── Theme.kt                 Material 3 theme, color tokens
│
└── util/
    ├── DateFormatter.kt             Time formatting utilities
    ├── FileSizeFormatter.kt
    └── AudioQuality.kt              Quality preset enum
```

---

## Architecture Overview

```
┌─────────────────────────────────────────┐
│                   UI Layer              │
│  Compose Screens + ViewModels           │
│  (StateFlow → collectAsStateWithLifecycle)│
└──────────────┬──────────────────────────┘
               │ observes / calls
┌──────────────▼──────────────────────────┐
│              Domain Layer               │
│  UseCases (Export, Backup, Restore)     │
└──────────────┬──────────────────────────┘
               │ delegates to
┌──────────────▼──────────────────────────┐
│              Data Layer                 │
│  Repositories → Room DAOs               │
│  AppPreferences (DataStore)             │
│  EncryptedFileHelper (AES-256)          │
└─────────────────────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│           System Services               │
│  RecordingService (Foreground + Binder) │
│  MediaRecorder / ExoPlayer              │
│  Android Biometric / Keystore           │
└─────────────────────────────────────────┘
```

**Dependency injection** is manual — `PichiNoteApp` creates singletons (`database`, `repository`, `fileHelper`, `preferences`) and passes them via `ViewModelFactory`.

---

## Database Schema

```sql
-- recordings
CREATE TABLE recordings (
  id           TEXT PRIMARY KEY,
  title        TEXT NOT NULL,
  file_path    TEXT NOT NULL,
  duration_ms  INTEGER NOT NULL DEFAULT 0,
  file_size_bytes INTEGER NOT NULL DEFAULT 0,
  audio_format TEXT NOT NULL DEFAULT 'aac',
  sample_rate  INTEGER NOT NULL DEFAULT 44100,
  bit_rate     INTEGER NOT NULL DEFAULT 128000,
  channels     INTEGER NOT NULL DEFAULT 1,
  is_favorite  INTEGER NOT NULL DEFAULT 0,
  is_archived  INTEGER NOT NULL DEFAULT 0,
  category_id  TEXT REFERENCES categories(id),
  notes        TEXT,
  waveform_data TEXT,  -- comma-separated normalized amplitudes
  created_at   INTEGER NOT NULL,
  modified_at  INTEGER NOT NULL
);

-- categories
CREATE TABLE categories (
  id    TEXT PRIMARY KEY,
  name  TEXT NOT NULL,
  color INTEGER NOT NULL DEFAULT 0
);

-- tags
CREATE TABLE tags (
  id   TEXT PRIMARY KEY,
  name TEXT NOT NULL
);

-- recording_tags (join)
CREATE TABLE recording_tags (
  recording_id TEXT REFERENCES recordings(id) ON DELETE CASCADE,
  tag_id       TEXT REFERENCES tags(id) ON DELETE CASCADE,
  PRIMARY KEY (recording_id, tag_id)
);
```

---

## Data Flow

### Recording → Storage
```
User taps Record
  → HomeViewModel.startRecording()
  → Starts RecordingService (bindService)
  → RecordingService.startRecording(quality)
     → MediaRecorder configured with VOICE_COMMUNICATION source
     → recorder.start() → writes raw audio to tempFile
     → Amplitude polled every 100ms → _state.value updated
  → User taps Stop
  → RecordingService.stopRecording()
     → recorder.stop()
     → _state = Stopped(tempFilePath, durationMs, quality)
  → HomeViewModel observes Stopped state
  → Navigates to SaveRecordingScreen
  → User confirms → SaveRecordingViewModel.save()
     → EncryptedFileHelper.encryptAndMove(tempFile, destFile)
     → RecordingRepository.insert(recording)
     → tempFile deleted
```

### Playback → Audio
```
User taps recording → RecordingDetailScreen
  → RecordingDetailViewModel.initPlayer(context)
  → User taps Play
  → RecordingDetailViewModel.play()
     → EncryptedFileHelper.decryptToTemp(encFile)
     → ExoPlayer.setMediaItem(Uri.fromFile(tempFile))
     → ExoPlayer.prepare() → play()
     → Position polled every 100ms → _playbackPositionMs updated
  → WaveformVisualizer reads progress = position / duration
  → User drags waveform → seekToFraction(fraction)
  → ViewModel.onCleared() → releasePlayer() → tempFile.delete()
```

---

## Recording Pipeline

```
MediaRecorder
  └── AudioSource: VOICE_COMMUNICATION
        (enables driver-level Noise Suppression, Echo Cancellation,
         Automatic Gain Control on supported hardware)
  └── OutputFormat: depends on AudioQuality preset
  └── AudioEncoder: AAC or PCM
  └── OutputFile: .tmp file in app cache
  └── OnErrorListener: recovery via cancelRecording()

WakeLock: PARTIAL_WAKE_LOCK (max 4 hours)
  → CPU stays awake even with screen off

Amplitude Sampling:
  → MediaRecorder.maxAmplitude / 32767.0f → normalized [0,1]
  → Sampled every 100ms
  → Stored in waveformAmplitudes list (max 6000 samples = 10 minutes)
  → Serialized as CSV string → stored in recordings.waveform_data
```

---

## Playback Pipeline

```
ExoPlayer (Media3)
  └── Input: decrypted temp file (URI)
  └── Player.Listener
        onIsPlayingChanged → starts/stops 100ms position polling
        onPlaybackStateChanged(ENDED) → reset position to 0
  └── repeatMode: REPEAT_MODE_OFF or REPEAT_MODE_ONE (loop)
  └── setPlaybackSpeed(0.75f … 2.0f)

SleepTimer:
  → Coroutine counts down every 1 second
  → At 0: player.pause(), timer cleared

Position Tracking:
  → Coroutine polls player.currentPosition every 100ms
  → Emits to _playbackPositionMs StateFlow
  → UI reads progress = positionMs / durationMs
  → StaticWaveform renders playedColor up to progress fraction
```

---

## Encryption

```
EncryptedFileHelper uses:
  - Algorithm: AES/GCM/NoPadding
  - Key size: 256 bits
  - Key storage: Android Keystore (hardware-backed when available)
  - IV: 12 bytes, randomly generated per file, prepended to ciphertext

File layout on disk:
  [ 12 bytes IV ][ N bytes AES-GCM ciphertext ]

Decryption to temp:
  - Read IV from first 12 bytes
  - Decrypt remainder with same key + IV
  - Write to temp file in cacheDir (auto-cleaned on app close)

Preferences:
  - Android EncryptedSharedPreferences (AES-256-GCM for values, AES-256-SIV for keys)
```

---

## Navigation

```
NavHost
  ├── splash              → SplashScreen (start destination)
  ├── home                → HomeScreen (bottom nav)
  ├── library             → LibraryScreen (bottom nav)
  ├── settings            → MainScaffold → SettingsScreen (bottom nav)
  ├── record              → RecordScreen
  ├── save/{tempPath}     → SaveRecordingScreen
  ├── detail/{id}         → RecordingDetailScreen
  ├── security            → SecurityScreen
  ├── storage             → StorageScreen
  ├── backup_restore      → BackupRestoreScreen
  ├── profile             → ProfileScreen
  └── app_lock            → AppLockScreen (PIN / biometric gate)
```

---

## Preferences / Settings

All settings stored via `AppPreferences` (DataStore):

| Key | Type | Default | Description |
|-----|------|---------|-------------|
| `audio_quality` | String | `STANDARD` | Recording quality preset |
| `playback_speed` | Float | `1.0` | Default playback speed |
| `show_waveform` | Boolean | `true` | Live waveform during recording |
| `noise_suppression` | Boolean | `true` | NS toggle |
| `auto_gain_control` | Boolean | `true` | AGC toggle |
| `echo_cancellation` | Boolean | `true` | EC toggle |
| `countdown_enabled` | Boolean | `false` | Countdown before record |
| `is_app_lock_enabled` | Boolean | `true` | PIN lock |
| `is_biometric_enabled` | Boolean | `true` | Biometric unlock |
| `auto_lock_delay_ms` | Long | `0` | 0 = immediately |
| `is_pin_set` | Boolean | `false` | Whether PIN has been configured |
| `user_name` | String | `""` | Display name |
| `user_avatar_path` | String? | `null` | Local path to avatar image |

---

## Key Components

### `RecordingService`
- Extends `LifecycleService` (lifecycle-aware coroutines)
- Bound via `Binder` — UI gets direct reference
- States: `Idle → Recording ↔ Paused → Stopped | Error`
- `PARTIAL_WAKE_LOCK` acquired on start, released on stop/error

### `EncryptedFileHelper`
- All encrypt/decrypt operations are `suspend` functions run on `Dispatchers.IO`
- `decryptToTemp()` returns `null` on failure (never throws to UI)
- Temp files are tracked and deleted on ViewModel `onCleared()`

### `WaveformVisualizer`
- `WaveformVisualizer` — live recording, animated idle breathing wave
- `StaticWaveform` — playback, tappable with `detectTapGestures` + `detectDragGestures`
- Playhead line drawn at `totalWidth * playbackProgress`

### `LocalAvatarImage`
- No Coil or Glide — uses `BitmapFactory.decodeFile()` directly
- `remember(avatarPath)` caches the decoded bitmap across recompositions
- Gracefully falls back to gradient initials or Person icon

---

*© 2026 PichiPie Lab · Rabius Sani · All rights reserved.*
