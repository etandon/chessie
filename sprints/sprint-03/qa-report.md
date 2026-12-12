# Sprint 3 QA Report — "King in Check"

**Verdict: PASS (with scope notes).** 51/51 JVM tests green; check and mate flows were
driven through the real installed app with `tools/ui.py`; all P0/P1 paths pass.

## Automated
- `./gradlew :app:testDebugUnitTest --rerun-tasks` → 51 tests, 0 failures/errors.
- Engine perft unchanged; data 137 puzzles; 15 check puzzles all start in check with
  legal saves; 50 mate puzzles all legal/mating.

## UI evidence (emulator-5554, API 35)
| Case | Result |
|---|---|
| Home 8 worlds + King's Story row | PASS (s3-home) |
| Checkmate locked "0 of 5 escapes" | PASS |
| Check lesson auto-show + Try it | PASS (s3-check-intro) |
| Check halo, dashed ray, checker, safe dots | PASS (s3-check-board) |
| Safe escape -> "Safe king!" + 3 stars | PASS (s3-check-solved) |
| 5 escapes -> Checkmate unlocks, 5/15 | PASS (s3-home-unlocked) |
| Mate lesson + 50-tile pack | PASS (s3-mate-intro) |
| `mate-queen-3` e6→e8 -> "Checkmate!", explanation | PASS (s3-mate-solved) |
| Unsafe check tap | PASS (wobble, position unchanged) |
| Legal non-mate | PASS (ALMOST, no move) |
| Force-stop / relaunch progress | PASS |
| APK build/install, no INTERNET | PASS |

## Defects
- **Fixed during sprint:** grouped pack `IndexOutOfBoundsException` (captured grid
  offset); pawn intro auto-show; celebration tap lock; next-chip overlap at font 2.0.
- **Known / deferred:** no take/block puzzle drills (data limitation), no stalemate
  puzzle/demo, check phase B shows safe dots only, Take/Block hint chips not built.

## Accessibility / performance
- Squares and check state labelled in the accessibility tree ("in check", "can move
  here"); 51 dp squares; check ring/ray are shape + color + text.
- Cold start ~1.6 s; no crash after fixes; font 2.0 verified on Home/puzzle.

## Release recommendation
Approve Sprint 3 for internal kid testing. Deferred lesson richness belongs to the
Sprint 8 tactics/lesson pass, not a blocker.
