# Architecture — Future Television (HORIZON)
> Project: **Future Television (HORIZON)** · Repository: https://github.com/FenerHotspur/future-television · Default branch: `master` · Docs written 2026-12-17 during the GitHub migration.

## Stack
Kotlin, Jetpack Compose (BOM 2024.12.01), Media3 ExoPlayer 1.4.1 (+HLS), Gradle Kotlin DSL, Paparazzi screenshot tests, JUnit 4; minSdk 24, target/compile SDK 34, Java 17. Package dk.sefblood.futuretelevision, version 0.4-horizon (versionCode 4).

## Components / folders
- app/ — the Android app module (Compose UI, navigation, settings, favorites/history, Live TV probe, Plex, VHS Store)
- scripts/ — Windows helper scripts; run_all.bat builds, runs unit tests, installs on the Thomson TV and takes screenshots
- test/ — test logs and screenshots
- gradle/, gradlew, gradlew.bat, build.gradle.kts, settings.gradle.kts

## Key decisions
- Separate product from RetroVision Danmark and Holte Station — do not share code by copy
- Personal sideload app; not on Google Play

## Sensitive areas
- scripts/_env.bat is NOT in the repo (local paths/ADB target); copy scripts/_env.example.bat and fill in
- local.properties is NOT in the repo (Android SDK path)
