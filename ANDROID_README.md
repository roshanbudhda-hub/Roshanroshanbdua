# MAHI AI — Native Android Kotlin & Jetpack Compose Project

## Overview
MAHI AI is a commercial JARVIS-style holographic Android voice assistant built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **DataStore**, **Android SpeechRecognizer / TextToSpeech**, **AudioManager Media Controls**, **CameraManager Torch**, and **Firebase AI Logic** (`com.google.firebase:firebase-ai`) with **Firebase App Check** (zero hardcoded Gemini API keys).

## Samsung Galaxy A07 Compatibility
- `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35` (Android 15 / One UI Core).
- `abiFilters` includes `arm64-v8a` and `armeabi-v7a`.
- Edge-to-edge system bars, `imePadding()` keyboard resizing, 90Hz smooth Compose animations, and `SpeechRecognizer` intent fallback for Samsung One UI devices.

## Building Debug APK in Android Studio
1. Open this folder in **Android Studio Ladybug / Meerkat** (JDK 17).
2. In Firebase Console for project **`gen-lang-client-0730954535`**, register Android app `com.mahiai.assistant`, enable **Firebase AI Logic (Gemini Developer API)** + **App Check (Play Integrity)**, and download `google-services.json` to `app/google-services.json`.
3. Run Gradle sync and build:
   ```bash
   ./gradlew assembleDebug
   ./gradlew testDebugUnitTest
   ```
   Or install directly on a connected Samsung Galaxy A07 via USB debugging:
   ```bash
   ./gradlew installDebug
   ```

## Google Play Paid-App Release Preparation
1. Create an upload keystore in Android Studio (**Build -> Generate Signed App Bundle / APK**) and store credentials in a non-committed `keystore.properties` file at the project root:
   ```properties
   storeFile=upload-keystore.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=mahi_upload
   keyPassword=YOUR_KEY_PASSWORD
   ```
2. Build the R8-minified, resource-shrunk Android App Bundle (`.aab`):
   ```bash
   ./gradlew bundleRelease
   ```
3. Upload `app/build/outputs/bundle/release/app-release.aab` to **Google Play Console** (`App pricing -> Paid`), configure Play App Signing, and link the release SHA-256 certificate to Firebase App Check (Play Integrity).
4. Multilingual strings (`English`, `नेपाली`, `हिन्दी`) are preserved inside `.aab` (`bundle.language.enableSplit = false`).
