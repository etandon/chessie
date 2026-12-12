# Sprint 2 QA Report — "All the Pieces"

**Date:** 2026-12-12 · **QA:** QA lead · **Build:** working tree (Sprint 2 dev complete,
debug APK `app-debug.apk` 16,504,107 bytes)
**Device:** `emulator-5554`, API 35, 1080×2400 @ 420 dpi (51.4 dp squares), portrait
**Plan:** `sprints/sprint-02/qa-plan.md` · **Data:** `app/src/main/assets/puzzles/puzzles.json`

## Verdict: PASS WITH ISSUES (conditional)

The sprint gate is met on unit tests, build, permissions, data (137 = 12 per world) and the
executed UI sampling: all six worlds open, all six intro cards exist and replay, three worlds
were fully played (6 mazes + 1 capture each), 3+ target sliding captures work with decoys and
ghost pieces, per-pack sequential unlock holds, PLAY resumes the last-played world, and
stars/unlocks/introSeen survive force-stop. Two P2/S3 defects are open (pawn intro auto-shows;
celebration can be dismissed by a stray tap) and several cases were **not run** (rotation,
all-complete chip, reduced-motion, 1.3, offline, PSS/gfxinfo, TalkBack speech). No P0/P1.

## 1. Automated tests

`./gradlew :app:testDebugUnitTest --rerun-tasks --console=plain` → BUILD SUCCESSFUL (10 s).
Parsed from `app/build/test-results/testDebugUnitTest/*.xml`:

| Suite | Tests | Failures/errors |
|---|---|---|
| `PerftTest` | 6 | 0 |
| `FenTest` | 5 | 0 |
| `RulesTest` | 14 | 0 |
| `PuzzleDataTest` | 9 | 0 |
| `ProgressStoreTest` | 4 | 0 |
| `PuzzleViewModelTest` | 7 | 0 |
| **Total** | **45** | **0** |

Expected 45/0 — exact match. Perft values are asserted exactly (startpos 1–4, Kiwipete 1–3,
pos3–5); rules cover pins, castling, en passant, promotion, mates, stalemate, illegal `apply`,
FEN round-trip; puzzle tests assert 137, 12 per piece world, practice-mode maze solvability,
capture target equality (decoys/blockers), no illegal destinations, and star scoring.

## 2. Data and build

- Asset independently counted: 8 packs, **137** puzzles — pawns/knights/bishops/rooks/queens/
  kings **12 each = 6 maze + 6 capture**; check 15; mate1 50.
- Append-only verified: `git diff --numstat` on the asset = **48 insertions, 0 deletions**;
  the four new ids are `maze-bishop-a2-d1`, `maze-rook-c1-a2`, `maze-rook-a2-b1`,
  `maze-queen-b1-d2`. No existing id/FEN/target changed.
