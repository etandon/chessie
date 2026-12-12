# Sprint 3 UX — "King in Check"

Check is a call for help, not an attack. 15 escapes + first 5 mates.

## 1. Five principles for teaching check safely

1. **Spotlight, not siren.** Amber halo, slow pulse, rising two-note chime, surprised king
   (no tears), "Your king is in check!" No red, siren, or shake.
2. **Name the cause.** Checker outlined + ray to the king: "This rook is checking you."
3. **One escape at a time.** Movement is drilled; Take / In the way / Move are taught live
   in the lesson. Mascot: "Ask TIM: Take, In the way, Move!"
4. **Praise the save.** "Safe! You saved the king!" Stars 3 clean, 2 hint or miss, 1 done.
5. **No escape is the win.** In check + no move = checkmate, you win. No check + no move =
   stalemate, a tie — "That's okay."

## 2. Home — "King time"

**Recommendation: a third row (the King time band), not a second page.** Pages hide
destinations from a pre-reader; 2×4 squeezes titles to ~78 dp.

```
┌──────────────────┐
│            ⭐ 47 │
│       🦊         │ 96
│  [  PLAY ▶  ]    │ 232×76
│ ┌──┐┌──┐┌──┐     │ 100
│ │🐣││🐴││🎩│     │
│ └──┘└──┘└──┘     │
│ ┌──┐┌──┐┌──┐     │
│ │🏰││👑││🤴│     │
│ └──┘└──┘└──┘     │
│──── KING TIME ────│ 28
│ ┌──────┐┌──────┐ │ 88
│ │🛡️King││🎉Mate│ │
│ │inCheck││3 of 5│ │
│ │●●●○15││  🔒  │ │
│ └──────┘└──────┘ │
└──────────────────┘
```

- `LazyColumn` (16 dp): fits 360×740.
- `WorldSectionBand("KING TIME", Sky)` spans; piece worlds stay 2×3.
- King in Check opens at launch. Checkmate! locks until 5 escapes have a star ("3 of 5");
  a tap wobbles with "Escape 5 checks first!"
- `isNext` flows Brave Kings → Check; PLAY resumes.

## 3. Check-escape screen

Entry: king pre-selected, amber halo + slow pulse, "Check!" banner, checker outlined + ray,
voice.

```
┌──────────────────────┐
│ ◀  🛡️ King in Check  │ 64
│ ┌──────────────────┐ │ Warm r24
│ │🦊 Check! Find a   │ │ 18sp
│ │   safe square. 🔊 │ │
│ └──────────────────┘ │
│ ┌──────────────────┐ │ ≥44dp
│ │·········♚···     │ │ ray Cocoa
│ │··╎╎╎╎╎╎······     │ │ 3dp dashed
│ │··╎🛡️╎······     │ │ king: amber
│ │··╎♜╎·······     │ │ +Cocoa ring
│ └──────────────────┘ │
│ [🏃Move][✋Take][🧱Block]│ hint (10–15)
│                [💡]  │ 64
└──────────────────────┘
```

- **Check:** Sunny 22 % halo + Cocoa 2.5 dp ring + Sky 3 dp breathing ring (1.8 s);
  `AttackRay` dashed Cocoa 55 %, 3 dp, arrowhead at the king, checker ringed.
- **Legal moves:** king starts selected. Puzzles 1–9 dot only the *safe* king squares.
  Puzzles 10–15 dot all eight neighbours, so safe vs unsafe is the lesson. Taking or
  blocking is shown in the lesson and in the 10–15 hint chips (non-interactive), not drilled
  here (S4/S8).
- **Wrong move:** a safe dot wins. An unsafe or empty square wobbles, "Still in check",
  halo stays, king stays put, one miss; second miss auto-hints.
- **Hints:** circle the king + nearest safe square; phase B may show TIM first. Hints cap at 2 stars.
- **Save beat (900 ms):** halo turns Grass, `safeLanding`, "Safe!" Then the
  celebration, "Safe! You saved the king!"

## 4. The lesson — `KingLesson`

3 chapters, ~35 s, skippable; auto once, replay via ⓘ.
Read-only `ChessBoard` ≤280 dp.

- **Ch 1 — Check:** one board, halo + ray + banner. "The rook is looking at your king.
  That's check."
- **Ch 2 — Ask TIM:** three 56 dp chips, each tap replays a live demo:
  Take `7k/8/8/4r3/8/8/1B6/4K3 w` → b2e5; In the way `4r2k/8/8/8/8/R7/8/4K3 w` → a3e3;
  Move `4r2k/8/8/8/8/8/8/4K3 w` → e1f1. Spoken: "Take the checker with a piece." / "Put a
  piece in the way." / "Move the king to a safe square."
- **Ch 3 — Mate vs tie:** two boards. Mate `7k/6Q1/6K1/8/8/8/8/8 b`: ray, halo, a Cocoa ✕
  on each king-neighbour, 🎉 — "No escape and in check: checkmate, you win!" Stalemate
  `7k/5Q2/6K1/8/8/8/8/8 b`: **no ray, no halo**, same ✕ sequence, Sunny "=" and 🤝 — "No
  escape but not in check: stalemate, a tie. That's okay."
