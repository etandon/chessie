# Sprint 2 QA Plan — "All the Pieces" (of 10)

QA lead · after dev handoff · debug build · refs `docs/ARCHITECTURE.md`,
`sprints/sprint-01/qa-report.md` (QA-01…05)

**Scope:** six worlds playable (mazes + captures), one intro card each; all worlds open at
install; tiles unlock sequentially inside a pack. Out: check/mate puzzles, map, settings,
parent gate; those may ship but are not gated.

## 1. Release gate and quality goals

A 6-year-old can open any of six worlds, watch or skip its intro, solve a maze and a
capture, and find stars, badges and a clear "what next" after a restart — with no illegal
move and no invisible lock.

**Gate:** unit suite green; debug APK installs and cold-starts on `emulator-5554`; no
`INTERNET`; U-cases pass; QA-01/02 fixed; 137 exact and append-only; 0 open S1/S2; no
crash/ANR in 45 minutes; stars, unlocks, badges, last-played world and chip survive
force-stop and process death.

**Goals:** no dead end; intro optional; wrong taps recoverable; no star inflation; no
blocked/illegal square; the recommendation is a hint, never a lock.

**Data freeze (D0 — resolved).** **137** = 12 per piece world (6 mazes + 6 captures). Today
133: pawns 12, knights 12, bishops 11, rooks 10, queens 11, kings 12, check 15, mate1 50. The
delta is append-only **+4 mazes** (bishops 1, rooks 2, queens 1); all 133 existing ids, FENs,
starts and target sets stay byte-identical. The brief's 136 and the roadmap's "20 captures"
are superseded.

## 2. Regression (must stay green)

- **R1 Perft, exact:** startpos 20/400/8,902/197,281; Kiwipete (S1 FEN) 48/2,039/97,862;
  pos3 d4 43,238; pos4 d3 9,467; pos5 d3 62,379; receiver FEN unchanged.
- **R2 Rules/FEN (14+5):** pins, castling through check/rights, en passant + exposure,
  promotion ×4, mates, stalemate, illegal `apply`, FEN round-trip/malformed, material.
- **R3 Data + store/VM (9+10):** pawns 12 = 6/6, check 15, mate1 50, white-to-move FENs,
  legal saves, complete mate sets; pawn tap-tap 3 stars, illegal tap keeps selection,
  capture needs all targets, replay adds no stars.
- **R4 Pawn UI:** `maze-pawn-e2-e5` (e2→e4→e5, 3 stars); `capture-pawn-1` (decoy c6 wobbles;
  d5+f5 → "2 of 2"); intro, badge, chip layers cause no regression.
- **R5 QA-01:** `font_scale 2.0` + force-stop; Home subtitles, chip, pack titles/badges and
  the full pawn instruction unclipped; 1.3 also passes. Fail = S2.
- **R6 QA-02:** dot on `#F6E7C8` and `#8FBF7F`, target and selected rings ≥3:1 (WCAG
  1.4.11), distinct desaturated; record hex + ratio. Fail = S2.
- **R7** Airplane full solve; no `INTERNET`; QA-04 (E1/E2), QA-03 (§6), QA-05 re-scoped.

## 3. Engine and data tests

`PieceDataTest` + `PuzzleDataTest` extensions, loaded via `PuzzleRepository`.

- **T1 `packsAndCounts`** — 8 packs; each piece pack exactly 12 (6 maze + 6 capture); total
  137 equals `allPuzzles.size`; metadata non-blank; every id resolves.
- **T2 `everyPuzzleValid`** — FENs parse, white to move, texts non-blank; hero at `start`;
  white king not in check (except `check`); unique kind-prefixed ids; no duplicate
  `(fen, start, target)`.
- **T3 `mazeSolvableInPracticeMode`** — BFS resetting `sideToMove=WHITE` each move
  (sprint-1 trap); shortest ≤ `maxMoves`; start holds the named type/colour; 6 mazes/pack.
- **T4 `mazeTargetGeometry`** — every BFS destination is a real move; knight targets are
  opposite-colour; sliding paths clear; king never adjacent to the black king; shortest ≥2
  for non-pawn mazes.
