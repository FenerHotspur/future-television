# Project status — Future Television (HORIZON)
> Project: **Future Television (HORIZON)** · Repository: https://github.com/FenerHotspur/future-television · Default branch: `master` · Docs written 2026-12-17 during the GitHub migration.

## Works
- Real: navigation, focus, settings (motion quality, idle ambient), favorites/history (local), Live TV device probe (TvInputManager + TvProvider)
- HORIZON 0.4: Plex + VHS Store (commits 13 Dec 2026)

## Broken / unverified
- Prototype only: titles/catalogue, playback, M3U source, cloud gaming, profiles
- Release build is signed with the debug key (personal sideload build)

## Next
1. Turn prototype spaces into real data sources one at a time (start with WATCH/LIVE playback via Media3)
2. Add a real release signing config kept outside git
3. Keep CI green (assembleDebug + unit tests)

## Migration check (2026-12-17)
- Source copied from the owner's laptop into this repository (originals untouched).
- Secrets scan: keystores/keys/.env excluded by .gitignore; see AI_HANDOVER §9.
- Build/test during migration:
- not run (copy only)