- `./gradlew :app:assembleDebug` → SUCCESSFUL; `adb install -r` → Success.
- Permissions: only `com.chessie.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (auto);
  **no `INTERNET`**.
- Clean state: `pm clear com.chessie.app` before testing (the pre-existing knight/bishop
  progress was discarded). Fresh install launched to 0 stars, all six worlds 0/12.

## 3. UI acceptance (sampled, `emulator-5554`)

| # | Case | Result | Evidence / notes |
|---|---|---|---|
| U1 | Home, six open worlds | **PASS** | 2×3 grid, all six active, no lock/“Coming soon”; Pawn Party has Sunny border + ▶ chip and desc “Pawn Party, 0 of 12 puzzles, **next**”; no dialog. qa2-01, qa2-26, qa2-34 |
| U2 | Every world opens | **PASS** | All six opened: correct title and **12 tiles** each, back returns Home. qa2-03/31/33 + dumps |
| U3 | Intro plays | **PASS WITH DEVIATION** | Auto-shown once for knights, rooks, bishops, queens, kings — **and pawns** (deviation, S2-01). Correct glyph/title/rule, demo board, “Try it!” enters first unfinished puzzle; seen persists (knights reopened straight to pack, also after relaunch). Animation itself not frame-verified. qa2-02/08/17/20/28/32 |
| U4 | Replay/skip | **PASS** | Pack ⓘ (`pack-info`, “How does this piece move?”) reopens the card (knights, pawns); ✕/Close returns to pack; Back on the overlay also closes and marks seen. qa2-16, qa2-36 |
| U5 | Maze + capture per world | **PASS (3 worlds)** | Knights: 6 mazes (3★ each) + `capture-knight-1` (3 targets, 2★). Bishops: 6 mazes + `capture-bishop-1` (2 targets, 2★). Queens: 6 mazes + `capture-queen-1` (3 targets, 2★). Pawns/rooks/kings not played. qa2-10/15/19/25 |
| U6 | 3+ targets, blockers | **PASS** | Queen capture: 3 targets (b8, e4, h6); decoy a3 wobbled, progress stayed 0 of 3; dots only on real targets (“can move here”); progress 2 of 3 then celebration. Knight/bishop decoys also rejected; captured pieces render dimmed with a gold ring and “already captured”. qa2-13/14/22/23/24 |
| U7 | PLAY resumes | **PASS** | After queens, Home PLAY opened **capture-queen-2** (queen c4, “Tap every piece the queen can take!”); identical after force-stop + relaunch. Fresh-install PLAY→pawns tile 1 not run. |
| U8 | Per-pack sequential unlock | **PASS** | Every pack starts tile 1 open, 2–12 locked; tapping locked tile 2 (kings) stayed in pack, no navigation; solving tile 1 unlocked tile 2 (celebration Next); six knight mazes unlocked capture tile 7; 2★ on tile 7 leaves tile 8 open. **0-star boundary not run** (a solve always awards ≥1★). qa2-03, qa2-33 |
| U9 | Chip follows progress | **PARTIAL** | Chip stayed on Pawn Party (first unfinished, 0/12) while knight/bishop/queen progressed — correct placement and “next” word label. Movement between worlds and the all-complete state were not exercised. |
| U10 | Persistence | **PASS** | After 60★: force-stop/relaunch → 60★, per-tile stars, pack badges, introSeen (knights opens pack directly), last-played world (PLAY → queens capture-2). Shared prefs confirm `completed` 21 ids, `stars:60`, `introSeen` six packs. qa2-26/27 |
| U11 | Back nav + rotation | **PARTIAL** | puzzle→pack→home one level each; intro→pack; celebration back→pack. **Rotation not run.** |

Also observed: “Try it!” and PLAY open a puzzle directly (not the pack) — by design S6.
Home star pill showed “You have 60 stars” and 60★ after three worlds (18+2 each).

## 4. Sprint 1 regression

- **QA-01 (large font): PASS, fixed.** At `font_scale 2.0`, Home (all six names wrap, no
  clip), pack (12 tiles, MAZES/CAPTURES headers), intro (title/subtitle/Try it fit), pawn maze
  (“Walk the pawn to the star!”), and knight capture (“Tap every piece the knight can take!”
  in 3 lines + “0 of 3”) all render fully. qa2-34/35/36/37/38. Font reset to 1.0 after;
  **1.3 not re-run**.
- **QA-02 (affordance contrast): PASS via cocoa outlines.** Measured: dot `#5B3A29` on light
  `#F6E7C8` **8.25:1**, on dark `#8FBF7F` **4.77:1**. Target ring fill `#EF6F6C` alone is
  2.40:1/1.39:1 and selected ring `#FFD166` 1.18:1/1.47:1, but both are now enclosed by a
  cocoa outline (`#5B3A29`, 1–3 px) giving the required ≥3:1 boundary; visually legible on
  both squares. Board pair is still 1.73:1 (by design; piece outlines carry it).
- **QA-04 (rapid taps / celebration): STILL PRESENT.** After the first knight maze solve, a
  single tap at (472,1658) — inside `celebration-next` bounds `[205,1512][875,1701]` — dismissed
  the celebration and advanced to puzzle 2. Reproduced once; no star loss.
- **QA-03/QA-05:** not re-measured this sprint.

## 5. Accessibility

- **Square labels:** 64/64 per board, e.g. “b1, white knight”, “d1, empty, star target”,
  “h3, black pawn, can move here”, “d3, black pawn, already captured”; empty squares
  focusable. No unlabeled clickable leaf found.
- **Intro card:** title/subtitle are text nodes; ✕ is “Close”; button is “Try it!”; pack ⓘ is
  “How does this piece move?”. Overlay container itself has no description (children carry
  it); TalkBack speech not recorded.
- **48 dp:** minimum clickable observed `star-count` 174×126 px = **48.0 dp**; `intro-close`
  126×126 px; world cards 318×273; `pack-info` 147×147; hint 168×168. Pass.
- **Next cue:** border + word “next” in the card description (not colour-only).
- **Star total:** “You have 60 stars”.
- **Not run:** reduced-motion intro (`animator_duration_scale` was 1; frame-diff attempt
  interrupted), TalkBack speech, font 1.3, colour-blind simulation.

## 6. Performance / reliability

- Cold start (`am start -W`, force-stop between): **1417 ms** (fresh install), **1217 ms**,
  **1224 ms** — all < 2500 ms. One “0 ms” sample was warm-start and is not counted.
- No crash/ANR observed during the session; celebration, captures, intros and navigation all
  stable.
- **Not run:** PSS (`meminfo`), jank (`gfxinfo`), offline/airplane, `always_finish_activities`,
  `logcat -b crash`, rotation. Emulator is SwiftShader, so jank would not be authoritative.

## 7. Defects and observations

