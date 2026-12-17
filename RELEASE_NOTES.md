# Release Notes — PichiNote

---

## v1.0.0 — *"First Light"*
**Release Date:** August 28, 2026  
**Build:** 1  
**Package:** `com.pichipie.pichinote`  
**Author:** Rabius Sani · Owner & CEO, PichiPie Lab

---

### 🎉 Initial Public Release

This is the first official release of **PichiNote — Private Offline Audio Notebook** by PichiPie Lab.

---

### ✅ What's Included

#### Core Recording Engine
- Foreground recording service with `PARTIAL_WAKE_LOCK` — records when screen is off
- `VOICE_COMMUNICATION` audio source for hardware-level noise processing on supported devices
- Pause & Resume support on Android 7.0+
- Robust error handling — graceful recovery from microphone conflicts
- Live amplitude sampling every 100ms for waveform visualization
- 5 audio quality presets from Economy (64 kbps) to Lossless (PCM/WAV)

#### Security
- AES-256 encrypted audio file storage
- 4–6 digit PIN app lock with configurable auto-lock delay
- Biometric authentication (fingerprint / face unlock)
- Local encrypted backup & restore via Android SAF
- Zero network calls — fully air-gapped operation

#### Playback
- ExoPlayer-powered high-fidelity playback
- Interactive waveform seekbar — tap or drag to seek any position
- Playhead tracking with 100ms position precision
- Variable speed: 0.75× to 2.0×
- Loop mode with `REPEAT_MODE_ONE`
- Sleep timer (15 min / 30 min / 1 hr / 2 hr) with live countdown

#### Organization
- Room-powered local database with categories, tags, favorites, archives
- Full-text search across titles and notes
- 6 sort modes: Newest, Oldest, Longest, Shortest, Largest, Recently Modified
- Per-recording notes with edit dialog
- Export to M4A or MP3 via Android Storage Access Framework

#### User Interface
- Animated splash screen with spring-in logo, pulsing mic glow, waveform bars
- Dynamic home screen with live 12-hour clock
- Time-aware greetings: Good morning / afternoon / evening / night
- User profile with name + local avatar photo (no cloud upload)
- Stats strip: total recording count and total duration
- Full Settings redesign with Audio, Playback, Security, Storage & Backup sections
- PichiPie Lab branding in About section
- Material You dynamic theming, dark-mode first
- Micro-animations with spring physics throughout

---

### 📱 Compatibility
- **Minimum Android:** 8.0 Oreo (API 26)
- **Target Android:** 15 (API 35)
- **Architecture:** ARM64, ARM, x86_64

---

### ⚠️ Known Limitations
- Pause/Resume requires Android 7.0+; on older devices, only Stop is available
- Lossless PCM recordings produce large files (~10 MB/min)
- Avatar photos are stored as local copies — changing the original photo requires re-selecting
- MP3 export is transcoded from the source format and may differ slightly in quality from a native MP3 recording

---

### 🔐 Security Notes
- All recordings are encrypted with AES-256 at rest
- The app never makes network requests of any kind
- There are no analytics SDKs, crash reporters, or tracking libraries included
- Backup files are encrypted and can only be restored within PichiNote

---

*© 2026 PichiPie Lab · Rabius Sani · All rights reserved.*
