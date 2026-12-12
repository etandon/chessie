# Sprint 2 QA Plan — "All the Pieces"

QA lead · after dev handoff · debug build · refs `docs/ARCHITECTURE.md`,
`sprints/sprint-01/qa-report.md` (QA-01…05)

**Scope:** six worlds playable (mazes + captures), one intro card each; all worlds open at
install; tiles unlock sequentially inside a pack. Out: check/mate, map, settings, parent gate.

## 1. Release gate and quality goals

A 6-year-old can open any world, skip or watch its intro, solve a maze and a capture, and
find stars, badges and a "what next" after a restart — no illegal move, no invisible lock.

**Gate:** unit suite green; debug APK installs and cold-starts on `emulator-5554`; no
`INTERNET`; U-cases pass; QA-01/02 fixed; 137 exact and append-only; 0 open S1/S2; no
crash/ANR in 45 minutes; stars, unlocks, badges, last-played world and chip survive
force-stop.

**Goals:** no dead end; intro optional; wrong taps recoverable; no star inflation; no
blocked/illegal square; the hint is never a lock.

**Data freeze (D0 — resolved).** **137** = 12 per piece world (6 mazes + 6 captures): 72
piece + 15 check + 50 mate1. The +4 over Sprint 1's 133 (bishops 1, rooks 2, queens 1) is
append-only; all 133 prior ids, FENs, starts and targets stay byte-identical. The 136 brief
and "20 captures" roadmap are superseded.

## 2. Regression (must stay green)

- **R1 Perft, exact:** startpos 20/400/8,902/197,281; Kiwipete (S1 FEN) 48/2,039/97,862;
  pos3 d4 43,238; pos4 d3 9,467; pos5 d3 62,379; receiver FEN unchanged.
- **R2 Rules/FEN (14+5):** pins, castling through check/rights, en passant, promotion ×4,
  mates, stalemate, illegal `apply`, FEN round-trip, insufficient material.
- **R3 Data + store/VM (9+10):** pawns 12 = 6/6, check 15, mate1 50, white-to-move FENs,
  legal saves, complete mate sets; pawn tap-tap 3 stars, illegal tap keeps selection,
  capture needs all targets, replay adds no stars.
- **R4 Pawn UI:** `maze-pawn-e2-e5` (e2→e4→e5, 3 stars); `capture-pawn-1` (decoy c6 wobbles;
  d5+f5 → "2 of 2"); badge/chip/intro layers cause no regression.
- **R5 QA-01:** `font_scale 2.0` + force-stop; Home subtitles, chip, pack titles/badges and
  the full pawn instruction unclipped; 1.3 also passes. Fail = S2.
- **R6 QA-02:** dot on `#F6E7C8` and `#8FBF7F`, target and selected rings ≥3:1 (WCAG
  1.4.11), distinct desaturated; record hex + ratio. Fail = S2.
- **R7** Airplane full solve; no `INTERNET`; QA-04 (E1/E2), QA-03 (§6), QA-05 re-scoped.

## 3. Engine and data tests

`PieceDataTest` + `PuzzleDataTest` extensions, loaded via `PuzzleRepository`.

- **T1 `packsAndCounts`** — 8 packs; each piece pack 12 (6 maze + 6 capture); total 137 =
  `allPuzzles.size`; metadata non-blank; every id resolves.
- **T2 `everyPuzzleValid`** — FENs parse, white to move, texts non-blank; hero at `start`;
  white king not in check (except `check`); unique kind-prefixed ids; no duplicate
  `(fen, start, target)`.
- **T3 `mazeSolvableAndLegal`** — BFS resets `sideToMove=WHITE` each move (S1 trap); shortest
  ≤ `maxMoves`; start holds the named piece; every BFS destination legal; knight targets
  opposite colour; sliding paths clear; king not adjacent to the black king; all new mazes
  ≤2 moves.
- **T4 `captureTargetsExact`** — `set(targets)` = legal captures from `start` (no kings);
  black, occupied, ≥2; decoys and blockers not capturable; ≥1 rook/queen with **≥3 targets**;
  d4 geometry knight 8, rook 14, bishop 13, queen 27, king 8; king captures not into check,
  undefended, never a king; no adjacent kings.
- **T5 `noIllegalDestination`** — every `PuzzleViewModel.destinations` move is in
  `legalMovesFrom(start)` and, for captures, on a black non-king; a pinned-hero illegal
  geometric capture is absent.
- **T6 `appendOnlyDelta`** — versus S1 asset: all 133 prior
  `(id, fen, start, target, targets)` unchanged; no removals; exactly 4 mazes added;
  `tools/generate_puzzles.py` reports 0 errors and totals = T1.

## 4. UI acceptance on `emulator-5554`

1080×2400 @ 420 dpi, API 35 (no API 36). Commands as sprint 1; evidence in
`sprints/sprint-02/evidence/`.

**New tags:** `intro-card-<piece>`, `intro-play`, `intro-replay`, `intro-skip`,
`pack-badge-<packId>`, `capture-progress`, `next-world-chip`; Sprint 1 tags unchanged.

- **U1 Home, six open worlds.** Cold start: mascot, stars, PLAY, six active cards in a 2×3
  grid (pawns…kings) — no lock icon or "Coming soon"; only the first unfinished has a Sunny
  border + "next" chip; no clipping or dialog.
- **U2 Every world opens.** Each: title, 12 tiles, grid, back home — even at 0 stars while
  another is complete.
- **U3 Intro plays.** First entry to each non-pawn world (pawn is replay-only): glyph/name,
  animation, ≤6-word rule, Play; once; seen persists; no live board behind it.
