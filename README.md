# FLACTIS — Fully Local Automated Command & Task Intelligence System

**Tagline:** *Your Voice. Your Phone. Your Rules.*

FLACTIS is a privacy-focused, 100% local, non-AI native Android voice assistant built with Kotlin, Jetpack Compose, Material 3, Room SQLite, DataStore, Android `SpeechRecognizer`, `TextToSpeech`, `AccessibilityService`, `NotificationListenerService`, and Android system intents.

---

## Key Architecture & Modules

Under `app/src/main/java/com/example/flactis/`:
- `core/` — DataStore preferences (`FlactisPreferences`)
- `themes/` — Local JSON theme loader (`assets/themes.json`) with 6 built-in themes (`Midnight Cyan`, `Violet Hologram`, `Electric Blue`, `Silver Light`, `Neon Cyber`, `Minimal Dark`) + custom hex, orb, button, background, and animation settings
- `wakeword/` — Deterministic wake-phrase parser (`Hey Flactis`, `Hi Flactis`, custom phrases)
- `commands/` — Rule-based `RuleBasedCommandEngine` + `FlactisCommandExecutor` (zero AI APIs)
- `voice/` — `FlactisSpeechManager` (English & Urdu selector, RMS audio level) + `FlactisVoiceService` (`foregroundServiceType="microphone"`)
- `speech/` — `FlactisTtsManager` (Male/Female voice modulation, speed, pitch, English & Urdu)
- `applications/` — `InstalledAppsManager` (search, launch, app info, Play Store update check, Android install/uninstall confirmation screens)
- `accessibility/` — `FlactisAccessibilityService` (scroll, click, voice typing, screen reading, back)
- `browser/`, `youtube/`, `social/` — Chrome, YouTube, Instagram & Facebook accessible controllers
- `calls/`, `messaging/` — Contacts, Call Log, Voice/Direct Dial, Redial, SMS/WhatsApp/Telegram/Messenger with mandatory pre-send confirmation
- `notifications/` — `FlactisNotificationListenerService` with Privacy Mode, sensitive OTP filtering, and per-app allow/mute rules
- `music/` — Scoped-storage SAF Audio Library + `MediaPlayer` + system media key controls
- `files/` — Scoped-storage SAF File Manager & Android Photo Picker (`PickVisualMedia`)
- `memory/` & `reminders/` — Room database for Notes, Tasks, Birthdays, Important Dates, Routines, Frequent Commands, JSON Export/Restore, `AlarmManager` Reminders & Timer
- `settings/` — `SystemControlManager` (Flashlight via `CameraManager`, Volume, Battery telemetry, Android Settings Panels)
- `security/` — Salted SHA-256 PIN protection, optional voice passphrase check, Guest Mode capability restrictions
- `floating/` — `FlactisOverlayService` draggable & expandable floating orb bubble

---

## Permissions & Setup Instructions

FLACTIS requests minimal permissions **only when you activate the corresponding feature**:
1. **Microphone (`RECORD_AUDIO`)**: Requested when tapping the Mic/Orb or enabling continuous listening.
2. **Contacts, Call Phone & Call Log (`READ_CONTACTS`, `CALL_PHONE`, `READ_CALL_LOG`)**: Requested inside **Calls & Contacts**; dialing falls back to Android's zero-permission system dialer if omitted.
3. **Send SMS (`SEND_SMS`)**: Optional inside **Messaging**; falls back to the Android SMS composer (`ACTION_SENDTO`).
4. **Accessibility Service**: Manually enabled by the user in **Android Settings → Accessibility → FLACTIS** for browser, YouTube, social scrolling/clicking, and voice typing.
5. **Notification Access**: Manually enabled in **Android Settings → Notification Access → FLACTIS** for the Notification Reader.
6. **Display Over Other Apps (`SYSTEM_ALERT_WINDOW`)**: Manually granted for the Floating Assistant Bubble.
7. **Storage & Media**: Zero broad storage permissions (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_*` are NOT requested). Uses Android Photo Picker and Storage Access Framework (`OpenDocumentTree`).

---

## Build & Installation Instructions

### Build Debug APK
```bash
gradle :app:assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

### Build Release APK (requires signing environment variables `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`)
```bash
gradle :app:assembleRelease
```

### Run JVM & Robolectric Tests
```bash
gradle :app:testDebugUnitTest
```

---

## Known Android Platform Limitations

1. **System Radio Toggles (Wi-Fi / Bluetooth / Hotspot / Mobile Data)**: On Android 10+, third-party apps cannot silently toggle radios or hotspot state; FLACTIS opens official Android Settings Panels/screens for user confirmation.
2. **App Installation & Uninstallation**: Android always requires explicit user confirmation via the system installer/uninstaller dialogs.
3. **Offline Urdu Speech Recognition**: Offline speech recognition relies on the Google/OS speech engine installed on the device. FLACTIS never claims offline Urdu works unless the user's device has an offline Urdu pack installed.
4. **Screen Lock**: FLACTIS's local PIN and optional voice passphrase lock the assistant interface only and do not replace Android's hardware/OS lock screen.
5. **Third-Party App UI Automation**: Accessibility interactions in Chrome, YouTube, Instagram, and Facebook depend on explicit user activation of `FlactisAccessibilityService` and target app layout accessibility labels.
