# Sprint 2 UX — "All the Pieces"

Six worlds replace one. Same grammar: tap a piece, tap a square.

## 1. Five principles for teaching a new piece

1. **One new thing at a time.** One piece, two verbs: *walk to the star*, *take the pieces*.
2. **Show, don't tell.** The demo is the lesson; text captions it for parents.
3. **Repeatable.** The demo loops; ⓘ replays it forever.
4. **No failure.** A miss is a wobble, a tone, a hint. Nothing locks.
5. **Celebrate the piece.** Praise names it ("High five! Horse power!") so the win is
   remembered *as* the piece.

## 2. Home — six worlds

**Two rows of three,** curriculum order: a carousel hides worlds a child cannot know to look
for; six rows are too tall.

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
- **Progress = 12 dots** (5 dp, 2 dp gap), Sunny: countable, not readable.
- **`isNext`:** first unfinished world gets a Sunny border + "▶" chip — a path, not a gate.
- **Locked, for later:** 0.40 alpha, padlock replaces dots, wobble + "Finish the world
  before!". Renders zero times now.
- PLAY resumes the last-played world.

## 3. Piece introduction card

Overlay, 328 dp max, radius 28, Warm on Cocoa 45 % scrim. Auto-shown once per pack; tap-outside
does nothing — only ✕ and "Try it!" act.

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

One `PieceShow(rays, special)` model: 2.7 s loop, 200 ms reset, 900 ms still, rays from an
`Animatable` front 0→1.

| Piece | Demo |
|---|---|
| Pawn | one step forward, then the two diagonal takes flash |
| Knight | **dashed L guide** 200 ms, then **arcs** over it (620 ms) — never slides the L: a knight jumps |
| Bishop | 4 diagonal rays × 3 squares, dots fill 110 ms/ray |
| Rook | 4 straight rays, same timing |
| Queen | 8 rays in two beats: 4 straight, pause, 4 diagonal |
| King | 8 neighbours sweep, then **one** step moves and holds 400 ms — the loop *is* "one step only" |

**Revisit:** ⓘ 56 dp in pack header and puzzle bar. From a pack → next unfinished puzzle;
from a puzzle → back to it. `introSeen` is per piece; missing key = unseen, so existing
installs get all six once.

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

- 12 tiles: 1–6 mazes, 7–12 captures, split by two `item(span = maxLineSpan)` bands.
- Tile 108 dp `heightIn(min =)`, number 36sp, stars 15 dp; ⭐ marks mazes, 🎯 captures.
- Unlock runs sequentially across the boundary (6 → 7); each pack's tile 1 is open.
- **Content gap:** 68 puzzles now, 72 needed (1 bishop, 2 rook, 1 queen).

## 5. Captures with sliding pieces

- Hero stays **pre-selected**: every takeable piece rings at once. **No empty-square dots** in
  captures — a queen would show 20.
- **Ring = two strokes**: Cocoa 2 dp outer + Berry 3 dp inner. QA-02 measured Berry alone at
  1.34:1; Cocoa is 7.7:1 light, 4.5:1 dark. Corner sparkles dropped (noise, QA-03).
- **Target dot** (mazes) goes Cocoa 55 % → **92 %** (≈5.9:1 light, 4.0:1 dark). Selection
  = Sunny 3 dp + Cocoa 2 dp outside.
- **Captured pieces become ghosts, not holes**: 30 % alpha + 3 dp Sunny ring, so a sliding
  line visibly *stops* there. (Today `pieceAt` hides found targets while `Position` is
  immutable, so a piece behind a target — rook-3 h4, bishop-5 a8, queen-6 e2 — looks takeable
  and wobbles.) Ghost taps are `IGNORED`.
- Caps: ≤9 pieces, ≤5 rings, rays ≤4 squares; decoys off-ray, unringed. Validator: no enemy
  behind a target on a ray.

## 6. Copy (text → spoken)

Spoken = text unless given.

