# Sprint 5 UX — "Adventure Map"

Eight islands, one trail, one fox. The grid becomes a place.

## 1. Five principles for a pre-reader map

1. **Whole journey, one screen.** Eight islands fit 360×640; a hidden destination doesn't
   exist to a 6-year-old.
2. **The next step is a character.** The fox sits *on* the next island; delete colour and
   the cue survives.
3. **Progress you can count.** Sockets, `6/12`, and the star bank are three readings of one
   truth.
4. **Islands open, one bridge gated.** Every piece island is open (S2); only Checkmate!
   waits behind five planks.
5. **Map is scenery; PLAY is the path.** Only islands, PLAY, the bank and the adult link
   are tappable.

## 2. Home adventure map (portrait)

```
┌──────────────────────────┐
│ For grown-ups    ⭐ 411 │ 56
│  ╭────╮      ╭────╮     │
│  │🐣1 │······│🐴2 │     │ 104–124
│  │●●○ │      │●●●⚑│     │
│  ╰────╯      ╰────╯     │
│  ╭────╮      ╭────╮     │
│  │🎩3 │······│🏰4 │     │
│  ╰────╯      ╰────╯     │
│  ╭────╮      ╭────╮     │
│  │👑5 │······│🤴6 │     │
│  ╰────╯      ╰────╯     │
│  ╭────╮      ╭────╮     │
│🦊│🛡️7 │═╪╪╪╪╪│🎉8🔒│     │ 3/5
│  ╰────╯      ╰────╯     │
│   [   PLAY ▶  ]         │ 84
└──────────────────────────┘
```

- **Path:** serpentine 2×4 at x = 27 %/73 %. Dots 4 dp: Cocoa 27 % ahead, Sunny on a Cocoa
  under-dot behind. 7→8 is the gate: five 22×12 dp planks, Sunny per escaped check. Never
  tappable.
- **Island:** 3-lobe blob, accent 55 %, 2.5 dp Cocoa edge, sand rim; glyph 34 sp; 26 dp
  Sunny number badge; 11 sp name below, secondary.
- **Sockets:** three 14 dp stars — 1 at first solve, 2 at half, 3 at all; exact `6/12` in
  11 sp below. Only fill.
- **Flag:** Grass pennant top-right when complete; all eight puts a 👑 on island 8.
- **Next:** 3 dp Sunny ring, `▶` at right, fox 40 dp on the rim. First open island with an
  unsolved puzzle; after the gate, Checkmate! if unsolved, wearing NEW.
- **Bank:** top-right Sunny pill, Cocoa 2 dp stroke, ⭐ + 20 sp count (max 411), 48 dp; tap
  re-speaks.
- **PLAY:** 232×84 Grass, pinned. Opens the fox island's next unsolved; none → last puzzle,
  "Play again!". Never disabled.
- **Adult entry:** "For grown-ups" 12 sp, Cocoa 55 %, 48 dp, header left, far from kid
  controls (§4).
- **Tappable:** 8 island cells (≥104), PLAY, bank, adult link; Back exits.
- **Responsive:** header 56, PLAY 84 fixed; `island = ((h − 188.dp) / 4)`
  `.coerceIn(104.dp, 124.dp)`. Taller grows islands; below 600 dp scroll the map band only,
  next island visible.
- **Font 2.0:** at `fontScale ≥ 1.5` collapse names; at 1.3 one line via `heightIn`; never
  ellipsis a world name.

## 3. Island → pack transition

Tap = 140 ms press (island 1.06, fox hops 8 dp) → 220 ms fade + 12 dp slide into
`PackScreen`, accent carried into its 72 dp header.

```
◀  🐴 Jumping Knights  ⓘ     72
●●●●●●○○○○○○   6/12   ★★☆    44   WorldSummaryBar
[1★★★][2★★☆][3 🔒] …
```

`WorldSummaryBar` = 12 accent dots, `6/12`, `IslandStars(rating)`; hidden behind the intro.
Tiles keep S2–S4 rules: sequential unlock, solved replay, ⓘ replays intro/lesson. Back
returns to the map at the same place; the visited rim flashes Grass 300 ms.

## 4. Map states

`IslandState { OPEN, NEXT, COMPLETE, GATED }` + `isNew`.

| State | Not colour alone | Tap | SFX / spoken |
|---|---|---|---|
| GATED | padlock + "3 of 5", 3/5 planks | wobble | `gentleRetry` · "Escape 5 safe kings first. 3 of 5!" |
| OPEN | full colour, outlined sockets | pack | `move` · title, description |
| NEXT | fox + `▶` + outer ring | pack | `move` · "Chessie is waiting on Jumping Knights!" |
| COMPLETE | filled sockets + flag | pack | `star` · "Pawn Party finished! Three stars!" |
| NEW | NEW pennant, only Checkmate! at 5/5 | pack | `star` · "New island! Checkmate!" |

A gated tap pulses island 7 and points the fox there; chip reads `min(n,5) of 5`. Sockets,
flag, planks and padlock carry every state without colour. All eight done: 👑, PLAY
replays, "You finished the map!" once.

**Reset (adults).** "For grown-ups" → `ParentResetGate`: "Start over?" / "This clears every
star." / "Keep my stars" (default, 232×72) / "Start over" (Cocoa outline, hold 3 s, ring
fills). Early release cancels; only the second hold calls `reset()`, then sound/voice
return and intros replay. A kid tap changes nothing.

