# MAHI AI APK BUILDER — Cloud Android Build Backend Setup

## Architecture Overview
The **MAHI AI APK BUILDER** cleanly separates AI project synthesis, project editing, and real Android compilation:

1. **AI Code Generation & Build Doctor (`/api/builder/generate-project`, `/api/builder/fix-errors`)**
   - Runs on the Express server (`server.ts`) using `GEMINI_API_KEY` server-side (`@google/genai`).
   - Supports Kotlin (Android Jetpack Compose), Java (Android), HTML/CSS/JavaScript (Web Preview), and Python multi-file projects.
2. **Proxy & Validation Layer (`server.ts` + `server/androidBuilderService.ts`)**
   - Strictly sanitizes all relative file paths (no `..`, no leading `/`, no backslashes, extension allowlist, size limits).
   - Never embeds build-worker secrets in the Android APK or browser JS bundle.
3. **Isolated Cloud Android Build Worker (`cloud-build-worker/`)**
   - Packaged as an unprivileged Docker container (`eclipse-temurin:17-jdk-jammy`, Gradle 8.10.2, Android SDK 35, non-root `builder` user).
   - Executes only allowlisted Gradle tasks (`assembleDebug` for `.apk`, `bundleRelease` for `.aab`) via `spawn(..., { shell: false })`.

## Deploying the Cloud Build Worker (Google Cloud Run / Docker)
1. Build and deploy `cloud-build-worker/`:
   ```bash
   cd cloud-build-worker
   gcloud run deploy mahi-android-builder \
     --source . \
     --region us-central1 \
     --cpu 4 --memory 8Gi \
     --timeout 600 \
     --set-env-vars ANDROID_BUILD_WORKER_SECRET="REPLACE_WITH_LONG_RANDOM_SECRET"
   ```
2. Configure Secrets in AI Studio (or server environment):
   - `ANDROID_BUILD_WORKER_URL`: e.g. `https://mahi-android-builder-xxxx-uc.a.run.app`
   - `ANDROID_BUILD_WORKER_SECRET`: exact same random secret configured on Cloud Run.
3. Point your Android APK build backend URL in `gradle.properties`:
   ```properties
   MAHI_BUILD_BACKEND_URL=https://your-mahi-server-url
   ```
   (The Android client also lets users inspect or update their self-hosted server URL in APK Builder Settings; worker secrets remain strictly server-side.)
