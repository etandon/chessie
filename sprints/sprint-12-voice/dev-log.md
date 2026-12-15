# Sprint 12 Voice — Developer Log

**Scope:** Developer implementation of the binding red-team consensus (rebuttal-redteam.md §Consensus
decisions 1–10). No debate memo, plan, ux, qa-report, or existing Sprint 11 work was modified; nothing
was committed.

## Consensus implemented

1. **One voice + audition evidence:** Jade chosen after 9-clip audition; `eleven_multilingual_v2`,
   `stability .50 / similarity_boost .80 / style 0 / use_speaker_boost true / speed .94`, requested
   `mp3_44100_128`, delivered mono 44.1 kHz 64 kbps CBR MP3. All 286 clips generated with Jade.
   Chosen voice ID/settings live only in `evidence/audition/voice-config.json`.
2. **No runtime cloud / no normal-flow TTS:** all reachable spoken lines are bundled hash-named clips
   under `app/src/main/assets/voice/`. No INTERNET permission, no network code or SDK added.
3. **Stars bounded:** `SpeechLines.starCount` renders 0..99 in number words (`one star` singular,
   `zero stars`, `forty-seven stars`) and fixed `You have so many stars!` for ≥100. HomeScreen calls it.
4. **Budget:** 286 clips, **4,665,993 bytes (4.45 MiB)**; hard cap 8 MiB and target 6 MiB both met and
   asserted in `VoiceInventoryTest` (and by `generate_voice.py --verify`).
5. **Audio pipeline:** design-time ElevenLabs generation, ffmpeg normalization, 64 kbps mono 44.1 kHz
   MP3, validation of format/decode/duration/loudness/true peak/leading+trailing silence.
6. **Packaging & player:** `androidResources { noCompress += "mp3" }`; both debug and release APKs have
   all 286 `assets/voice/*.mp3` entries **Stored** (uncompressed). `MediaPlayer` via `assets.openFd` +
   `setDataSource(fd, offset, length)` + `prepareAsync()`, `USAGE_MEDIA`/`CONTENT_TYPE_SPEECH`.
7. **Copy fixed before generation:**
   - `PieceIntro` auto-speak and speaker button now speak **`lesson.spoken` only** (no duplicated title;
     e.g. no “Pawns march forward. Pawns march forward one square…” or “Checkmate! Checkmate!…”).
   - `PRAISES[0]` spoken is **`"Yay! Super job!"`**; visible `"Yay!"` is unchanged. Other praises
     unchanged (`"High five! Great job!"`, `"Wow! Look at you go!"`).
   - `HomeScreen` star pill → `SpeechLines.starCount(stars)` (fixes “1 stars” and raw digits).
   - `PackScreen` → `SpeechLines.puzzleNumber(globalIndex + 1)` (“Puzzle one!” … “Puzzle fifty!”).
   - `HomeScreen` locked Checkmate island → `SpeechLines.escape(checkSolved)` (“Escape zero of five safe
     kings first!” … “Escape five of five safe kings first!”).
   - `Celebration` spoken line → `SpeechLines.celebrationLine(title, stars, spokenPraise)` (36 combos,
     word numbers, singular/plural; no duplicated “You did it!”).
   - `PuzzleScreen` overrides/static feedback, `SettingsScreen` greeting, `ChessieApp` “Let's play!” and
     pack-title fallback, `Celebration` tomorrow line all use `SpeechLines` constants.
   - `ReviewLogic.kt` was **not edited**; MATE1 explanation + `" No way out!"` (unless already present)
     and all other review lines are preserved verbatim and covered by the drift test and inventory.
8. **Queue/lifecycle semantics:** pure `SpeechQueue` state machine used by `ChessieAudio`; bounded pending
   depth 1 (newest replaces older), flush stops/releases/clears and starts new, stale callbacks ignored by
   request id + token, one TTS fallback per utterance with bad hash remembered in memory, disable silences
   immediately and does not replay, `soundEnabled` only gates tones, `stopSpeech()` on navigation/Back/ON_STOP,
   idempotent terminal `shutdown()`.
9. **Tests & evidence:** 94 JVM tests green (69 existing + 25 new); existing puzzle suite still validates
   157 puzzles. Audition artifacts under `sprints/sprint-12-voice/evidence/audition/`.
