# Sprint 4 UX — "Mate in One"

Fifty mates, three hints, one explanation, one party. Nothing to lose.

All 50 puzzles ship already (queen 18, rook 12, queen+pawns 10, rook+pawns 10) in asset
order; no JSON change.

## 1. Five principles

1. **One idea, same words every time.** Mate = *check + no way out*. Lesson, hint 1,
   why-beat 2 and celebration all say it.
2. **Short.** One tap-tap, ≤8 pieces, 20–60 s; the answer ends on the board.
3. **Hints teach, then tell.** Idea → place → do it. A hint names what to *look for* before
   giving the square, and still earns a star.
4. **Celebrate every one.** A 1-star mate gets the same party as a 3-star mate.
5. **No fear.** Illegal moves impossible, "Almost!" undone in 600 ms, no timer, no lives.

## 2. Mate pack screen — 50 tiles

Extend `PackScreen` with `PackStyle.MATE`; no new screen. Five bands of 10 (= 10 groups of
5), with a 12 dp seam after every 5th tile.

```
┌ 🎉 Checkmate!        ⓘ ┐ 72
│ 🏅🏅🏅○○○○○○○   12/50 │ 44  MedalStrip, 10 × 22dp
│ [1★★★][2★★☆][3 🔒]   │    MateTile 104dp
│ [4    ][5    ][6    ] │    tile 6 starts the seam
│        1 – 10         │ 28 band
└───────────────────────┘
```

- **Tile:** 28sp number, `StarRow(14dp)`, 104 dp `heightIn`; Cocoa border open / Sunny solved /
  padlock + 0.40 alpha locked.
- **Medal = the group unit.** `MedalStrip`: 10 medals, one per 5 puzzles; fills when all 5 have
  ≥1 star. Static; the header speaks the count. Completion flashes it + `audio.star()`, band
  becomes "1 – 10 🏅".
- **Unlock:** sequential across all 50 (`isUnlocked`), tile 1 open, solved replayable; hints
  always solve, so no dead ends.
- **Band labels are ranges** ("1 – 10"): a name would lie (group 4 straddles queen and rook);
  numbers are what the child uses.
- **Home:** "Checkmate!" keeps its KING TIME slot; its 12 dots become
  `HomeMedalRow(10, earned, 8.dp)` + "12/50". Keep the 5-escape gate and `NEW` chip; add 🏆 at
  10 medals.
- ⓘ replays `PieceIntroOverlay` (`introSeen["mate1"]`).

## 3. Puzzle screen states

Layout is unchanged (64 dp bar, goal card, board, 76 dp row); only the goal card and board
layers differ.

| State | Board | Goal card |
|---|---|---|
| `IDLE` | start position | "Trap the black king!" |
| `SELECTED` | Cocoa+Sunny ring, legal dots | "Where can she go?" |
| `ALMOST` | move plays 600 ms, snaps back, **no wobble** | "Almost! Is he trapped?" |
| `WHY` 1–3 | ray → ✕ stamps → 🎉 | "Check!" / "No way out!" / "Mate!" |
| `DONE` | frozen, 3 stars | "Checkmate!" |

Spoken lines: §5.

- `ALMOST` is a new `TapOutcome.ALMOST` with its own `almostId`; it skips
  `registerMiss()`'s wobble (`tapMate` wobbles today on a legal non-mate).
- **Why strip** replaces the goal card (never stacks): 3 beats × 1.1 s, three dots, tap skips,
  🔊 replays. Beat 1 ray played piece → king (solid under reduced motion); beat 2 Cocoa ✕ on
  every escape square, 90 ms apart; beat 3 🎉 + Grass flash.
- **Celebration:** reuse `CelebrationOverlay`, Next → next unsolved.

## 4. Hint ladder, ghost, alternative mates

`requestHint()` → `nextHint()`, level 1→2→3, sticky, 120 ms debounce; visuals hold 6 s then
fade, the level persists.

| L | Board | Goal card | Spoken |
|---|---|---|---|
| 1 Idea | mating piece's square pulses (Sky ring, no target) | "Which piece can trap him?" | "Look for a check. Which piece can trap the king?" |
| 2 Place | **ghost piece** on the mating square, 35 % alpha + Sunny ring, dashed arrow from → to | "Here!" | "Move the queen here." |
| 3 Do it | source auto-selected, real legal dot + pulsing ring on target | "Tap the queen. Then here!" | "Tap the queen. Then tap here." |

- **Ghost:** fade in 200 ms, slide `from→to` 700 ms, hold; the real piece stays on `from`.
  Reduced motion: jump-cut. L3 keeps ghost *and* dot.
