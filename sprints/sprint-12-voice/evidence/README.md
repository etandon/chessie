# Sprint 12 Voice — Evidence Bundle Index

**Sprint:** "A Real Voice for Chessie" — bundled ElevenLabs Jade voice, version 1.1.0 (versionCode 2).
**Workspace:** `/Users/etandon/conductor/workspaces/experimental/surat`, app `chessie/`.
**QA date:** 2026-12-15 for offline rechecks; emulator artifacts captured 2026-12-14 23:11–23:22 local emulator clock.
**No app code, tests, or other sprint docs were changed by QA; nothing committed.**

## Device & APKs

| Item | Value |
|---|---|
| Emulator serial | `emulator-5554` (`adb devices`) |
| Model / AVD | `sdk_gphone64_arm64` (emu64a; Google, arm64-v8a) |
| Android | 15 / API 35 |
| Display | 1080×2400 |
| Installed app during QA | `com.chessie.app` versionCode 2 / versionName 1.1.0 |
| Debug APK | `chessie/app/build/outputs/apk/debug/app-debug.apk` — 14,555,886 bytes — sha256 `abcc8ebf3073bce6d06d0909db78db6692037955009c3994e7991447d3515a73` |
| Release APK (debug-signed per repo config) | `chessie/app/build/outputs/apk/release/app-release.apk` — 11,392,110 bytes — sha256 `acc0fc160d9f3872f742df0aab5c80debd5202b96324070a8f90de66e51558b2` |
| Original debug APK installed & reinstalled after fault test | sha256 `abcc8ebf3073bce6d06d0909db78db6692037955009c3994e7991447d3515a73` (`qa/device/installed-apk-sha256.txt`, matches current debug APK) |
| Fault-injection debug APK (temp copy) | `/Users/etandon/conductor/workspaces/experimental/surat/.context/tmp/voice-fault/app/build/outputs/apk/debug/app-debug.apk` — sha256 `383b25887ff39abbe9a2eb88c05c2d0bfc0bce3f6b5969ae66a717a0f578324a` (`qa/device/fault-apk-sha256.txt`) |
| Voice assets | 286 MP3s in `app/src/main/assets/voice/`, 4,665,993 bytes (4.450 MiB); identical bytes Stored in both APKs |

## Key-handling note

- No API key or `sk_…` token is stored, printed, or committed anywhere in this evidence bundle.
- QA did not read, print, or touch `.context/tmp/elevenlabs.key`.
- Secret scans (pattern `sk_[A-Za-z0-9]{32,}`, counts only) found **0 hits** in the working tree (332 text files), sprint-12 evidence (157 files), `git log -p --all`, `git grep`, and all entries of both debug (401 entries) and release (394 entries) APKs. Details in `qa/static-checks.txt`.
- Voice IDs (Jade/Darian/Akshara) appear only in audition config and design/debate docs; the chosen voice ID is absent from both APKs.
- `.gitignore` contains `.context/`, `*.key`, `.env`. The generator reads the key only from `ELEVENLABS_API_KEY` env and is not used with a key by QA.

## Fault-injection method

- A temporary copy of the repo was made at `.context/tmp/voice-fault` (confirmed by `fault-apk-sha256.txt` path and the modified assets there).
- In the copy, the greeting clip `assets/voice/7408bfe82b60e327cd182e9862f8e2842009d9e2fbd955bd686014b02eb56628.mp3` was **deleted** (missing asset) and the “You have zero stars!” clip `assets/voice/f4c4e832cd5dc7a4621dc47744ebfab03301e5950e1b650756bac27e055b8edd.mp3` was **truncated to 100 bytes** (corrupt MP3). Both files are absent/short in the temp copy; the repo assets are untouched.
- The fault debug APK was built (`fault-injection-build.log`, BUILD SUCCESSFUL) and installed (`fault-install.log`, Success).
  - `fault-corrupt-star-zero-logcat.txt`: MediaPlayer `error (1,-2147483648)` → `clip error` → one `clip fallback` → one TTS synthesis (`GoogleTTSServiceImpl` request) → `tts complete`; no crash.
  - `fault-missing-greeting-logcat.txt`: `clip missing` → one `clip fallback` → one TTS request → `tts complete`.
  - `fault-missing-greeting-second-trigger-logcat.txt`: same utterance triggered again → no `clip missing` retry (bad hash remembered in memory) → direct `clip fallback` → one TTS request → `tts complete`.