- **T5 `captureTargetsExact`** — `set(targets)` equals legal captures from `start` (kings
  excluded); targets black, occupied, ≥2; other black pieces not capturable; nothing past a
  blocker; require ≥1 rook/queen capture with **≥3 targets**.
- **T6 `captureGeometryPerPiece`** — bare board d4: knight 8, rook 14, bishop 13, queen 27,
  king 8; king targets not into check, undefended, never a king; no adjacent kings.
- **T7 `noIllegalDestinationOffered`** — every `PuzzleViewModel.destinations` move is in
  `legalMovesFrom(start)` (captures: black non-king); a pinned-hero fixture whose geometric
  capture is illegal must not appear.
- **T8 `starScoring`** — clean 3, one miss 2, hint or ≥3 penalties 1, replay adds nothing,
  decoy miss still solves on the last target.
- **T9 `appendOnlyDelta`** — versus the sprint-1 asset: all 133 prior
  `(id, fen, start, target, targets)` unchanged, no removals, exactly 4 new mazes appended.
- **T10 `pythonReferenceAgrees`** — generator validation: 0 errors, totals equal T1.

## 4. UI acceptance on `emulator-5554`

1080×2400 @ 420 dpi, API 35 (no API 36). Commands as sprint 1; evidence in
`sprints/sprint-02/evidence/`.

**Selectors:** keep Sprint 1's; add `intro-card-<piece>`, `intro-play`, `intro-replay`,
`intro-skip`, `pack-badge-<packId>`, `capture-progress`, `next-world-chip`.

- **U1 Home, six open worlds.** Cold start: mascot, stars, PLAY, six active cards
  (pawns…kings) — no lock icon or "Coming soon"; only the first unfinished world shows a
  Sunny border + "next" chip; no clipping; no dialog.
- **U2 Every world opens.** Each: pack title, 12 tiles, grid, back home — including a world
  with 0 stars while another is complete.
- **U3 Intro plays.** Each of six, first entry: correct glyph/name, movement animation,
  one-line rule, Play; once; no live board behind it.
- **U4 Replay/skip.** Replay restarts at frame 0; Skip lands on pack; neither re-locks,
  double-navigates nor resets stars.
- **U5 Maze per world.** One in each (knight jump, bishop diagonal, rook line, queen ray,
  king step); celebration at target; clean = 3 stars.
- **U6 Capture per world.** One in each; 12-tile grid (6 maze, then 6 capture); celebration
  only at the last target; progress matches tokens.
- **U7 PLAY resumes.** Fresh install → pawns tile 1; play a knights capture, Home, PLAY →
  knights' next unfinished puzzle; never a locked tile; all-played fallback (probe A-01).
- **U8 3+ targets, blockers.** Rook/queen with ≥3 targets: dots only on targets, one token
  each; enemy behind enemy wobbles; no dot past a blocker.
- **U9 Per-pack sequential unlock.** Tile 1 open, 2–12 locked in every pack; tap tile 3 →
  nudge, no navigation; tile 2 opens after tile 1 has ≥1 star; replay/partial never
  re-locks; no cross-world gate.
- **U10 Chip follows progress.** First star in the highlighted world moves border + chip to
  the next unfinished world in order; all finished → no chip, no crash; chip never blocks.
- **U11 Persistence.** Force-stop and `am kill`: per-tile stars, badges, last-played world
  and chip identical; replay adds nothing.
- **U12 Back nav + rotation.** puzzle→pack→home one level; intro→pack; celebration back→pack;
  rotate home, intro, puzzle: no crash, state kept (portrait lock ok).

## 5. Accessibility

- **A1 Labels:** in ≥3 new-piece boards `ui.xml` shows exactly 64 non-empty square
  descriptions ("d4, white knight", "e5, empty", "…, star target", "…, selected"); no
  unlabeled clickable leaf.
- **A2 Intro without motion:** `animator_duration_scale 0` (+ app reduced-motion if any):
  static final-frame diagram + rule, no infinite animation or stuck state; Play/Replay work;
  TalkBack reads title, rule, buttons.