| ID | Sev | Title | Repro / expected vs actual |
|---|---|---|---|
| **S2-01** | **P2 (S3)** | Pawn intro auto-shows on first entry, though it is specified as replay-only | `pm clear com.chessie.app` → launch → tap Pawn Party. Expected: pack screen (pawn intro only via ⓘ). Actual: “Pawns march forward” overlay auto-opens (qa2-28); Close/Try then proceeds. Code: `openPack()` auto-shows for every pack (`ChessieApp.kt`), no pawn exception; dev plan S2/S7 says non-pawn only. One extra skippable screen; no data loss. |
| **S2-02** | **P2 (S3)** | Celebration can be dismissed by a stray tap (carry-over QA-04) | Solve `maze-knight-b1-d1`; immediately tap (472,1658) (rank-2 board area, inside the Next hitbox `[205,1512][875,1701]`). Expected: inputs ignored ~400–600 ms. Actual: celebration closes, next puzzle opens (qa2-11). No star loss. |
| **S2-03** | **P3 (S4)** | “Next” chip overlaps the pawn emoji at font 2.0 | `font_scale 2.0` → Home. The ▶ chip sits over the Pawn Party chick (qa2-34); titles wrap but remain readable. Cosmetic. |
| **O-1** | Observation | Selected/target ring fill colours alone are <3:1 | Sunny 1.18–1.47:1, pink 1.39–2.40:1; pass relies on the cocoa outline. Do not remove the outline. |
| **O-2** | Observation | Home 12-dot progress row is not individually labeled | The card description carries “N of 12 puzzles”, so the information is available; dots are decorative. |
| **O-3** | Observation | Intro motion not proven | Static screenshots show the demo board and rule only; the frame-diff run was interrupted, so “animation plays” is unverified. |

Severity mapping used: P0=S1 blocker, P1=S2 critical, P2=S3 recoverable, P3=S4 cosmetic.

## 8. Not run (explicit)

U7 fresh-install PLAY→pawns tile 1; U9 chip movement between worlds and all-complete state;
U11 rotation; U8 0-star unlock boundary; blocker-hidden-behind-blocker capture; pawn/rook/king
world solves; per-world intro replay beyond knights/pawns; Intro reduced-motion and motion
frame check; font 1.3; TalkBack speech; offline/airplane; PSS, gfxinfo, crash-buffer, rotation
perf; QA-03/QA-05 re-check; perft/rules were run only via the unit suite (not individually).

## 9. Gate checklist

| Gate item | Result |
|---|---|
| Unit suite green | **Met** — 45/45 |
| Build + install on emulator | **Met** |
| No `INTERNET` | **Met** |
| 137 exact, 12/world (6+6), append-only | **Met** (+48/−0, 4 mazes) |
| QA-01 fixed | **Met** at 2.0 (1.3 not run) |
| QA-02 fixed | **Met** via cocoa outlines |
| All six worlds open; intro, mazes, captures, unlock, PLAY | **Met (sampled)** |
| 0 open S1/S2 | **Met** — two S3s open |
| Full U1–U11 execution | **Not met** — U9/U11 partial, some subcases not run |
| 45-min exploratory / no crash | **Partial** — long session, no crash; no formal 45-min charter |

## 10. Release recommendation

**Approve Sprint 2 for internal kid-testing/demo.** The piece curriculum is playable and
correct across the sampled worlds, data is exactly 137 and append-only, and the Sprint 1
blockers (QA-01, QA-02) are verified fixed.

Before a 6-year-old pilot/public beta:
1. Fix **S2-01** (pawn intro should not interrupt the first pawn entry; keep ⓘ replay).
2. Fix **S2-02** (400–600 ms input lock before celebration Next accepts taps).
3. Run the not-run set: rotation, reduced-motion + motion capture, offline, 1.3, PSS/gfxinfo,
   crash buffer, all-complete chip state, and a TalkBack speech pass.
4. Polish **S2-03** if the Home chip is kept at 2.0.

## 11. Evidence

`sprints/sprint-02/evidence/` (all `qa2-*`): qa2-01 home clean, 02 knights intro, 03 knights
pack, 04 back, 05–07 knight solve, 08 rooks intro, 09 knight dots (contrast), 10 celebration,
11 k2–k6 solves + stray-tap dismissal, 12 mazes done, 13 decoy, 14 ghost, 15 capture
celebration, 16 intro replay, 17 bishops intro, 18 bishops mazes, 19 bishop capture, 20 queens
intro, 21 queens mazes, 22 queen capture open (3 targets), 23 decoy, 24 2 of 3 + ghosts,
25 celebration, 26 home 60★, 27 relaunch, 28 pawn intro (S2-01), 31 pawn pack, 32 kings intro,
33 locked-tile tap, 34 font2 home, 35 font2 pack, 36 font2 intro, 37 font2 maze, 38 font2
capture instruction. XML dumps: qa2-01/02/03/04. (`s2-*.png` were pre-existing in the folder,
not produced by this run.)
