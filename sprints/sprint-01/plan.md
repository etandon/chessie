# Sprint 1 — "Meet the Pieces" (Foundation)

**Owner:** PM · **Builders:** dev · **Review:** QA + UX in parallel
**Exit rule:** installable APK, 12 pawn puzzles solvable, perft green.

## 1. Sprint goal

A six-year-old can open Chessie, walk a pawn to a star with two taps, capture a piece, and want the next one.

## 2. Target user and job-to-be-done

**User:** a 6-year-old pre-reader, alone with a phone, 3–5 minutes, no adult nearby. Secondary: her parent, who must trust it is safe and offline.

**Single JTBD:** *"When I want to play chess like a big kid, help me move a real pawn correctly and feel clever, so I ask to play again tomorrow."*

One loop: **open → pick pawns → tap-tap → win → stars → next.**

## 3. Scope

### MUST
- **Engine:** full legal move generation, immutable `Position`, FEN round-trip, check/mate/stalemate — exactly the `docs/ARCHITECTURE.md` contract.
- **Perft:** startpos d1–d4 (20 / 400 / 8,902 / 197,281) and Kiwipete d1–d3 (48 / 2,039 / 97,862) green in `:app:testDebugUnitTest`.
- **Puzzle loading:** parse `assets/puzzles/puzzles.json`, use the pawn pack only — 12 puzzles (6 maze, 6 capture). Bad JSON shows a dev error, never a crash.
- **Home + Pack:** mascot, big Play, star counter, three world cards (only Pawn Party active); 12 tiles with locked/unlocked/stars and sequential unlock.
- **Board:** 8×8 fills width; tap-tap only; legal dots + pulsing ring; selected ring; last-move overlay; wobble on bad tap; no drag or coordinates.
- **Puzzle logic:** maze succeeds on reaching `target`; capture succeeds only when all `targets` are found; illegal moves are never offered and are rejected by the engine.
- **Encouragement:** wrong tap = wobble + soft tone, never red X / buzzer / lost life; after 2 misses, pulse source then one legal destination.
- **Minimal audio:** 4 TTS lines (instruction, "Great job!", "Try again", "Your turn") + 3 tones (move, capture, star); on-screen text for the parent.
- **Stars:** 3 = clean solve, 2 = solve with misses, 1 = any completion; persisted on solve; survive process death. Celebration overlay with mascot, star row, "Next".
- **Build:** `assembleDebug` installs on API 36 emulator + one phone.

### SHOULD
- Two extra mazes (`g2→g5`, `h2→h5`) via `tools/generate_puzzles.py` to reach the roadmap's 8.
- Rotation survives; completed puzzles replayable from the grid.

### WON'T
Knight/bishop/rook/queen/king puzzles (S2) · check/mate (S3) · mate-in-one (S4; data stays unloaded) · map, journey, reset (S5) · settings, full sound, mute, reduced motion (S6) · dailies, streaks, stickers (S7) · tactics (S8) · parent gate, profiles, dashboard, TalkBack, tablets (S9) · release signing (S10). No accounts, ads, analytics, network, timers, or full games.

## 4. User stories

**S1 — Start without reading.**
As a 6-year-old, I can play using only pictures.
- Cold launch lands on Home with mascot and a Play control ≥ 96 dp.
- Play → Pawn Party → first puzzle in ≤ 2 taps.
- No dialog, permission prompt, or account screen.

**S2 — Understand the maze goal.**
As a 6-year-old, I know I must get the pawn to the star.
- Target star pulses and sparkles on open.
- A ~1.5 s ghost-pawn demo shows the path; tapping the star replays it.
- Spoken "Walk the pawn to the star", with text for the parent.

**S3 — Move by tap-tap.**
As a 6-year-old, I can move the pawn with two taps.
- Tap pawn → yellow ring + dots on legal destinations only.
- Tap a dotted square → move within 150 ms, soft tone, last-move overlay.
- Tap elsewhere → wobble, no state change, pawn stays selected.

**S4 — Capture with a pawn.**
As a 6-year-old, I can take a piece the pawn can reach.
- Only diagonal enemy pieces get dots; the square straight ahead never does.
- Tapping a target removes it, chimes, and marks one token; remaining targets stay dotted.
- A 2-target puzzle cannot complete after 1; non-targets wobble and cost nothing.

**S5 — Mistakes feel okay.**
As a 6-year-old, a wrong tap doesn't punish me.
- Wobble + soft tone; no red X, buzzer, or lost star/life.
- After 2 misses, source square pulses, then one legal destination.
- The puzzle stays completable; no restart.

