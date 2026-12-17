# PRIVACY POLICY

**PichiNote — Private Offline Audio Notebook**  
**Version 1.0.0 · August 28, 2026**  
**Developed by:** Rabius Sani · PichiPie Lab

---

## Overview

PichiNote is a **fully offline, privacy-first** audio note-taking application. This Privacy Policy describes how PichiNote handles your data.

**Short version:** We collect nothing. We store nothing off your device. We send nothing anywhere.

---

## Data Collection

**PichiNote collects NO data whatsoever.**

- ❌ No account or registration required
- ❌ No analytics or usage tracking
- ❌ No crash reporting services
- ❌ No advertising SDKs
- ❌ No third-party SDKs that collect data
- ❌ No network requests of any kind

---

## Data Storage

All data created within PichiNote — including audio recordings, titles, notes, tags, categories, and user settings — is stored **exclusively on your device**.

- **Audio recordings** are stored as AES-256 encrypted files in the app's private storage directory
- **Settings and preferences** are stored in an encrypted DataStore on your device
- **User profile** (name and avatar photo) is stored locally on your device
- **Database** (recordings index, categories, tags) is stored in a Room/SQLite database on your device

No data is synchronized, uploaded, or transmitted to any server, cloud service, or third party.

---

## Permissions Used

| Permission | Why It's Needed |
|-----------|----------------|
| `RECORD_AUDIO` | To capture voice recordings |
| `FOREGROUND_SERVICE` | To continue recording when app is in the background |
| `WAKE_LOCK` | To prevent CPU sleep during active recording |
| `USE_BIOMETRIC` | For optional biometric app unlock (fingerprint/face) |
| `POST_NOTIFICATIONS` | To show the recording progress notification |

*Note: Selecting a profile photo uses Android's system document/photo picker (`GetContent`) and copies the chosen image into app-private storage without requiring broad gallery permissions.*

No permission is used for any purpose other than what is listed above.

---

## Encryption

- All audio recordings are encrypted with **AES-256** before being written to storage
- Encrypted backup files are protected with the same AES-256 encryption
- App preferences (including your PIN hash) are stored using Android's **EncryptedSharedPreferences**

---

## Backup & Restore

The backup feature creates an encrypted archive of your recordings and database. This archive:
- Is saved to a location **you choose** on your device
- Is **not** uploaded anywhere automatically
- Can only be restored through PichiNote's Restore feature
- Is encrypted and cannot be read outside of PichiNote without the decryption key

---

## Children's Privacy

PichiNote does not knowingly collect any information from children or any user. Since no data is collected at all, there is no special concern regarding children's privacy.

---

## Changes to This Policy

If this privacy policy changes in a future version, the updated policy will be included with that version of the app.

---

## Contact

**Rabius Sani**  
Owner & CEO, PichiPie Lab  

---

*"Your thoughts belong to you. They stay on your device."*

*© 2026 PichiPie Lab. All rights reserved.*