- The fault APK sha differs from the original installed sha; the original debug APK was reinstalled (`original-reinstall.log`, Success) and `installed-apk-sha256.txt` matches the original debug APK.

## Airplane / offline handling

- `qa/device/airplane-mode.txt` records `enabled` then `disabled` at 23:21:46, immediately before the final smoke / full-session capture.
- Main device flow full captures during 23:11–23:12 (`home-star0-logcat.txt`, `intro-knights-logcat.txt`, `puzzle-one-logcat.txt`, `intro-speaker-logcat.txt`) contain **0** NetworkMonitor / connectivity probe lines; the post-disable `full-session-logcat.txt` (23:21:46 onward) shows NetworkMonitor probes and `airplaneModeOn = false`. This is consistent with airplane mode being enabled during the main flows and disabled before the final smoke capture.
- Caveat: most `*-logcat.txt` device files are filtered `ChessieAudio` excerpts, so they do not independently timestamp airplane state; the offline guarantee is also structural — both merged manifests/APKs have **no `INTERNET` permission**, all 286 clips are bundled and Stored, and normal logs show zero TTS/network fallback. See `qa/static-checks.txt` §5.

## Commands used

```bash
cd chessie
export JAVA_HOME=/opt/homebrew/opt/openjdk@17
export ANDROID_HOME=/opt/homebrew/share/android-commandlinetools

# Tests / build (previous QA; QA re-ran tests)
./gradlew :app:testDebugUnitTest -q
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease

# Inventory / asset verify
python3 tools/generate_voice.py --verify

# Per-clip probe + loudness/decode/silence
python3 sprints/sprint-12-voice/evidence/qa/scripts/audio_qa.py

# Raw full-inventory ASR (mlx-whisper large-v3-turbo, offline cached snapshot)
uv run --quiet --with mlx-whisper python sprints/sprint-12-voice/evidence/qa/scripts/asr_qa.py
python3 sprints/sprint-12-voice/evidence/qa/scripts/asr_compare.py

# Device UI automation helper (dump/tap/long/shot/log/pid)
python3 sprints/sprint-12-voice/evidence/qa/scripts/qa_ui.py <dump|tap|long|shot|log|pid> ...
ADB=/opt/homebrew/share/android-commandlinetools/platform-tools/adb
$ADB -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
$ADB -s emulator-5554 logcat -d -v time
```

## Scripts (`qa/scripts/`)

- `audio_qa.py` — 286-clip ffprobe + ffmpeg `-xerror` decode + ebur128 loudness/true-peak + silencedetect; writes `clip-probe.tsv`, `loudness.tsv`, `audio-failures.txt`, `audio-summary.txt`.
- `asr_qa.py` — offline `mlx_whisper` transcription of all 286 clips with cached `whisper-large-v3-turbo` snapshot; appends JSONL to `asr-raw.jsonl`.
- `asr_compare.py` — normalization + word-error comparison; writes `asr.tsv`, `asr-mismatches.tsv`; term checks for Chessie/escape etc.
- `qa_ui.py` — adb/uiautomator helper used for device dumps, taps, long-press, screenshots, logcat and prefs/pid checks.
- `__pycache__/` is local Python bytecode cache from running these scripts; not evidence and should be excluded from commit.

## Evidence Index

