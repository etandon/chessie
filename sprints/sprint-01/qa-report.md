# Sprint 1 QA Report — "Meet the Pieces"

**Date:** 2026-12-12 · **QA:** QA lead · **Build:** working tree `f9ecfed` + uncommitted
Sprint 1 changes · `app-debug.apk` 16,474,250 bytes (0.1.0)
**Device:** `emulator-5554`, Android API 35, 1080×2400 @ 420 dpi (51.4 dp squares)

## Verdict: PASS WITH ISSUES

Sprint 1 acceptance 1–7 all pass. The engine is correct across the full perft table,
all 133 bundled puzzles validate, all 12 pawn puzzles were solved through the UI, and
stars/unlocks survive force-stop and process death. No P0/P1 defects. Two P2
accessibility defects and three P3 observations are listed in §7; none blocks the
Sprint 1 exit, but the P2s should be fixed before a public/kid pilot.

## 1. Automated tests

Command: `./gradlew :app:testDebugUnitTest --rerun-tasks --console=plain` → BUILD
SUCCESSFUL (9 s). Parsed from `app/build/test-results/testDebugUnitTest/*.xml`:

| Suite | Tests | Failures/errors |
|---|---|---|
| `PerftTest` | 6 | 0 |
| `FenTest` | 5 | 0 |
| `RulesTest` | 14 | 0 |
| `PuzzleDataTest` | 9 | 0 |
| `ProgressStoreTest` | 3 | 0 |
| `PuzzleViewModelTest` | 7 | 0 |
| **Total** | **44** | **0** |

Perft values checked exactly: startpos d1–d4 (20 / 400 / 8,902 / 197,281), Kiwipete
d1–d3 (48 / 2,039 / 97,862), position 3 d4 (43,238), position 4 d3 (9,467), position 5
d3 (62,379). Rules tests cover pins, castling through check, castling rights, en
passant (including the exposure case), four-way promotion, fools/scholar's mate,
stalemate, illegal-move throw, and immutability. Puzzle tests assert 133 total,
pawns 12 = 6 maze + 6 capture, unique ids, white-to-move FENs, practice-mode maze
solvability, capture targets == legal captures (including decoys), check saves, and
that every mate1 solution is mate and the solution set is complete.

**Re-run/regen dependability:** tests are deterministic; puzzle generator was not
re-run (the committed asset is the source of truth and passed validation).

## 2. Build, install, permissions

