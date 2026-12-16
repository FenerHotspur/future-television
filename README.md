# Future Television
*A New Dimension of Entertainment* — Android TV · Kotlin · Jetpack Compose

**HORIZON (post-app television):** nine spaces on one continuous 3×3 plane around **NOW**.
D-pad moves inside a space; pressing past its edge glides the camera to the neighbouring space.
BACK always goes one level up (overlay → space → NOW → exit). MENU opens a context arc.

| | | |
|---|---|---|
| GAMES | DISCOVER | AMBIENT |
| WATCH | **NOW** | LIVE |
| MY SPACE | LIBRARY | SETTINGS |

## Status (Phase 1)
- Real: navigation, focus, settings (motion quality, idle ambient), favorites/history (local), Live TV device probe (TvInputManager + TvProvider).
- Prototype: all titles, playback, M3U source, cloud gaming, profiles.

## Build / test
`scripts\run_all.bat` → builds, runs unit tests, installs on the Thomson TV and writes screenshots + `test\test_log.txt`.
Package: `dk.sefblood.futuretelevision`

## Handover documentation
Start with **AI_HANDOVER.md**. Also: PROJECT_STATUS.md · ARCHITECTURE.md · BUILD_INSTRUCTIONS.md · TESTING.md · DEVELOPMENT_GUIDE.md · ROADMAP.md · CHANGELOG.md · CONTRIBUTING.md.

Licence: all rights reserved by the owner (FenerHotspur) unless a file says otherwise. Private repository.

