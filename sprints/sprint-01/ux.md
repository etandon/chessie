# Sprint 1 UX — "Meet the Pieces"

Home → Pawn Party grid → pawn maze / pawn capture → celebration. 12 puzzles.

## 1. Principles (from RESEARCH.md)

1. **Tap-tap only.** Drag fails before age 7 (UXPA); two taps on big squares per move. No long-press, no multi-touch.
2. **Show the goal, not the rules.** A glowing star is the goal; one decision per screen.
3. **No failure state.** A miss is a wobble, a soft tone, then help — never a red X or buzzer.
4. **Say it, show it, don't require reading.** Every string is spoken with an icon; text serves parents.
5. **Celebrate mastery, not score.** Stars and Chessie's delight are the reward; no timers.

Cream `#FFF7E8` bg, Cocoa `#5B3A29` text, 16 dp sides, portrait only.

## 2. Screens

### Home

```
┌──────────────────┐
│            ⭐ 7  │  pill 64x40
│       🦊         │  140dp, bob
│   [  ▶ PLAY  ]   │  240x104 Grass
│ ┌────┐┌──┐┌──┐   │
│ │🐣★ ││🐴││🏰│   │  cards 104dp
│ └────┘└──┘└──┘   │
└──────────────────┘
```

Order: mascot, PLAY, worlds. Pawn card bordered Sunny; other two 0.35 alpha, untappable. PLAY opens the last unfinished puzzle. Tappable: PLAY, star pill, Pawn card.

### Pawn Party grid

```
┌──────────────────┐
│ ◀  🐣 Pawn Party │  header 72dp, back 56
│ ┌────┐┌────┐┌────┐│  96x112, 12dp gaps
│ │ 1  ││ 2  ││ 3  ││  3 cols, scrolls
│ │★★★ ││★★☆ ││★☆☆ ││  stars 16dp
│ └────┘└────┘└────┘│
│ │ 4  ││ 🔒 ││ 🔒 ││  0.4 alpha
└──────────────────┘
```

Unlocked: Cocoa 2 dp border, 36sp number. Completed: Sunny 4 dp border + filled stars. Locked: padlock only. Tappable: back, unlocked/completed tiles; locked taps wobble + "Finish the one before!". Auto-scroll to next unfinished.

### Pawn maze

```
┌──────────────────┐
│ ◀ 🦊 Walk the pawn│  bar 72dp, 20sp
│ ┌──────────────┐ │  min(w-24,520)
│ │·······⭐·····│ │  square ≈44dp
│ │·········♙····│ │  @360dp
│ │♚·············│ │  #F6E7C8/#8FBF7F
│ └──────────────┘ │
│              (💡)│  64dp
└──────────────────┘
```

Goal: Sunny star (70% square) + Sky 2 dp pulse (1.8 s) + 25% wash. Pawn 78%, Cream fill, Cocoa 2 dp outline; king decorative. No move count, timer, or in-play stars. Tappable: back, hint, all squares (+6 dp slop).

### Pawn capture

```
┌──────────────────┐
│ ◀ 🦊 Tap every   │
│    piece it takes!│
│ ┌──────────────┐ │  pawn pre-selected
│ │····♟···♟·····│ │  Sunny ring, 1.10
│ │·······♙······│ │  targets: Berry
│ └──────────────┘ │  ring + sparkles
│  ⭐ ⭐   1 of 2   │
└──────────────────┘
```

Pawn auto-selected so dots show at once. Capture: chime, fade 180 ms, token flies to row (280 ms); found filled, rest outlined. Other enemies never punished. Tappable: back, hint, enemies, pawn, squares.

### Celebration

```
┌──────────────────┐
│  ✨   ✨    ✨   │  scrim Cocoa 0.45
│  ┌────────────┐  │  320dp r32
│  │     🦊     │  │  120dp, bounce
│  │ You did it!│  │  28sp
│  │  ⭐ ⭐ ⭐  │  │  48dp
│  │ [ Next ▶ ] │  │  200x72 Grass
│  │    Home    │  │  56dp quiet
│  └────────────┘  │
└──────────────────┘
```

400 ms after the win chime; 20 confetti rects, 1.2 s, once. Stars 180 ms apart: earned Sunny + Cocoa outline, unearned outline-only. Next skips the grid; puzzle 12 reads "Back to Pawn Party". Scrim untappable; no replay.

### Hint state (after 2 misses)

```
┌──────────────────┐
│ ◀ 🦊 Look! The dots!│  hint line + TTS
│ ┌──────────────┐ │  board dims 0.85
│ │·······⭐·····│ │
│ │····◉·········│ │  Sky ring 3 pulses
│ │·······♙······│ │  then dot bursts
│ └──────────────┘ │
└──────────────────┘
```

0 ms "hmm"; 150 ms source pulses 3×; 1,050 ms one legal dot pulses 14→22 dp 3× + TTS hint; 2,400 ms restore; hint glows 3 s. Two more misses → ghost pawn demo, 700 ms.

## 3. Tap-tap interaction

