# Sprint 12 UX — Chessie's Voice (Bundled Jade)

**Trigger:** Chessie speaks through device TTS, which sounds robotic and differs by device/OEM.
**Goal:** one consistent, warm prerecorded voice for every spoken line, fully offline, with the same copy, replay and toggle behavior — no new UI, no voice picker, no failure states.

## 1. Persona & direction
- Cast Chessie as a **friendly big-cousin / young coach (20s–30s)** beside one 6-year-old: warm, lightly smiling, curious, unhurried, never performing at them.
- **Clear > cute.** Mid pitch, crisp consonants, moderate volume. Avoid baby voice, whisper, game-show hype, sing-song endings, sarcasm, urgency. Never sound disappointed on a miss or "relieved" on a solve.
- **One register per intent, variation from phrasing not volume:** instruction calm/purposeful; hint slower, curious, one clue then stop; miss matter-of-fact gentle; praise brief smile/falling finish; review proud, explanatory, picture-book pace.
- **Pacing:** ~120–145 wpm instructions, ~110–125 wpm hints, ~130–150 wpm praise; leave a beat at `!`/`.` so the child can react. Target 2–4 s instructions/hints, 2–3 s praise; regular cap **6 s**, intro lessons **≤9 s**.
- Same speaker, model and settings on every line; no mid-sentence voice changes, no spliced lines.

## 2. Voice choice, evidence & swap rule
- **Chosen (provisional): Jade (`g7LVvkPWALzPxOQbF6OE`).** Audition proxy on one hero sentence ("Checkmate! You got three stars! Yay!"): Jade 2.28 s / RMS .096 / peak .727; Darian 2.51 s / RMS .093 / peak .640; Akshara 2.41 s / RMS .145 / peak .834. Jade had the tightest take (least dead air), controlled peak/moderate level, best assumed fit to neutral US-English matching `Locale.US` and a 6-year-old's chess vocabulary.
- **Proxy limits:** durations/levels/persona fit are **not listening evidence**. Nobody has heard Jade here; warmth, accent and "Chessie" pronunciation remain unverified and are PM-accepted as a deferred post-ship parent check.
- **Evidence committed:** `evidence/audition/` — 3 voices (Jade, Darian, Akshara) × 3 hero lines (~9 clips, <400 KB, voice IDs only, no key) + `audition-report.tsv` (duration, LUFS, true peak, ASR transcript) + `voice-config.json`.
- **Swap rule to Darian (`gOupLcAkjEnguROwi4oS`):** before bulk generation, any chess-term/hero ASR error, "Chessie" not transcribed/pronounced CHESS-ee, duration outside 2–4 s instruction / 2–3 s praise (intro ≤9 s), or hard-to-fix artifact → switch config to Darian, wipe `assets/voice/` + inventory and regenerate. Voice ID is config, not code; post-ship human check may trigger the same swap.

## 3. Model & settings
- `model_id: eleven_multilingual_v2` (build-time rendering; v2 prosody beats streaming models).
- `voice_settings`: `stability: 0.50`, `similarity_boost: 0.80`, `style: 0.0`, `use_speaker_boost: true`, `speed: 0.94` on every clip. If the API rejects `speed`, omit it and regenerate at text pacing — never pitch-shift or vary settings per line.
- Source request `mp3_44100_128`; ffmpeg normalize `loudnorm=I=-16:TP=-1.5:LRA=7`; encode mono 44.1 kHz MP3 64 kbps CBR into flat `assets/voice/<sha256>.mp3` (not `res/raw`).

## 4. Pronunciation & number-word rules
- Separate visible text from spoken script everywhere; never send emoji (`👀`, `🔊`, `🔁`), glyphs (`▶`, `◀`) or raw digits to synthesis.
- Numbers as words in all scripts: "You got **three** stars!", "**one** star", "**two** days in a row!", "Puzzle **four**!", "You have **twelve** stars!". Keep singular/plural grammar.
- Chess terms: `checkmate`, `diagonal`/`diagonally` (dye-AG-uh-nul), `pawn`, `knight` (nite), `bishop`, `rook`, `queen`, `king`, `escape` (ess-CAPE, not ex-cape), `checker`; "mate" must not sound like "mat"; "L" = "ell".
- **Chessie = CHESS-ee**, never "chess-ee-ay". Test first; only if it fails use a per-clip pronunciation/respell ("Chess-ee") in the generator, never a site-wide hack. Avoid new homographs; verify "in an L" says "an ell" or rewrite copy.

## 5. Copy fixes (landed before inventory freeze)
- **`PieceIntro`:** speak **`lesson.spoken` only** (drop `"${lesson.title}. "` prefix); fixes "Pawns march forward. Pawns march forward one square…" and "Checkmate! Checkmate!…".
- **Celebration / `PRAISES`:** visible text unchanged; `PRAISES[0] = Praise("Yay!", "Yay! Super job!")`. Spoken line `"$title You got ${word(stars)} ${starWord}! $spokenPraise"` using one/two/three star(s) → 4 titles × 3 stars × 3 praises = 36 combos. No "You did it! … Yay! You did it!" repetition.
- **Stars:** `SpeechLines.starCount(n)` → `"You have zero stars!"`, `"You have one star!"`, number words 2–99 with singular/plural, fixed `"You have so many stars!"` for ≥100; fixes `1 stars`. `HomeScreen` calls this helper, never builds `"You have N stars!"`.
- **Puzzle / escape:** `SpeechLines.puzzleNumber(globalIndex+1)` → `"Puzzle one!"`..`"Puzzle fifty!"`; `SpeechLines.escape(checkSolved)` → `"Escape zero of five safe kings first!"`..`"Escape five of five safe kings first!"`.
- Everything else (puzzle instruction/hint/explanation, `ReviewLogic.spoken`, greetings, static lines, pack titles, review "No way out!") verbatim from current sources; no other rewrite. Inventory exported from `SpeechCatalog`/`SpeechLines`; zero adjacent repeated phrases; no emoji, digits or unexpanded forms in any script.

