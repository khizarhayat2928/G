# infinity shell (4) — Android APK Project

- **Package ID:** `com.infinityshell.infinityshell4`
- **Version:** `1.0.0` (code `1`)
- **Orientation:** `unspecified`
- **Fullscreen:** `true`
- **Custom Icon:** `Default Capacitor Icon`

## Option 1: Build APK Locally (Android Studio / Gradle)
```bash
npm install
npx cap add android
npx cap sync android
cd android && ./gradlew assembleDebug
```
Your compiled APK will be at `android/app/build/outputs/apk/debug/app-debug.apk`.

## Option 2: Build APK in the Cloud (GitHub Actions)
Upload this project to GitHub and trigger `.github/workflows/build-apk.yml` via `workflow_dispatch` to compile and download `app-debug.apk`.