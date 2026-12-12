# Sprint 6 — "Sounds & Voices"

**Exit:** a pre-reader who cannot read solves a new puzzle on sound alone; parents find every audio control in 20 seconds.

## 1. Goal and JTBD

**Child:** *"Tell me out loud what to do, so I never need a grown-up to read."*

**Parent:** *"Let me turn down what I want, without hunting or losing stars."*

## 2. Scope

**MUST**
- A distinct cue per action: select, place, capture, token, hint, celebrate, wrong.
- TTS for every goal, hint, praise and count — short, never algebraic.
- **Say it again** button (≥64 dp) on the puzzle screen.
- Parent panel behind "For grown-ups": sounds, voice, reduced motion, speech Calm/Normal, reset; settings survive force-stop.
- One utterance at a time, flushed per screen, silent in background.
- Reduced motion honoured by pulse, wobble, confetti, mascot, intros, map path.
- 137 puzzles have a speakable instruction and hint.

**SHOULD:** "Try it" per row; spoken toggle state; audio ducking; system motion preference.

**WON'T:** music, recorded audio, new puzzles, engine or scoring changes; S7 dailies/streaks/stickers; S8 tactics; S9 parent gate/profiles/tablet/colour; S10 release. No hold gate, child entry, or volume slider.

## 3. Sound that reinforces, never fills

Every cue means one of three things: **picked up**, **something changed**, **learned something**. Nothing else makes noise.

| Moment | Tone | Voice |
|---|---|---|
| Select | blip 45 ms | piece name |
| Move lands | click 50 ms | — |
| Capture or token | chime 80–90 ms | "One of two!" |
| Wrong tap | low soft 90 ms | "Try again" after 2 s quiet |
| Hint | two rising notes | hint sentence |
| Solve | three rising notes | stars + praise |

1. One cue per tap; repeats inside 400 ms collapse.
2. Voice carries meaning only — goal, hint, count, praise; moves stay silent.
3. No loops, music, ambience or entry sound; solve cue ≤600 ms.
4. Flush per context; blips yield to speech; tone first.
5. Wrong is quiet and low; `STREAM_MUSIC` at 65, never overriding mute.
6. Say piece names and colours, never "e2".

## 4. Settings, defaults, persistence

Defaults: **sounds on, voice on, reduced motion off, speech Calm (0.85×)** — slower than Android, accessible from the start; Normal (1.0×) is opt-in.

- Rows ≥64 dp, whole row tappable; changes apply and speak at once.
- TTS unavailable ⇒ the row says so; never flip the setting.
- One source of truth: `ProgressSnapshot`; `settings` JSON gains `speechRate`; keep existing `reducedMotion`; missing keys default.
- **Reset keeps all four** — today it silently re-enables sound and voice; fix both stores and test it.

## 5. Accessibility and reduced motion

- Nothing text-only: every goal has speech, a picture, a repeat control.
- TalkBack: switches expose role, label and state; described or spoken, never both.
- **Reduced motion** (setting or system scale 0): static ring, 150 ms colour flash not wobble, static star burst, frozen mascot and intros, cut transitions. Motion ≤400 ms; nothing above 3 Hz.

## 6. User stories

1. **Hear the goal.** A new puzzle speaks the goal; I replay it.
2. **Know what I touched.** I tap a piece, hear "Knight", it clicks home; a capture chimes a count.
3. **Get help.** The lightbulb speaks the hint while squares glow.
4. **Not be scolded.** A wrong tap gets a soft sound and wobble; a retry only if I stay stuck.
5. **Feel the win.** The solve chimes, then names my stars.
6. **Parent turns it down.** Sounds off or slower speech holds after closing.
7. **Parent keeps the stars.** Settings never touch progress; reset still asks.

## 7. Success metrics

**Child (3–5 kids):** 3/3 start and make a correct first move with text hidden, ≤15 s; 2/3 solve a new easiest puzzle audio-only in ≤60 s, one repeat; 3/3 find the speaker.

**Parent:** 3/3 find the four settings ≤20 s and explain them; toggles survive force-stop; no stars lost.

**System:** one cue per tap over 50 taps; no overlapping speech; silence after `ON_STOP`; no crash without TTS; 137 puzzles speakable, ≤18 words; no loop or confetti under reduced motion; settings survive reset; tests, perft, APK.

## 8. Risks → mitigations

- **Missing or robotic TTS** → visual goal always present; repeat works in text; never flip the setting.
- **Noise fatigue** → cue budget, no music, meaning-only voice, 400 ms de-dupe.
- **Speech blocks play** → flush per context, queue depth 1, stop on back and `ON_STOP`.
- **Phone muted** → respect media volume; visuals carry feedback; never bypass mute.
- **Cheap ToneGenerator** → quiet, short, few; AudioTrack out of scope.

## 9. Definition of Done

All MUSTs shipped; a recorded session shows a pre-reader solving a new puzzle audio-only; settings and defaults survive force-stop and reset; silent in background; reduced motion removes every loop, wobble and confetti; no per-frame sound; 0 S1–S5 regressions; tests, perft, `assembleDebug` green; offline; tagged `sprint-06`; evidence in `sprints/sprint-06/evidence/`.

## 10. Developer handoff

**Audio.** `audio/Cue.kt`: `enum class Cue { SELECT, PLACE, CAPTURE, TOKEN, HINT, CELEBRATE, WRONG }` with pure `toneFor(cue): ToneSpec(tone, durationMs)`. `ChessieAudio` adds `cue`, `repeatLast`, `stopSpeech`, `setSpeechRate`, `voiceAvailable`; old tone methods become wrappers. Rate set at init and on change; stop on `ON_STOP`; `shutdown()` on dispose; `LANG_MISSING_DATA`/`NOT_SUPPORTED` ⇒ unavailable.

**Cues** fire from `PuzzleScreen` via `ChessBoard` callbacks (`onSelect/onPlace/onCapture/onWrong`), keeping the board pure; helpers `pieceSpokenName`, `spokenProgress`; never speak coordinates.

**State.** `ProgressSnapshot(reducedMotion = false, speechRate = 0.85f)`; `setSpeechRate` clamps 0.7–1.0; persist in `settings` JSON; `reset()` keeps all four. `motionEnabled = !reducedMotion && systemAnimatorScale > 0f` via `LocalMotion`.

**UI.** `SettingsScreen` rows tagged `settings-sound/voice/motion/speech`, keeping `reset-confirm`/`reset-cancel`; speak the new state; "Try it" per row.

**Tests.** `CueMapTest` (distinct tone/duration; WRONG ≤120 ms, quiet), `SettingsTest` (defaults, round-trip, missing keys, clamp, reset, migration), `SpeechLineTest` (137 puzzles, ≤18 words, no `[a-h][1-8]`), `MotionTest`; UI: toggle → force-stop → set; sound off keeps wobble and voice; voice off ⇒ no `speak`; reduced motion ⇒ no `Confetti`; TTS absent launches; `ON_STOP` silent; S1–S5 regressions, perft, APK.