10. **Secret & scope hygiene:** key only read from `ELEVENLABS_API_KEY` by the generator for generation
    commands; never accepted as argv or read from a file; never printed/logged/stored; errors redacted.
    `.gitignore` now also ignores `.context/`, `*.key`, `.env`. No comments/audio/tone/copy rewrite beyond
    consensus copy fixes; no new dependencies; no runtime network.

## Files

**Added**
- `app/src/main/java/com/chessie/app/audio/ClipPath.kt` — exact UTF-8 SHA-256 lowercase hex + `.mp3`,
  `assetPath` = `voice/<hash>.mp3`.
- `app/src/main/java/com/chessie/app/audio/SpeechLines.kt` — 0..99 number words, star/puzzle/escape/
  celebration builders, fixed copy constants and static line list.
- `app/src/main/java/com/chessie/app/audio/SpeechQueue.kt` — pure JVM speech policy state machine +
  `SpeechRequest`/`SpeechMode`/`PendingSpeech`/`SpeechCommand`.
- `tools/generate_voice.py` — offline dry-run/verify/inventory builder + env-key generation/audition.
- `tools/voice_inventory.json` — sorted `[{text, sha256}]` (286 entries).
- `app/src/main/assets/voice/<sha256>.mp3` — 286 generated clips.
- `app/src/test/java/com/chessie/app/audio/ClipPathTest.kt` (3 tests)
- `app/src/test/java/com/chessie/app/audio/SpeechLinesTest.kt` (5 tests)
- `app/src/test/java/com/chessie/app/audio/SpeechQueueTest.kt` (13 tests)
- `app/src/test/java/com/chessie/app/audio/VoiceInventoryTest.kt` (4 tests)
- `sprints/sprint-12-voice/evidence/audition/` — 9 audition MP3s, `audition-report.tsv`,
  `voice-config.json`.

**Modified**
- `app/src/main/java/com/chessie/app/audio/ChessieAudio.kt` — rewritten clip player + lazy TTS fallback,
  same public API plus `stopSpeech()`.
- `app/src/main/java/com/chessie/app/ui/ChessieApp.kt` — `SpeechLines` copy, `stopSpeech()` wiring on
  navigation/back/overlays/app-stop, ON_STOP lifecycle hook, updated `PRAISES`.
- `app/src/main/java/com/chessie/app/ui/screens/Celebration.kt` — celebration line via `SpeechLines`,
  tomorrow literal via constant.
- `app/src/main/java/com/chessie/app/ui/screens/HomeScreen.kt` — star count and escape lines via
  `SpeechLines`.
- `app/src/main/java/com/chessie/app/ui/screens/PackScreen.kt` — puzzle number / finish-previous via
  `SpeechLines`; puzzle click now calls `onPuzzle` first so `openPuzzle`'s `stopSpeech()` does not cancel
  the newly started “Puzzle N!” line before composition (same audible ordering as before).
- `app/src/main/java/com/chessie/app/ui/screens/PieceIntro.kt` — speaks `lesson.spoken` only (2 sites).
- `app/src/main/java/com/chessie/app/ui/screens/PuzzleScreen.kt` — static override/feedback lines via
  `SpeechLines` constants.
- `app/src/main/java/com/chessie/app/ui/screens/SettingsScreen.kt` — greeting via `SpeechLines`.
- `app/src/main/java/com/chessie/app/ui/screens/SolvedPuzzleScreen.kt` — `stopSpeech()` on review close/back.
- `app/build.gradle.kts` — `versionCode = 2`, `versionName = "1.1.0"`, `androidResources { noCompress += "mp3" }`.
- `docs/PRIVACY.md` — speech paragraph now bundled recorded clips + on-device TTS fallback only; policy
  version 1.1.0.
- `README.md` — feature bullet notes bundled ElevenLabs-recorded offline voice + lazy on-device fallback.
- `.gitignore` — added `.context/`, `*.key`, `.env`.

## Inventory, copy catalog and clips

- **Inventory:** 286 unique spoken texts / 8,614 characters; sorted by text with exact SHA-256.
- **Derivation:** all 157 puzzles from `puzzles.json` — instructions (MATE1 override “Trap the black king in
  one move!”, CHECK override “Your king is in check! Find a safe move.”, else puzzle instruction; 17 unique),
  all hints (34 unique), review/speech explanations via `ReviewLogic` rules (MATE1 expl + “ No way out!”,
  TACTIC expl, CHECK “Safe! Your king is out of check.”, CAPTURE/MAZE 6 piece variants each);
  9 `PieceIntro` `lesson.spoken` strings (title **not** prefixed); 9 pack titles from puzzles.json; greeting
  `Hi! I'm Chessie. Let's play!`; static lines; 36 celebration combos (4 titles × 3 star counts × 3 spoken
  praises); stars 0..99 + fixed ≥100; puzzle numbers 1..50; escapes 0..5.
