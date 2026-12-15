# Sprint 12 — Plan ("A Real Voice for Chessie")

**Goal:** replace Chessie's robotic system TextToSpeech primary voice with one warm, gentle, prerecorded ElevenLabs **Jade** voice bundled as offline clips, keeping the app fully offline with no `INTERNET` permission and TTS only as a fault-injection fallback.

## Background / problem statement
Today every spoken line (`ChessieAudio.speak`) goes through device TTS, so quality, pronunciation and pace vary by device/OEM — users report it sounds robotic. Chessie promises offline, no ads, no accounts, no `INTERNET` permission (`docs/PRIVACY.md`, store listing). After a 5-agent debate (`debate/consensus.md`) the team rejected runtime cloud TTS (network permission, key exposure, child text to a third party, latency/cost) and chose bundled pre-rendered clips with TTS fallback only.

## Scope
**MUST**
- Bundle all child-facing spoken lines as hash-named MP3s in `app/src/main/assets/voice/` (`<lowercase sha256 of exact UTF-8 text>.mp3`), generated offline by committed `tools/generate_voice.py` with explicit `--generate`; API key from env only.
- One voice: **Jade** (`g7LVvkPWALzPxOQbF6OE`), `eleven_multilingual_v2`, `stability 0.50 / similarity_boost 0.80 / style 0 / use_speaker_boost true / speed 0.94` (omit `speed` if rejected). Commit 9-clip Jade/Darian/Akshara audition evidence + metrics + `voice-config.json`; Darian swap rule on proxy failure.
- Pipeline: request `mp3_44100_128`, ffmpeg `loudnorm=I=-16:TP=-1.5:LRA=7` to mono 44.1 kHz MP3 64 kbps CBR; verify decode/LUFS/peak/silence; `noCompress += "mp3"` with `unzip -lv` Stored proof.
- `MediaPlayer` playback in `ChessieAudio` (unchanged call-site API): main-thread single player, `assets.openFd` + `prepareAsync()`, `USAGE_MEDIA`/`CONTENT_TYPE_SPEECH`, identity + generation-token staleness guards; existing `ToneGenerator` tones unchanged.
- Queue/lifecycle hardening: `flush=true` replaces playing+pending; `flush=false` appends to depth-≤1 queue; `voiceEnabled=false` stops ≤100 ms and never replays; `soundEnabled` gates tones only; `stopSpeech()` on Back/screen change/ON_STOP; idempotent `shutdown()`; no overlap/stale lines; stale callbacks ignored.
- Bounded dynamic policy: stars `0..99` exact number words + fixed `"You have so many stars!"` ≥100 via `SpeechLines.starCount` (fix `1 stars`); `Puzzle one!..Puzzle fifty!`; `Escape zero of five…`..`Escape five of five…`; celebration 4 titles × 3 stars × 3 praises.
- Fix audible copy bugs **before** inventory freeze: `PieceIntro` speaks `lesson.spoken` only; `PRAISES[0].spoken = "Yay! Super job!"`; numbers written as words across scripts.
- Single source of truth: `SpeechCatalog`/`SpeechLines` exports `tools/voice_inventory.json`; `VoiceInventoryTest` / `--verify` fail on call-site, inventory, asset, or dynamic-range drift.
- Privacy/docs: update `docs/PRIVACY.md`, README and offline copy to "bundled recorded voice; device TTS fallback only"; merged manifest has **no `android.permission.INTERNET`**; no key in repo/history/APK/evidence.
- Tests/QA/version: 69 existing tests + 157 puzzle validations green; add `ClipPathTest`, `SpeechCatalogTest`, `VoiceInventoryTest`, `SpeechQueueTest`; debug APK installed; full airplane-mode matrix passes; version **`versionName 1.1.0` / `versionCode 2`**.

**SHOULD**
- Generator default dry-run prints clip count/characters/estimated bytes; idempotent skip of existing clips; atomic `.part` writes; 429/5xx retry with backoff; fail fast 401/403/422.
- `--verify`/QA scripts: inventory 0 missing/0 orphan; per-clip ffprobe/decode/LUFS/peak/silence; local ASR transcript check; duplicate adjacent-phrase scan.
- `Hear Chessie` Settings sample plays Jade; Sprint 11 accepted UX fixes and test tags preserved.
- Latency targets: tap-to-sound p50 ≤80 ms / p95 ≤150 ms, auto-speak ≤300 ms after paint (first instruction never waits on TTS init).
- Commit evidence bundle under `sprints/sprint-12-voice/evidence/` (audition, inventory, probe, loudness, ASR, permissions, size, logcat, QA report).

**WON'T**
- No runtime/cloud TTS, server/proxy, API key in app, network library, or `INTERNET` permission. No new neural engine/SDK, SoundPool/ExoPlayer/Robolectric/new deps.
- No parent-selectable voice set, alternate voices in-app, previews, or kid voice controls (one voice only; future parent-only idea). No SFX ducking/suppression, speaker pulse, tone changes, new puzzles/gameplay, copy rewrite beyond listed fixes, or Sprint 11 redesign.
- No claim of human listening approval; human check deferred post-ship (PM-accepted).

