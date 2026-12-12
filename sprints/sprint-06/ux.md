# Sprint 6 UX — "Sounds & Voices"

Chessie gets a mouth, a sound kit, and a door marked *For grown-ups*. A pre-reader must be
able to play with ears alone — and the app must still work on a tablet with no voice.

## 1. Five principles

1. **Sound never means anything alone.** Each chime has a visual twin; each spoken line is a
   caption. Muting never makes the app harder.
2. **Seven words, one idea.** "Tap the pawn." No clauses to hold in memory.
3. **Speak when asked.** Once per screen, once per hint; then the child taps 🔊. No
   reminders.
4. **Audio never blocks or hurries.** Taps work mid-sentence; nothing waits for speech.
5. **One mouth, quiet default.** One voice, one SFX at a time; new lines cancel old. No music
   or loops. Sound+voice on by default, silence until first tap, mute in two taps — quiet in
   public, not silent: voice is the reading channel.

## 2. Sound map (generated, no licensed assets)

Replace `ToneGenerator` with **SoundPool + checked-in WAVs** (`res/raw/sfx_*.wav`, 22.05 kHz
mono, <80 KB, from `make_sfx.py`). `STREAM_MUSIC`, `maxStreams = 2`, no loops.

| Action | Sound | ms / peak |
|---|---|---|
| Pick up / deselect | 1046 / 784 Hz tick | 35 / −20 |
| Move lands | woodblock 523 + 1046 Hz | 90 / −14 |
| Capture | 392→262 Hz glide + thump | 140 / −12 |
| Target found | 880 Hz bell, +2 semitones each | 120 / −16 |
| Safe save | 523→784 Hz rise | 180 / −12 |
| Star | C5-E5-G5-C6 arpeggio | 320 / −10 |
| Celebration | C-E-G-C-E flourish | 1100 / −12 |
| Gentle retry | 330→262 Hz soft fall, no buzz | 220 / −18 |
| Hint | 1319 Hz sparkle | 100 / −22 |

Drop repeats inside 50 ms; nothing over 1.5 s except celebration; no SFX under a sentence.

## 3. Voice map

`TextToSpeech`, default locale → US fallback, pitch **1.05**, rate `Slow 0.80` /
`Normal 1.00`, no SSML. Every line ≤ 8 words.

| Moment | Spoken |
|---|---|
| Map entry | "Tap an island, or tap Play." |
| Maze entry | "Move the pawn to the star. Tap the pawn, then a dot." |
| Capture entry | "Tap every piece the pawn can take!" |
| Check entry | "Check! Find a safe move for your king." |
| Mate entry | "Checkmate in one! Trap the black king." |
| Wrong tap 1 | "Hmm. Try another square." |
| Wrong tap 2 | "Look here. This piece can move." |
| Almost | "Almost! The king got away. Try a check." |
| Hint 1 (mate) | "This piece can give check." |
| Hint 2 | "Move it here." |
| Hint 3 | "This move is checkmate!" |
| Hint (maze, capture) | "Try this one." |
| 1 / 2 / 3 stars | "One star! You finished it!" / "Two stars! Great thinking!" / "Three stars! All by yourself!" |
| Check solved | "Safe king! Well played." |
| Mate solved | "Checkmate! The king has nowhere to go." |
| Settings open | "Grown-ups. Sound on, voice on." |

**Flush vs queue.** FLUSH cancels what plays: entry, hints, errors, solve, celebration.
QUEUE_ADD only for a one-line progress remark, never while speaking. Keep one pending line at
most — a backlog is worse than silence. `stopSpeech()` on navigation.

**TTS unavailable** (init fail, missing language): `voiceAvailable = false`, stop retrying,
hide every 🔊, keep text and captions, show "Voice is not available on this tablet." in
settings. SFX keep working; never prompt a download.

## 4. The grown-ups screen

Reached only from the map: **hold "For grown-ups" 2 s** (ring fills) → `Screen.Settings`. Tap
does nothing; no pack/puzzle entry.

```
┌──────────────────────────────┐
│ ◀   For grown-ups            │ 64
│ Sound effects        [ On ]  │ 72
│ Voice                [ On ]  │ 72
│ Speech speed (Slow | Normal) │ 64
│ [ ▶ Try it ]                 │ 56
│ Reduced motion       [ Off ] │ 72
│ Less bouncing, no confetti.  │
│ Start over…                  │ 64
│ No music. No ads. Offline.   │
└──────────────────────────────┘
```

Kid-proof: 2 s hold, no fox, muted colours, small text, auto-close after 90 s idle, every
change spoken aloud.

