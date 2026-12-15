# Sprint 12 Voice — Debate Consensus (PM / Chair)

**Verdict:** ship bundled, pre-rendered ElevenLabs **Jade** clips in `assets/voice/<sha256>.mp3` with Android `MediaPlayer`; no runtime cloud, no `INTERNET` permission, no normal-flow TTS. Device TTS is a lazy, single-attempt fallback for missing/corrupt clips or unknown future copy only. No human has listened to Jade here; PM explicitly accepts that risk, replaced by objective proxy evidence plus a one-command swap to Darian.

## Participants & roles
- **PM (Chair):** scope, budgets, privacy promise, merge gate; can't judge audio — required proxy checks.
- **UX / Voice Direction:** persona, voice candidate, pronunciation, copy bugs, audio UX targets.
- **QA / Audio Reliability:** risk audit, inventory hashing, `MediaPlayer` state machine, release evidence.
- **Developer:** generator, player/queue design, tests, budget and packaging feasibility.
- **Red-Team / Devil's Advocate:** exposed three blockers and resolved them into binding decisions.

## Key disagreements & resolutions
1. **Runtime API vs bundled.** PM rejected runtime cloud (network permission, key exposure, child-text flow, latency/cost); UX/QA/Dev chose bundled. **Resolved:** bundled pre-rendered hash-named clips; ElevenLabs is dev-time only.
2. **Star range (Home control).** PM/QA wanted full `0..471`; Dev proposed `0..30` + TTS; UX wanted every reachable line in one voice. `0..471` alone ≈8.3 MB (over cap) and Dev's TTS re-enters bad voice in normal play. **Resolved:** exact `0..99` in number words + fixed `"You have so many stars!"` for ≥100 via `SpeechLines.starCount`; zero star TTS.
3. **Codec.** UX proposed 32–48 kbps mono Opus/AAC in `res/raw`; Dev/QA preferred MP3 assets. **Resolved:** request `mp3_44100_128`, normalize −16 LUFS / TP −1.5 dBTP, encode **64 kbps mono 44.1 kHz MP3** in flat `assets/voice/`; no Opus; `noCompress += "mp3"`.
4. **Copy duplication before hashing.** UX found audible duplicates (`PieceIntro` title + spoken; celebration title + praise); QA/Dev raw hashing would freeze them. **Resolved:** fix copy in `SpeechLines`/`SpeechCatalog` first, export inventory from it, then generate.
5. **Listening gate unavailable.** PM/UX demanded human panel ≥4/5 before bulk generation; nobody can listen. **Resolved:** 9-clip Jade/Darian/Akshara audition proxy evidence committed; choose Jade now; Darian swap rule before bulk; human check deferred to post-ship parent check.
6. **Budget.** Dev's 4.5 MB/14 MB was arbitrary; UX's 1.5–2.5 MB too low at full range. **Resolved:** hard cap **8 MB voice assets** (target ≤6 MB), **APK ≤20 MB**; cut bitrate first, never reachable coverage.

