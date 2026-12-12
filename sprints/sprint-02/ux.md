# Sprint 2 UX — "All the Pieces"

Six worlds replace one. Same grammar: tap a piece, tap a square.

## 1. Five principles for teaching a new piece

1. **One new thing at a time.** One piece, two verbs: *walk to the star*, *take the pieces*.
   No check, no replies, no values.
2. **Show, don't tell.** The demo *is* the lesson; text captions it for the parent.
3. **Repeatable.** The demo loops; ⓘ replays it forever, free.
4. **No failure.** A miss is a wobble, a tone, a hint. Nothing is ever locked.
5. **Celebrate the piece.** Praise names it ("High five! Horse power!") so the win is
   remembered *as* that piece.

## 2. Home — six worlds

**Two rows of three,** curriculum order. A carousel hides worlds a child cannot know to look
for; six stacked rows are too tall.

```
┌────────────────────┐
│              ⭐ 32 │  pill 40
│        🦊          │  mascot 96 (was 144)
│      Chessie       │  26sp
│   [   PLAY ▶  ]    │  232×88
│ ┌────┐┌────┐┌────┐ │  3 cols, 10 gap
│ │🐣▶ ││🐴  ││🎩  │ │  card 96 tall
│ │●●●●││●●○○││○○○○│ │  12 dots 5dp
│ └────┘└────┘└────┘ │
│ ┌────┐┌────┐┌────┐ │
│ │🏰  ││👑  ││🤴  │ │
│ └────┘└────┘└────┘ │
└────────────────────┘
```

- Card 96 dp, ≈102 wide at 360; glyph 30sp, name 12sp `maxLines = 3`, pack `color` on a 3 dp
  top edge. **No subtitle** — subtitles are what QA-01 lost at font 2.0.
- **Progress = 12 dots** (5 dp, 2 dp gap), Sunny filled: countable, not readable.
- **`isNext`:** first unfinished world gets a Sunny border + "▶" chip — a path, not a gate.
- **Locked, for later:** 0.40 alpha, padlock replaces dots, wobble + "Finish the world
  before!". Renders zero times now.
- PLAY opens the last-played world's next puzzle.

## 3. Piece introduction card

Overlay, 328 dp max, radius 28, Warm on Cocoa 45 % scrim. Auto-shown once per pack, then only
via ⓘ. Tap-outside does not dismiss; only ✕ and "Try it!".

```
┌────────────────────────┐
│                     ✕  │ 48dp
│  🦊 The knight jumps   │ 40 mascot + 24sp
│     in an L!           │
│ ┌────────────────────┐ │ 5×5 MiniBoard
│ │ ·  ·  ·  ·  ·      │ │ square 56dp
│ │ ·  ·  ╎  ·  ·      │ │ dashed L 2dp
│ │ ·  ·  ╎━╎━♞  ·     │ │ arc 620ms
│ └────────────────────┘ │
│   [   Try it!   ]      │ 200×72 Grass
└────────────────────────┘
```

One `PieceShow(rays, special)` model, 2.7 s loop; reset 200 ms dissolve, 900 ms still; rays
animate an `Animatable` front 0→1; dots Cocoa 92 % (§5).

| Piece | Demo |
|---|---|
| Pawn | one step forward, then the two diagonal takes flash |
| Knight | **dashed L guide** 200 ms, then the knight **arcs** over it (620 ms) — never slides the L: a knight jumps |
| Bishop | 4 diagonal rays × 3 squares, dots fill 110 ms/ray |
| Rook | 4 straight rays, same timing |
| Queen | 8 rays in two beats: 4 straight, 200 ms pause, 4 diagonal |
| King | 8 neighbours sweep, then **one** step moves and holds 400 ms — the loop *is* "one step only" |

**Revisit:** ⓘ 56 dp in pack header and puzzle bar. From a pack, "Try it!" → next unfinished
puzzle; from a puzzle, back to it. `introSeen` is per piece; a missing key means unseen, so
existing installs get all six once.

## 4. Pack screen

```
┌────────────────────────┐
│ ◀  🐴 Jumping Knights ⓘ│ 72
│  ⭐ MAZES              │ 28 band, Sky 18%
│ ┌────┐┌────┐┌────┐     │ 96×108, 12 gap
│ │ 1  ││ 2  ││ 3  │     │ 3 cols, scrolls
│ │★★★ ││★★☆ ││🔒  │     │
│ └────┘└────┘└────┘     │
│  🎯 CAPTURES           │ 28 band, Berry 18%
│ ┌────┐ ...             │ 7–12
└────────────────────────┘
```

- 12 tiles: 1–6 mazes, 7–12 captures, split by two `item(span = maxLineSpan)` bands (icon +
  word + accent wash).
- Tile 108 dp `heightIn(min =)`, number 36sp, stars 15 dp. Maze tiles carry a ⭐, capture
  tiles a 🎯 — the halves differ before the child reads.
- Unlock is sequential across the boundary (6 → 7). Tile 1 of every pack is open.
- **Content gap:** assets hold 68 puzzles; Sprint 2 needs 72 — 1 bishop maze, 2 rook mazes,
  1 queen maze — and numbering must not shift between builds.

## 5. Captures with sliding pieces

- Hero stays **pre-selected**: every takeable piece rings at once. **No empty-square dots** in
  captures — a queen would show 20, the question is "which pieces", and empty squares miss.