## User stories
- **Child playing:** Chessie speaks one warm, clear voice that doesn't change or turn robotic across instruction, hint, praise and review; replay repeats the same line.
- **Child on Home/Pack/Daily/intro/Settings:** spoken star count, puzzle number, lesson and greetings use the same recorded voice with correct words ("one star", "Puzzle four!").
- **Parent:** app works fully offline in airplane mode with no network permission/key; Settings sample demonstrates the new voice; privacy policy accurately describes bundled audio and TTS fallback.
- **QA/Developer:** inventory exact and drift-tested; missing/corrupt clip falls back once to TTS, silent if TTS unavailable, never crashes.

## Priorities
- **P0:** bundled coverage of 100% reachable lines; copy fixes before generation; `MediaPlayer` queue/lifecycle correctness (flush, voice-off ≤100 ms, background stop, no overlap/backlog); no runtime network/INTERNET/key; no Sprint 11 regression; tests + APK green.
- **P1:** pipeline proxy checks (LUFS/peak/silence/decode/ASR) + audition evidence; bounded stars 0..99+fixed; Settings sample; budget (≤6 MB target, 8 MB cap); airplane-mode matrix + fault injection; privacy/version update.
- **P2 (optional, not gate):** SFX ducking/suppression, speaker pulse, extra latency tuning, post-ship parent listening check.

## Dynamic & copy policy
- Exact spoken text is the hash key; display text, emoji/glyphs/digits never reach synthesis.
- Pre-render whole sentences (no word splicing): fixed copy, 9 lesson `spoken` bodies, all 157 `ReviewLogic` spoken lines (incl. composite explanations), pack titles, lock/escape messages, praise/celebration combos, `Puzzle 1..50`, `Escape 0..5`, `You have 0..99 stars!`.
- `>=100` stars always say fixed `"You have so many stars!"`; unknown/future copy falls back to one TTS attempt, never network.
- Inventory exported from `SpeechCatalog`/`SpeechLines`; generation and tests fail on any drift.

## Format, size & security constraints
- MP3 mono 44.1 kHz ~64 kbps, −16 ±1 LUFS, true peak ≤ −1 dBTP/−1 dBFS; stored uncompressed.
- Voice assets: target ≤6 MB, **hard cap 8 MB**; debug APK baseline ~9.3–9.5 MB, total **≤20 MB**. If dry-run exceeds cap, lower bitrate (48/32 kbps) before cutting reachable coverage.
- Key read only from `ELEVENLABS_API_KEY` env; never argv/file/log/error/evidence; redact headers; `.context/`, `*.key`, `.env` gitignored; scan tree, git history, APK strings/entries.

## Definition of Done / success metrics / release gate
- 100% reachable lines resolve to bundled clips; inventory 0 gaps/0 orphans; normal flows **0 TTS fallback** log lines (fault injection = 1 attempt).
- All clips decode; LUFS/peak/silence in bounds; ASR/duplicate checks pass; Jade audition evidence + swap rule recorded; no claim of human listening pass.
- 69+ new unit tests and 157 puzzle validations green; debug APK installs; airplane-mode matrix passes (Home, all kinds, hint/miss/almost, intros, celebration/review, Daily, Settings) incl. voice/sound toggles, rapid taps, corrupt/missing clips, background/process death.
- Manifest has no `INTERNET`/new permissions; no key in tree/history/APK/evidence; assets ≤8 MB, APK ≤20 MB; version 1.1.0 (code 2); `PRIVACY.md`/offline text updated; evidence committed; Sprint 11 work preserved.
- **Release / merge gate:** zero open P0, zero key/offline/INTERNET violation, zero normal-flow fallback, size/tests/QA/evidence pass; PM records deferred human listening as accepted risk. No merge while any P0 or key/offline/fallback violation is open.

## Risks
- **Voice quality unverified:** no human listener; Jade may fail warmth/clarity or "Chessie"; mitigate with audition proxy metrics, ASR term checks, cheap Darian swap (config + regenerate).
- **Budget overrun:** ~330 clips could approach cap; dry-run first, 64→48 kbps before any coverage cut; hash dedupe; stars bounded.
- **Packaging/decoder:** AAPT compressing MP3 breaks `openFd` and silently falls back to TTS for every clip; enforce `noCompress` + Stored check + emulator playback proof.
- **Silent TTS regression:** inventory drift or copy edit routes normal lines to TTS; drift tests, call-site audit, zero-fallback logcat gate.
- **Queue/lifecycle bugs:** stale callbacks, flush races, voice-off not stopping, missing ON_STOP; `SpeechQueue` reducer tests + emulator rapid-tap/toggle/background matrix.
- **Sprint 11 overlap:** uncommitted Sprint 11 work awaits QA; stack voice changes cleanly, preserve screens/tags/fixes, smoke-check its P0 review flow.
- **Secret leakage:** key in logs/args/evidence; env-only + redaction + four-way scans + gitignore.
