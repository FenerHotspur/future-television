# AI_HANDOVER — Future Television (HORIZON)

> Project: **Future Television (HORIZON)** · Repository: https://github.com/FenerHotspur/future-television · Default branch: `master` · Docs written 2026-12-17 during the GitHub migration.

This file is written for any AI assistant (ChatGPT, Gemini, Claude, …) or human developer taking over. It is self-contained: you do not need previous chat history.

## 1. What the project does
Android TV app with a "post-app" 2045-style interface: nine spaces on a 3×3 plane around NOW (GAMES, DISCOVER, AMBIENT, WATCH, LIVE, MY SPACE, LIBRARY, SETTINGS). D-pad moves inside a space; pressing past the edge glides to the neighbour. v0.4 adds Plex and a VHS Store.

## 2. Technology and architecture (short; details in ARCHITECTURE.md)
Kotlin, Jetpack Compose (BOM 2024.12.01), Media3 ExoPlayer 1.4.1 (+HLS), Gradle Kotlin DSL, Paparazzi screenshot tests, JUnit 4; minSdk 24, target/compile SDK 34, Java 17. Package dk.sefblood.futuretelevision, version 0.4-horizon (versionCode 4).

Repository layout:
- app/ — the Android app module (Compose UI, navigation, settings, favorites/history, Live TV probe, Plex, VHS Store)
- scripts/ — Windows helper scripts; run_all.bat builds, runs unit tests, installs on the Thomson TV and takes screenshots
- test/ — test logs and screenshots
- gradle/, gradlew, gradlew.bat, build.gradle.kts, settings.gradle.kts

## 3. Current status
**Works (as recorded by the project files; re-verify before relying on it):**
- Real: navigation, focus, settings (motion quality, idle ambient), favorites/history (local), Live TV device probe (TvInputManager + TvProvider)
- HORIZON 0.4: Plex + VHS Store (commits 13 Dec 2026)

**Does not work / known problems:**
- Prototype only: titles/catalogue, playback, M3U source, cloud gaming, profiles
- Release build is signed with the debug key (personal sideload build)

## 4. Install, build, run
1. Install Android Studio (or JDK 17 + Android SDK 34).
2. `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`). APK: app/build/outputs/apk/debug/.
3. Install on a TV: `adb connect <tv-ip>:5555` then `adb install -r app-debug.apk`, or scripts\run_all.bat on the laptop.

## 5. Test
- `./gradlew testDebugUnitTest` (JUnit); Paparazzi screenshot tests via `./gradlew verifyPaparazziDebug` if configured.
- CI: .github/workflows/ci.yml (assembleDebug + unit tests).

CI: `.github/workflows/ci.yml` (android).

## 6. Next tasks (in order)
1. Turn prototype spaces into real data sources one at a time (start with WATCH/LIVE playback via Media3)
2. Add a real release signing config kept outside git
3. Keep CI green (assembleDebug + unit tests)

## 7. Important decisions already taken
- Separate product from RetroVision Danmark and Holte Station — do not share code by copy
- Personal sideload app; not on Google Play

## 8. Do not change without understanding the dependencies
- scripts/_env.bat is NOT in the repo (local paths/ADB target); copy scripts/_env.example.bat and fill in
- local.properties is NOT in the repo (Android SDK path)

## 9. What is NOT in this repository (and why)
- release/ APKs, build/, .gradle/, .kotlin/, local.properties, scripts/_env.bat, previews/

## 10. History
Full local git history (12 commits on master) pushed. Branch `yedek/calisma-durumu-2026-12-16` holds the uncommitted working state (new scripts/8_vhs.bat etc.).

## 11. Rules for whoever continues
- The owner (GitHub: FenerHotspur) makes product decisions; ask before purchases, publishing, deleting, or changing visibility.
- Work on a branch, open a pull request, describe what you tested. Never force-push the default branch.
- Never commit secrets: keystores, passwords, API keys, Plex tokens, `.env` files, `local.properties`.
- Keep this file, PROJECT_STATUS.md and CHANGELOG.md updated in the same pull request as the change.
- A successful command is not proof: re-read/re-run to verify, and write down what was not tested.