**S6 — See stars and progress.**
As a 6-year-old, I can see I did well and what's next.
- Celebration shows mascot, 1–3 filled stars, one "Next" control.
- Home star total rises; next tile unlocks; solved tiles show stars.
- Stars and unlocks match after force-stop and relaunch.

**S7 — Parent trusts it.**
As a parent, I can hand over the phone without worry.
- Full playthrough works in airplane mode.
- No `INTERNET` permission, ads, accounts, external links, or analytics.
- Parent-readable instructions on every puzzle; nothing blocks on network.

## 5. Prioritization rationale

- The pawn is the hardest piece: forward-only, diagonal-only capture, double-step, en passant, promotion. Getting it right makes every later piece content, not architecture.
- Mazes + captures test the thesis: **can a pre-reader complete a real-rules puzzle unaided?** Yes → Sprints 2–10 are expansion. No → we learn in week one.
- Unlock + stars + celebration closes the motivation loop early. Engine correctness can't be retrofitted, so perft gates merge.

## 6. Success metrics

| # | Metric | Target |
|---|---|---|
| 1 | Kid test: solve `maze-pawn-e2-e5` | 3/3 unaided, ≤ 3 min, 0 adult hints |
| 2 | Illegal moves accepted, all 12 puzzles | 0 |
| 3 | Puzzle data validation | 12/12: start correct, maze reachable in `maxMoves`, `targets` == legal captures |
| 4 | Perft | startpos d1–d4, Kiwipete d1–d3 exact |
| 5 | Tap accuracy | 20 taps, 0 misregistered, at 360 and 412 dp |
| 6 | Cold start to Home | < 2.5 s mid-range |
| 7 | Persistence | 3/3 survive force-stop |
| 8 | Build | tests + `assembleDebug` green, installs on emulator and phone |
| 9 | Safety | airplane playthrough passes, no `INTERNET` |

## 7. Risks and mitigations

| Risk | Mitigation |
|---|---|
| Engine subtlety (pins, en passant, promotion) ships wrong | Perft gates merge; cross-check pawn FENs with `python-chess`; no shortcuts |
| Squares too small (~45 dp at 360 dp width) | 44 dp floor, edge-to-edge board, no coordinates |
| Pre-reader misses "walk to the star" | Pulsing star, ghost demo, spoken line; kid-test day 3; if confused add an arrow, not text |
| Misfires deselect the pawn | Keep selection after a miss; big dots; 2-miss auto-hint |
| Audio/settings scope creep | 4 lines + 3 tones, no settings UI; settings recorded as WON'T |
| Bad puzzle data creates a locked dead end | Validation asserts solvability; never lock a puzzle whose predecessor is unsolvable |

## 8. Definition of Done

- [ ] Perft startpos d1–d4, Kiwipete d1–d3 exact; rules tests for fools/scholar's mate, en passant, both castles, promotion, stalemate, checkmate, FEN round-trip.
- [ ] 12 pawn puzzles load and pass data validation.
- [ ] Maze reachable in `maxMoves`; capture target set exact; no early completion; illegal destinations never offered.
- [ ] Home → Pack → Puzzle → Celebration → Pack; back works one level.
- [ ] Wobble, no failure state, 2-miss hint fires.
- [ ] 4 TTS lines + 3 tones play; parent text present.
- [ ] Stars persist and unlock next after force-stop.
- [ ] Airplane-mode playthrough; no `INTERNET`.
- [ ] Tests + `assembleDebug` green.
- [ ] Installed and played on emulator + phone; kid test logged; tagged `sprint-01`.

## 9. Handoff to developer

Build the slice, nothing more:

1. `engine/` — `Position`, `Move`, `Square`, `Piece`, `MoveGenerator`, `Fen`, `Perft`, `GameStatus` per contract, plus perft/rules tests.
2. `puzzles/` — JSON loader filtered to `packs[id=pawns]`; 12 puzzles; other packs ignored.
3. `data/ProgressStore` — `completed`, `stars`, `sound`, `voice` only.
4. `ui/` — Home (3 cards, 1 active), Pack (12 tiles, sequential unlock), Puzzle (board + maze/capture + wobble + hint), Celebration. `PuzzleViewModel` owns position, selection, misses, stars.
5. `audio/` — thin `TextToSpeech` wrapper (4 lines) + `ToneGenerator` (3 tones); fail silently without TTS.
6. `ChessieApp` — `Home → Pack → Puzzle → Celebration → Pack`, back one level.

**Ship when** the APK installs and a 6-year-old solves `maze-pawn-e2-e5` and `capture-pawn-1` with tap-tap only. **Do not** build knights, check, mate, maps, settings, or dailies — those are Sprints 2–7. Roadmap says 8 mazes; data has 6 — ship 6 unless extras validate.