| Element | Text | Spoken |
|---|---|---|
| World cards | Pawn Party, Jumping Knights, Magic Bishops, Castle Rooks, Queen's Castle, Brave Kings | title, then `pack.description`: "Jumping Knights. Horses love to hop in an L!" |
| Pack header | 🏰 Castle Rooks | "Castle Rooks. Pick a puzzle!" |
| Sections | ⭐ MAZES / 🎯 CAPTURES | "Maze puzzles! Walk to the star." / "Capture puzzles! Take the pieces." |
| Info / Try it | ⓘ / Try it! | "How does the rook move?" / "Let's try it!" |

| Piece | Intro | Capture goal |
|---|---|---|
| Pawn | The pawn walks straight ahead! | Tap every piece it takes! |
| Knight | The knight jumps in an L! | Tap every piece it takes! |
| Bishop | The bishop zooms on diagonals! | Tap every piece the bishop can take! |
| Rook | The rook rolls in straight lines! | Tap every piece the rook can take! |
| Queen | The queen goes straight and diagonal! | Tap every piece the queen can take! |
| King | The king takes one little step! | Tap every piece the king can take! |

Maze goal: "Walk the rook to the star!". Capture hint: "Look along the lines." → "Rooks go
in straight lines."

**Praise** (rotate): "High five! Horse power!", "Rook rocks!", "Magic!", "Queen power!",
"Brave king!", "Pawn power!". **Retry:** "Hmm, try again!" / "Almost!" / "Look
along the line." / "Look for the L." Never *wrong*, *error*, *fail*.

## 7. Accessibility & motor

Sprint 1 rules carry over (48 dp targets, 56 dp back/ⓘ, 96 dp tiles, 12 dp gaps, +6 dp slop,
tap-tap, all speech). New:

- **Reduced motion:** no loop, arc, or sweep — static ray diagram plus a three-panel
  storyboard (start / middle / end); the line is still spoken.
- **Many pieces:** labels gain "can be taken" (ringed) and "already taken" (ghost); the
  `n of m` row announces changes only.
- Cocoa outer rings keep every affordance at 3:1; ghosts keep theirs, so "taken" is not
  colour-only.
- **QA-01/04:** instruction `maxLines` 3, `heightIn` over fixed heights, world names 3 lines
  at 12sp; 450 ms lock before celebration "Next".

## 8. Scope guard

No check, mate, map, settings, parent gate, dailies, stickers, undo, timers. No new
navigation library, no cross-world locks, no engine change, no landscape layout.

**Handoff.** Extend the `Home → Pack → Puzzle → Celebration` machine in `ChessieApp`: swap
the three-card row for `WorldGrid(worlds: List<WorldUi>)` of `WorldCard(packId, title,
glyph, accent, done, total, isNext, locked)` + `WorldProgressStrip(dots = 12)`, `WorldUi`
derived from `PuzzleRepository.packs` + `ProgressSnapshot`; `onPlay` → last-played pack. Add
root state `introFor: PieceType?` → `PieceIntroCard(piece, source: PACK|PUZZLE, onTryIt)`
with a new `MiniBoard` reusing `glyphFor` and `ChessBoard`'s piece draw. Persist `introSeen:
Set<PieceType>` (missing key = empty). `PackScreen` becomes one `LazyVerticalGrid(3)` with
two spanning `SectionBand` items and `PackSection { MAZES, CAPTURES }` from `puzzle.kind`; ⓘ
in its 72 dp header and `PuzzleScreen`'s 64 dp bar. In `PuzzleViewModel` stop hiding found
targets: `pieceAt` returns the piece, add `captured: Set<Square>`, pass it to `ChessBoard`,
which draws those at 0.30 alpha with a Sunny ring and gains `TargetRingStyle.Double` (Cocoa
2 dp + Berry 3 dp); maze dot to Cocoa 92 %. Add `PieceShow(rays, special)` for the intro,
gated on reduced motion. Stars, celebration, unlock order untouched.