## Binding consensus decisions (developer implements, QA verifies)
1. **One voice:** Jade `g7LVvkPWALzPxOQbF6OE`, `eleven_multilingual_v2`, settings `stability .50 / similarity_boost .80 / style 0 / use_speaker_boost true / speed .94` (omit `speed` if rejected; never pitch-shift); 9-clip audition evidence + metrics; Darian swap if proxy checks fail.
2. **No runtime cloud, no normal-flow TTS:** all child-facing lines are bundled hash-named clips; TTS only for injected missing/corrupt or unknown future copy, one attempt, lazy, best-effort.
3. **Bounded stars:** `0..99` exact number-word clips + fixed `"You have so many stars!"` ≥100 via `SpeechLines.starCount`; fix `1 stars` grammar; no star-count TTS fallback.
4. **Budget:** hard cap 8 MB voice assets (target ≤6 MB), APK ≤20 MB; `VoiceInventoryTest` enforces.
5. **Audio pipeline:** source `mp3_44100_128`; ffmpeg `loudnorm=I=-16:TP=-1.5:LRA=7`; mono 44.1 kHz MP3 64 kbps CBR; verify decode, LUFS −16 ±1, true peak ≤ −1 dBFS, silence limits.
6. **Packaging & player:** `noCompress += "mp3"` with `unzip -lv` **Stored** proof; `assets.openFd` + `prepareAsync()`, main-thread single `MediaPlayer`, `USAGE_MEDIA`/`CONTENT_TYPE_SPEECH`; existing `ToneGenerator` untouched.
7. **Copy fixed before generation:** `PieceIntro` speaks `lesson.spoken` only; `PRAISES[0].spoken = "Yay! Super job!"`; celebration/puzzle/escape/star scripts in number words; inventory exported from `SpeechCatalog`/`SpeechLines`; drift test fails on mismatch.
8. **Queue/lifecycle:** pending depth ≤1 (newest replaces), `flush=true` replaces playing+pending, stale callbacks ignored by identity+token, `voiceEnabled=false` silences ≤100 ms and never replays, `soundEnabled` gates tones only, `stopSpeech()` on ON_STOP/Back, idempotent `shutdown()`.
9. **Tests & evidence:** `ClipPathTest`, `SpeechCatalogTest`, `VoiceInventoryTest`, `SpeechQueueTest` + 69 existing tests + 157 puzzles green; airplane-mode matrix; fault injection; debug logcat zero fallback; **`versionCode 2 / versionName 1.1.0`**; `PRIVACY.md`/offline copy updated.
10. **Secret & scope hygiene:** key only from `ELEVENLABS_API_KEY` env, redacted errors/logs, `.gitignore` hardening (`.context/`, `*.key`, `.env`), tree/history/APK/evidence scans clean; no selector, no runtime network, no SFX rewrite, no new deps; Sprint 11 work preserved.

## Dissent / deferred / rejected
- **Human listening (PM/UX):** not performed; deferred post-ship parent check, risk accepted by PM. Jade provisional until heard; Darian swap is config + regeneration, not code.
- **Full `0..471` star clips (QA/PM):** rejected on budget; `0..99` + fixed ≥100 covers normal play. **`0..30` + TTS (Dev):** rejected (robotic TTS in routine play). **Opus/AAC (UX):** rejected (MP3 safest decoder).
- **SFX ducking/suppression, speaker pulse, extra latency tuning, child-panel testing (UX):** optional/deferred, not gate.
- **Parent voice selector / alternate voices / runtime TTS / tone changes / extra copy rewrite:** out of scope (WON'T).

## Follow-ups handed to build / QA
- Land pure `SpeechCatalog`/`SpeechLines` + inventory JSON and run JVM tests **before** generating audio.
- Generate 9 audition clips first, record metrics/ASR, apply Darian swap rule, then bulk generate with dry-run budget check.
- Enforce MP3 `Stored` packaging and prove real playback (`logcat` + audio track / visible log) on emulator.
- Keep Sprint 11 uncommitted work intact; stack voice changes cleanly and smoke-check its P0 review flow.
- No new permissions, dependencies or network paths; verify merged manifest and APK strings.
- Commit evidence bundle under `sprints/sprint-12-voice/evidence/` with key-handling note (no key values).

## Merge gate
Merge only when: **zero open P0**, **zero key/offline/INTERNET violation**, **zero normal-flow TTS fallback**, inventory 100% (0 missing/0 orphan), tests + 157 puzzles green, clips decode and pass loudness/peak/silence/ASR checks, airplane-mode debug-APK matrix passes (voice-off ≤100 ms, corrupt/missing fault injection, rapid taps, background stop), assets ≤8 MB / APK ≤20 MB, version bumped, PRIVACY/offline copy updated, evidence committed, Sprint 11 accepted work preserved. PM records deferred human-listening risk in the gate.