### `audition/` — voice choice evidence (11 files, 216 KB)
- `voice-config.json` — chosen Jade ID (`g7LVvkPWALzPxOQbF6OE`), `eleven_multilingual_v2`, stability 0.50 / similarity_boost 0.80 / style 0 / speaker boost true / speed 0.94, request `mp3_44100_128`, delivery 64 kbps mono 44.1 kHz, key-handling note, no key.
- `audition-report.tsv` — 3 voices (Jade, Darian, Akshara) × 3 hero lines: duration, LUFS, true peak, bitrate, sample rate/channels, leading/trailing silence, ASR transcript + all 9 PASS.
- 9 MP3s: `{jade,darian,akshara}-{checkmate-three-stars,trap-king,queen-traps}.mp3`.
- No human listening was performed; human check deferred post-ship per consensus.

### `qa/` — offline audio, ASR, build and static evidence
- `gradle-build.log` — Gradle test + debug/release assemble log, BUILD SUCCESSFUL, EXIT=0.
- `inventory-check.txt` — inventory/asset/budget/dynamic-range counts (286 entries, 0 gaps/orphans, 4.450 MiB).
- `apk-check.txt` — zip audit of debug/release APKs: 286 voice entries, 286 Stored, 0 deflated, 0 byte mismatch.
- `unzip-debug-voice.txt`, `unzip-release-voice.txt` — `unzip -lv` showing 286 files all Stored, total 4,665,993 bytes.
- `clip-probe.tsv` — per-clip bytes/codec/format/rate/channels/bitrate/duration/decode_ok.
- `loudness.tsv` — per-clip LUFS/true peak/astats peak/leading/trailing/internal silence/fails.
- `audio-summary.txt`, `audio-failures.txt` — 286 clips, fails=0, all bounds summary.
- `asr-raw.jsonl` — raw mlx-whisper output for all 286 clips (286 lines).
- `asr-run.log` — ASR run progress, DONE 286, EXIT=0.
- `asr.tsv` — full comparison table (normalized expected/ASR, WER, verdict).
- `asr-mismatches.tsv` — 15 raw non-PASS clips (12 REVIEW, 3 FAIL; 271 PASS overall).
- `asr-mismatches-biased.tsv` — QA biased recheck of all 15 mismatches with generic chess prompt + lexically primed prompt and final verdicts.
- `static-checks.txt` — tests/puzzles, APK sizes/sha, manifests/permissions, inventory, packaging, secret scan, audio/ASR summary, docs/scope, device summary.

### `qa/device/` — emulator evidence (128 files: logs, XML, screenshots, prefs, install records)
Events captured in chronological order; logs are either filtered `ChessieAudio` excerpts (1–6 lines) or full logcat captures (hundreds–1960 lines).

**Install / metadata / fault records**
- `install.log`, `installed-apk-sha256.txt`, `fault-injection-build.log`, `fault-apk-sha256.txt`, `fault-install.log`, `original-reinstall.log`, `airplane-mode.txt`.
- Prefs seeds/results: `seed-mate-prefs.xml`, `prefs-after-mate3.xml`, `seed-daily-prefs.xml`, `prefs-after-daily.xml`, `seed-fresh-prefs.xml`.

**Home & star pill / escape line / Play**
- `launch-home.{png,xml}`, `home-star0-logcat.txt`, `home-star0.png` → zero stars clip `f4c4…` start/complete.
- `home-star-{1,47,99,100,471}.{png,xml}`, `home-star-*-tapped.png`, `star-{1,15,47,99,100,471}-logcat.txt`.
  - 1 → `You have one star!` (`3a69…`), 15 → `You have fifteen stars!` (`a37b…`), 47 → `You have forty-seven stars!` (`4d25…`), 99 → `You have ninety-nine stars!` (`6512…`), 100 and 471 → same `You have so many stars!` (`74bd…`); distinct hashes 0/1/47/99, shared generic ≥100; no fallback.
- `home-locked-mate1-escape0.{png,xml,logcat}` → `Escape zero of five safe kings first!` (`195e…`).
- `home-play-button-logcat.txt`, `home-play-result.png` → `Let's play!` (`1be3…`) immediately superseded by puzzle instruction `Walk the pawn to the star!` (`1a27…`), flush behavior, no fallback.
- `home-seeded-15-stars.{png,xml}`, `home-after-relaunch-18-stars.{png,xml}`, `home-fresh-restored.{png,xml}`, `home-after-settings-back.xml`.