- **Cleanliness:** no blanks/duplicates, no raw digits, no emoji/glyph/non-ASCII in any inventory text.
- **Assets:** 286 files present, 0 missing, 0 empty, 0 orphans; **4,665,993 bytes = 4.45 MiB**
  (`target_6mb=ok`, `hard_cap_8mb=ok`). `python3 tools/generate_voice.py --verify` reports PASS.
- **Validation per clip (generator):** ffprobe MPEG Layer III (mp3), 44.1 kHz mono, ~64 kbps, ffmpeg
  `-v error -xerror` decode clean, duration 0.2–15 s (9 intro lesson strings ≤9 s), integrated loudness
  −16 ± 1 LUFS, true peak ≤ −1 dBFS, leading silence ≤250 ms, trailing silence ≤800 ms; atomic
  `.part` validation + replace, rejected `.part` deleted. Final asset bytes unchanged from validated files.

### Generator usage

```bash
cd chessie
python3 tools/generate_voice.py                 # offline dry run (no key)
python3 tools/generate_voice.py --verify        # offline inventory <-> assets/budget check
python3 tools/generate_voice.py --write-inventory
ELEVENLABS_API_KEY="$(cat ../.context/tmp/elevenlabs.key)" \
  python3 tools/generate_voice.py --audition    # 9 clips -> evidence/audition/
ELEVENLABS_API_KEY="$(cat ../.context/tmp/elevenlabs.key)" \
  python3 tools/generate_voice.py --generate --workers 2
```

- Dry-run output after generation: inventory=286, text_chars=8614, existing=286, missing=0.
- `--generate` skips existing non-empty clips (idempotent), supports parallel workers, retries 429/5xx/
  network/timeouts with exponential backoff + jitter and `Retry-After`, fails fast on 401/403/422,
  requires `Content-Type: audio/mpeg`, prints only counts/hashes/metrics/redacted errors, never the key.
- `--audition` writes the 9 clips plus `audition-report.tsv` (metrics columns; ASR columns filled by the
  local mlx-whisper pass described below) and `voice-config.json` (chosen voice ID/settings, no key).
  Re-running `--audition` rewrites the metric columns with blank ASR; re-run the ASR pass if regenerating.
- Note: `--generate` requires `ffmpeg`/`ffprobe` with `libmp3lame` on PATH. Key was supplied only via the
  environment for the two generation commands and the ASR proxy command; never written or printed.

### Post-processing note / deviation

The generator first runs the mandated pure two-pass **linear** loudnorm (`I=-16:TP=-1.5:LRA=7`). For
short/high-crest ElevenLabs takes, linear loudnorm cannot raise them to −16 LUFS without breaching the
true-peak ceiling (e.g. “Trap the black king in one move!” clamped near −19.5 LUFS). For those clips only
(and when MP3 true-peak overshoot requires headroom, TP target −2.0/−2.5), the generator pre-conditions
the raw take with a transparent ffmpeg look-ahead peak limiter (`alimiter`, 5 ms attack / 80 ms release)
plus target gain, then runs the same two-pass linear loudnorm and 64 kbps mono encode. All 286 final MP3s
therefore meet the mandatory objective spec: decode clean, −16 ±1 LUFS, true peak ≤ −1 dBFS, duration and
silence limits. First-run failures were 3 high-crest short lines (`Checkmate!`, `Pawn Party`,
`Tricky Tricks`); expanded conditioning loop regenerated them and `--verify` passes.

### Audition report and ASR

Evidence path: `sprints/sprint-12-voice/evidence/audition/` (9 MP3s, ~216 KB; report TSV; config JSON).

- 3 voices (jade / darian / akshara) × 3 hero lines:
  - checkmate-three-stars: “Checkmate! You got three stars! Yay! Super job!”
  - trap-king: “Trap the black king in one move!”
  - queen-traps: “The queen traps the king. Checkmate! No way out!”
