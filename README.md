# Chessie 🦊♟️

A friendly, offline chess **puzzle** app for a 6-year-old. Not a full chess game:
short puzzles teach how every piece moves, how to capture, how to escape check, and
how to deliver mate in one.

- Native Android (Kotlin + Jetpack Compose), minSdk 26.
- Real chess rules engine, verified with perft.
- 133 bundled puzzles, every one validated with python-chess and re-checked in Kotlin.
- No ads, no accounts, no network, no timers.

## Build

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17
export ANDROID_HOME=/opt/homebrew/share/android-commandlinetools
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Docs

- `docs/RESEARCH.md` — market, child-development and chess-pedagogy research.
- `docs/ROADMAP.md` — the ten sprints.
- `docs/ARCHITECTURE.md` — engine contract, puzzle schema, UX rules.
- `sprints/sprint-01/` … `sprint-10/` — per-sprint PM, UX, QA and dev artifacts.

## Regenerate puzzles

```bash
python3 -m venv .venv && .venv/bin/pip install python-chess
.venv/bin/python tools/generate_puzzles.py
```
