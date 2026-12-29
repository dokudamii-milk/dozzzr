# dozzzr — Rotation Controller

A native Android app for sensor-driven screen rotation.

## Current version

- Android 8.0+ (API 26+)
- Compiles against Android SDK 36
- Four physical orientations, including reverse portrait
- Foreground service while active
- Dark, scrollable interface
- Does not request notification permission on app launch

## How it works and limitations

The app uses Android's `WRITE_SETTINGS` special access to update the global `USER_ROTATION` and `ACCELEROMETER_ROTATION` settings based on the device orientation sensor.

Apps that explicitly lock their own orientation can still override the global setting. This initial version does not yet implement accessibility-based per-app overrides. Some protected system screens may also ignore rotation requests.

## Build

```bash
gradle assembleDebug
```

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions builds the debug APK and uploads it as a workflow artifact.