- **U4 Replay/skip.** Pack replay chip restarts at frame 0; Skip lands on pack; no re-lock,
  double navigation or star reset; pawn card replayable anytime.
- **U5 Maze + capture per world.** One maze (knight jump, bishop diagonal, rook line, queen
  ray, king step) and one capture in each; celebration at target/last; clean maze = 3.
- **U6 3+ targets, blockers.** Rook/queen with ≥3 targets: dots only on targets, one token
  each; enemy behind enemy wobbles; no dot past a blocker.
- **U7 PLAY resumes.** Fresh install → pawns tile 1; play a knights capture, Home, PLAY →
  knights' next unfinished puzzle; never a locked tile; all-played fallback (probe P-01).
- **U8 Per-pack sequential unlock.** Tile 1 open, 2–12 locked; tap tile 3 → nudge, no
  navigation; tile 2 opens after tile 1 has ≥1 star; replay/partial never re-locks; no
  cross-world gate.
- **U9 Chip follows progress.** First star moves border + chip to the next unfinished world
  in order; all finished → no chip, no crash; chip never blocks.
- **U10 Persistence.** Force-stop/`am kill`: per-tile stars, badges, last-played world and
  chip identical; replay adds nothing.
- **U11 Back nav + rotation.** puzzle→pack→home one level; intro→pack; celebration back→pack;
  rotate home, intro, puzzle: no crash, state kept (portrait lock ok).

## 5. Accessibility

- **A1 Labels:** in ≥3 new-piece boards `ui.xml` shows exactly 64 non-empty square
  descriptions ("d4, white knight", "e5, empty", "…, star target", "…, selected"); no
  unlabeled clickable leaf.
- **A2 Intro without motion:** `animator_duration_scale 0` (+ app reduced-motion if any):
  static final-frame diagram + rule, no infinite animation or stuck state; works muted;
  Play/Replay work; TalkBack reads title, rule, buttons.
- **A3 Contrast and cues:** QA-02 dot/rings ≥3:1 on both squares; intro text, badges,
  progress ≥4.5:1; Sunny border/chip ≥3:1 on card/Cream, never colour-only.
- **A4 Targets:** every tappable ≥48×48 dp, including six cards and a tappable chip.
- **A5 Font 2.0:** intro body, pack title/badge, chip, instruction, capture progress render
  fully; 1.3 also passes.

## 6. Performance

Cold start ×3 < 2,500 ms (S1 971–1,342); home renders fully, no >1 s blank. Heaviest board
(queen/rook capture, queen mate1) opens < 800 ms, per-tap p50 ≤ 34 ms, no ANR. Pack with 12
tiles + badges opens < 500 ms; chip adds no jank. gfxinfo vs S1 27–31 %; PSS after all
worlds + 12 puzzles < 150 MB; airplane and `always_finish_activities=1` identical.

**Emulator caveat:** API 35 under SwiftShader; jank % is not a phone-GPU signal. Gate cold
start, ANR, memory, per-tap latency; jank is S3 pending a physical-device measurement.

## 7. Edge cases and exploratory charters

- **E1 Rapid taps:** 20 taps at 100 ms — ≤1 change per tap, no duplicate stars, no skipped
  puzzle/unlock; re-test QA-04 Next skip (400–600 ms lock ok).
- **E2 Taps during intro:** hammer board, Play, Skip — no double navigation or invisible
  solve.
- **E3 Intro mid-puzzle:** one move, back, intro, Play — restart at FEN, no partial star.
- **E4 Many-target capture:** queen with 5+ targets — tokens fit, last solves once, progress
  never over total.
- **E5 Upgrade install:** over Sprint 1 progress — pawn stars/unlocks survive, six worlds
  open, last-played default sane, 4 new mazes visible.
- **E6 Unlock boundary:** tile 3 at 0 stars: tap tile 4, back-stack, celebration Next after
  tile 2 — only the legitimate route opens; all 12 completable.

## 8. Severity and exit

**S1** crash, data loss, unplayable, illegal move/destination, unsolvable puzzle, wrong lock
state (locked tile playable, opened tile locked). **S2** wrong chess/data result, broken core
flow, unmet a11y fix, wrong "next" world or PLAY target (decoy target set; intro blocks a
world; QA-01/02 fail). **S3** recoverable UI/audio/timing defect (replay mid-animation; chip
clipped at 2.0). **S4** cosmetic.

**Exit:** clean + upgrade installs; T1–T6, U1–U11 pass; 137 append-only diff verified;
QA-01/02 verified by measurement; 0 open S1/S2; S3 fixed or PM-accepted; P-01 recorded;
evidence and report complete; perf with the caveat.

## 9. QA report template

```
# Sprint 2 QA Report — <date>
Build <sha> · APK <size> · emulator-5554 1080x2400@420 · API 35 · font <n> · TalkBack <on/off>
Verdict: PASS / PASS WITH ISSUES / FAIL
Unit x/y · U1–U11 x/11 · A1–A5 per check
Data 137 · 12/world (6/6) · append-only +4 · diff clean yes/no
Nav: chip world ___ · PLAY target ___ · all-complete chip gone yes/no
Metrics: cold start ___ · heavy board ___ · jank ___% · PSS ___ MB · QA-01 yes/no ·
dot light ___ dark ___ target ___ · persistence yes/no · inflation none/<n>
Defects: | ID | Sev | Title | Steps | Expected vs Actual | Status | Evidence
Sign-off: QA <name> · PM <name> · ready for sprint 3: yes/no
```