- **A3 Contrast:** QA-02 rings/dot ≥3:1 on both square colours; intro text, badges, progress
  ≥4.5:1; Sunny border and chip ≥3:1 on card and Cream, with a text label.
- **A4 Targets:** every tappable ≥48×48 dp, including six cards and a tappable chip; record
  the minimum.
- **A5 Font 2.0:** intro body, pack title/badge, chip, instruction, capture progress render
  fully; 1.3 also passes.
- **A6 No colour-only meaning:** next = border + word; worlds = emoji + name + colour;
  targets = ring + token + count; selection = ring + "selected"; miss = wobble + tone.

## 6. Performance

Cold start ×3 < 2,500 ms (S1 971–1,342); six-world home renders fully, no >1 s blank frame.
Heaviest board (queen/rook capture, queen mate1) opens < 800 ms, per-tap p50 ≤ 34 ms, no ANR.
Pack with 12 tiles + badges opens < 500 ms; chip recomputation adds no jank. Record gfxinfo
against S1 27–31 %; PSS after all worlds + 12 puzzles < 150 MB; airplane and
`always_finish_activities=1` identical.

**Emulator caveat:** API 35 under SwiftShader; jank % is not a phone-GPU signal. Gate cold
start, ANR, memory, per-tap latency; jank is S3 pending a physical-device measurement.

## 7. Edge cases and exploratory charters

- **E1 Rapid taps:** 20 taps at 100 ms — ≤1 change per tap, no duplicate stars, no skipped
  puzzle/unlock; re-test QA-04 Next skip (400–600 ms lock ok).
- **E2 Taps during intro:** hammer board, Play, Skip — no double navigation or invisible
  solve.
- **E3 Intro mid-puzzle:** one move, back, intro, Play — restart at FEN, no partial star.
- **E4 Many-target capture:** queen with 5+ targets — tokens fit, last target solves once,
  progress never over total.
- **E5 King legality:** king toward a defended square — no dot; never into check or
  capturing a king.
- **E6 Upgrade install:** over Sprint 1 progress — pawn stars/unlocks survive, six worlds
  open, sane last-played default, 4 new mazes visible.
- **E7 Unlock boundary:** tile 3 at 0 stars: tap tile 4, back-stack, celebration Next after
  tile 2 — only the legitimate route opens; all 12 completable.
- **E8 All-complete:** finish one pack, then all six — badges stay, chip disappears, Home and
  PLAY stay usable.

## 8. Severity and exit

**S1** crash, data loss, unplayable, illegal move/destination, unsolvable puzzle, wrong lock
state (locked tile playable, opened tile locked). **S2** wrong chess/data result, broken core
flow, unmet a11y fix, wrong "next" world or PLAY target (target set needing a decoy; intro
blocking a world; QA-01/02 failing). **S3** recoverable UI/audio/timing defect (replay
mid-animation; chip clipped at 2.0). **S4** cosmetic (2 px offset).

**Exit:** clean + upgrade installs; T1–T10, U1–U12 pass; 137 append-only diff verified;
QA-01/02 verified by measurement; 0 open S1/S2; S3 fixed or PM-accepted; A-01 recorded;
evidence and report complete; perf with the caveat.

## 9. QA report template

```
# Sprint 2 QA Report — <date>
Build <sha> · APK <size> · emulator-5554 1080x2400@420 · API 35 · font <n> · TalkBack <on/off>
Verdict: PASS / PASS WITH ISSUES / FAIL
Unit perft/rules/data/VM x/y · U1–U12 x/12 · A1–A6 per check · perf metrics
Data: 137 total · 12 per world (6/6) · append-only +4 · diff clean yes/no
Navigation: chip world ___ · PLAY target ___ · all-complete chip gone yes/no
Metrics: cold start ___ ms · heavy board ___ ms · jank ___% · PSS ___ MB · QA-01 yes/no ·
dot light ___ dark ___ target ___ · persistence yes/no · inflation none/<n>
Defects: | ID | Sev | Title | Steps | Expected vs Actual | Status | Evidence
Sign-off: QA <name> · PM <name> · ready for sprint 3: yes/no
```
