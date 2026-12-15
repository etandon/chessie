# QA / Audio Reliability Position — Sprint 12 Voice

**Role:** pre-build risk review + verification plan. Read-only audit; no builds run.
**Stance:** bundle pre-rendered ElevenLabs MP3s for every bounded spoken line, play with **one reusable `MediaPlayer`** (async prepare, asset source), keep `ToneGenerator` independent, and fall back to local `TextToSpeech` only on an exact-hash miss or clip failure. **No SoundPool, no ExoPlayer** (no new deps). Ship only when the release gate below passes.

## 1. Architecture risks & required behavior

- **Player choice:** `MediaPlayer` wins for speech: streams compressed assets, minutes-long, low memory, built-in error/completion callbacks. `SoundPool` decodes to PCM in memory (bad for ~250 speech clips), caps length/simultaneous streams, and has weak error reporting. ExoPlayer adds a dependency, size and offline failure surface for zero need. Keep `ToneGenerator(STREAM_MUSIC, 65)` for move/capture/star/retry tones — do not merge tones into clips.
- **Single-player state machine (main thread only):** one active `MediaPlayer`; `speak(text, flush=true)` releases/stops any playing clip, drops pending queue and starts the new clip (replace, never overlap). `flush=false` must enqueue behind the current utterance (used at `PackScreen` retry "Finish the one before!" after "Puzzle N!"); cap queue depth (≤3) and coalesce/drop oldest so rapid taps cannot build a backlog. Old-player callbacks must be ignored by identity check (SoundEngine pattern), since `release()` can still deliver posted callbacks.
- **Assets:** list/hash inventory off the main thread at init; play via `assets.openFd` with startOffset/length if MP3 is stored uncompressed (verify in APK; else `setDataSource(context, Uri)`/`AssetFileDescriptor` variant). `setAudioAttributes(USAGE_MEDIA, CONTENT_TYPE_SPEECH)` so hardware volume keys/mute apply; do not aggressively steal focus (match today's no-focus behavior) but expect ducking/transient loss and never crash on focus denial.
- **Latency:** `prepareAsync()` only, never `prepare()` on main. Expect ~50–150 ms asset open+decode; pre-warming one player is optional, not required. Keep start/stop on main looper; init TTS lazily/off-main as today (TTS setup currently happens in constructor).
- **Lifecycle/shutdown:** `shutdown()` sets closed, removes queued/pending speech, releases player, stops/shuts down TTS, releases tones (already in `onDispose`). Add stop on `Lifecycle.Event.ON_STOP` so a clip does not keep talking in background; process death kills audio naturally, but Compose state resets so never rely on audio surviving recreation. `MainActivity` handles config changes (no rotation recreate); verify.
- **Voice toggle mid-playback (defect in current code):** `voiceEnabled = false` blocks new speech but does not stop a currently playing utterance. Make it a setter/observer that immediately stops and clears pending speech. `soundEnabled = false` must only silence tones, never speech; voice-off must not fall back to TTS and neither setting may affect the other.
- **Missing/corrupt clip policy:** exact-hash lookup in inventory set. Miss → TTS if ready (single pending slot if cold-starting, as today; timeline must not double-speak: pending request delivered once). Clip `onError`/prepare/start exception → release player, mark path bad in memory (no retry loop), fall through to TTS for the same text; if TTS unavailable, stay silent (best-effort, no failure UI). Never show an error state.
- **Reward/dynamic lines stance:** pre-render the **full bounded ranges** used by product: "You have N stars!" 0..471, "Puzzle N!" 1..max displayed (confirm exact max from `PackScreen` globalIndex+1), "Escape N of 5" 0..5, plus every static literal, review/celebration/hint line, pack title, lock message, and lesson **composite** `"${lesson.title}. ${lesson.spoken}"` (hash the concatenated spoken string, not parts). Do not leave reward lines to bad TTS. Budget check: ~471 star clips + ~200 others ≈ 10–12 MB at 128 kbps; use mono 48–64 kbps (~4–6 MB) if needed; verify Android decodes it. Anything outside inventory (future copy) falls back to TTS and must still work.

## 2. Static / inventory verification (scripted, in repo `tools/`)

- Canonical inventory JSON/text exported from a pure Kotlin object (`SpeechCatalog`) or parsed from source/tests; **hash = lowercase hex SHA-256 of exact UTF-8 text bytes** (no trimming/BOM/normalization; ASCII apostrophes/hyphens as in runtime strings). Filename `<hash>.mp3`; verify every inventory entry has exactly one file (no missing), every file maps to an inventory string (no orphans), no duplicate text with differing bytes/Unicode normalization.
- Verify all `audio.speak(...)` call sites and templates are in inventory (grep audit + unit test); flag any raw-string speak not covered. Check asset directory listing count and total bytes; `unzip -l` APK asset entries match repo files bit-for-bit.
- Merged manifest (debug + release intermediates) has **no `android.permission.INTERNET`** and no new permissions; `build.gradle.kts` has no new network/deps.
- Secret hygiene: `ELEVENLABS_API_KEY` only in generation shell env, never written to files/logs/README/evidence; scan working tree + `git log -p`/`git grep` for key/voice-generation token patterns; inspect debug APK strings/assets; generation script prints only counts/text, never key.
- Size delta: baseline release APK 6.3 MB → record new size, assets delta, largest clips; fail if > ~12 MB or any clip > ~300 KB.

## 3. Automated JVM tests to add (keep 69 + 157 puzzle validators green)

- `ClipPathTest`: known SHA-256 vectors, case/punctuation sensitivity, path format `[0-9a-f]{64}.mp3`.
- `SpeechCatalogTest`: inventory covers all static literals + composite lesson titles + all dynamic ranges (stars 0..471, puzzles range, escapes 0..5), no blanks/dupes, hash index unique, manifest count/hash parity with a checked-in index file (JVM can't read assets reliably; read `app/src/main/assets` relative path).
- `SpeechPolicyTest` (extract pure state machine/mailbox): flush replaces playing+pending; flush=false appends then drains on completion; rapid N speaks → only last flush heard; error/miss falls back once; voice off clears everything and stops; sound off leaves speech untouched; cold-start pending delivered once; shutdown terminal; queue bounded.
- Reward/data/Persistence/Review regression suites unchanged (69 tests, 157 puzzle validation, perft).

## 4. Emulator/device verification (emulator-5580 or any attached; record serial)

- Install release APK (fresh + upgrade), cold start; solve `mate-queen-3` e6→e8 → Checkmate celebration speaker; Review explanation speaker/replay; hint; Pack speaker; daily speaker; intro lesson (title+spoken); Home stars line; locked-puzzle retry; Settings voice test "Hi! I'm Chessie. Let's play!". Capture screenshot+UI XML per flow.
- Prove real playback, not just absence of errors: debug-build logcat lines for clip start/complete/fallback + `adb shell dumpsys media.audio_flinger`/active tracks while a long clip plays; scan logcat for `MediaPlayer`, `TextToSpeech`, `ChessieAudio`, `AudioTrack` errors, FATAL/ANR, error(-38) etc.
- Airplane mode + cleared network: full solve/review/daily/intro/voice flows offline; no network exceptions. Toggle voice off mid-clip → audio stops immediately, no TTS; sound off → tones silent but speech plays; toggle back on works. Dynamic lines: stars 471 (and 0/unknown), high puzzle number, escape 3; force a missing hash (test build/debug override) → TTS fallback; corrupt/truncated MP3 injected → TTS fallback, no crash; rapid 10 taps on speaker/puzzle cards → no overlap/backlog; HOME/back mid-speech → stops; process kill/relaunch → clean. Verify fonts/contrast/screens unchanged vs Sprint 11 baseline screenshots.

## 5. Audio-quality verification without human listening

- Per clip: `ffprobe` (MPEG audio, sample rate/channels, duration 0.2–15 s) and `ffmpeg -v error -xerror -i clip -f null -` decode must pass; `silencedetect` (no leading silence >250 ms, trailing >800 ms, internal gap >600 ms); `volumedetect`/`ebur128` (peak < -0.5 dBFS, no clipping; integrated loudness consistent, target ≈ -16 LUFS ±2 across clips/voices).
- ASR: run local whisper (`mlx_whisper` cached model) on **every** clip; normalize (lowercase, strip punctuation, number words vs digits) and require exact or WER ≤ threshold (e.g. ≤0.1); manually inspect all mismatches and short/ambiguous lines; regenerate failures (generation script verifies decode with ffmpeg before atomic rename; keep retry count low).
- Pronunciation spot checks (ASR text + targeted listens if available): "Chessie", "Checkmate", "castling", "en passant", "rook/knight/pawn/bishop/queen/king", "diagonal", "Puzzle 47!", "Escape 3 of 5", "You have 471 stars!", "Hi! I'm Chessie. Let's play!". Confirm voice identity per clip directory/hash matches chosen ElevenLabs voice and no mixed takes; document chosen voice ID (ID only, no key).

## 6. Release gate & evidence

- **Gate (all required before merge/push):** 69+ new unit tests green; 157 puzzles valid; inventory 100% coverage, 0 missing/0 orphan; all clips decode, loudness/clipping/silence clean, ASR pass or documented regeneration; no INTERNET in merged manifests; key absent from tree/history/APK/evidence; emulator flows pass incl. offline, voice/sound toggles mid-playback, missing+corrupt fallback, rapid taps, background stop; no crash/ANR; APK ≤ budget (target +≤8 MB); existing flows/screens unchanged.
- **Evidence dir:** `chessie/sprints/sprint-12-voice/evidence/` with `README.md` (device, APK sha256, commands, key-handling note), `gradle-test.log`, `inventory-check.{json,txt}`, `clip-probe.tsv`, `loudness.tsv`, `asr.tsv`, `manifest-permissions.txt`, `apk-size.txt`, QA screenshots/XML, `logcat-*.txt`, then `qa-report.md` verdict.
- **Open risks to watch:** MP3 compression/asset openFd behavior, first-clip latency, lesson composite coverage, queue semantics for `flush=false`, audio-focus/ducking, and star-range max mismatch between catalog and `ProgressStore`.

## 7. Current-code defects to fix in the sprint

1. `voiceEnabled`/`soundEnabled` are plain vars; turning voice off mid-utterance does not stop playback (both TTS and future clips), and `SideEffect` assignments run after composition without any stop hook.
2. `speak()` returns silently while `!ttsReady` only by overwriting `pendingSpeech`; clip playback must be available immediately without waiting for TTS warm-up, while TTS is warmed in parallel for fallback only.
3. `shutdown()` is only called from Compose `onDispose`; add lifecycle ON_STOP stop and guard every callback (`closed`) so a released player can never start or re-trigger fallback.
4. `flush=false` currently maps to `QUEUE_ADD`; with clips there is no built-in queue, so the queue/replace policy must be explicit and unit-tested.
5. `PieceIntro` speaks `"${lesson.title}. ${lesson.spoken}"`; catalog generation must hash that exact joined string (plus Pack titles, locked-world messages, and review `reviewLine.spoken` values), not just lesson bodies.
6. All current `speak()` call sites (21 call lines across 8 files) and all dynamic strings need an automated coverage assertion so copy edits fail the test rather than silently dropping to TTS.

## 8. Suggested verification order (fast feedback)

1. Land pure `SpeechCatalog`/`ClipPath` + inventory JSON, run JVM tests before generating audio; confirm counts and exact strings.
2. Generate clips (dev-time key in env only), run ffprobe/decode/ASR/loudness scripts; regenerate failures; commit assets + inventory only.
3. Implement `MediaPlayer` layer + state machine + fallbacks; unit tests for policy; debug build logcat proof on emulator.
4. Full emulator matrix (offline, toggles, corrupt/missing, rapid taps, lifecycle) and release build; record size/manifest/key checks; write `qa-report.md` and only then merge/push.
