# UX / Voice Direction — Chessie × ElevenLabs

**Position:** Ship **one** warm, playful, mid-register voice — **Jade** (pending the audition below) — as **pre-rendered offline clips** for 100% of reachable spoken lines, with Android TTS as a guarded fallback only. No runtime network, no second voice in normal play.

## 1. Persona & direction
- Cast Chessie as a **friendly big-cousin / young coach (20s–30s)** sitting beside one 6-year-old: warm, lightly smiling, curious, unhurried, never performing at them.
- **Clear > cute.** Mid pitch, crisp consonants, moderate volume. Avoid baby voice, breathy whisper, game-show hype, sing-song endings, sarcasm, urgency. Never sound disappointed on a miss or "relieved" on a solve.
- **One emotional register per intent, variation from phrasing not volume:** instruction = calm and purposeful; hint = slower, curious, one clue then stop; miss = matter-of-fact gentle; praise = brief smile and falling finish; review = proud, explanatory, like reading a picture book.
- **Pacing:** ~120–145 wpm instructions, ~110–125 wpm hints, ~130–150 wpm praise. Leave a beat at `!`/`.` so a child can react. Target **2–4 s** for instructions/hints, **2–3 s** praise, hard cap **6 s** (intro lessons may reach 8–9 s).
- **Chess terms:** `checkmate`, `diagonal`/`diagonally` (dye-AG-uh-nul), `pawn`, `knight` (nite, silent k), `bishop`, `rook`, `queen`, `king`, `escape` (ess-CAPE, not ex-cape), `checker`. Two-syllable **Chessie = CHESS-ee** (never "chess-ee-ay"). "L" = "ell"; "mate" must not sound like "mat".

## 2. Voice pick (evidence and what would change it)
Audition clips inspected (same sentence "Checkmate! You got three stars! Yay!"): Jade 2.28 s / RMS .096 / peak .727; Darian 2.51 s / RMS .093 / peak .640; Akshara 2.41 s / RMS .145 / peak .834 (16 kHz mono PCM; MP3 ~131 kbps mono 44.1 kHz).

- **Preferred: Jade (g7LVvkPWALzPxOQbF6OE).** Rationale: tightest clip for identical text (best pace/no dead air), controlled peak and moderate level (likely warm, not over-projected), and best assumed fit to a neutral US-English playmate voice matching the app's `Locale.US` baseline and a 6-year-old's chess vocabulary. This is a **hypothesis from durations/levels + persona**, not a listening result — it must pass §7.
- **Darian (gOupLcAkjEnguROwi4oS):** slowest and ~170–200 ms trailing silence; keep as alternate if panel hears a calmer "storyteller uncle" and rates clarity/warmth higher.
- **Akshara (aIJPH7rAblwzFztVmhbK):** hotter peak/level and likely different accent color; only wins if she articulates the chess terms best and children prefer her. Must be loudness-normalized either way.
- **Evidence that would change my pick:** blind parent panel <4/5 warmth/clarity or <0.5 over baseline; any child confusion on `checkmate/knight/diagonal/escape`; Jade sounding syrupy, rushed, or "TV presenter" on misses/hints; >30% of kids preferring another voice; ASR dropping words. Do not rely on the inaccessible Eshan ID.

## 3. Model & settings
- **Model: `eleven_multilingual_v2`** for pre-rendering. Clips are generated at build time, so streaming latency of `turbo_v2_5`/`flash_v2_5` buys nothing; take v2's better prosody and stability. (Use turbo/flash only if a parent-side "preview" ever synthesizes live — it must not.)
- **Starting `voice_settings`:** `stability` **0.45–0.55** (consistent, still expressive; <0.3 gets erratic/overacted, >0.75 goes flat), `similarity_boost` **0.75–0.85**, `style` **0–0.15** (do not chase exaggeration), `use_speaker_boost: true`, `speed` **0.92–0.96** for instruction/hint/review, **0.96–1.00** for praise. Keep stability/similarity identical across all clips; vary pace only by intent, never per line. Check which fields the current API/model actually honors; if `speed` is unsupported, regenerate at text pacing rather than pitch-shifting.
- Generate 128 kbps mono, then transcode to **32–48 kbps mono Opus** (or AAC-LC) in `res/raw`; normalize integrated loudness (~−16 LUFS mono, true peak ≤ −1 dBFS) across every clip.

## 4. One voice vs selector
- **Ship one voice.** A selector multiplies rendering + listening QA by N, risks mid-session voice swaps, and a 6-year-old does not need a settings wheel. Parent gate (`ParentGate` 2 s hold) could host it later.
- **Bundle cost:** ~150 fixed clips × ~2 s × ~10–14 KB Opus ≈ **1.5–2.5 MB per voice**. Three voices ≈ 5–7 MB — tolerable but **not worth it for v1** unless panel data shows a real split; revisit only with per-voice full-rubric sign-off and "Automatic" default.