- **Idle:** target star pulses.
- **Selected:** Sunny 3 dp ring inset 3 dp, piece 1.10, 120 ms spring, dots appear.
- **Legal empty:** 14 dp Cocoa dot at 55%, 160 ms fade, 20 ms stagger.
- **Legal occupied:** 34 dp Berry ring at 70% + 4 corner sparkles.
- **Last move:** Sunny 18% wash on from/to until the next move.
- **Illegal:** 220 ms wobble (±6 dp, ±3°), Cocoa 8% flash (**never red**), 160 Hz "thunk" 90 ms at 30%; selection kept.
- **Success:** snap 120 ms, Grass 25% flash 200 ms, "tock"; win → chime.

Re-tap deselects silently; another friendly piece re-selects; a stray tap pops, no wobble. Misses: 2 → hint, +2 → demo, no cap.

## 4. Copy — text → spoken

- **Hero** "Chessie" → "Hi! I'm Chessie!" (first launch)
- **Play** "PLAY" → "Let's play!"
- **Stars** "⭐ 7" → "You have seven stars!"
- **Pawn card** "Pawn Party" → "Pawn Party! Little pawns take their first steps."
- **Pack** "Pawn Party" → "Pawn Party. Pick a puzzle!"
- **Locked** "🔒" → "Finish the one before!"
- **Maze goal** "Walk the pawn to the star!" → same
- **Maze hint** "Look! The dots!" → "Look! The dots! Pawns walk straight ahead."
- **Capture goal** "Tap every piece it takes!" → "Tap every piece the pawn can take!"
- **Capture hint** "Look for the dots." → "Tap the pawn, then look at the dots."
- **Progress** "⭐ ⭐" → "One found! Find one more."
- **After select** (ring) → "Now tap a dot!"
- **Praise** "Yay!" / "High five!" / "Wow!" → "Yay! You did it!" / "High five! Pawn power!" / "Wow! Look at you go!"
- **Win** "You did it!" → "You did it! Three stars!"
- **Next** "Next ▶" → "Next puzzle!"
- **Home** "Home" → "Back home."
- **Retry** "Hmm, try again!" / "Almost!" / "Not that one." → "Hmm, try again!" / "Almost! Look for the dots." / "Not that one. Try the star!"
- **Hint** "💡" → "Need a hint?"

Never "wrong", "error", "fail", "incorrect", "lost". TTS `QUEUE_FLUSH` on entry, `QUEUE_ADD` for praise; never overlapping.

## 5. Chessie the fox

Emoji-scale `🦊` on a Cream disc; vector in Sprint 2.

- **Home** 140 dp — bob ±4 dp/2.4 s, blink — "Hi! I'm Chessie!"
- **Instruction** 40 dp — bob ±1.5 dp/3 s — the instruction
- **Hint** 40 dp — tilt ±8°, 💡 bubble — the hint
- **Celebration** 120 dp — 3 bounces + rotate ±6° — praise
- **Locked toast** 36 dp — pop 1.2 s — "Finish the one before!"

Reduced motion: fades only. Never blocks a tap.

## 6. Accessibility & motor

- **Targets:** ≥48×48 dp (back 56, hint 64, tiles 96×112, PLAY 240×104). Board squares ≥44 dp at 360 dp, +6 dp slop. ≥12 dp between tappables.
- **Contrast:** Cocoa on Cream ≈8.9:1. Button labels **Cocoa on Grass** (≈4.5:1); never white on Grass (2.4:1). Berry is accent only.
- **No color-only meaning:** star + pulse = goal; ring + lift = selected; dot = legal; filled vs outline = found; padlock = locked.
- **TalkBack:** virtual nodes per square ("e2, pawn, selected", "d5, rook, can capture"); instruction bar is a live region; tiles read "Puzzle 3, two stars"; celebration reads "You did it. Three stars. Next."
- **Reduced motion:** no confetti, bob, bounce, or pulse; wobble becomes a 120 ms tint. Every string spoken; mute never blocks solving; taps during animation queue 250 ms.

## 7. Not in Sprint 1

No drag/swipe/long-press/multi-touch. No timers, counts, scores, lives. No settings, parent gate, profiles, reset. No other pieces, check, or mate screens. No opponent, turn indicator, promotion, castling UI. No coordinates, FEN, undo, restart, replay. No stickers, daily puzzle, streaks. No long copy or tutorials. No landscape/tablet work. No heavy particles, video, or licensed audio.

## 8. Handoff

Build `HomeScreen`, `PackScreen`, `PuzzleScreen`, `Celebration` plus `ChessBoard`, `Mascot`, `BigButton`, `StarRow`, on the existing `Home → Pack → Puzzle → Celebration` flow. Board width = `min(maxWidth - 24.dp, 520.dp)`, square = width/8, so 360 dp phones land at ≥44 dp; draw squares and pieces on one `Canvas`, resolve taps with `detectTapGestures`, expanding the hit rect 6 dp. Hold `Position`, selection, `legalMovesFrom`, misses, hint step, and found targets in `PuzzleViewModel`; use explicit `Animatable` targets so reduced motion swaps in fades. Pair each §4 line into one `UiText(text, spoken)` resource. Pre-select `start` for captures — a teaching affordance, not a bug. Persist stars via `ProgressStore` **before** the overlay, so process death still saves. Use only `Theme.kt` constants.