- All 9 passed own pipeline checks (`bitrate_bps=64000`, `44100 Hz`, mono; LUFS −16.39 to −16.84;
  true peak −1.14 to −3.48 dBFS; leading 0–157 ms; trailing 163–370 ms; all decode clean).
- Local ASR (`mlx-whisper` `whisper-large-v3-turbo` snapshot, offline, `language=en`, punctuation/case-
  normalized word comparison): **all 9 PASS**. Transcripts:
  - Jade: “Checkmate, you got three stars. Yay, super job.” | “Trap the Black King in one move.” |
    “The queen traps the king. Checkmate. No way out.”
  - Darian: same normalized content, all PASS.
  - Akshara: same normalized content, all PASS (leading silence 144–157 ms on two clips).
- **Chessie proxy check (Jade):** generated “Hi! I'm Chessie. Let's play!” in a temporary directory and
  transcribed with the same ASR model: `"Hi, I'm Chessie. Let's play."` — normalized match true and
  “chessie” present. Jade passes proxy checks; no swap to Darian needed. Temp proxy clip was not committed.
- Chosen config recorded in `voice-config.json`: Jade, `eleven_multilingual_v2`, settings stability 0.50 /
  similarity_boost 0.80 / style 0.0 / use_speaker_boost true / speed 0.94; request `mp3_44100_128`;
  delivery mono 44.1 kHz 64 kbps MP3. No key or voice ID appears in the TSV; voice ID(s) only in config.

## Audio player design (`ChessieAudio.kt` + `SpeechQueue.kt`)

- Public API preserved: `speak(text, flush = true)`, `move()`, `capture()`, `star()`, `gentleRetry()`,
  `soundEnabled`, `voiceEnabled` (now custom setter), `shutdown()`; added `stopSpeech()`. Tones stay on
  `ToneGenerator(STREAM_MUSIC, 65)` and depend only on `soundEnabled`/`closed`.
- `SpeechQueue` (pure JVM) owns: current request, single pending slot (newest replaces older), monotonic
  request id + epoch token, in-memory bad-hash set, flush/append/completion/error/TTS complete/TTS error/
  disable/stop/shutdown policy. Every clip/TTS transition returns `SpeechCommand`s
  (`StopClip`, `StopTts`, `PlayClip`, `SpeakTts`); `ChessieAudio` executes them on the main thread.
- `ChessieAudio`:
  - Single active main-thread `MediaPlayer`, created per clip and released by `stopClip()`; identity
    fields `(player, requestId, requestToken)` plus `queue.current` + `!closed` + `voiceEnabled` guard
    prepared/completion/error callbacks. `AudioAttributes` USAGE_MEDIA / CONTENT_TYPE_SPEECH. Opens
    `assets.openFd(request.clipPath)`, `setDataSource(fd, startOffset, length)`, `prepareAsync()`; starts
    only in `OnPrepared` if still current; completion releases and advances queue; error/release on
    `openFd`/prepare/start/error marks hash bad via queue and schedules one fallback.
  - Lazy `TextToSpeech` fallback: created only on first `SpeakTts`; `Locale.US`, rate 0.94, pitch 1.05;
    one pending slot while initializing; `onDone`/`onError` posted to main `Handler`; utterance id
    `chessie-<id>-<token>` validated against active request; failure/unavailable/unsupported language
    logs and advances silently (no retry loop, never blocks UI/clips). Normal flows never enter TTS.
  - `voiceEnabled=false`: custom setter calls `queue.setEnabled(false)` → immediate `StopClip`/`StopTts`
    (main thread, typically well under 100 ms), clears pending/TTS; re-enable emits nothing and does not
    replay. `stopSpeech()` clears everything and stops clip/TTS without disabling future speech.
  - `shutdown()` idempotent terminal guard (`closed` + `queue.closed`), releases player, stops/shuts down
    TTS, releases ToneGenerator.
  - Debug logcat tag `ChessieAudio` (Log.d; no spoken text, no secrets): `clip start hash=<...> token=<...>`,
    `clip complete hash=... token=...`, `clip missing/error ...`, `clip fallback hash=... token=...`,
    `tts complete/error/unavailable ...`. Normal playback should show start/complete and zero
    fallback/missing lines.
