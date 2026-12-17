# CHANGELOG

All notable changes to PichiNote will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).

---

## [1.0.0] — 2026-08-28 · *"First Light"*

### Added

#### App Shell & Navigation
- Animated splash screen: spring-in logo, pulsing mic glow, animated waveform bars
- PichiPie Lab branding on splash screen (Rabius Sani · Owner & CEO)
- User profile screen: set display name and local avatar photo
- Dynamic home screen: live 12-hour clock, time-aware greeting, stats strip
- Bottom navigation: Home · Library · Settings
- Full navigation graph with Splash → Home/Library/Settings → Detail/Security/etc.

#### Recording
- Foreground recording service (`RecordingService`) with `PARTIAL_WAKE_LOCK`
- Records with screen off; keeps CPU active during entire session
- `VOICE_COMMUNICATION` audio source for hardware-level NS/AEC/AGC
- Pause & Resume (Android 7.0+)
- Live waveform visualizer during recording (100ms sampling)
- Countdown timer option before recording begins
- 5 quality presets: Economy · Standard · MP3-Quality · High Quality · Lossless PCM
- Robust error recovery from microphone conflicts and short recordings

#### Playback
- Full-screen immersive player
- Static waveform seekbar — tap anywhere or drag to seek
- Playhead line tracking position in real-time (100ms polling)
- Playback speed: 0.75× / 1.0× / 1.25× / 1.5× / 2.0×
- Loop mode (`REPEAT_MODE_ONE`)
- Sleep timer with 4 durations and live countdown display
- 15-second skip forward / skip back
- Smooth animated Play ↔ Pause button transition

#### Security
- 4–6 digit PIN lock with attempt limiting
- Biometric unlock (fingerprint / face) using AndroidX Biometric
- Configurable auto-lock delay (immediately / 30s / 1m / 5m / 15m / 1h / never)
- AES-256 encrypted file storage for all recordings
- Encrypted DataStore for all preferences and settings
- App lock screen on resume from background

#### Organization
- Room database: recordings, categories, tags, favorites, archive
- Full-text search across titles and notes
- 6 sort modes: Newest · Oldest · Longest · Shortest · Largest · Recently Modified
- Per-recording notes with edit dialog
- Rename recording dialog
- Categories & Tags with multi-select

#### Export & Backup
- Export individual recordings to M4A or MP3 via Android SAF
- Encrypted local backup (ZIP all recordings + database)
- Restore from encrypted backup file

#### Settings
- Audio quality selector
- Default playback speed
- Noise suppression toggle
- Auto Gain Control toggle
- Echo Cancellation toggle
- Live waveform toggle
- Security settings (PIN, biometric, auto-lock)
- Storage manager
- Backup & Restore
- Profile card with avatar shortcut
- About card: version, author, company, privacy statement

#### Design
- Material 3 / Material You theming, dark mode first
- Glassmorphism surface cards
- Gradient accents (purple-indigo)
- Spring physics animations on record button
- `animateContentSize` throughout settings
- `AnimatedContent` on play/pause button
- `AnimatedVisibility` on recording controls

---

*© 2026 PichiPie Lab · Rabius Sani*
