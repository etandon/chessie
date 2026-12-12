# Sprint 3 QA Plan — "King in Check"

**Gate:** 50 JVM tests green; 15 check puzzles start in check with legal escapes; the first 5
mate-in-one puzzles accept a real mate and reject legal non-mates; all Sprint 1/2 flows
regress clean; no P0/P1.

## 1. Automated tests

Run `./gradlew :app:testDebugUnitTest --rerun-tasks`, expect **50 tests**:

- Engine perft unchanged: startpos 20/400/8,902/197,281; Kiwipete 48/2,039/97,862;
  positions 3–5 exact.
- Puzzle data: 137 total; check pack 15; every check FEN is in check, not mate, has ≥1
  legal save, and every listed solution is legal.
- Mate intro order: `mate-queen-3`, `mate-queen-1`, `mate-queen-2`, `mate-queen-4`,
  `mate-queen-5` exist and each listed solution is checkmate.
- ViewModel:
  - check starts with the king selected, `checkerSquare()` is the rook,
  - any safe king move solves with 3 stars,
  - an unsafe square misses, keeps selection, position unchanged,
  - mate accepts the listed mate and an alternative mate,
  - mate rejects a legal non-mate without moving the board.
- Regression: all 45 Sprint 1/2 tests still pass (pawn flow, capture ghosts,
  ProgressStore lastPack/introSeen).

## 2. Data checks

- `check` pack: 15; no white piece other than the king; all four `solutions` entries
  legal. Note this means Take/Block are taught by the intro, not drilled.
- `mate1`: 50; every `solutions` entry legal and checkmate; first 5 displayed in the
  order above; remaining 45 stay loaded but hidden in this sprint.
- No JSON edits in Sprint 3.

## 3. UI acceptance (emulator-5554, clean install)

- **U1 Home:** 8 worlds, third "THE KING'S STORY" row, Checkmate! card locked with
  "0 of 5 escapes", all six piece worlds still open, next chip correct.
- **U2 Check intro:** first entry to King in Check auto-shows the lesson (caption mentions
  move/block/take); close; re-entry does not auto-show; ⓘ replays.
- **U3 Check board:** king pre-selected; amber/Sky halo + Cocoa ring + dashed attack ray
  from the checker; safe kings moves show dots; instruction says "Your king is in check".
- **U4 Escape:** tap a safe square -> "Safe king!" celebration, stars, next tile unlocks.
- **U5 Unsafe tap:** tap an attacked king square -> wobble, position unchanged, selection
  kept, no star change.
- **U6 Hint:** after 2 misses, source pulse then a safe destination; manual hint too.
- **U7 Gate:** solve 5 check puzzles -> Home Checkmate! unlocks; label shows "5 of 5";
  card becomes tappable. Before 5, tapping shows a gentle spoken nudge and does not open.
- **U8 Mate intro:** auto-shows once, "Checkmate!" + queen movement demo.
- **U9 Mate solve:** `mate-queen-3` queen e6 -> e8 (or c8) -> "Checkmate!" celebration.
- **U10 Non-mate:** queen e6 -> f7 (legal, not mate) -> gentle miss, board unchanged,
  selection kept, no solve.
- **U11 Persistence:** force-stop/relaunch keeps check stars, mate unlock, last pack;
  PLAY resumes the last world.
- **U12 Font 2.0:** Home 8 cards, check instruction, mate instruction, intro card all
  fully readable.
- **U13 Back nav:** puzzle -> pack -> home; intro close returns to pack.

## 4. Accessibility

- Every square has a content description; checking king reads "in check"; checker reads
  its piece and the ray; safe moves read "can move here".
- No color-only meaning: halo + ring + dashed ray + words; mate uses 🎉 + words.
- Targets ≥48 dp (squares ≥44 dp + slop), hint 64, back 56.
- TalkBack spot-check on the check and mate screens; reduced-motion spot-check.

## 5. Performance/reliability

- Cold start < 2.5 s; no crash/ANR during check/mate flows; board with ray renders
  without jank on the emulator (SwiftShader caveat).
- Airplane mode, force-stop, process death, rapid taps on celebration Next (600 ms lock).

## 6. Severity / exit

S1 crash/illegal move/checkmate accepted as non-mate; S2 wrong gate/unlock, missing check
indicator; S3 copy/contrast; S4 polish. Exit when T1–T5 and U1–U13 pass, no S1/S2, and the
QA report records evidence.

## 7. Report template

`# Sprint 3 QA Report`
Verdict, test table, U1–U13 table, defects table, a11y/perf, deviations, release
recommendation, evidence list.