- Lifecycle wiring in `ChessieApp.kt`: `LifecycleEventEffect(Lifecycle.Event.ON_STOP) { audio.stopSpeech() }`;
  `stopSpeech()` in `BackHandler`, `openPack`, `openPuzzle`, `navigateTo`, `finishSolve`, direct screen
  transitions (settings/daily/stickers/back/reset), intro close/try, celebration review/back, solved
  replay/review/back. `DisposableEffect` still calls `shutdown()`.

## Tests and build results

Commands (JAVA_HOME=/opt/homebrew/opt/openjdk@17, ANDROID_HOME=/opt/homebrew/share/android-commandlinetools):

```bash
cd chessie
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
python3 tools/generate_voice.py --verify
```

- **Tests:** 94 total, **0 failures / 0 errors / 0 skipped**. Breakdown:
  - Existing 69: ProgressStore 7, Fen 5, Perft 6, Rules 14, DailyPuzzle 1, PuzzleData 10 (incl. 157
    puzzles), ReviewLogic 13, PuzzleViewModel 13 — all green.
  - New 25: `ClipPathTest` 3, `SpeechLinesTest` 5, `SpeechQueueTest` 13, `VoiceInventoryTest` 4.
  - `VoiceInventoryTest` derives the exact expected set from `puzzles.json` + `ReviewLogic` +
    `lessonFor` + `SpeechLines` + dynamic ranges/combos and asserts equality with
    `tools/voice_inventory.json`, SHA-256 correctness/sorting, no blanks/dupes/digits/non-ASCII, every
    clip exists non-empty, no orphans, total bytes ≤ 8 MiB and ≤ 6 MiB target.
  - `SpeechLinesTest` covers 0/1/2/47/99/100/471 stars (100→ so many; 471→ same), puzzle 1/47/50,
    escape 0/3/5, exactly 36 unique celebration combos, word numbers, no duplicate “You did it!” / old
    “Yay! You did it!”, copy constants.
  - `SpeechQueueTest` covers flush/append depth-1/newest-wins, completion drain, stale token/id/mode
    callbacks, clip error → exactly one TTS fallback + bad hash + future direct TTS, TTS error no retry
    draining pending, flush during TTS, rapid 10 taps, disable/re-enable no replay (incl. during TTS),
    stop, shutdown terminal/idempotent, blank ignore.
- **Generator verify:** `inventory=286 present=286 missing=0 empty=0 orphans=0 total_bytes=4665993
  total_mb=4.450 target_6mb=ok hard_cap_8mb=ok PASS`.
- **Build:** `assembleDebug` and `assembleRelease` **BUILD SUCCESSFUL**. Version `versionCode=2`,
  `versionName="1.1.0"`.
- **APK sizes (current):**
  - debug: `app/build/outputs/apk/debug/app-debug.apk` **14,555,886 bytes (~13.88 MiB / 14.56 MB)**.
  - release (debug-signed per repo config): `app/build/outputs/apk/release/app-release.apk`
    **11,392,110 bytes (~10.86 MiB / 11.39 MB)**.
  - Voice payload: 4,665,993 bytes (~4.45 MiB) — accounts for the size delta vs Sprint 11 baseline;
    both APKs under 20 MB cap.
- **Packaging:** Python `zipfile` check on both APKs: 286 `assets/voice/*` entries, **286 Stored**
  (0 compressed), total 4,665,993 bytes, sample bytes match repo assets bit-for-bit. `unzip -lv` shows
  `Stored` method for voice entries. `aapt2 dump permissions` / merged manifests: no `INTERNET`
  (only auto-added androidx `com.chessie.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`); merged manifest
  INTERNET grep count 0 in debug and release.
- **Key/secret scan:** key only used via env for generation/ASR; no ElevenLabs key prefix literal in app/tools/docs/
  README/sprint text; exact stored-voice ID appears only in `evidence/audition/voice-config.json` (and
  generator config), not in APK. APK regex scan for long key-like token matched only a 34-char unrelated
  debug `classes.dex` string (not key length/content); release APK 0 hits. No key in repo tracked files.
- **Device note:** `adb` is not on PATH and `$ANDROID_HOME/platform-tools/adb` is not present / no
  device attached; no emulator smoke install performed. QA must run the device pass.

## Evidence paths

- `chessie/tools/voice_inventory.json`
- `chessie/tools/generate_voice.py`
- `chessie/app/src/main/assets/voice/` (286 MP3s)
- `chessie/sprints/sprint-12-voice/evidence/audition/`:
  `jade-*.mp3`, `darian-*.mp3`, `akshara-*.mp3` (9), `audition-report.tsv`, `voice-config.json`