- Compare strip: "Check + stuck = **Mate**." / "Safe + stuck = **Tie**."
- Skip always visible; closing marks it seen.

## 5. Mate in one — first five

- Order: `mate-queen-3` first (two accepted mates), then 1, 2, 4, 5.
- "Trap the black king!" — override the asset text.
- Only a mate wins: solve when `applyUnchecked(move).isCheckmate()`, even if unlisted
  (`e6e8` and `e6c8` both work).
- Legal non-mate: "Good check! He can still escape." Undo after 600 ms, no wobble; one
  miss. Hint glows the queen, then the mating square.
- **Why it works** (`WhyItWorksStrip`, three 1.1 s beats, tap to skip): ray queen→king → ✕
  on every escape square → 🎉 + Grass flash. Parent: `explanation`.
- **Celebration:** "Checkmate! You trapped the king!"

## 6. Copy — text → spoken

Spoken = text unless two are given. Never wrong/error/fail/danger/lose.

- **Band / cards** — "KING TIME" → "King time! Help the king."; King in Check → "Help the
  king find a safe square."; Checkmate! → "Trap the king in one move."
- **Locked** — "🔒 3 of 5" → "Escape 5 checks first, 3 of 5!"
- **Check banner** — "Check!" → "Your king is in check! Find a safe move."
- **Goal** — "Find a safe square." → same
- **Unsafe** — "Still in check. Try another square."
- **Chips** — Move → "Move the king." Take → "Take the checker." In the way → "Put a piece
  in the way."
- **Hint** — "Here's a safe square!" → "Move the king here."
- **Save** — "Safe!" → "Safe! You saved the king!"
- **Lesson ch 1** — "That's check!" → "The rook is looking at your king. That's check."
- **Lesson ch 2** — "Ask TIM!" → "Take it, put a piece in the way, or move. Ask TIM!"
- **Lesson ch 3** — "Mate!" → "No escape and in check: checkmate, you win!"; "Tie!" → "No
  escape but not in check: stalemate, a tie. That's okay."
- **Mate goal** — "Trap the king!" → "Trap the black king in one move!"
- **Non-mate** — "Good check!" → "Good check! He can still escape."
- **Why** — Check! / Covered! / Mate! → "The queen checks the king." / "Every escape is
  covered." / "No escape. Checkmate!"
- **Mate win** — "Checkmate!" → "Checkmate! You trapped the king!"
- **Retry** — "Hmm, try again!" / "Almost!" → same

`UiText(text, spoken)`; `QUEUE_FLUSH` on entry, `QUEUE_ADD` for praise.

## 7. Accessibility & motor

- **Not colour-only:** check = ray + Cocoa ring + 🛡️ + words; safe = dot shape; unsafe =
  wobble + "Still in check"; ✕ is a shape, not red; mate = 🎉 + "no way out". Berry never
  signals check.
- **Targets:** squares ≥44 dp + 6 dp slop, back 56, hint 64, TIM chips ≥56 dp, 12 dp gaps;
  `FlowRow` survives font 1.3+.
- **TalkBack now:** "e1, white king, in check"; "e2, black rook, checking"; "f1, safe, can
  move here"; banner is a live region; TIM chips read their line. Full TalkBack pass: S9.
- **Reduced motion:** solid ray, no breathing, ✕ placed instantly, no confetti, wobble →
  120 ms tint. No timers; mute never blocks.

## 8. Scope guard & handoff

**In:** King time row, check lesson, 15 escapes, 5 mates, hints, gate at 5, stars. **Out:**
mates 6–50, take/block puzzles, map, settings, dailies, tactics, parent gate, release. No
puzzle JSON change.

- `Screen.KingLesson` before the first escape; reuse `introSeen["check"]`, skip always
  visible. `ChessieApp`: add the two packs to the Home band; `CHECK_WORLD_ORDER` (9 safe-dot
  then 6 full-board) and `MATE_INTRO_ORDER` (3,1,2,4,5) in code; gate Checkmate! on 5 check
  ids with stars; `nextPackId`/PLAY respect both.
- `HomeScreen`: `WorldGrid` + `WorldSectionBand("KING TIME")`, locked "n of 5" card, `NEW` chip until the first mate.
- `PuzzleViewModel`: `tapSquare` handles CHECK and MATE1; new `checkActive`, `unsafeSquares`,
  `phase { SAFE_ONLY, FULL }`, `mateAttempts`, `pendingUndo`; CHECK: safe dot solves, unsafe
  → `registerMiss()`, wobble, no move; MATE1: apply, `isCheckmate` → solve, else revert 600
  ms.
- Engine: `Position.attackedSquaresForKing()` (pseudo-legal king targets) for phase B; no
  rule changes.
- UI: `KingLesson`, `TimChips`, `EscapeDemoCanvas`, `MateStalematePair`, `CheckBanner`,
  `AttackRay` in `ChessBoard` (`checkSquare`, `attackRay`, `escapeSquares`, `crossSquares`,
  `raySolid`).
- Accept any computed mate (`mate-queen-3` has two); listed solutions are advisory.
- Audio: 8 `UiText` lines + soft two-note chime; persist stars before the overlay.