## 5. Motion

| Motion | Spec |
|---|---|
| Island bob | ±3 dp, 3.2 s sine, 260 ms stagger, `graphicsLayer` |
| Path draw-in | cold start: `PathMeasure` 0→1 in 700 ms, islands pop 60 ms apart |
| Next glow | ring alpha .35→.75, scale 1.00→1.03, 2.6 s; fox tail 4 dp |
| Plank fill | 180 ms wipe + `star()` on the first escape of a check |

**Reduced motion:** static islands, path, ring, flag and fox; 120 ms tint press; cut
transition. Read animator scale (`0` ⇒ reduced); expose `reducedMotion` for S6/S9.
**Performance:** one static `MapPath` Canvas, geometry in `remember`, no per-frame
allocation, blur, shadow or particles; bob is the only continuous animation (8 layers).
Budget: < 2 % idle CPU, < 16 ms frames on API 35.

## 6. Copy — text → spoken

| Element | Text | Spoken |
|---|---|---|
| Map entry | — | "Here is your adventure! Tap an island or Play." |
| Bank | ⭐ 411 | "You have 411 stars!" |
| Island | 🐣 1 Pawn Party ●●○ | "Island one, Pawn Party. Six of twelve puzzles. Two stars." |
| Next | ▶ | "Next! Jumping Knights." |
| NEW | NEW | "New island! Checkmate!" |
| Complete | ⚑ | "Pawn Party finished! Three stars!" |
| Gated | 🔒 3 of 5 | "Locked. Escape 5 safe kings first. 3 of 5." |
| PLAY | PLAY ▶ | "Let's play!" |
| Pack summary | 6/12 ★★☆ | "Six of twelve puzzles. Two stars." |
| Back | ◀ | "Back to the map." |
| Adult link | For grown-ups | "For grown-ups. Reset progress." |
| Reset sheet | Start over? / This clears every star. | same |
| Reset buttons | Keep my stars / Start over (hold) | "Keep my stars." / "Hold to start over." |
| Reset done | — | "All clean! Let's start again!" |

Titles, descriptions, bands, tiles, hints and praise are unchanged.

## 7. Accessibility & motor

- **Targets:** island cell ≥104×104, PLAY 232×84, back/ⓘ 56, bank ≥48, adult link 48 with
  24 dp clearance, 12 dp gaps, +8 dp slop. Tap-tap only; the sole hold is the adult gate.
- **TalkBack:** one node per island, `Role.Button`, `onClickLabel = "Open Pawn Party"`,
  description = state, title, `solved of total`, stars, "next"/"new"; gated adds "locked,
  escape five safe kings first, 3 of 5". Path, bridge, fox and `▶` are
  `clearAndSetSemantics {}`. Gate line is `liveRegion = Polite`.
- **Focus order:** bank (0) → islands 1–8 → PLAY (9) → adult link (10). The custom
  `Layout` composes in curriculum order; `traversalIndex` fixes the rest.
- **Contrast:** Cocoa/Cream 7.7:1; Sunny is 1.4:1, so every Sunny fill/ring carries a
  Cocoa stroke and never means anything alone. Empty sockets are Cocoa 45 % outlines;
  gated adds padlock, alpha, words and plank count.

## 8. Scope guard & developer handoff

**In:** map, states, bridge, sockets/flag, bank, fox, PLAY, pack summary, transition, reset
gate, focus, reduced motion, tests. **Out:** settings/audio (S6), dailies/stickers (S7),
tactics (S8), profiles/full parent dashboard/tablet (S9), release (S10), puzzle JSON,
engine, cross-world gates, navigation lib, heavy art.

- `WorldPath.kt`: `ISLAND_PATH` (pawns → mate1), `IslandView(id, solved, total, starsEarned,
  pips, completed, open, gateDone, gateTotal, isNext, isNew)`, `mapIslands(packs, progress)`.
  Derive everything; no new keys. `isNew` = gate met, mate 0.
- Evolve `HomeScreen`; keep `testTag("play-button")`. Extract `IslandNode`, `MapPath`
  (path + bridge), `IslandStars`, `NextFox`, `StarBank`, `ParentResetGate`. Positions
  normalized in `BoxWithConstraints`; centres measured once.
- `ChessieApp`: `worlds = mapIslands(...)`; PLAY → `isNext` next unsolved, else last
  island; back → map. `ParentResetGate` → `reset()`, restore `sound`/`voice`.
- `PackScreen(summary: IslandView?)` + `WorldSummaryBar`; no tile or unlock changes.
- No persistence, audio-asset or puzzle changes; reuse `move`, `star`, `gentleRetry`,
  `speak`. Tags: `island-<id>`, `map-play`, `star-count`, `adult-link`.
- Tests: `WorldProgressTest` — order, pips 0/1/half/all, gate at 5, next rules, bank sum;
  `MapLayoutTest` — in bounds, order, ≥12 dp gaps, all visible at 360×640/font 1.3, next
  visible at 2.0; `ProgressStoreTest` — reset keeps sound/voice; UI — 8 nodes, traversal,
  ≥48 dp, reduced motion, locked never opens.