- **Auto-hint:** 2 misses → L1, 2 more → L2, 2 more → L3. Manual press never blocked.
- **Alternative mates:** accept any `applyUnchecked(move).isCheckmate()`; `solutions` are
  advisory. Hint takes the first *listed* mating solution, else
  `legalMoves().first { … isCheckmate() }`; why-beats rebuild from the **played** move.
- **Stars:** `penalty = hints + misses`; 3 if 0, 2 if ≤2, else 1. Never 0.

## 5. Copy: text → spoken

Spoken = text unless two columns are given; praise rotates by index.

| Element | Text | Spoken |
|---|---|---|
| Header | 🎉 Checkmate! 1 – 10 … 41 – 50 | "Checkmate! Pick a puzzle. Puzzles one to ten." |
| Tile | 7 / ★★☆ / 🔒 | "Puzzle seven, two stars" / "locked" |
| Medal strip | 🏅🏅🏅○○… 12/50 | "Three of ten medals. Twelve of fifty mates." |
| Group done | 1 – 10 🏅 | "Group one done! A medal for you!" |
| Goal | Trap the black king! | "Trap the black king in one move!" |
| Selected | Where can she go? | "Where can the queen go?" |
| Almost | Almost! | "Almost! He can still get away." |
| Hints | Which piece can trap him? / Here! / Tap the queen. Then here! | §4 |
| Why | Check! / No way out! / Mate! | "The queen checks the king." / "Every square around him is covered." / "No way out. Checkmate!" |
| Win | Checkmate! | "Checkmate! You trapped the king!" |
| Praise | Queen power! / Rook rocks! / One move! / King trap! / Wow! | same + "Checkmate!" |
| All 50 | 🏆 | "Fifty mates! You are a mate master!" |

**Banned:** wrong, error, fail, lose, dead, kill, attack, danger, illegal, bad, no, timer,
score. Say "try another square", "he can still get away", "almost".

## 6. Accessibility & motor

- **Targets:** 48 dp minimum — squares ≥44 + 6 dp slop, tiles 104, back/ⓘ 56, hint 64, 12 dp
  gaps; medals static, never a <48 dp control.
- **Not colour-only:** locked = padlock + alpha + label; solved = stars + border; medal =
  glyph + count; hint level = shape change (ring → ghost+arrow → ghost+dot+ring) *and* new
  words; Almost = snap-back + words, never red. Every Sky mark carries a Cocoa stroke (Sky is
  1.7:1 on Cream); the ghost has a Sunny ring *and* 35 % alpha.
- **Reduced motion:** no confetti (static burst frame), no shake (120 ms Cocoa tint), solid
  ray, ghost jump-cut, why beats advance only on tap (still spoken).
- **TalkBack:** live region on `ALMOST`/`MATE`; squares add "checking piece", "mate goes here";
  hint card is `liveRegion = Polite`; why strip reads three sentences once; a locked tile says
  "locked, finish puzzle six first". Tap only.

## 7. Scope guard & handoff

**In:** 50 mates, 3-level hints, ghost, why strip, medals, Home progress, copy, tests.
**Out:** map, settings, parent gate, dailies, sticker book, tactics and knight/bishop mates
(S8), undo, timers, new lesson, engine change.

- `ChessieApp`: delete `MATE_INTRO_ORDER` and the `take(5)` truncation so
  `displayPack("mate1")` returns all 50; keep the gate and `NEW` chip.
- `PuzzleViewModel`: add `hintLevel`, `ghostMove`, `almostId`, `whyBeats`,
  `TapOutcome.ALMOST`; the mate `showHint()` becomes `nextHint()`; add
  `matingMoves(position)` and `whyFor(played)`; move the 650/1500 ms timing into the ladder.
- `ChessBoard`: add `ghostMove: Pair<Square, Square>?`, `ghostAlpha`, `arrowFromTo`,
  `crossSquares: Set<Square>`, `whyBeat`, `reducedMotion`; reuse `attackedSquaresForKing()`.
- New: `MedalStrip`, `HomeMedalRow`, `MateTile` (or `StableTile(medal = …)`),
  `MateGoalCard(text, accent, dots)`, `WhyItWorksStrip(beats, onSkip)`, `GhostLayer`;
  `PackScreen(style: PackStyle, medals: Int)`.
- Tags: `mate-tile-<id>`, `medal-strip`, `hint-button`, `why-strip`, `celebration-next`.
- Tests: `MateSolutionsTest` (50: a mating move exists; listed solutions legal + mating),
  `MateHintTest` (levels legal, L3 mating), `MateStarsTest` (never 0).
