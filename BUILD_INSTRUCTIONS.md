# Build instructions — Future Television (HORIZON)
> Project: **Future Television (HORIZON)** · Repository: https://github.com/FenerHotspur/future-television · Default branch: `master` · Docs written 2026-12-17 during the GitHub migration.

1. Install Android Studio (or JDK 17 + Android SDK 34).
2. `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`). APK: app/build/outputs/apk/debug/.
3. Install on a TV: `adb connect <tv-ip>:5555` then `adb install -r app-debug.apk`, or scripts\run_all.bat on the laptop.

## Not in the repo (install or restore separately)
- release/ APKs, build/, .gradle/, .kotlin/, local.properties, scripts/_env.bat, previews/
