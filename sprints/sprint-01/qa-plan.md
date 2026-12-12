# Sprint 1 QA Plan — "Meet the Pieces"

QA lead · executes after dev handoff · debug build · references `docs/ARCHITECTURE.md`
and `tools/generate_puzzles.py`.

## 1. Goals and release gate

A 6-year-old can open the app, solve a pawn maze and a pawn capture puzzle by
tap-tap, get a celebration, and find the stars after a restart — with correct rules.

**Gate:** `./gradlew :app:testDebugUnitTest` green (full perft + all 133 puzzles);
`assembleDebug` installs and launches on `emulator-5554`; every P0 case in §4 passes;
zero open S1/S2; no crash in a 30-minute exploratory run; no `INTERNET` permission;
stars survive force-stop and process death. Other packs may be visible but not
playable.

## 2. Engine tests

### Perft (`PerftTest.kt`, exact nodes)

- startpos: d1 **20**, d2 **400**, d3 **8,902**, d4 **197,281**
- Kiwipete `r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1`:
  d1 **48**, d2 **2,039**, d3 **97,862**
- Pos3 `8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1`: d4 **43,238**
- Pos4 `r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1`: d3 **9,467**
- Pos5 `rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8`: d3 **62,379**

Use `applyUnchecked`; assert receiver unchanged.

### Targeted rules (`RulesTest.kt`, `FenTest.kt`)

- `pinned piece cannot leave the pin line` — `4r1k1/8/8/8/8/8/4B3/4K3 w - - 0 1`:
  `legalMovesFrom(e2)` empty.
- `castling through attacked square is illegal` — `r3k2r/8/8/1b6/8/8/8/R3K2R w KQkq - 0 1`
  (bishop b5 attacks f1): `e1g1` absent, `e1c1` present.
- `castling rights update` — Kiwipete after `a1b1` round-trips with only WQ cleared;
  blocked `r3k2r/8/8/8/8/8/8/R2QKN1R w KQkq - 0 1` has no `e1g1`.
- `en passant works` — `4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1`: `e5d6` legal,
  `isEnPassant`, d5 pawn removed.
- `en passant exposing king is illegal` — `k7/8/8/KPp4r/8/8/8/8 w - c6 0 1`:
  `b5c6` absent.
- `promotion offers four pieces` — `1n6/P7/8/8/8/8/8/K6k w - - 0 1`: `a7a8` yields
  Q/R/B/N; `a7b8` yields four capture-promotions.
- `fools mate` — `rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3`:
  `isCheckmate()`, no legal moves, status `CHECKMATE`.
- `stalemate` — `7k/5Q2/6K1/8/8/8/8/8 b - - 0 1`: `isStalemate()`, not in check,
  no legal moves.
- `checkmate detection` — scholars mate
  `r1bqkb1r/pppp1Qpp/2n2n2/4p3/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 0 4` is checkmate.
- `illegal move throws` — startpos `e2e5` via `apply`; origin FEN unchanged.
- `fen round trips` — startpos, Kiwipete, ep and castling FENs: `toFen()==input`;
  malformed/FEN with 63 squares throws `IllegalArgumentException`.
- `insufficient material` — K vs K, K+B vs K true; K+R vs K false.

## 3. Puzzle-data validation (`PuzzleDataTest.kt`)

Load via `PuzzleRepository`, not a copied string.

**Counts (hard assertions):** 133 total; pawns **12 = 6 maze + 6 capture**; knights 12,
bishops 11, rooks 10, queens 11, kings 12, check 15, mate1 50.

- `asset loads` — version 1, 8 packs, every pack has title/emoji/color.
- `ids unique` — 133 distinct; id prefix matches kind.
- `fens valid` — all parse in the Kotlin engine, `sideToMove==WHITE`; instruction and
  hint non-blank.
- `maze solvable within maxMoves` — BFS in **practice mode**: after each white move
  reset `sideToMove=WHITE` before generating (a naive engine BFS dies after move 1).
  Shortest path ≤ `maxMoves`; start holds the named piece; pawn mazes all `maxMoves==2`
  (e.g. `maze-pawn-e2-e5`, FEN `7k/8/8/8/8/8/4P3/K7 w - - 0 1`, path e2-e4-e5).
- `capture targets equal legal captures` — `set(targets)` equals legal captures from
  `start`, kings excluded; every target occupied by black; ≥2 targets; every other
  black piece is unreachable in one move (decoy). Spot: `capture-pawn-1` = `d5,f5`,
  `capture-pawn-3` = `c5,e5`.
- `check puzzles start in check` — `isInCheck(WHITE)`, not mate, ≥1 legal move, every
  listed solution legal.
- `mate1 solutions mate` — each listed move legal then `isCheckmate()`; the list equals
  all mating moves (generator enumerates all). No non-check puzzle starts in check.
- `python reference agrees` — run `tools/generate_puzzles.py` validation: 0 errors.

## 4. UI acceptance on `emulator-5554`

1080x2400 @ 420dpi, 51 dp squares, API 35.

```bash
export ADB=/opt/homebrew/share/android-commandlinetools/platform-tools/adb
$ADB install -r app/build/outputs/apk/debug/app-debug.apk
$ADB shell am start -W -n com.chessie.app/.MainActivity
$ADB exec-out screencap -p > sprints/sprint-01/evidence/NN-name.png
$ADB shell uiautomator dump /sdcard/ui.xml && $ADB pull /sdcard/ui.xml
```

Selector contract: testTags `square-e2`, `puzzle-card-<id>`, `hint-button`,
`star-count`, root `testTagsAsResourceId=true` (so uiautomator sees `resource-id`).
Tap center:
`x=left+(file+.5)*w/8`, `y=top+(7-rank+.5)*h/8` (a=0, rank 1 bottom).

