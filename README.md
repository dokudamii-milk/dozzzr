# dozzzr — Rotation Controller

A native Android app for sensor-driven global screen rotation.

## Current implementation

- Android 8.0+ (API 26+), compile SDK 36
- Four physical orientations, including reverse portrait
- Foreground service while active
- Dark, scrollable interface
- No notification runtime permission prompt on app launch
- Optional AccessibilityService compatibility helper that re-applies the global rotation setting after foreground-window changes

## Permissions

1. Grant **Modify system settings** so the app can update Android's global rotation settings.
2. Optionally enable **Rotation Controller compatibility** under Android Accessibility settings. This is used only to observe foreground-window changes and reassert global rotation.

## Important Android limitation

A normal third-party app cannot force another app to ignore an explicit requested-orientation lock. The accessibility helper is best-effort: it can re-apply global rotation after app/window changes, but apps that hard-lock portrait/landscape and protected system surfaces may still refuse to rotate. It is not a privileged system app and does not use root.

## Build

```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

GitHub Actions builds and uploads the debug APK as a workflow artifact.
