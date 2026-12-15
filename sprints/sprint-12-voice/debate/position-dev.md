# Developer position — Sprint 12 voice

## Stances (explicit)
1. **Bundled pre-rendered clips, never runtime API.** Offline, no INTERNET permission, no runtime
  network call, no key in the repo/APK; ElevenLabs is a dev-time build tool only.
2. **`MediaPlayer` per clip, not `SoundPool`/ExoPlayer.** Multi-second compressed MP3 speech
  streams from assets; `SoundPool` decodes whole PCM clips with length/memory limits and no
  speech queue. No new dependency.
3. **Exact-text clips, TTS fallback on a miss.** Missing/erroring clips fall back to existing
  Android TTS (lazy init), never network and never spliced clips. Bundle finite small sets; cap stars.
4. **One voice: Jade (`g7LVvkPWALzPxOQbF6OE`).** Consistent character, simplest inventory. Voice
  metadata lives in generator config (IDs are not secrets); changing voice requires wiping
  `assets/voice/` and regenerating because names are text hashes.
5. **`mp3_44100_64`, budget ≤ 4.5 MB voice assets / ≤ 14 MB APK** (baseline 9.5 MB). 64 kbps ≈ 8
  kB/s, half of 128 with no loss on a phone speaker; if over budget, shorten the star range or
  lower quality before shipping.

## Generator — `chessie/tools/generate_voice.py` (stdlib + `ffmpeg`/`ffprobe`)
- **Layout:** `app/src/main/assets/voice/<sha256>.mp3`, flat; hash = lowercase hex SHA-256 of
  exact UTF-8 spoken text before display rewrites. Shared pure `ClipPath.forText(text)` in
  app/tests dedupes repeated lines.
- **Inventory:** deterministic, committed `tools/voice_inventory.json` (`[{text, sha256}]`,
  sorted). Sources: `puzzles.json` instruction/hint/explanation; every
  `ReviewLogic.buildReviewLine(puzzle, null).spoken` (all 157, incl. mate/tactic explanations, "No
  way out!", capture/maze piece variants, check line); 9 `PieceIntro` `"title. spoken"` lessons;
  fixed copy (Let's play!, Hmm., both Almost!, Finish the one before!, Tomorrow…, greeting, pack
  titles, locked-world messages, praise); 36 celebration lines (4 titles × 3 star counts × 3
  praises with star/stars); dynamic `Puzzle 1..50!`, `Escape 0..5 of 5 safe kings first!`, `You
  have 0..30 stars!`. Stars 31..471 use TTS fallback (rare).
- **Drift guard:** centralize fixed copy in pure Kotlin `SpeechLines` used by call sites;
  `VoiceInventoryTest` fails if inventory, expected `SpeechLines`/puzzle/dynamic sets, or asset
  files disagree. `--verify` enforces exact match and no stale clips.
- **Modes:** default dry run (missing count/chars/estimated bytes, no network); `--generate`
  spends credits; `--verify` offline. Idempotent skip of existing non-empty clips; write `.part`,
  validate, atomic replace; sorted order.
- **Request:** `POST /v1/text-to-speech/<voice_id>?output_format=mp3_44100_64`, body `{text,
  model_id: "eleven_multilingual_v2", voice_settings: {stability: 0.55, similarity_boost: 0.75,
  speed: 0.92}}`; require `Content-Type: audio/mpeg`. Key read only from `ELEVENLABS_API_KEY` env
  (developer exports manually; never read `.context/tmp` in code, never log/print/commit).
- **Resilience:** 3 attempts on 429/5xx/timeout with exponential 1/2/4 s backoff + jitter, honour
  `Retry-After`; fail fast 401/403/422. Validate every response before replace (`ffmpeg -xerror -f
  null -`, `ffprobe` mp3, duration >0.2 s); reject/delete bad `.part`. Failure exits non-zero,
  keeps good clips, rerun resumes. `--verify` lists missing/corrupt and total bytes.

## Player — extend `ChessieAudio` with unchanged call-site API
- Keep `speak(text, flush = true)`, `move/capture/star/gentleRetry`, `soundEnabled`,
  `voiceEnabled`, `shutdown`; no call-site or `ChessieApp` `remember`/`DisposableEffect` edits.
  Store `applicationContext`.
- **Playback:** main-thread single active `MediaPlayer`; `AudioAttributes`
  `USAGE_MEDIA`/`CONTENT_TYPE_SPEECH`; `assets.openFd(path).use`, `setDataSource(fd, offset,
  length)`, `prepareAsync()`. `OnPrepared` starts only if still current, not closed/voice-off; all
  callbacks check identity. Tones keep existing `ToneGenerator` path unchanged.
- **Queue:** `flush=true` releases current clip, clears queue/pending fallback, stops TTS, starts
  new. `flush=false` appends; completion advances. Extract pure `SpeechQueue` reducer
  (speak/flush, completion, error, stop, disable, shutdown) for JVM tests and stale-callback
  invalidation.
- **Fallback:** `openFd` failure or `MediaPlayer` error releases clip, records bad hash in memory
  (no retry loop), routes text to lazily created `TextToSpeech` (Locale.US, rate 0.94, pitch 1.05;
  one pending slot if not ready). `UtteranceProgressListener.onDone` advances queue; best-effort
  `runCatching`. TTS starts only when needed, so bundled clips avoid TTS init cost.
- **Mute/lifecycle:** custom `voiceEnabled` setter immediately stops clip/queue/pending TTS when
  false; re-enabling does not replay. `shutdown()` idempotent: set `closed`, release player, clear
  queue, stop+shutdown TTS, release `ToneGenerator`; every callback guards `closed` + identity.
  Recomposition keeps the remembered instance; disposal calls shutdown. No audio-focus request v1.
- **Build detail:** MP3 assets must be packaged uncompressed for `openFd` (AAPT normally stores
  `.mp3`; else add `androidResources { noCompress += "mp3" }`). Check with `unzip -lv` or all
  clips silently fall back to TTS.

## Tests and verification
- **Pure JVM (no Android imports, no Robolectric):** `ClipPath` SHA-256/path vectors;
  `SpeechQueue` flush/append/completion/error/stale-player/stop/disable/shutdown cases;
  `VoiceInventoryTest` derives expected texts from `puzzles.json` + `ReviewLogic` + `SpeechLines`
  + dynamic ranges/combos, asserts every hash file exists/non-empty, inventory matches exactly,
  total ≤ 4.5 MB. Existing 69 JVM tests stay green via `./gradlew :app:testDebugUnitTest
  :app:assembleDebug`.
- **Emulator QA (MediaPlayer is not JVM-testable here; Robolectric is not configured and should
  not be added):** human listening pass on every screen (Home, Pack number, intro,
  instruction/hint/Almost, celebration title × stars × praise, Review entry/replay, Daily,
  Settings greeting); rapid taps flush previous line; "Finish the one before!" queues after retry;
  voice toggle mid-sentence silences immediately; sound toggle affects tones only; >30 stars uses
  TTS fallback; offline works; startup latency acceptable; logcat clean of
  MediaPlayer/AssetManager errors.
- **Gate evidence:** test/build logs, `--verify` clip count/bytes, APK size before/after, `aapt
  dump permissions` (no INTERNET), `git grep` no keys/secrets, `unzip -lv` MP3 entries stored.
  Hand evidence to QA before merge; this memo task does not build or commit.