- **Switch:** 48 dp `toggleable(Role.Switch)` row, 52×32 track with check mark, not colour
  alone.
- **Speed:** two 44 dp pills, selected ringed in Cocoa; disabled while voice is off.
- **Try it:** plays `star`, then says "Hi! I'm Chessie. Tap the speaker to hear me again."
- **No music toggle.** Music doesn't exist; a switch would lie. The line says so.
- **Persist:** `reducedMotion`/`speechRate` join `sound`/`voice`. **`reset()` must keep all
  four** (it currently wipes sound/voice — fix and test).

## 5. Reduced motion

`reducedMotion = snapshot.reducedMotion || animatorDurationScale == 0f`, re-read on
`ON_RESUME`. The toggle can add reduction, never remove a system request.

| Surface | Reduced |
|---|---|
| Map | static ring, 120 ms tint |
| Mascot | `animate = false` |
| Board | fixed ring at `pulse = 0.5f` |
| Hint | source and destination static together, 2.5 s |
| Wrong tap | no shake; Berry 3 dp outline, 500 ms |
| Confetti | none; static star medallion |
| Celebration | Next enabled at once, no 1.8 s wait |

Speech and SFX unchanged: less motion is not less audio.

## 6. Accessibility

- **Speech + text.** The instruction card captions the entry line; transient lines use
  `CaptionBar` for 2.5 s (15 sp).
- **No sound-only meaning.** Move = tint; capture = ghost ring; star = filled stars; wrong =
  outline; hint = rings — each with a caption.
- **TalkBack.** One node per switch, `Role.Switch`, `stateDescription` "On"/"Off", label with
  consequence: "Sound effects. Off. Puzzle sounds are silent." Speed pills are
  `Role.RadioButton` + "selected". `CaptionBar` is `liveRegion = Polite`. Speaker: "Hear that
  again", 52 dp. Voice off: hide 🔊, show a 13 sp chip.

## 7. Copy — text → spoken

| Text | Spoken |
|---|---|
| Sound effects | "Sound effects. On." / "Off." |
| Voice | "Voice. On." / "Voice. Off." |
| Slow / Normal | "Speech speed. Slow." / "Normal." |
| Try it | chime, then "Hi! I'm Chessie." |
| Start over… | "Start over. This clears every star." |
| Reduced motion | "Reduced motion. On. Less bouncing." |
| Voice off chip | "Voice is off. A grown-up can turn it on." |

`SpeechLines.kt` holds `Line(text, spoken, mode)`, so screen text and speech cannot drift.

## 8. Scope guard

**In:** SFX, TTS controller, captions, grown-ups screen, four settings, reset move, reduced
motion, tests. **Out:** music, ambience, haptics, dailies (S7), tactics (S8), parent
dashboard/profiles/tablet (S9), localisation.

## 9. Developer handoff

- **Data:** `reducedMotion`, `speechRate` + setters on `ProgressSnapshot`/`ProgressStore`,
  stored under `settings`; `reset()` keeps them.
- **Audio:** `ChessieAudio` stays the facade — add `sfx(Sfx)`, `speak(Line, mode)`,
  `voiceAvailable`, `speechRate`; keep the existing shorthands delegating. SoundPool with
  ToneGenerator fallback; no audio-focus request; respect stream mute; release in `onDispose`.
- **Files:** `audio/{Sfx,SpeechLines,SpeechController}.kt`, `ui/screens/SettingsScreen.kt`,
  `ui/components/{SettingsSwitch,HoldToOpen,CaptionBar}.kt`, `res/raw/sfx_*.wav`.
- **Wiring:** `Screen.Settings`; adult link → `HoldToOpen(2000)`; `SideEffect` pushes settings
  into audio; `Mascot`/`ChessBoard` take `animate = !reduced`; `CelebrationOverlay(reduced =
  …)`; `PuzzleScreen` sets `hintPhase = 2` when reduced and captions from the same line.
  Remove per-move chatter.
- **Tags:** `grownups-link`, `grownups-screen`, `switch-sound`, `switch-voice`,
  `switch-motion`, `speed-slow`, `speed-normal`, `audio-test`, `caption-bar`.
- **Tests:** settings round-trip and reset-preserves; lines ≤ 8 words, no "wrong"/"must";
  every `Sfx` has an asset ≤ 1.5 s; hold opens, tap doesn't; no settings route from puzzle;
  reduced motion kills confetti and enables Next at once; voice-off keeps captions; fake TTS
  failure stays playable.