**Pack / intro / puzzle / review / celebration / daily**
- `pack-mate1.{png,xml}`, `pack-mate1-title-logcat.txt` → pack title `Checkmate!` (`b675…`).
- `pack-knights-locked.xml`, `pack-knights-after-intro.{png,xml}`, `pack-locked-tap.png`, `pack-locked-double-tap-logcat.txt` → `Finish the one before!` (`a714…`) twice sequentially (tokens 14/15, each start+complete), no overlap/fallback.
- `intro-knights.{png,xml}`, `intro-knights-from-pack.xml`, `intro-knights-replay.png`, `intro-knights-logcat.txt` → pack title `Jumping Knights` then `lesson.spoken` only `The knight jumps in an L. Two squares, then one to the side!` (`d90d…`), no duplicated title inside lesson.
- `intro-speaker-logcat.txt` → replay same `lesson.spoken` hash only.
- `intro-rapid-5x.{png,logcat}` → 5 restarts tokens 18–22, only last token completes; no overlap/backlog.
- `puzzle-one.{png,xml,logcat}` → `Puzzle one!` (`dfd6…`) followed by instruction `Walk the knight to the star!` (`d26d…`); instruction replaces number clip as designed.
- `puzzle-hint.png`.
- `puzzle-miss.{png,xml,logcat}` → `Hmm. Try another square.` (`afc4…`).
- `puzzle-mate3.{png,xml}`, `puzzle-mate3-instruction-logcat.txt` → `Trap the black king in one move!` (`3fc7…`).
- `puzzle-mate3-almost.{png,xml,logcat}` → `Almost! The king got away. Look for a check.` (`2ecd…`).
- `celebration-mate3.{png,xml,logcat}`, `celebration-mate3-now.{png,xml}`, `celebration-replay.png`, `celebration-speaker-replay-logcat.txt` → `Checkmate! You got three stars! Yay! Super job!` (`5b44…`), replay same hash token 9.
- `review-mate3.{png,xml}`, `review-mate3-auto-logcat.txt`, `review-again.png`, `review-again-logcat.txt` → auto `The queen traps the king. Checkmate! No way out!` (`5fc6…`), Again replays same hash.
- `celebration-after-review-back.xml` (review Back returns to solved/celebration screen).
- `next-puzzle-logcat.txt`, `next-puzzle-mate-queen-1.xml` → next puzzle instruction `Trap the black king in one move!` (`3fc7…`).
- `daily-screen.{png,xml}`, `daily-puzzle.{png,xml}`, `daily-celebration.{png,xml,logcat}`, `daily-speaker-tomorrow-logcat.txt` → Daily puzzle, celebration `You did it! You got three stars! Wow! Look at you go!` (`2f1d…`), tomorrow `Tomorrow has a new puzzle!` (`7401…`).

**Settings, toggles, lifecycle**
- `settings-gate-dialog.xml`, `current-screen.png`, `settings-screen.{png,xml}`, `settings-hear-chessie-logcat.txt` → `Hi! I'm Chessie. Let's play!` (`7408…`) start/complete.
- `settings-voice-off-midclip-full-logcat.txt` → greeting clip start token 3 at 23:18:19.582, no complete; NuPlayer stop at 23:18:19.983 (~401 ms after start). No tap timestamp is logged; see qa-report for ≤100 ms caveat.
- `settings-voice-off.{png,xml}`, `settings-voice-reenabled.{png,xml}`, `settings-voice-reenabled-greeting-logcat.txt` → voice off state (`checked=false`), re-enable emits no replay; explicit greeting tap token 5 start/complete.
- `settings-sound-off-midclip-logcat.txt`, `settings-sound-off.{png,xml}`, `settings-sound-reenabled.xml` → sound off, voice stays on; greeting token 6 still starts 23:18:39.912 and completes 23:18:41.776 (speech unaffected).
- `settings-back-stop-logcat.txt` → greeting token 7 start only, no complete (Back stops speech); `home-after-settings-back.xml`.
- `background-home-stop-logcat.txt` → Home/background greeting token 9 start only, no complete (ON_STOP/background stops speech).