- Build/test outputs (not committed): `app/build/outputs/apk/debug/app-debug.apk`,
  `app/build/outputs/apk/release/app-release.apk`, `app/build/test-results/testDebugUnitTest/`

## What QA must verify on device

1. **Real playback + logcat:** solve `mate-queen-3` e6→e8, Review speaker/replay, hints, PuzzleScreen
   miss/almost, Pack “Puzzle N!”, locked tile “Finish the one before!” queued behind number, Home star
   pill at 0/1/47/99/100/471, Escape 0/5, intro lesson (no repeated title), celebration title × stars ×
   praise (no repeated “You did it!”), Daily tomorrow speaker, Settings “Hear Chessie”. Look for
   `ChessieAudio` `clip start`/`clip complete` lines and **zero** `clip fallback`/`clip missing`/
   `tts ...` lines in normal flows; zero MediaPlayer/AssetManager errors.
2. **Fault injection:** rename/delete one clip hash and/or truncate one MP3 in a debug install; confirm
   exactly one `clip missing`/`clip error` + `clip fallback` then one TTS attempt for that utterance, no
   crash, no retry loop; subsequent same text skips clip (bad hash). Confirm TTS-absent device stays
   silent without UI error.
3. **Toggle/lifecycle:** voice off mid-clip silences ≤100 ms and re-enabling does not replay; sound off
   silences tones only while speech plays; HOME/Back/ON_STOP stops speech immediately; no stale line on
   new screen; rapid 10 speaker/tile taps never overlap/backlog; shutdown/relaunch clean.
4. **Offline/airplane:** full pack/daily/intro/review/celebration with airplane mode; no network
   permission still required. Note: full 286-clip ASR was not run in this dev pass (audition 9 + Jade
   Chessie proxy passed); optional QA full-set ASR/loudness scan can use the same generator validation
   predicates and local mlx-whisper model.
5. **Release/upgrade:** install release APK over versionCode 1; verify version 2 / 1.1.0, merged manifest
   permissions, APK asset `Stored` entries, and human listening pass (deferred per PM/consensus).

## Known risks / notes

- `PieceIntro` copy fixes change hashes; old duplicated-title clips were never generated (inventory built
  after copy fixes). `ReviewLogic` untouched.
- TTS fallback is deliberately best-effort: if TextToSpeech engine init/language fails, request completes
  silently and pending line drains; no UI block.
- `generate_voice.py --audition` overwrites ASR columns with blanks if rerun; rerun the mlx-whisper pass
  to refresh `audition-report.tsv`.
- Debug APK is larger than release because of Compose tooling/debug dex; voice payload is identical
  (4.45 MiB) in both.

## Post-QA fix — DEF-01 (2026-12-15)

QA found the navigation feedback lines (`Let's play!`, `Puzzle one!`, pack title) started and
were flushed ~40–50 ms later by the destination screen's auto-speak (`flush=true`). Fixed by
queueing the initial auto-spoken destination line behind any just-started line instead of
flushing it:
- `PuzzleScreen.kt` initial instruction `audio.speak(instruction, flush = false)`.
- `PieceIntro.kt` auto lesson `audio.speak(lesson.spoken, flush = false)` (speaker replay
  remains `flush=true` so manual replay still interrupts as expected).
When idle, `flush=false` starts immediately (SpeechQueue rule), so direct entries (Daily,
first launch, replay) are unchanged; navigation lines now complete and the queued line plays
next.

Verification: `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease`
EXIT=0 (94 tests); `generate_voice.py --verify` PASS (286, 4.45 MiB). Emulator-5554 fresh
install logs copied to `sprints/sprint-12-voice/evidence/qa/device/def01-*-logcat.txt`:
- Home PLAY: `Let's play!` token 2 start+complete → instruction token 3 start+complete.
- Knights island: pack title token 8 start+complete → lesson token 9 start+complete.
- Knights tile: `Puzzle one!` token 12 start+complete → instruction token 13 start+complete.
Final APKs (post-fix): debug `14,752,366 B` sha256 `7c960ca493bbfb942091f8f45beb9a4edc1a23c6f9d16be4a201da70e678fa64`;
release `11,408,494 B` sha256 `77bbb6ab36d40561b826747c7d8b082fd056f9ca89cf16f6610bc9ee3441d7a2`.