- `./gradlew :app:assembleDebug` → SUCCESSFUL; APK installed with `adb install -r`.
- `aapt2 dump permissions`: only the auto-generated
  `com.chessie.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. **No `INTERNET`.**
  `dumpsys package | grep -i internet` also empty; manifest has no permission entries.
- Airplane mode (`airplane_mode_on=1`, Wi-Fi/data off) confirmed unreachable
  (`ping 8.8.8.8` → “Network is unreachable”). Two puzzles were solved offline
  (qa-24/25/26) with identical behaviour.

## 3. UI acceptance (U1–U10)

| # | Result | Evidence / notes |
|---|---|---|
| U1 Launch | **PASS** | Cold start 971–1,342 ms (median 1,179); mascot, “Chessie”, PLAY, 0 stars, Pawn Party + 3 worlds visible; no dialog/permission prompt. qa-01 |
| U2 Pack grid | **PASS** | Exactly 12 tiles, in order: 6 maze then 6 capture. Initially #1 unlocked, #2–12 locked; locked taps do not navigate (qa-22). Cards expose “Puzzle n, no stars[, locked]”. qa-02 |
| U3 Maze solve | **PASS** | `maze-pawn-e2-e5`: tap e2 → yellow ring + dots e3/e4; tap e4 moves; reselect e4 → dot e5; tap e5 → celebration, **3 of 3 stars**. qa-03–06 |
| U4 Illegal move | **PASS** | From e2, tapping e5 does not move; pawn stays e2, selection and legal dots remain; no crash, no star change. qa-10 |
| U5 Capture | **PASS** | Capture puzzles pre-select the pawn and ring only real targets. `capture-pawn-1`: tap decoy c6 → wobble, progress stays “0 of 2”; tap d5 → “1 of 2” + token; tap f5 → celebration (2 stars due to one miss). qa-15–18 |
| U6 2-miss hint | **PASS** | `maze-pawn-a2-a5`: two wrong taps on h4; on the 2nd miss source a2 and destination a4 pulse blue. Manual Hint always enabled and does the same. qa-11–13, qa-37 |
| U7 Celebration | **PASS** | Mascot + “You did it!”, filled star row, “Next ▶”, spoken-praise button. Next advances to the **next puzzle** (last puzzle → pack); stars increment once, replay does not inflate. qa-06, 14, 35 |
| U8 Star persistence | **PASS** | 19 stars before `am force-stop`, 19 after cold relaunch; final 32 stars after relaunch. Unlock state (through completed puzzle) preserved. qa-19 |
| U9 Process death | **PASS** | PID 9870 while in a capture puzzle → HOME → `am kill` → PID gone → relaunch cold (1,220 ms), 19 stars intact, no crash. qa-20/21 |
| U10 Back nav | **PASS** | Puzzle → pack → home, one level each; second back exits to launcher. Puzzle material resets to start on re-entry (0 of 2, qa-34); earned stars remain. |

Completion pass: all 12 pawn puzzles were played to completion through the UI
(6 mazes, 6 captures), yielding [3,2,3,3,3,3,2,3,3,3,1,3] stars = **32**; every tile
shows stars and none remains locked (qa-36). This exceeds the plan’s minimum (one maze
+ one capture) and also verifies sequential unlock end-to-end.

**Execution deviations (not app defects):**
- `capture-pawn-1` (tile 7) cannot be opened directly from a clean state because
  sequential unlock is working as designed. I solved tiles 1–6 first, which unlocked 7.
- Next goes to the next puzzle rather than back to the pack, as the QA plan assumed.
- A clean maze solve awards **3** stars (roadmap scoring), not the plan’s “+1 star”.
- Audio (TTS lines/tones) cannot be captured with the available tooling; speaker
  controls exist and call the TTS layer, but this was not verified by ear.

## 4. Accessibility

- **Square labels:** 64/64 squares have non-empty `content-desc`, e.g.
  “e2, white pawn”, “e5, empty, star target”, “d5, black rook, can move here”,
  “e2, white pawn, selected”. Selection and legal destinations are announced.
- **Other labels:** “You have 32 stars”, “Puzzle 1, 3 stars”, “Puzzle 12, no stars,
  locked”, “Pawn Party, 12 puzzles”, “Jumping Knights, locked, coming soon”,
  “Back to puzzles”, “Hear the instruction”, “Hint”, “3 of 3 stars”, “Hear the praise”.
  There is no unlabeled actionable leaf; several clickable containers carry their label
  on a child node (see limitation below).
- **Target size:** no clickable node below 48 dp in any audited screen. Minimum is
  `celebration-speaker` at 126×126 px = **48.0 dp**; squares are 135 px = **51.4 dp**;
  Hint 168 px, Back 147 px.
- **Contrast (WCAG 2.1, sampled pixels):** body text on cream 9.47:1; text on warm
  yellow 8.4:1. **Legal-move dot fails 3:1**: 2.74:1 on light squares, 2.24:1 on dark
  (`Cocoa` at 55 % over the two board colours). Capture-target ring ≈1.34:1; selected
  square ring ≈1.1–1.5:1; the two board colours are 1.73:1 apart. Shapes, piece
  outlines, star tokens and text labels provide redundant cues, but the primary
  legal-move dot is below the non-text contrast bar (QA-02).
- **No colour-only signals:** pass — dots/rings + target star, selected ring + spoken
  “selected”, capture ring + four star tokens, textual “0 of 2”, wobble + tone + hint.
- **Reduced motion:** with all animation scales = 0 a full capture solve still showed
  a complete celebration, no stuck state (qa-32).
- **Font scale:** 1.3 passes (qa-30); **2.0 truncates the instruction** — e.g.
  “Tap every piece the pawn can take!” renders as “Tap every piece the pawn can”
  (QA-01). Home world cards also lose their subtitle lines at 2.0.
- **Limitation:** the accessibility tree was inspected with uiautomator; TalkBack
  speech output was not recorded. All labels are present in the tree, but a manual
  TalkBack pass is still required before claiming spoken-label acceptance. Several
  button labels live on child nodes rather than the clickable parent; Compose merging
  should expose them, but this is unverified by speech.

## 5. Performance and reliability

| Check | Result |
|---|---|
| Cold start (`am start -W`, force-stop before each) | 971, 1,073, 1,103, 1,179, 1,220, 1,327, 1,342 ms — all < 2,500 ms |
| Jank (`dumpsys gfxinfo`) | 27.05 % janky (684 frames) and 31.16 % (337 frames); p50 32–34 ms |
| Memory (`dumpsys meminfo` after full pack) | PSS 104,693 KB (~102 MB) < 150 MB |
| Rotation | image remains 1080×2400 portrait; no crash; state retained (qa-23) |
| Background / process death | no ANR; killed process restarts cleanly, stars intact |
| Crash log | `logcat -b crash` empty; no `FATAL EXCEPTION`/`ANR in com.chessie` |
| Offline | full solve flow works; no network UI; no INTERNET permission |
| Rapid taps | 20 taps at ~100 ms caused no crash/corruption; see QA-04 |

Jank must be read with the environment: the emulator renders through **SwiftShader
(software) ANGLE/Skia**, so 30 % jank is not representative of a phone GPU. It is a
real signal that the always-on pulsing board animation is expensive, but the <5 %
target cannot be fairly judged here (QA-03).

## 6. Edge cases / exploratory charters

- Rapid taps across d5/f5/e5 while a capture puzzle was open: puzzle solved with 3
  stars, then subsequent taps landed on the celebration’s Next button and advanced to
  the next puzzle. No duplicate stars, no crash (qa-31/32).
- Tapping during celebration only triggers Next; no double-award path found.
- Mid-puzzle back resets the puzzle to its FEN and does not keep a partial star
  (qa-33/34).
- Airplane mode + force-stop/relaunch: assets and progress intact.
- Multi-touch/second finger was not separately instrumented; single-pointer tap
  handling and `detectTapGestures` make double selection unlikely, but not proven.
- Locked world and locked tile taps give a spoken nudge (“Coming soon!” /
  “Finish the one before!”) and do not navigate.

## 7. Defects and observations

| ID | Severity | Summary | Repro / expected vs actual |
|---|---|---|---|
| QA-01 | **P2** | Instruction text truncates at font scale 2.0 | `settings put system font_scale 2.0`; force-stop; launch; Pawn Party → any puzzle. Expected full “Tap every piece the pawn can take!”; actual “Tap every piece the pawn can” (third line clipped by the 2-line max; star row follows). 1.3 is fine. Evidence qa-29 vs qa-30. Home card subtitles also disappear at 2.0 (qa-27). |
| QA-02 | **P2** | Legal-move dot and selection/target rings below 3:1 non-text contrast | Measured on qa-12: dot on light 2.74:1, on dark 2.24:1 (Cocoa 55 %); pink target ring ≈1.34:1; selected yellow ring ≈1.1–1.5:1; board squares 1.73:1. Expected ≥3:1 for the affordance that tells a pre-reader where the piece can go. Suggested fix: raise dot alpha to ~75 % (or add a dark outline), and give target/selection a darker outline. |
| QA-03 | **P3** | Jank 27–31 % measured on `emulator-5554` | `dumpsys gfxinfo ... reset`, open pack → puzzle → select → back; gfxinfo reports 105/337 janky frames, p50 34 ms. Emulator is SwiftShader; re-measure on a physical device before treating as an app defect. |
| QA-04 | **P3** | Rapid taps can skip the celebration | Solve a capture while tapping quickly; subsequent taps on the “Next” area dismiss the celebration and open the next puzzle. No star/data loss; a child may miss the reward animation. Consider a short input lock (~400–600 ms) before Next accepts taps. |
| QA-05 | **P3** | No ghost-pawn demo / target sparkle promised by PM story S2 | On puzzle open, the star target pulses (blue ring) but no ghost-pawn path demo or sparkle burst exists (no code path found). Target star pulse is present; demo is not. Product gap, not a crash. |

No P0/P1 defects. The engine never accepted an illegal move in UI or tests; wrong
taps are recoverable and non-punitive.

## 8. Limitations / deviations from plan and PM

- Emulator is **API 35**, while PM DoD asks for an API 36 emulator; only API 35 was
  available. compileSdk/targetSdk are 36.
- QA plan expected `capture-pawn-1` to be directly openable; sequential unlock made
  that impossible by design, so I unlocked it by solving tiles 1–6 first.
- QA plan expected Next → pack and +1 star; actual Next → next puzzle and 3/2/1 star
  scoring. Both are internally consistent and preferable.
- Roadmap/PM SHOULD of 8 pawn mazes is **6** in the shipped data (12 pawn puzzles
  total, matching ARCHITECTURE). Not a QA failure against the Sprint 1 acceptance.
- No developer handoff summary file existed; deviations above were checked against
  PM/UX/architecture documents and observed behaviour.
- Audio/TTS was not audibly verified; no audio-capture path was available.

## 9. Release recommendation

**Approve Sprint 1 for internal kid-testing / demo.** Gate conditions (44/44 tests,
full perft, 133 puzzles, 12 UI puzzles, persistence, offline, no INTERNET, no crash)
are met. Before a public beta or a 6-year-old pilot:

1. Fix QA-01 (large-font clipping) and QA-02 (dot/ring contrast).
2. Re-run performance on a physical device; if jank remains, throttle the pulsing
   animations.
3. Do a manual TalkBack pass with speech, including the celebration and pack.
4. Decide whether the ghost-pawn demo and the 8th/7th maze are in Sprint 2 scope.

## 10. Evidence

`qa-01-home`, `qa-02-pack`, `qa-03-puzzle-open`, `qa-04-e2-selected`,
`qa-05-after-e2e4`, `qa-06-celebration`, `qa-07-pack-after-solve`,
`qa-08-pack-unlocked`, `qa-09-home-3stars`, `qa-10-illegal-move`, `qa-11-miss1`,
`qa-12-miss2-hint`, `qa-13-hint-pulse`, `qa-14-celebration-2stars`,
`qa-15-capture-open`, `qa-16-capture-decoy`, `qa-17-capture-1of2`,
`qa-18-capture-celebration`, `qa-19-home-total`, `qa-20-midpuzzle`,
`qa-21-after-process-death`, `qa-22-locked-tap`, `qa-23-rotation`,
`qa-24-offline-home`, `qa-25-offline-replay-celebration`,
`qa-26-offline-capture-solved`, `qa-27-font2-home`, `qa-28-font2-pack`,
`qa-29-font2-puzzle`, `qa-30-font1.3-puzzle`, `qa-31-rapid-taps`,
`qa-32-reduced-motion-celebration`, `qa-33-midpuzzle-1of2`,
`qa-34-midpuzzle-back-reset`, `qa-35-pack-complete-celebration`,
`qa-36-pack-all-done`, `qa-37-manual-hint`, `qa-38-final-home`.
All in `sprints/sprint-01/evidence/`.