## 5. Spoken text, normalization & spelling
- Separate **visible text** from **spoken script** everywhere (already done for `ReviewLine`); never send emoji (`👀`, `🔊`, `🔁`), button glyphs (`▶`, `◀`), or raw digits to synthesis.
- Write numbers as words in clip scripts: "You got **three** stars!", "**one** star", "**two** days in a row!", "Puzzle **four**!", "You have **twelve** stars!". Keep singular/plural grammar.
- Pronunciation overrides: test "Chessie" first; only if it fails, use a pronunciation dictionary/IPA or respell "Chess-ee" for that clip, never site-wide phonetic hacks. Verify "in an L" says "an ell" (or rewrite to "in an L shape"); "read/row/live" are safe here but avoid new homographs.
- **Fix duplicate-word scripts before rendering** (currently audible bugs):
  - `PieceIntro.kt`: intro speaks `"${lesson.title}. ${lesson.spoken}"` while `lesson.spoken` repeats the title ("Pawns march forward. Pawns march forward one square…", and `mate1` says "Checkmate! Checkmate! …"). Speak a single composed script (title only when `spoken` does not already contain it), or drop the prefix.
  - `Celebration.kt` + `PRAISES`: default title "You did it!" + praise "Yay! You did it!" repeats the phrase. Rewrite spoken praise to complement the title ("Yay! High five!", "Wow! Look at you go!", "Super job!"); keep visible text ≤ 2–3 words.
- Keep copy ≤ 8 words/sentence rule; trim only where crowded: "Your king is in check! Move away, block the checker, or take it." → split into two clips/sentences or leave to intro lesson; "Almost! The king got away. Look for a check." is fine (9 short words).

## 6. Pre-rendered clips + TTS fallback contract
- **Offline non-negotiable:** no runtime ElevenLabs calls, no new `INTERNET` permission. ElevenLabs is a build-time asset pipeline; ship a manifest `lineKey → spokenScript → clipAsset → durationMs`.
- **Bounded dynamic lines are pre-rendered as whole sentences**, not spliced: stars 1–3 × four titles × 3 praises; `Puzzle N!` for actual pack max; `You have N stars!` for 0–99 then "You have so many stars!"; streak days 2–30 then generic; piece names in capture/maze (6 variants). Whole-sentence clips keep prosody and one speaker.
- **Every reachable key must have a clip** — add a unit/asset test that enumerates `ChessieAudio` call sites and manifest keys; missing key fails CI.
- **If a clip is missing at runtime:** try a single fallback slot, not per-word splicing. Prefer Android TTS with matching rate/pitch and normalized gain, only if a tuned system voice exists; otherwise stay silent (visual twin remains). Log missing key in debug only. Never queue TTS behind/inside a clip sentence, never let fallback play in a path QA marked "covered".
- **Voice-off:** stop immediately (≤100 ms), clear pending; toggling back on does not replay stale speech.

## 7. Audio UX requirements
- **Output:** `AudioAttributes` `USAGE_MEDIA` / `CONTENT_TYPE_SPEECH` on `STREAM_MUSIC` (same media volume as existing tones); separate from notification/system volume; stop on `ON_PAUSE`/background/`onCleared`.
- **One speech channel, latest wins:** `flush = true` stops current clip instantly and drops queued lines; generation token ignores stale completion; at most one pending request (fix `ChessieAudio.pendingSpeech` single-slot drop). `flush = false` only for deliberate chains like "Again" → review line.
- **Navigation:** Back/Next/Home/screen change stops speech immediately; never carry an old instruction into a new screen.
- **Effects vs speech:** no tone over a syllable. Suppress/duck move/capture/retry beeps while a clip speaks; play `star()` before praise only if it finishes first, else after the clip (currently `star()` + flush celebration overlap). Effects and voice toggle independently.
- **Replay:** speaker buttons (`instruction`, celebration, review, intro, daily) restart their exact line from 0.0 s; repeated taps restart/merge once, never stack. Keep ≥48 dp targets and existing test tags. Optional speaking pulse on the speaker, never block buttons.
- **Latency targets (low-end device):** tap-to-sound **p50 ≤ 80 ms, p95 ≤ 150 ms**; auto-speak after screen/overlay paint **≤ 300 ms**; first instruction never waits on engine init (pre-open/short-clip player). Fallback TTS may be slower but UI never waits for audio.
- **Loudness:** all clips within ±1.5 LU of target; no hint louder than celebration; verify on phone speaker, headphones and Bluetooth.

## 8. Listening & acceptance rubric (QA-verifiable)
1. **Coverage/transcript (automated + human):** 100% reachable lines mapped; ASR/human transcript matches script word-for-word for all clips, including all 10 chess terms; zero emoji/digits/unexpanded forms; zero duplicated words (intro, celebration).
2. **Pronunciation:** 3/3 adult listeners agree on "Chessie", knight, escape, diagonal, checker, rook; 2 children echo instructions correctly on first listen (≥9/10 prompts each).
3. **Panel (supervised, no recordings):** ≥5 parent–child pairs ages 5–7, baseline system TTS vs candidate alternating. Parent naturalness/warmth mean **≥4/5 and ≥0.5 above baseline**; ≥4/5 children pick a 4–5 smiley for "liked listening" and independently find replay. Investigate any "angry, rushed, babyish, creepy".
4. **Collision/cut-off stress:** 10 cycles of instruction → hint → miss → almost → solve → celebration → review → Again → Back → Next, rapid repeat taps. Zero clipped first/last syllables, overlapping voice/SFX, stale lines, or backlog. Voice-off mid-sentence silences ≤100 ms.
5. **Latency & visual parity:** measured tap→sound and auto-speak p95 within §7; complete a puzzle with voice+SFX off via visuals only; TalkBack does not double-narrate the same line.
6. **Offline/consistency:** airplane mode full pack + daily + intro + review; no network permission; same speaker on every surface; zero fallback-TTS occurrences in covered paths across two devices.
