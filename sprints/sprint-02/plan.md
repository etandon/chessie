# Sprint 2 — "All the Pieces"

**Owner:** PM · **Dev:** dev · **Review:** QA + UX
**Exit rule:** six worlds playable, all puzzles validated, every piece introduced first.

## 1. Goal and JTBD

Sprint 2 makes all pieces playable: an intro plus a 12-puzzle world (6 mazes, 6 captures) each. Pawn Party unchanged.

**JTBD:** *"When I meet a new chess piece, show me how it moves and let me do it myself, so I know which piece is which."*

Loop: **world → intro → maze → captures → stars → next.**

## 2. Scope

### MUST
- Six worlds on Home in curriculum order: pawns, knights, bishops, rooks, queens, kings.
- One intro card per piece: ≤20 s movement demo, one spoken line, ≤6 words on screen, skippable, replayable from the pack.
- Auto-show an intro on first entry to a non-pawn world; persist seen. Pawn intro is replay-only.
- Home: 2×3 grid, first unfinished marked Next; PLAY opens the last-played world's next unfinished puzzle.
- Pack: 12 tiles, sequential unlock, intro replay chip, "World complete" badge.
- Generic maze/capture handling for any piece; no per-piece view-model branches.
- No cross-world locks: every world opens from day one; within a pack, tile 1 opens and tile n opens after n−1 has ≥1 star.
- 137 validated puzzles: 6 maze + 6 capture per piece world.
- Fix Sprint 1 QA-02 (legal-dot/ring contrast ≥3:1).

### SHOULD
Fix QA-01 instruction clipping at font 2.0 · completion medal on Home · all new mazes ≤2 moves.

### WON'T
Check/mate/mate-in-one (S3–4) · adventure map, reset (S5) · settings, full audio, reduced motion (S6) · dailies, streaks, stickers (S7) · tactics (S8) · parent gate, profiles, TalkBack, tablets (S9) · release (S10). No opponent, clocks, scores, lives, accounts, ads, analytics, network, or new engine rules.

## 3. Pack counts: regenerate to 137

The brief's "133 → 136" misses the queens, who also have 5 mazes. True six-each is bishops +1, rooks +2, queens +1 = **+4 → 137** (72 piece puzzles + 15 check + 50 mate1).

**Ship 137.** All four are generatable from safe extra starts (verified in `python-chess`: bishop `a2`, rooks `c1`/`a2`, queen `b1`; current starts fail only by attacking h8 or overwriting the white king).

**Acceptance**
- Each piece world: 6 maze + 6 capture; total 137.
- Existing 133 ids/FENs byte-identical; four new mazes appended; no reordered packs.
- New mazes: 2 moves max, correct piece on `start`, target reachable, white not in check, black king safe.
- Generator deterministic; `validate` reports 137 puzzles, 0 errors.
- `PuzzleDataTest` updated to 137 and 12 per world; everything else green.
- If generation perturbs existing data, reject and hand-author the four mazes.

## 4. User stories

**S1 — Choose a world.** All six visible and tappable in fixed order; no locks; first unfinished gets a Sunny border + Next chip.

**S2 — Meet a piece.** First entry auto-opens; seen stays closed; "Let's play!" always available; skip never traps.

**S3 — Learn the move without reading.** Knight: L-hop trail; bishop: diagonal; rook: straight; queen: both; king: one step/eight dots; pawn: one or first-step two. Caption ≤6 words; animation works muted; "Show me again" replays.

**S4 — Solve any piece's maze.** Tap piece → ring + legal dots → tap dot → move; star pulses; illegal squares wobble; extra moves still succeed.

**S5 — Capture with a sliding piece.** Piece pre-selected; only real captures on any line get dots; 2–3 targets; tokens fill; decoys and blocked pieces wobble; hint names one remaining target.

**S6 — Resume where I left off.** PLAY opens the last-played world's next unfinished puzzle; stars, badges and intro-seen survive force-stop.

**S7 — Pawn flow unchanged.** 12 pawn puzzles, FENs, order, stars and tile unlocks identical; pawn intro never interrupts.