**Fault injection**
- `fault-*` build/install/sha/prefs/screens/XML: `fault-injection-build.log`, `fault-apk-sha256.txt`, `fault-install.log`, `fault-star-zero.png`, `fault-after-missing-greeting.png`, `fault-settings-screen.{png,xml}`.
- `fault-corrupt-star-zero-logcat.txt` — MediaPlayer error + `clip error` + one `clip fallback` + one TTS attempt + `tts complete`, no crash.
- `fault-missing-greeting-logcat.txt` — `clip missing` + one `clip fallback` + one TTS request + `tts complete`.
- `fault-missing-greeting-second-trigger-logcat.txt` — bad hash remembered: direct `clip fallback` + one TTS request + `tts complete`, no repeated missing/retry.

**Final smoke / full session**
- `final-smoke-intro-knights.{png,xml}` — final smoke intro screen unaffected; `full-session-logcat.txt` — full 1960-line capture 23:21:46–23:22:10: 3 clip start/complete pairs (zero stars, greeting, Jumping Knights), 0 fallback/tts/missing/error, 0 FATAL, 0 ANR, 0 E/MediaPlayer; network restored after airplane disabled.

## Known ASR / homophone notes

- Raw ASR (286 clips): **271 PASS (94.8%)**, **12 REVIEW**, **3 FAIL** — 15 mismatches total (`qa/asr-mismatches.tsv`).
- All 15 inspected with biased ASR (`qa/asr-mismatches-biased.tsv`):
  - Generic chess-aware prompt resolved **10/15** (homophones piece/peace, pawn/pond, knight/night in most contexts; plus ordinal formatting `8th` → `eighth`).
  - 5/15 persisted under generic prompt: `King in Check` → “King and check”, `Walk the knight to the star!` → “night”, and `You walked the {king,knight,rook} to the star!` → “walk”. With a lexically primed prompt containing the exact target words, all 5/5 resolved to the exact expected transcript.
  - Conclusion: raw mismatches are ASR spelling/homophone/format/language-model preferences, **not confirmed audio defects**; 0 clips regenerated. Residual ambiguity in those 5 is flagged for optional human listening (PM-deferred post-ship check).
- `Chessie`/`escape`/`diagonal`/`checkmate` term checks in `asr.tsv` passed where present; no semantic (non-homophone) content error found.

## Duplicate / raw files note

- `asr-raw.jsonl` is the raw ASR input; `asr.tsv` and `asr-mismatches.tsv` are derived from it; `asr-mismatches-biased.tsv` is the QA recheck. Keep raw alongside derived for traceability.
- `scripts/__pycache__/` is generated Python bytecode cache — not evidence, exclude from commits.
- `qa/device/` contains both filtered `ChessieAudio` logcat excerpts (`*-logcat.txt` with 1–6 lines) and unfiltered full logcat captures (`full-session-logcat.txt`, `home-star0-logcat.txt`, `intro-*`, `puzzle-one-logcat.txt`, fault logs ~150 lines, `settings-voice-off-midclip-full-logcat.txt`). Filenames are labels; facts above are taken from log lines/XML, not filenames alone.
- Screenshots (`*.png`, 45 files) and UI XML dumps (`*.xml`, 41 files) are raw device captures; XMLs include accessibility bounds/text and occasionally the same screen captured before/after replay (`*-tapped`, `*-now`).
- Expected intentional fault evidence contains MediaPlayer error lines (`E/MediaPlayer`, `GenericSource`) for the truncated MP3 only; normal-flow logs are clean.

## Post-QA DEF-01 fix logs

`qa/device/def01-play-logcat.txt`, `def01-intro-logcat.txt`, `def01-tile-logcat.txt` were
captured after fixing DEF-01 on the final build: navigation feedback clip completes before the
queued destination line starts (no flush/no fallback). Final post-fix APK sha256s are recorded
in `qa-report.md` §8 and `dev-log.md`.