- **Ring = two strokes**: Cocoa 2 dp outer + Berry 3 dp inner. QA-02 measured Berry alone at
  1.34:1; Cocoa is 7.7:1 on light, 4.5:1 on dark. Corner sparkles dropped (noise, QA-03).
- **Target dot** (mazes) rises from Cocoa 55 % to **92 %** → ≈5.9:1 light, 4.0:1 dark.
  Selection = Sunny 3 dp + Cocoa 2 dp outside.
- **Captured pieces become ghosts, not holes**: 30 % alpha + 3 dp Sunny ring. A line visibly
  *stops* at the ghost and no enemy sits unringed-but-live. (Today `pieceAt` hides found
  targets while `Position` is immutable, so a piece behind a target — rook-3 h4, bishop-5 a8,
  queen-6 e2 — looks takeable and wobbles.) Ghost taps are `IGNORED`, never a miss.
- Caps: ≤9 pieces, ≤5 rings, rays ≤4 squares; decoys off-ray, unringed. Validator rule: no
  enemy directly behind a target on a ray.

## 6. Copy (text → spoken)

Spoken equals text unless a spoken line is given.

| Element | Text | Spoken |
|---|---|---|
| World cards | Pawn Party / Jumping Knights / Magic Bishops / Castle Rooks / Queen's Castle / Brave Kings | "Pawn Party! Little steps." / "Jumping Knights! Horses hop in an L." / "Magic Bishops! Zoom on diagonals." / "Castle Rooks! Roll in straight lines." / "Queen's Castle! Straight and diagonal." / "Brave Kings! One little step." |
| Pack header | 🏰 Castle Rooks | "Castle Rooks. Pick a puzzle!" |
| Sections | ⭐ MAZES / 🎯 CAPTURES | "Maze puzzles! Walk to the star." / "Capture puzzles! Take the pieces." |
| Info / Try it | ⓘ / Try it! | "How does the rook move?" / "Let's try it!" |
| Progress | 2 of 4, ⭐⭐, ●●●○○○ | "Two found! Two more." |

| Piece | Intro | Capture goal |
|---|---|---|
| Pawn | The pawn walks straight ahead! | Tap every piece it takes! |
| Knight | The knight jumps in an L! | Tap every piece it takes! |
| Bishop | The bishop zooms on diagonals! | Tap every piece the bishop can take! |
| Rook | The rook rolls in straight lines! | Tap every piece the rook can take! |
| Queen | The queen goes straight and diagonal! | Tap every piece the queen can take! |
| King | The king takes one little step! | Tap every piece the king can take! |

Maze goal: "Walk the rook to the star!". Capture hint: "Look along the lines." → "Rooks go
in straight lines. Follow the line!"

**Praise** (rotate): "High five! Horse power!", "Rook rocks!", "Magic!", "Queen power!",
"Brave king!", "Pawn power!". **Retry:** "Hmm, try again!" / "Almost! Look again." / "Look
along the line." / "Look for the L." Never *wrong*, *error*, *fail*, *lost*.

## 7. Accessibility & motor

Sprint 1 carries over: 48 dp minimum, 56 dp back/ⓘ, 96+ dp tiles, 12 dp gaps, +6 dp slop,
tap-tap only, every string spoken. New:

- **Reduced motion:** no loop, arc, or sweep — static ray diagram plus a three-panel
  storyboard (start / middle / end). The line is still spoken.
- **Many pieces:** descriptions gain "can be taken" (ringed) and "already taken" (ghost):
  "d5, black rook, can be taken". The `n of m` row is a live region; announce on change only.
- Cocoa outer rings keep every affordance at 3:1 on both board colours; ghosts keep their
  ring, so "taken" is not colour-only.
- **QA-01:** instruction `maxLines` 2 → 3 with `softWrap`; `heightIn` over fixed heights;
  world names 3 lines at 12sp. **QA-04:** 450 ms input lock before celebration "Next".

## 8. Scope guard

No check, mate, map, settings, parent gate, dailies, streaks, stickers, profiles, arrows,
coordinates, undo, timers. No new navigation library, no cross-world locks, no engine change
(`Position` stays immutable), no landscape layout.

**Handoff.** Extend the `Home → Pack → Puzzle → Celebration` machine in `ChessieApp`: swap
the three-card row for `WorldGrid(worlds: List<WorldUi>)` of `WorldCard(packId, title, glyph,
accent, done, total, isNext, locked)` + `WorldProgressStrip(dots = 12)`, `WorldUi` derived
from `PuzzleRepository.packs` and `ProgressSnapshot`; `onPlay` resolves to the last-played
pack. Add root state `introFor: PieceType?` → `PieceIntroCard(piece, source: PACK|PUZZLE,
onTryIt)` with a new `MiniBoard` sharing `glyphFor` and the piece-drawing block from
`ChessBoard`. Persist `introSeen: Set<PieceType>` (missing key = empty). `PackScreen` becomes
one `LazyVerticalGrid(3)` with two spanning `SectionBand` items and `PackSection { MAZES,
CAPTURES }` from `puzzle.kind`; add ⓘ to its 72 dp header and `PuzzleScreen`'s 64 dp bar. In
`PuzzleViewModel` stop hiding found targets: `pieceAt` returns the piece, add `captured:
Set<Square>`, pass it to `ChessBoard`, which draws those at 0.30 alpha with a Sunny ring and
gains `TargetRingStyle.Double` (Cocoa 2 dp + Berry 3 dp); maze dot to Cocoa 92 %. Add
`PieceShow(rays, special)` for the intro, gated on reduced motion. Stars, celebration and
unlock order untouched.