**S8 — See a world complete.** All 12 solved → badge in pack and Home; replays cannot inflate stars.

## 5. Prioritization and one-new-thing rule

**P0:** six worlds, intros, generic handling, 137 validated puzzles. **P1:** sliding captures, recommendation, badges. **P2:** font scaling, medal polish.

Each world introduces **one new thing**: the piece. Intro teaches movement only; maze drills movement; captures add taking. Never combine a new piece with a new rule (check, mate, promotion, castling). Capture difficulty ramps 2 targets/one line → two lines → 3 targets last.

## 6. Success metrics

| Metric | Target |
|---|---|
| Worlds open from Home | 6/6 from clean install, first puzzle ≤2 taps |
| Puzzle validation | 137/137 exact |
| Illegal moves accepted | 0 |
| Piece identification after intro | 3/3 kids, ≥5/6 pieces |
| Kid solves unaided | 3/3, one maze + one capture in 3 worlds, ≤2 hints |
| PLAY | last-played world's next unfinished puzzle |
| Intro | ≤20 s, skippable, works muted |
| Layout | 6 cards fit 360×640; no clipping at font 1.3 |

## 7. Risks

| Risk | Mitigation |
|---|---|
| Sliding captures overwhelm | Only legal captures dotted; ramp 2→3 targets; three-target last; hint names one |
| Six Home cards overload | Fixed 2×3, fixed order, Next highlight, PLAY bypass; kid-test |
| Intro becomes reading lesson | Voice + animation primary, ≤6 words, no quiz, skip/replay; muted test |
| Count gap (136 vs 137) | Append-only, byte-compare 133, dual-engine validation; hand-author fallback |
| Open worlds skip order | Next chip recommends, intro teaches on entry; no gate; pack sequence guides |
| Pawn regression | Freeze pawn data/order; replay-only intro; regression playthrough |

## 8. Definition of Done

- [ ] Six worlds visible and playable; check/mate packs not exposed.
- [ ] 137 puzzles; 12 per piece world; existing 133 unchanged.
- [ ] Generator validate 137/0; updated data tests green.
- [ ] Six intros correct, skippable, replayable; seen persisted; pawn replay-only.
- [ ] Maze + capture work for every piece; no per-piece branches.
- [ ] Each sliding pack has a three-target, multi-line capture; no early completion.
- [ ] All six worlds open from clean install; Next chip and completion badge correct; within-pack sequential unlock; PLAY resumes last-played; survive force-stop.
- [ ] Pawn Party regression clean.
- [ ] QA-02 fixed; 48 dp targets; no clipping at 1.3.
- [ ] Tests + perft green; APK installs; offline; no `INTERNET`.
- [ ] Kid test logged; tagged `sprint-02`.

## 9. Developer handoff

1. **Data:** append bishop `a2`, rooks `c1`/`a2`, queen `b1` mazes. Keep 133 byte-identical; update counts to 137/12; add append and sliding-capture tests.
2. **ProgressStore:** `introsSeen`, `markIntroSeen`, `lastPackId`; JSON keys; old data defaults; tests.
3. **ChessieApp:** `Screen.Intro(packId)`; ordered `PIECE_WORLDS`; no cross-world lock; `nextPuzzle(packId)`; persist `lastPackId`; never route to `check`/`mate1`.
4. **HomeScreen:** 2×3 `WorldGrid`; all tappable, stars/Next/medal; shrink hero to 360×640.
5. **Add `PieceIntroScreen.kt`:** `PieceIntro` (piece, caption, spoken line, animation), `PieceDemoCanvas`, replay, "Let's play!" ≥96 dp; reuse `Mascot`, `Theme.kt`.
6. **PackScreen:** header replay chip + completion badge; tiles unchanged.
7. **PuzzleScreen/ViewModel:** generic `start`/destinations; tokens for 2–3 targets; queen three-target and blocker-decoy tests; no check logic.
8. **Audio:** six intro lines + "Show me again" via `ChessieAudio.speak`; no new assets/settings.
9. **Do not build:** check/mate UI, map, settings, dailies, tactics, parent gate, profiles, release.
