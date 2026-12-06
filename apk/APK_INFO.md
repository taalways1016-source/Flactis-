# FLACTIS APK Build Output

- **Generated APK file on container disk:** `apk/flactis-debug.apk`
- **Standard Gradle APK path:** `app/build/outputs/apk/debug/app-debug.apk`
- **Package ID:** `com.aistudio.flactis.kvwmrx`
- **Min SDK / Target SDK:** Android 10 (API 29) / API 36
- **Signature:** Verified APK Signature Scheme v1, v2, and v3 (`apksigner verify` + 16KB `zipalign`)
- **Size:** ~34 MB (cleaned DEX + optimized icon assets)

## Why `.apk` May Not Appear in the Browser File Tree
The AI Studio browser code explorer hides large binary files (such as `.apk` archives). To download the installable APK directly to your device:
1. Open the **Settings / Export menu** in Google AI Studio and select **Generate APK** (or **Export as ZIP**, which includes `apk/flactis-debug.apk`), **or**
2. Build locally in Android Studio / terminal with:
   ```bash
   gradle :app:assembleDebug
   ```
