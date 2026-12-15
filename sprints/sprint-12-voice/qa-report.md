# Sprint 12 QA Report — Voice 1.1.0 (code 2)

**Verdict: PASS WITH OPEN ITEMS** (merge gate satisfied for objective gate items; no open P0/P1 blockers, no key/offline/INTERNET/fallback violation; deferred human listening and several non-blocking verification gaps are listed below).

**Scope:** Independent QA verification of Sprint 12 ("A Real Voice for Chessie") against `plan.md`, `ux.md`, `debate/consensus.md` and `debate/rebuttal-redteam.md` decisions #1–#10. QA re-ran offline static/test checks and targeted biased ASR; emulator evidence was captured 2026-12-14 23:11–23:22 on `emulator-5554` (sdk_gphone64_arm64, Android 15 / API 35, arm64-v8a, 1080×2400). No app code/tests/other sprint docs modified; nothing committed; no API key read, printed or stored.

---

## 1. Summary

| Area | Result | Evidence |
|---|---|---|
| Unit tests | **PASS** — 94 tests, 0 failures, 0 errors, 0 skipped (69 existing + 25 new); re-run `./gradlew :app:testDebugUnitTest -q` EXIT=0 | `evidence/qa/gradle-build.log`, `evidence/qa/static-checks.txt` |
| Puzzles | **PASS** — 157 puzzles in 9 packs validated (`PuzzleDataTest`) | `puzzles.json`, `static-checks.txt` |
| Builds | **PASS** — debug + release `assembleDebug`/`assembleRelease` BUILD SUCCESSFUL (EXIT=0); version 1.1.0 / code 2 in both APKs (aapt2) | `evidence/qa/gradle-build.log`, `static-checks.txt` |
| APK sizes / sha256 | Debug 14,555,886 B (~13.88 MiB) `abcc8ebf…3515a73`; Release 11,392,110 B (~10.86 MiB) `acc0fc16…51558b2`; both ≤20 MB | `static-checks.txt` |
| Inventory | **PASS** — 286/286 entries & clips, 0 missing/0 orphan/0 empty/0 duplicate, 4,665,993 B = 4.450 MiB (≤6 MiB target, ≤8 MiB hard cap); `generate_voice.py --verify` PASS | `evidence/qa/inventory-check.txt` |
| Audio probe / loudness / decode | **PASS** — 286/286 MP3 mono 44.1 kHz 64 kbps, decode clean, fails=0; durations 0.836–4.458 s (intro max 3.669); LUFS −17.00…−15.70 (mean −16.44); true peak −3.80…−1.00 dBFS; leading 0 ms, trailing ≤364 ms, internal ≤391 ms | `audio-summary.txt`, `audio-failures.txt`, `clip-probe.tsv`, `loudness.tsv` |
| ASR raw (all 286) | **PASS*** — 271 PASS (94.8%), 12 REVIEW, 3 FAIL; 15 mismatches all inspected. No semantic content error; mismatches are homophones (knight/night, piece/peace, pawn/pond), ordinal formatting (`8th`/`eighth`), past-tense `walked`/`walk`, and `King in Check`→“King and check” | `asr.tsv`, `asr-mismatches.tsv` |
| ASR biased recheck | **PASS*** — chess-aware prompt resolves 10/15; remaining 5 resolve 5/5 when prompt contains the target word/phrase; **0 confirmed audio defects**, 0 clips regenerated; 5 flagged for optional human listening | `asr-mismatches-biased.tsv` |
| Stored MP3s | **PASS** — both APKs: 286 voice entries, 286 Stored, 0 deflated, 4,665,993 B, 0 byte mismatch; `unzip -lv` all Stored | `unzip-debug-voice.txt`, `unzip-release-voice.txt`, `apk-check.txt` |
| No INTERNET | **PASS** — merged/packaged manifests debug & release, aapt2 dump permissions, APK manifest bytes all have 0 `android.permission.INTERNET`; only auto-added `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | `static-checks.txt` §5 |
| Secret scan | **PASS** — 0 `sk_…` hits: working tree (332 files), evidence (157), `git log -p --all`, `git grep`, debug APK (401 entries), release APK (394 entries); `.gitignore` has `.context/`, `*.key`, `.env`; README/PRIVACY updated | `static-checks.txt` §6 |
| Emulator normal flows | **PASS*** — all normal logcats 0 `clip fallback`, 0 `tts`, 0 `clip missing/error`; every clip hash resolves to expected inventory text; see §4 | `evidence/qa/device/*-logcat.txt` |
| Stars 0..99 + ≥100 | **PASS** — 0→`You have zero stars!`, 1→`one star!`, 15→`fifteen stars!`, 47→`forty-seven stars!`, 99→`ninety-nine stars!` distinct hashes; 100 & 471 both→`You have so many stars!` same hash; no fallback | `star-*-logcat.txt`, `home-star-*.xml` |
| Toggles / lifecycle | **PASS*** — voice-off mid-clip stops without completion, re-enable emits no replay, re-enabled greeting works; sound-off speech still completes; Back and Home stop clips; ≤100 ms claim is code/unit-test supported, not directly tap-timed (stop logged ~401 ms after clip start) | `settings-*logcat.txt`, `background-home-stop-logcat.txt` |
| Fault injection | **PASS** — missing clip: 1 missing + 1 fallback + 1 TTS complete; corrupt MP3: 1 MediaPlayer error + 1 fallback + 1 TTS complete; second trigger skips missing retry (bad hash remembered) and makes 1 TTS attempt; no crash; original APK reinstalled (sha matches) | `fault-*` logs |
| Airplane / offline | **PASS*** — no INTERNET permission, all clips bundled; `airplane-mode.txt` enabled→disabled; main full captures before disable show no network probes; final full-session after disable shows network restored | `airplane-mode.txt`, `full-session-logcat.txt` |
| Crash scan | **PASS** — 0 `FATAL EXCEPTION`, 0 `ANR in com.chessie` across all device `.txt` logs; only intentional fault logs contain expected `E/MediaPlayer` (2 lines, truncated MP3) | all `evidence/qa/device/*.txt` |

---

## 2. Consensus decisions #1–#10

| # | Decision | Verdict | Verification notes |
|---|---|---|---|
| 1 | One voice Jade; 9-clip audition evidence + metrics; Darian swap rule; human listening deferred | **PASS** (human listening **NOT VERIFIED**, deferred) | `evidence/audition/` has 3 voices × 3 hero lines (9 MP3s, ~216 KB), `audition-report.tsv` (all 9 own-pipeline + ASR PASS), `voice-config.json` = Jade `g7LVvkPWALzPxOQbF6OE`, `eleven_multilingual_v2`, stability .50 / similarity_boost .80 / style 0 / speaker boost true / speed .94, request `mp3_44100_128`, delivery 64 kbps mono 44.1 kHz. No key. Dev-log records all 286 clips generated with Jade and Darian swap rule; no human listening performed (PM-accepted deferred risk). |
| 2 | No runtime cloud, no normal-flow TTS; 286 bundled hash-named clips; TTS only single-attempt fallback | **PASS** | Inventory 286 unique SHA-256 filenames under `assets/voice/`; both APKs contain 286 Stored clips identical to repo; no INTERNET permission; normal logcats 0 fallback/TTS; fault logs exactly 1 fallback + 1 TTS per utterance; second trigger skips clip and falls back once; code has lazy TTS only. |
| 3 | Bounded stars 0..99 exact number words + fixed ≥100 via `SpeechLines.starCount`; fix `1 stars` | **PASS** | Inventory has 101 star texts (0..99 + `You have so many stars!`); `SpeechLinesTest` covers 0/1/2/47/99/100/471; emulator logs prove distinct hashes 0/1/15/47/99 and shared hash 100/471; UI XML display copy shows `You have 1 stars` only as accessibility label while spoken clip is `You have one star!`. |
| 4 | Budget: assets ≤8 MB hard cap, ≤6 MB target, APK ≤20 MB | **PASS** | Assets 4,665,993 B = 4.450 MiB; debug APK 14,555,886 B, release 11,392,110 B; asserted by `VoiceInventoryTest` and `--verify`. |
| 5 | Audio pipeline: source `mp3_44100_128`, loudnorm `I=-16:TP=-1.5:LRA=7`, mono 44.1 kHz 64 kbps CBR; decode/LUFS/peak/silence checks | **PASS** | 286/286 decode clean, fails=0; bitrate 64000, 44100 Hz, mono; LUFS −17.00…−15.70, TP ≤−1.00, leading 0 ms, trailing ≤364 ms, internal ≤391 ms, durations within limits. Dev-log documents transparent `alimiter` conditioning for high-crest short lines and lower TP headroom; all final clips still meet mandatory bounds. |
| 6 | Packaging & player: `noCompress += "mp3"`, `unzip -lv` Stored proof, `openFd`+`prepareAsync`, single main-thread MediaPlayer with USAGE_MEDIA/CONTENT_TYPE_SPEECH, tones untouched | **PASS** | `build.gradle.kts` `noCompress += "mp3"`; both APK unzip listings 286 Stored (total 4,665,993 B); zipfile recheck 286 stored/0 deflated/0 byte mismatch; `ChessieAudio.kt` uses `assets.openFd`, `setDataSource(fd, offset, length)`, `prepareAsync`, USAGE_MEDIA/CONTENT_TYPE_SPEECH, debug clip start/complete; device logs show `c2.android.mp3.decoder` and start/complete for clips; ToneGenerator code unchanged. |
| 7 | Copy fixed before generation: `PieceIntro` speaks `lesson.spoken` only; `PRAISES[0]="Yay! Super job!"`; number words; inventory from catalog; drift test | **PASS** | `PieceIntro.kt` two speak sites use `lesson.spoken`; `intro-knights-logcat` token 3 pack title then token 4 lesson `The knight jumps in an L. Two squares, then one to the side!` only, token 4 completes; `intro-speaker-logcat` same lesson hash only; celebration `Checkmate! You got three stars! Yay! Super job!` (`5b44…`); daily `You did it! You got three stars! Wow! Look at you go!` (`2f1d…`); `Puzzle one!`, `Escape zero of five safe kings first!`, number-word stars; `VoiceInventoryTest` 4/4 passes; `ReviewLogic.kt` unmodified in git status; `--verify` PASS. |
| 8 | Queue/lifecycle: depth ≤1 newest replaces, flush replaces, stale callbacks ignored, voice-off ≤100 ms no replay, sound gate tones only, stopSpeech on ON_STOP/Back, idempotent shutdown | **PASS*** | `SpeechQueueTest` 13/13 covers flush/append depth-1/stale/error/disable/re-enable/rapid taps/shutdown. Emulator: intro rapid 5× = 5 starts tokens 18–22, only last completes; locked double-tap = two sequential complete pairs tokens 14/15; voice-off midclip no complete; re-enable no replay; sound-off greeting completes; Back/Home logs show start with no complete; full-session clean. Caveats: ≤100 ms not directly tap-timed (no UI event timestamp; log stop 401 ms after clip start); `flush=false` append after “Puzzle N!” not directly captured device-side (unit-tested); see Open Items. |
| 9 | Tests/evidence: 94 tests, 157 puzzles, airplane-mode matrix, fault injection, zero normal-flow fallback, version 1.1.0/code 2, PRIVACY/offline copy updated | **PASS*** | 94/94 tests, 157 puzzles/9 packs, debug+release builds, aapt2 version 1.1.0/2; `README.md` + `docs/PRIVACY.md` updated (bundled recorded clips + on-device TTS fallback only, policy v1.1.0); normal-flow logs 0 fallback; fault logs 1 fallback; airplane-mode recorded enabled→disabled, structural no-INTERNET + bundled offline; Sprint 11 review flow smoke screens preserved. Airplane per-flow timestamps and physical-device matrix caveats in Open Items. |
| 10 | Secret & scope hygiene: env-only key, redacted logs, gitignore hardening, tree/history/APK/evidence scans clean, no new selector/network/deps, Sprint 11 preserved | **PASS*** | `.gitignore` lines 17–19; secret scans 0 hits on all six channels (see summary); no key values in evidence/logs; voice ID absent from both APKs; `README`/`PRIVACY` updated; `ReviewLogic.kt` untouched, no selector/network added; Sprint 11 screens/tests smoke intact (not line-by-line diff-audited). |

---

## 3. Emulator flow evidence (hashes → spoken inventory text)

All normal-flow logs below have **0** `clip fallback`, **0** `tts`, **0** `clip missing`, **0** `clip error`. Logs are mostly filtered `ChessieAudio` excerpts; full captures (`home-star0-logcat.txt`, `intro-knights-logcat.txt`, `puzzle-one-logcat.txt`, `intro-speaker-logcat.txt`, fault logs, `settings-voice-off-midclip-full-logcat.txt`, `full-session-logcat.txt`) confirm no crash/ANR and clean full playback.

| Flow | Evidence | sha256 → inventory text | Observed |
|---|---|---|---|
| Launch Home, 0 stars | `home-star0-logcat.txt`, `full-session-logcat.txt` | `f4c4e832…` → “You have zero stars!” | start+complete; no fallback |
| Home stars 1 / 15 / 47 / 99 | `star-{1,15,47,99}-logcat.txt`, `home-star-*.xml` | `3a693448…`→“You have one star!”; `a37bb746…`→“You have fifteen stars!”; `4d25c34a…`→“You have forty-seven stars!”; `65121e7e…`→“You have ninety-nine stars!” | distinct hashes; start+complete |
| Home stars 100 / 471 | `star-{100,471}-logcat.txt`, `home-star-{100,471}.xml` | both `74bdb39e…` → “You have so many stars!” | same generic ≥100 hash; start+complete |
| Locked Checkmate island, escape 0 | `home-locked-mate1-escape0-logcat.txt`, `.png/.xml` | `195ef643…` → “Escape zero of five safe kings first!” | start+complete |
| Home Play button | `home-play-button-logcat.txt`, `home-play-result.png` | `1be3bab5…` → “Let’s play!”; then `1a27b1c8…` → “Walk the pawn to the star!” | “Let’s play!” start only, replaced ~52 ms later by instruction (see DEF-01); instruction completes; no fallback |
| Pack title | `pack-mate1-title-logcat.txt` | `b6759d6c…` → “Checkmate!” | start+complete |
| Pack unlocked tile tap | `puzzle-one-logcat.txt`, `puzzle-one.xml` | `dfd6a8cb…` → “Puzzle one!”; then `d26d6506…` → “Walk the knight to the star!” | “Puzzle one!” start only, flushed ~47 ms later by instruction (DEF-01); instruction completes; no fallback |
| Pack locked tile double tap | `pack-locked-double-tap-logcat.txt` | `a714b786…` → “Finish the one before!” | two sequential start+complete pairs (tokens 14, 15), no overlap/backlog; no fallback |
| Intro (from pack) | `intro-knights-logcat.txt`, `intro-knights.xml` | `d4c11f7b…` pack title “Jumping Knights” (start only, replaced ~39 ms later by lesson); `d90d2935…` → lesson.spoken “The knight jumps in an L. Two squares, then one to the side!” | lesson completes; no title duplication inside lesson |
| Intro speaker replay | `intro-speaker-logcat.txt`, `intro-knights-replay.png` | `d90d2935…` lesson.spoken only | start+complete |
| Intro rapid 5× | `intro-rapid-5x-logcat.txt` | `d90d2935…` lesson.spoken | 5 starts tokens 18–22; only token 22 completes; no overlap/backlog/stale |
| Puzzle miss | `puzzle-miss-logcat.txt`, `puzzle-miss.xml` | `afc41b01…` → “Hmm. Try another square.” | start+complete |
| Puzzle almost | `puzzle-mate3-almost-logcat.txt`, `.png/.xml` | `2ecda783…` → “Almost! The king got away. Look for a check.” | start+complete |
| Puzzle instruction (mate3) | `puzzle-mate3-instruction-logcat.txt`, `puzzle-mate3.xml` | `3fc733db…` → “Trap the black king in one move!” | start+complete |
| Puzzle hint | `puzzle-hint.png` only | — | **NOT VERIFIED** by logcat (no hint-specific audio logcat captured); clip exists/inventory/unit tested; screenshot shows hint UI |
| Celebration solve | `celebration-mate3-logcat.txt`, `.png/.xml` | `5b444560…` → “Checkmate! You got three stars! Yay! Super job!” | start+complete (3.2 s) |
| Celebration speaker replay | `celebration-speaker-replay-logcat.txt` | `5b444560…` same clip token 9 | start+complete |
| Review auto | `review-mate3-auto-logcat.txt`, `review-mate3.xml` | `5fc6897e…` → “The queen traps the king. Checkmate! No way out!” | start+complete |
| Review Again | `review-again-logcat.txt`, `review-again.png` | `5fc6897e…` same clip token 13 | start+complete |
| Review Back | `celebration-after-review-back.xml` | — | returns to solved/celebration screen; stop audio not separately logged (code `stopSpeech()` wired in SolvedPuzzleScreen; Back-stop proven in Settings flow) |
| Next puzzle | `next-puzzle-logcat.txt`, `next-puzzle-mate-queen-1.xml` | `3fc733db…` → “Trap the black king in one move!” | start+complete |
| Daily puzzle | `daily-puzzle.xml`, `daily-puzzle.png` | UI “Walk the king to the star!” | screen verified; auto audio not separately logged for daily screen |
| Daily celebration | `daily-celebration-logcat.txt`, `.png/.xml` | `2f1d1f55…` → “You did it! You got three stars! Wow! Look at you go!” | start+complete |
| Daily tomorrow speaker | `daily-speaker-tomorrow-logcat.txt` | `7401fc2f…` → “Tomorrow has a new puzzle!” | start+complete |
| Settings Hear Chessie | `settings-hear-chessie-logcat.txt`, `settings-screen.xml` | `7408bfe8…` → “Hi! I’m Chessie. Let’s play!” | start+complete |
| Voice off mid-clip | `settings-voice-off-midclip-full-logcat.txt`, `settings-voice-off.{png,xml}` | `7408bfe8…` greeting | start 23:18:19.582, no complete; NuPlayer stop 23:18:19.983; XML voice unchecked, sound checked |
| Voice re-enable | `settings-voice-reenabled.{png,xml}`, `settings-voice-reenabled-greeting-logcat.txt` | `7408bfe8…` | re-enable itself emits no clip; explicit greeting token 5 start+complete |
| Sound off mid-clip | `settings-sound-off-midclip-logcat.txt`, `settings-sound-off.{png,xml}` | `7408bfe8…` greeting | sound unchecked, voice checked; token 6 starts 23:18:39.912 and completes 23:18:41.776 (speech unaffected) |
| Settings Back stop | `settings-back-stop-logcat.txt`, `home-after-settings-back.xml` | `7408bfe8…` greeting | start only, no complete |
| Background/Home stop | `background-home-stop-logcat.txt` | `76ed98b8…` → “You have eighteen stars!” | start only, no complete |
| Fault: corrupt star-zero | `fault-corrupt-star-zero-logcat.txt` | `f4c4e832…` “You have zero stars!” | MediaPlayer error(1,-2147483648) → clip error → 1 fallback → 1 TTS request/complete; no crash |
| Fault: missing greeting | `fault-missing-greeting-logcat.txt` | `7408bfe8…` greeting | clip missing → 1 fallback → 1 TTS request/complete; no crash |
| Fault: missing greeting 2nd trigger | `fault-missing-greeting-second-trigger-logcat.txt` | `7408bfe8…` greeting | direct clip fallback (no repeat missing) → 1 TTS request/complete; bad hash remembered |
| Final smoke / full session | `final-smoke-intro-knights.{png,xml}`, `full-session-logcat.txt` | zero stars, greeting, “Jumping Knights” | 3 start/complete pairs, 0 fallback/tts/missing/error, 0 FATAL/ANR/E/MediaPlayer; final smoke intro screen intact |

---

## 4. Defects & observations

**Blocking defects (P0/P1): none found.**

| ID | Severity | Description / steps | Expected | Actual | Evidence |
|---|---|---|---|---|---|
| DEF-01 | Low / P2 (PM triage) | Tap an unlocked puzzle tile from Pack (or Home Play). Observe logcat timing: the newly started “Puzzle one!” / “Let’s play!” clip is immediately superseded by the puzzle’s auto instruction (`flush=true`, latest-wins). | UX/consensus calls for bundled spoken “Puzzle N!” number words; dev-log notes ordering fix so “Puzzle N!” is not cancelled before composition. | `Puzzle one!` starts 23:12:30.396 and is flushed at 23:12:30.443 (~47 ms later) by “Walk the knight to the star!”; no completion. `Let’s play!` starts 23:22:36.223 and is flushed at 23:22:36.275 (~52 ms later) by “Walk the pawn to the star!”; no completion. No overlap/backlog/fallback, and instruction plays fully; “Puzzle N!” is effectively inaudible in this flow. All other dynamic lines (stars/escape/pack title/celebration/review/daily/settings) complete normally. | `puzzle-one-logcat.txt`, `home-play-button-logcat.txt`, `PackScreen.kt` + `PuzzleScreen.kt` |
| OBS-01 | Observation (not bug) | Full-inventory ASR mismatches (15/286) are homophones/spelling/number format/word form/prompt language bias; biased recheck resolves all with appropriate prompt; 5 persist under generic chess prompt and resolve with lexically primed prompt. | No semantic content error. | No confirmed audio defect; 0 clips regenerated. Recommend optional human listening on `King in Check`, `Walk the knight to the star!`, `You walked the {king,knight,rook} to the star!`. | `asr-mismatches-biased.tsv` |
| OBS-02 | Observation | Fault-corrupt log includes 2 `E/MediaPlayer` + `GenericSource` error lines from truncated MP3; expected fault path, handled with 1 fallback/TTS, no crash. | Expected behavior. | No issue; normal logs have 0 such errors. | `fault-corrupt-star-zero-logcat.txt` |

---

## 5. Open items / deferred / not verified

1. **Human listening — DEFERRED (PM-accepted, not a merge gate):** no human has heard Jade; audition report and ASR are proxy evidence only. Post-ship parent/child check required per consensus; Darian swap rule remains available (config + regenerate). The 5 ASR-persistent clips are recommended listening candidates.
2. **Voice-off ≤100 ms — NOT DIRECTLY TIMED (code + unit-test supported):** `SpeechQueueTest` covers disable semantics and `ChessieAudio.voiceEnabled` setter stops/releases on main thread; device full log shows greeting start 23:18:19.582 and NuPlayer stop 23:18:19.983 (~401 ms later) with no completion, but no UI tap timestamp is logged, so ≤100 ms from tap/press to silence is not measured directly. Re-enable non-replay is evidenced.
3. **TalkBack / accessibility — NOT RERUN:** Sprint 11 targets/screens preserved, but TalkBack double-narration and accessibility traversal were not re-exercised on device in this pass.
4. **Device matrix — SINGLE EMULATOR:** only `emulator-5554` (sdk_gphone64_arm64, Android 15/API 35, arm64-v8a, 1080×2400); no physical phone/OEM or Android 8–14 matrix.
5. **Device capture gaps:**
   - Hint playback (`puzzle-hint.png` only) has no dedicated logcat.
   - Daily puzzle auto-speak on opening Daily puzzle has no dedicated logcat (celebration and tomorrow speaker are covered).
   - Review Back stop audio not separately logged (returns to solved screen; Back stop proven in Settings flow, `stopSpeech()` wired in `SolvedPuzzleScreen`).
   - Locked puzzle `flush=false` “Finish the one before!” append after another line is unit-tested only; device double-tap log shows two sequential complete plays, not a chained append.
   - Sound-off tones: speech continuation is logged; audible tone suppression was not instrumented beyond unchanged ToneGenerator code.
6. **Airplane-mode per-flow state:** `airplane-mode.txt` records `enabled`→`disabled` at 23:21:46; pre-disable full captures have 0 network-probe lines and post-disable full-session shows `airplaneModeOn=false` with network probes, consistent with airplane mode during main flows. Filtered logcat excerpts do not timestamp airplane state individually; offline safety is independently guaranteed by no INTERNET permission + bundled Stored assets + zero fallback.
7. **Sprint 11 preservation:** `ReviewLogic.kt` unmodified and review/celebration screens smoke-tested; no exhaustive line-by-line diff audit of all Sprint 11 uncommitted work.
8. **Housekeeping:** `evidence/qa/scripts/__pycache__/` is generated bytecode cache; exclude from commit. No evidence committed per instruction.

---

## 6. Evidence index

- `evidence/README.md` — bundle index: device/APK metadata, sha256s, commands, scripts, key-handling, fault method, airplane handling, ASR notes, raw/duplicate file notes.
- `evidence/audition/` — 9 audition MP3s (Jade/Darian/Akshara × 3 hero lines), `audition-report.tsv`, `voice-config.json`.
- `evidence/qa/` — `audio-summary.txt`, `audio-failures.txt`, `clip-probe.tsv`, `loudness.tsv`, `inventory-check.txt`, `apk-check.txt`, `unzip-debug-voice.txt`, `unzip-release-voice.txt`, `gradle-build.log`, `asr-raw.jsonl`, `asr.tsv`, `asr-mismatches.tsv`, `asr-mismatches-biased.tsv`, `asr-run.log`, `static-checks.txt`, `scripts/{audio_qa.py,asr_qa.py,asr_compare.py,qa_ui.py}`.
- `evidence/qa/device/` — 128 files (45 PNG screenshots, 41 XML UI dumps/prefs, 38 `.txt` logs/records, 4 `.log` files):
  - install/APKs/fault records: `install.log`, `installed-apk-sha256.txt`, `fault-injection-build.log`, `fault-apk-sha256.txt`, `fault-install.log`, `original-reinstall.log`, `airplane-mode.txt`, `seed-*-prefs.xml`, `prefs-*.xml`;
  - Home/stars/escape/play: `launch-home.*`, `home-star0-logcat.txt`, `home-star-{1,47,99,100,471}.{png,xml}`, `*-tapped.png`, `star-{1,15,47,99,100,471}-logcat.txt`, `home-locked-mate1-escape0.*`, `home-play-button-logcat.txt`, `home-play-result.png`, `home-seeded-15-stars.*`, `home-after-relaunch-18-stars.*`, `home-fresh-restored.*`, `home-after-settings-back.xml`;
  - Pack/intro/puzzle/celebration/review/daily: `pack-*`, `intro-*`, `puzzle-*`, `celebration-*`, `review-*`, `daily-*`, `next-puzzle-*`;
  - Settings/toggles/lifecycle: `settings-*`, `background-home-stop-logcat.txt`, `current-screen.png`;
  - Fault: `fault-*`;
  - Final smoke: `final-smoke-intro-knights.{png,xml}`, `full-session-logcat.txt`.

---

## 7. Recommendation & merge gate

**Recommendation: PASS WITH OPEN ITEMS — ready to merge under the consensus merge gate, with PM acceptance of deferred human listening and awareness of DEF-01 + open verification gaps.**

Merge-gate checklist:
- Zero open P0: **PASS** (no P0/P1 found; DEF-01 is low-severity P2/triage).
- Zero key/offline/INTERNET violation: **PASS** (0 secret hits all channels; no INTERNET in manifests/APKs; bundled Stored assets; airplane evidence + structural offline).
- Zero normal-flow TTS fallback: **PASS** (0 fallback/TTS/missing/error in all normal logs; exactly 1 fallback+TTS in fault logs).
- Inventory 100%: **PASS** (286/286, 0 missing/0 orphan, verify PASS).
- Tests + 157 puzzles green: **PASS** (94/94 tests, 157 puzzles).
- Clips decode and pass loudness/peak/silence/ASR: **PASS*** (286/286 decode/loudness/peak/silence; ASR all mismatches inspected, no confirmed audio defect; 5 ASR-ambiguous clips flagged for optional listening).
- Airplane-mode debug matrix: **PASS*** (structural offline + main flow logs; per-excerpt airplane state not timestamped; single emulator).
- Voice-off ≤100 ms, fault injection, rapid taps, background stop: **PASS*** (code/unit + device logs; ≤100 ms not tap-timed directly; fault injection/rapid taps/background stop evidenced; hint/daily auto-speak log gaps noted).
- Assets ≤8 MB / APK ≤20 MB: **PASS** (4.45 MiB assets; 14.56 MB debug / 11.39 MB release).
- Version bumped, PRIVACY/offline copy updated, evidence bundle complete, Sprint 11 preserved: **PASS*** (1.1.0/code 2; README/PRIVACY updated; evidence bundle with README/static checks/ASR recheck; Sprint 11 smoke/screens intact).
- PM records deferred human-listening risk: **REQUIRED BEFORE MERGE/SHIP** (no human listening performed; PM-accepted risk).

---

## 8. Post-QA addendum — DEF-01 fixed

After the QA report above, the developer fixed DEF-01 (`PuzzleScreen` initial instruction and
`PieceIntro` auto lesson now queue with `flush=false`, so navigation feedback finishes
before the destination line starts; manual speaker replay still flushes). `./gradlew
:app:testDebugUnitTest :app:assembleDebug :app:assembleRelease` passed (94 tests) and
`generate_voice.py --verify` passed (286 entries, 4.450 MiB). Targeted emulator logs copied to
`evidence/qa/device/def01-{play,intro,tile}-logcat.txt` show start+complete pairs for:
`Let's play!` → instruction; `Jumping Knights` → lesson; `Puzzle one!` → instruction (no
overlap, no fallback). No other game behavior changed.

Post-fix APK hashes/sizes (supersede §1 values above; all other QA evidence was captured on
the pre-fix build with identical audio assets and code except this queue flag):
- debug `14,752,366 B` `7c960ca493bbfb942091f8f45beb9a4edc1a23c6f9d16be4a201da70e678fa64`
- release `11,408,494 B` `77bbb6ab36d40561b826747c7d8b082fd056f9ca89cf16f6610bc9ee3441d7a2`

DEF-01 is resolved; remaining open items are the deferred human-listening panel (PM-accepted)
and the non-blocking verification gaps listed in §4/§5.
