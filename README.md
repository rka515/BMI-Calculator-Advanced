# VITALY — Android Wellness & BMI App

VITALY is a native Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Firebase Firestore / Auth / AI Logic**, and **Gradle**.

> **Note on Architecture:** Because VITALY is already a native Kotlin & Jetpack Compose Android Gradle project (rather than a React/Vite web app wrapped with Capacitor), it builds an APK directly with Gradle—no `npm install`, `vite build`, or `npx cap sync android` step is needed.

---

## Features Preserved in the Android APK

- Light lavender, violet, cobalt, and pink glassmorphism UI with animated 3D ribbon backgrounds
- Guest-first entry (`Continue as Guest` or `Login / Sign Up`)
- Offline-capable BMI Calculator (Metric & Imperial, youth screening & healthy weight ranges)
- Local guest storage for BMI check-ins, daily water & activity tracking, and offline nutrition guides
- Optional Google Sign-In with guest-to-account data import & deduplication
- Gender-neutral purple-and-white 3D Exercise Studio mascot with guided exercise animations
- Authenticated AI Health Coach, AI 7-Day Diet Planner, grocery checklist, and weekly AI insights

---

## Build the Android Debug APK on GitHub (No Android Studio Needed)

1. Push the full repository (including `.github/workflows/android-apk.yml`, `gradlew`, `gradle/`, `app/`, `build.gradle.kts`, `settings.gradle.kts`, and `debug.keystore.base64`) to GitHub.
2. Open your repository on **GitHub**.
3. Go to **Actions**.
4. Select **Android APK Builder** from the left workflow list.
5. Click **Run workflow** → **Run workflow**.
6. Wait for the build to complete, then scroll to **Artifacts** and download **`VITALY-ANDROID-APK`**.
7. Unzip the artifact and install `app-debug.apk` on your Android device.

---

## Build Locally via Command Line

```bash
chmod +x gradlew
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```