- **U1 Launch:** cold start. Home shows mascot, stars "0", Pawn Party card, 3 worlds;
  no dialog/permission prompt; `TotalTime < 2500 ms`.
- **U2 Pack grid:** tap Pawn Party. 12 cells; #1 unlocked, 11 locked (taps ignored); back → home.
- **U3 Maze solve:** open `maze-pawn-e2-e5`. Tap e2 (ring, dots e3/e4), tap e4 (moves);
  tap e4 (select), tap e5 → celebration + 1 star.
- **U4 Illegal move:** from U3 start tap e2 then e5. No move, piece stays, wobble, star
  count unchanged, next tap works.
- **U5 Capture:** `capture-pawn-1`; tap e4 (select), tap c6 (decoy) → wobble, no token;
  tap d5, f5 → chime + token each, completion at 2/2.
- **U6 Hint after 2 misses:** `maze-pawn-a2-a5`; select a2, tap h4 twice. Both wobble;
  after the second, source square pulses then destination; Hint button always enabled.
- **U7 Celebration:** finish U3. Confetti/mascot, star total +1, Next/Back → pack with
  #2 unlocked; no double award.
- **U8 Star persistence:** `am force-stop com.chessie.app`, relaunch. Stars and unlock
  state retained.
- **U9 Process death:** solve partially, Home, `am kill com.chessie.app`, relaunch.
  No crash, earned stars intact, puzzle restarts or resumes consistently.
- **U10 Back nav:** puzzle→pack→home, one level each; progress preserved.

Evidence in `sprints/sprint-01/evidence/`.

## 5. Accessibility

- **TalkBack** (Settings → Accessibility, or `settings put secure
  enabled_accessibility_services`): every square announces color
  and piece ("e2, white pawn"); empty squares focusable; selection and legal
  destinations announced; no unlabeled clickable node in `ui.xml`.
- **Targets:** all tappable bounds ≥48×48 dp in `ui.xml`; board squares 51 dp here.
- **Contrast:** body text ≥4.5:1; icons and legal-move dot/ring ≥3:1 on both squares.
  Board pair `#F6E7C8`/`#8FBF7F` is ~1.7:1 — pass only if pieces have strong outlines
  and the dot is clearly visible on each square in a desaturated screenshot.
- **No color-only signals:** selection = ring + dot; last move = overlay; wrong tap =
  wobble + sound + hint; stars = shape + count.
- **Reduced motion:** `settings put global animator_duration_scale 0`, solve a puzzle;
  celebration appears (static ok), no stuck state.
- **Large font:** `font_scale` 1.3 and 2.0, restart; home, pack grid, instruction and
  celebration do not clip or overlap.

## 6. Performance and reliability

| Check | Pass |
|---|---|
| Cold start ×3 (`am start -W`) | < 2500 ms, no >1 s black frame |
| `dumpsys gfxinfo ... framestats` | <5% janky frames (emulator) |
| Rotate via `user_rotation` 0/1 | no crash, state intact (portrait-locked) |
| Home 60 s, foreground | no ANR, board state preserved |
| Airplane mode + full solve | identical, no network UI |
| `dumpsys package \| grep internet`, `aapt dump permissions` | no INTERNET |
| `dumpsys meminfo` after 5 puzzles | PSS <150 MB, no growth |
| `always_finish_activities=1` navigation | no crash, progress survives |

## 7. Exploratory charters

- **Rapid taps:** 20 taps at 100 ms across e2/e3/e4. No duplicate moves/stars, no crash.
- **Tap while animating:** during the 600 ms "Almost!" undo and celebration; inputs
  ignored or queued, never two moves.
- **Mid-puzzle back:** exit after one move, re-enter; puzzle restarts from FEN, no star
  lost (document it).
- **Airplane + emulator reboot:** assets and progress intact.
- **Large font + small display:** `wm size 720x1280`, font 2.0; board fits, buttons
  reachable.
- **Multi-touch:** two-finger tap two squares; no double selection/crash.
- **Locked pack:** tapping every locked world gives gentle feedback, never opens.
- **Replay solved puzzle:** no star inflation; celebration may repeat.

## 8. Severity and exit

| Sev | Definition | Example |
|---|---|---|
| S1 | Crash, data loss, unplayable, illegal move accepted, valid puzzle unsolvable | `e2e5` accepted; stars reset |
| S2 | Wrong chess result/data, broken core flow | mate not detected; capture needs a decoy; back exits app |
| S3 | Recoverable UI/audio/timing defect at default settings | clipped label, skipped animation |
| S4 | Cosmetic | 2 px misalignment |

**Exit:** clean install, U1–U10 + perft + counts pass, 0 open S1/S2, S3 fixed or
accepted by PM, evidence complete, report signed.

## 9. QA report template

```markdown
# Sprint 1 QA Report — <date>
Build <sha> · APK <size> · emulator-5554 1080x2400@420 · API 35 · font_scale <n> · TalkBack <on/off>

## Verdict: PASS / PASS WITH ISSUES / FAIL
| Area | Result | Evidence |
|---|---|---|
| Unit: perft / rules / puzzle data | x/y green | test log |
| U1–U10 | x/10 | evidence/*.png |
| Accessibility | per check | ui.xml, screenshots |
| Perf/reliability | metrics | gfxinfo, meminfo |
| Exploratory 30 min | charters, findings | notes |

## Metrics
cold start ___ ms · jank ___% · PSS ___ MB · puzzles 133/133 · persistence yes/no · replay inflation none/<n>

## Defects
| ID | Sev | Title | Steps | Expected vs Actual | Status |

## Sign-off
QA <name> · PM <name> · ready for sprint 2: yes/no · notes
```
