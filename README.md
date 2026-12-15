# Chessie 🦊♟️

A friendly, offline chess **puzzle** app for a 6-year-old. Not a full chess game:
short puzzles teach how every piece moves, how to capture, how to escape check, and how
to deliver mate in one. Ten sprints, 157 validated puzzles, one calm adventure.

## Features
- **Six piece worlds** + King in Check + Checkmate! + Tricky Tricks (9 islands).
- **157 puzzles** (157 = 72 piece + 20 tactics + 15 check + 50 mate), all validated
  with python-chess and re-checked in Kotlin.
- **Real rules engine** with perft verification; tap-tap only; no illegal moves.
- **Daily puzzle, streak, 12-sticker book.**
- **Warm recorded voice**: every instruction, hint, lesson, celebration and review line is a
  pre-rendered clip bundled in the APK (ElevenLabs at build time) with a lazy on-device
  TextToSpeech safety fallback only when a clip is missing or fails. Fully offline, no `INTERNET`.
- **Parent hold gate**: dashboard, sound/voice, calm motion, high contrast, reset.
- **Offline, no ads, no accounts, no INTERNET permission.**

## Build
```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17
export ANDROID_HOME=/opt/homebrew/share/android-commandlinetools
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
Release is test-signed with the debug key for local delivery; replace with a Play signing
key for store distribution.

## Docs
- `docs/RESEARCH.md` — market, child development, chess pedagogy.
- `docs/ROADMAP.md` — ten sprints.
- `docs/ARCHITECTURE.md` — engine, puzzle schema, UX rules.
- `docs/PRIVACY.md`, `docs/STORE_LISTING.md`.
- `sprints/sprint-01` … `sprint-10` — PM/UX/QA/dev artifacts and evidence.
