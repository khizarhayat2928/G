# Infinity Shell — Native Permissions & Store Guide

## Android (`AndroidManifest.xml`)
```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.RECORD_AUDIO" />
<uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
<uses-permission android:name="android.permission.READ_MEDIA_VIDEO" />
<uses-permission android:name="android.permission.READ_MEDIA_AUDIO" />
<uses-permission android:name="android.permission.USE_BIOMETRIC" />
<uses-permission android:name="android.permission.USE_FINGERPRINT" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_LOCATION" />
```

## Clipboard (Read/Write)
- **Status:** Enabled via native Android `ClipboardManager` JS bridge (`window.InfinityClipboard` + `navigator.clipboard` polyfill). Android does not define an `android.permission.CLIPBOARD` manifest permission.

## Google Play Store Declarations
- **Exact Alarms (`SCHEDULE_EXACT_ALARM`):** Not enabled.
- **SMS & Call Log:** Restricted on Google Play (requires Permissions Declaration Form + screen-recording video). Blocked for third-party apps on Apple iOS.
- **Background Location:** Requires a prominent in-app disclosure before prompting.

## iOS (`Info.plist`) Keys
- `NSCameraUsageDescription`, `NSMicrophoneUsageDescription`
- `NSLocationWhenInUseUsageDescription`, `NSLocationAlwaysAndWhenInUseUsageDescription`
- `NSFaceIDUsageDescription`, `NSCalendarsUsageDescription`, `NSContactsUsageDescription`