## 6. Audio UX requirements
- **Output:** `AudioAttributes` `USAGE_MEDIA` / `CONTENT_TYPE_SPEECH` on `STREAM_MUSIC` (same media volume as tones), separate from notification/system volume; stop on ON_PAUSE/background and `onCleared`. No audio-focus request v1; never crash on focus loss/ducking.
- **One speech channel, latest wins:** `flush=true` stops current clip, drops queue/pending and starts the new line; `flush=false` appends to one pending slot (newest replaces, depth ≤1) — used for "Finish the one before!" after "Puzzle N!". Stale callbacks ignored by identity + generation token.
- **Immediate flush / no overlap / no backlog:** rapid taps restart/coalesce once, never stack or leave stale lines; rapid speaker taps replay the same line from 0.0 s.
- **Replay:** existing speaker buttons (instruction, celebration, review, intro, daily) replay their exact full line from the start; keep ≥48 dp targets and test tags; optional speaker pulse is not a gate item and never blocks taps.
- **Voice toggle:** `voiceEnabled=false` silences within **≤100 ms**, clears pending/queue/TTS, and does not replay when re-enabled. `soundEnabled=false` silences tones only; speech keeps playing. Toggles are independent; voice-off never falls back to TTS.
- **Stop on navigation/background:** Back/Next/Home/screen change (`stopSpeech()` hook) stops speech immediately; no instruction carries into a new screen; ON_STOP stops audio.
- **Latency targets:** tap-to-sound p50 ≤80 ms / p95 ≤150 ms; auto-speak after screen/overlay paint ≤300 ms; first instruction never waits on TTS engine init (TTS lazily created on first fallback only).
- **Tones vs speech:** tones stay on existing `ToneGenerator(STREAM_MUSIC, 65)`; do not merge tones into clips. SFX ducking/suppression is optional, not a merge gate.

## 7. Fallback contract
- Normal reachable flows → **0 TTS fallbacks**, **0 network**; all child-facing lines are bundled.
- Missing asset / `openFd` failure / `MediaPlayer` error → release player, mark hash bad in memory (no retry loop), make **one** lazy Android TTS attempt for the whole utterance (Locale.US, rate 0.94, pitch 1.05; one pending slot if cold). Never per-word splicing, never network.
- If TTS is unavailable/init fails, stay silent — visual twin and UI remain usable; never show error/failure UI. Unknown future copy falls back the same single-attempt way; drift tests fail CI before that in a shipped build; debug-only logging of missing key.

## 8. Accessibility & offline
- Voice is the primary instruction channel for pre-readers; visuals remain complete with voice and sound off (complete a puzzle via visuals only). TalkBack must not double-narrate the same line; existing content descriptions/live regions remain.
- No reading required; all Sprint 11 targets (≥48 dp), contrast, font 2.0, reduced-motion and high-contrast behavior preserved unchanged.
- Airplane-mode full flows (Home, all puzzle kinds, hint/miss/almost, intros, celebration/review, Daily, Settings sample "Hi! I'm Chessie. Let's play!") work offline with no `INTERNET` permission; `PRIVACY.md`/offline copy state "bundled recorded voice; device TTS fallback only".

## 9. Acceptance & listening rubric
**Objective checks QA can run (gate):**
1. Inventory: 100% reachable keys/clips, 0 missing/0 orphan; no emoji, digits, unexpanded numbers or adjacent duplicate phrases; stars 0/1/2/47/99/100/471, Puzzle 1/50, Escape 0/5 resolve as specified.
2. Per clip: `ffprobe` MP3 44.1 kHz mono ~64 kbps, 0.2–15 s (intros ≤9 s); `ffmpeg -xerror` decode passes; −16 ±1 LUFS, true peak ≤ −1 dBFS, no clipping; leading silence ≤250 ms, trailing ≤800 ms, internal gaps ≤600 ms.
3. Local ASR proxy on every clip: normalized transcript matches script word-for-word (or WER threshold), especially Chessie, knight, escape, diagonal, checker, rook, checkmate; mismatches inspected/regenerated before merge.
4. Emulator stress: 10 cycles instruction→hint→miss→almost→solve→celebration→review→Again→Back→Next with rapid taps — zero clipped syllables, overlaps, stale lines or backlog; voice-off mid-sentence ≤100 ms; sound-off leaves voice; background/back stops audio; tones intact.
5. Offline/consistency: airplane-mode matrix on device; zero fallback in normal paths via debug logcat; fault injection (deleted hash, truncated MP3) = exactly one TTS attempt, no crash; same speaker every surface; `unzip -lv` shows every MP3 Stored.
6. Latency: measured tap→sound p50/p95 and auto-speak ≤ targets; first instruction never waits on TTS init.
7. Settings sample `Hear Chessie` plays the Jade line; wording/label remains parent-appropriate; no dead speaker when voice is off (existing Sprint 11 behavior preserved).

**Deferred human listening (not a merge gate; PM-accepted risk):**
- Post-ship parent/child check: warmth/clarity/child-pace rating, independent replay discovery, pronunciation echo test; if "Chessie" or warmth fails, invoke Darian swap and regenerate.
- Do not record or claim a human listening pass in sprint evidence; record audition proxy metrics and the deferred check explicitly.
