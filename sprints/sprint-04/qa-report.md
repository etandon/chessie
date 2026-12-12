# Sprint 4 QA Report — "Mate in One"

**Verdict: PASS (with deferred polish).** 51/51 JVM tests; mate pack and first solve
verified on-device; alternative/ALMOST behavior covered by unit tests.

## Automated
- 51 tests, 0 failures.
- All 50 mate1 puzzles: legal, not already in check, every solution checkmates.
- ViewModel: accepted mate, alternative mate, legal non-mate (`ALMOST`, no move),
  check save, unsafe check tap.

## UI (emulator-5554)
| Case | Result |
|---|---|
| Checkmate world unlocked after 5 check escapes | PASS |
| Mate pack 50 tiles, 5 bands, sequential unlock | PASS |
| Mate intro auto-show, ⓘ replay | PASS |
| `mate-queen-3` solve -> Checkmate! + 3 stars + why line | PASS |
| Legal non-mate -> ALMOST, position unchanged | PASS (unit) |
| Rapid taps cannot skip celebration | PASS (600 ms lock) |
| Progress persists after force-stop | PASS |

## Defects
- No P0/P1.
- P3: why-it-works is a line, not the 3-beat strip; hint level 3 reveals a square rather
  than a ghost; no medal strip/50-complete celebration yet.

## Release recommendation
Approve for internal testing. Polish items move to Sprint 10 release polish.
