# Sprint 11 QA Plan — UX / Review-Solution Flow

**Role:** pre-build risk-based test plan. No app/test edits or builds run yet.
**Target:** emulator-5580; `chessie/`; baseline: 157 puzzles, 56 unit tests, no INTERNET.
**P0 user requirement:** after a correct solve (especially Checkmate/MATE1), celebration must
offer a way to **review the solution**; review shows the solved board, last move/solution,
and explanation, and allows returning to celebration or continuing.

> Parallel docs `sprint-11/plan.md` / `ux.md` were not present at authoring; align IDs/labels
> to them when they land. New test tags below assume `celebration-review`, `review`,
> `review-back`/`review-close`, `review-next`; flag missing tags as P1 testability defects.

## Scope & Risk Matrix

| Area | Risk | Why / Code touchpoint |
|---|---|---|
| Chess rules | High | Engine untouched ideally, but review board replays a solved position. Re-run perft + all 157 puzzle validators. |
| Solve detection | High | MATE1 accepts any real mate, not only `solutions`; review must show **actual move** (`lastMove`), not assume `solutions[0]`. |
| Review state | High | Today celebration/review would live in `ChessieApp` local `remember` state; `PuzzleScreen` creates a fresh `PuzzleViewModel(puzzle.id)`. Re-entering `Screen.Puzzle` can reset to an **unsolved** board. Prefer preserved solved snapshot / explicit review state. |
| Next / Back | High | Existing `BackHandler`: intro -> celebration clears to `Screen.Pack` -> puzzle to Pack. Review branch must precede celebration; Back in review = celebration, Back in celebration = pack/daily consistently. |
| Daily puzzle | High | `isDaily`: no Next, label `Home ▶`, records `recordDailySolve`. Review must not lose daily state or route to next pack puzzle. Existing celebration Back routes daily to Pack (inconsistent) — verify/fix. |
| Progress | Med | `recordSolve` runs in `onSolved`; review/back/re-enter must not double-record stars/stickers or re-fire `onSolved`. Review must not unlock next puzzle until actually solved. |
| Audio / voice | Med | `PuzzleScreen` speaks instruction; celebration speaks flush; speaker replay. Review speech must respect `sound`/`voice` settings, not overlap, and have a replay button. |
| Accessibility | High | New buttons need TalkBack labels/roles/48dp targets; board squares already labelled; focus order logical; review explanation readable. |
| Reduced motion / contrast | Med | Confetti skipped under `LocalReducedMotion`. Review board must honor `LocalHighContrast`; no new unscoped loops/animations. |
| Small screen / font | Med | Celebration card is fixed `Column` (max 340dp, 0.88 width); extra Review + Next buttons can overflow on 360x640 / large font. Verify scroll/no clipping. |
| Offline / privacy | High | Must remain zero INTERNET permission; airplane-mode full flow; no new dependencies/network assets. |
| Build / release | Med | Debug tests/build and release assemble/install as in Sprint 10. |

## Automated Unit Tests (JVM, add/run)

Add pure tests where possible; if review is UI-local, extract a small pure state holder/reducer
so transitions are unit-testable without Compose instrumentation.

| ID | Test | Expected |
|---|---|---|
| QA-01 | Existing suite `./gradlew :app:testDebugUnitTest` | 56+ tests, 0 failures; 157 puzzle/data/perft validators green. |
| QA-02 | Full MATE1 solve via ViewModel (`mate-queen-3` e6->e8) | `solved`, `solveStars=3`, `lastMove=e6-e8`, `position.isCheckmate()`, further taps `IGNORED`, review data exposes actual move + nonblank explanation. |
| QA-03 | Alternative MATE1 solve (`mate-queen-3` e6->c8) | Review uses actual move `e6-c8` (and highlights from/to), not a hardcoded first solution. |
| QA-04 | Explain review data for all kinds (MATE1, TACTIC, CHECK, MAZE, CAPTURE) | MATE1/TACTIC use `puzzle.explanation`; CHECK/MAZE/CAPTURE synthesize nonblank age-6 explanation; no empty text. |
| QA-05 | Review state transitions (new controller/reducer) | celebration -> review -> celebration -> review; celebration -> review -> next puzzle; review -> next; review while daily -> Home; Back from review -> celebration; Back from celebration -> Pack/Home. No stale state between puzzles. |
| QA-06 | Solved-board preservation | Opening review after solve retains post-move position, `lastMove`, `solveStars`, stars, found targets/ghosts; not recreated unsolved; board taps ignored. |
| QA-07 | Progress idempotence | One solve = one `recordSolve`; celebration<->review and Back/Next do not add stars/stickers; new puzzle solve records once; daily solve records streak once; replay daily same day no double streak. |
| QA-08 | Next / Back state matrix | MATE1 middle puzzle: Next advances in `MATE_INTRO_ORDER`/display order; last puzzle: Next/Back ends at Pack; daily: Next -> Home; Back from review -> celebration; Back from celebration daily -> Daily or Home consistently (spec decision). |
| QA-09 | Persistence unaffected | Best stars kept when replaying (e.g. 3 then 1 stays 3); sound/voice/motion/contrast survive reset; introSeen; stickers; lastPack. |
| QA-10 | Static privacy/build check | Manifest has no `INTERNET`; merged debug/release manifest permission list clean; release assemble succeeds. |

## Manual / Emulator Checks (emulator-5580)

Shared setup:
```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17
export ANDROID_HOME=/opt/homebrew/share/android-commandlinetools
ADB=$ANDROID_HOME/platform-tools/adb
# from chessie/: ./gradlew :app:testDebugUnitTest && ./gradlew :app:assembleDebug
$ADB -s emulator-5580 install -r app/build/outputs/apk/debug/app-debug.apk
$ADB -s emulator-5580 shell am force-stop com.chessie.app
$ADB -s emulator-5580 shell monkey -p com.chessie.app 1
# capture: $ADB -s emulator-5580 exec-out screencap -p > QA-XX.png
# dump:    $ADB -s emulator-5580 shell uiautomator dump /sdcard/ui.xml && $ADB -s emulator-5580 pull /sdcard/ui.xml
```
Use `uiautomator dump` + `input tap` on resource-ids (test tags are resource ids via
`testTagsAsResourceId`; fall back to visible text/bounds if tag missing). Record XML alongside
each screenshot. To reach locked MATE1 quickly, use a seeded debug prefs/play-through as
permitted by the known test-tag flow (note method in evidence README).

| ID | Steps | Expected | Evidence |
|---|---|---|---|
| QA-11 | Seed/unlock MATE1; open `mate-queen-3` (or first mate); solve e6->e8. | Checkmate celebration appears: title `Checkmate!`, 3 stars, praise, speaker, **Review** and **Next** visible. Stars/speech/audio play once. | `QA-11-celebration-mate.png` + XML + logcat `ChessieAudio`. |
| QA-12 | Tap Review on QA-11. | Celebration dismisses; solved board visible with mate position, last move highlighted (e6/e8), explanation text visible, non-interactive board (tap square does nothing). | `QA-12-review-board.png` + XML. |
| QA-13 | From review tap Back/Close. | Returns to celebration; stars/Next still available; progress unchanged; no duplicate star sound. | `QA-13-review-back.png` + prefs dump. |
| QA-14 | Re-open Review, tap Continue/Next. | Advances to correct next puzzle in pack order (or ends at Pack after last); review/celebration gone; new board resets instruction/hint/selection. | `QA-14-review-next.png`. |
| QA-15 | Repeat QA-11; press Android Back on celebration. | Per spec: returns to Pack (or Daily/Home for daily) without crash; no stuck review overlay; progress saved. | `QA-15-celebration-back.png`. |
| QA-16 | Repeat QA-12; press Android Back while in review. | Returns to celebration (NOT Pack/Home puzzle skip); repeated Back then follows celebration rule. | `QA-16-review-system-back.png` + logcat. |
| QA-17 | Repeat Review flow for CAPTURE, MAZE, CHECK, TACTIC puzzles. | Review available for all; each shows solved board/last move or captured targets + synthesized explanation; no blank explanation; TACTIC explanation shown. | `QA-17-kind-{capture,maze,check,tactic}.png`. |
| QA-18 | Daily puzzle: open Daily -> Play -> solve; check celebration. | Daily celebration: no Next, `Home ▶`, Review offered; tapping Review shows solved board; returning/next completes to Home; Daily screen shows done, streak +1, today's date marked, sticker count updated. Repeat Back path. | `QA-18-daily-*.png` + prefs XML. |
| QA-19 | After QA-18, replay same daily puzzle; also kill/relaunch app. | No double streak; best stars retained; Home/Daily/stickers/pack tiles reflect saved progress after cold start. | `QA-19-persist.png` + prefs. |
| QA-20 | Parent gate -> Settings: enable Calm motion + High-contrast; solve MATE1; Review; visit celebration/review. | No confetti/pulsing; board squares use high-contrast colors and highlights remain distinguishable; Review layout clear. | `QA-20-calm-contrast-*.png`. |
| QA-21 | Small screen/large font: verify on 360x640 (or `adb shell wm size 720x1280` / density if emulator differs) and font scale 1.3; celebration with Review + Next; review on MATE1 with long explanation. | Both buttons reachable, no clipping/overlap, explanation wraps/scrolls, 48dp+ touch targets. Restore `wm size reset`/font scale. | `QA-21-small-*.png` + XML bounds. |
| QA-22 | TalkBack: enable, navigate celebration -> Review -> review -> Back/Next, plus board squares. | Readable labels/roles for Review, Next, speaker, Back/Close; explanation read; board square labels still present; focus does not trap behind modal overlay. | `QA-22-talkback.txt` (event/screenshot) + XML content-desc. |
| QA-23 | Voice/sound off in Settings; solve + review via speaker buttons. | No TTS/audio when disabled; toggling on restores; review replay speaker respects voice; no crash if TTS unavailable. | `QA-23-audio-settings.txt` + logcat. |
| QA-24 | Offline/airplane mode + clear network; full solve->review->next, daily. | All flows work offline; no network exceptions/dialogs. | `QA-24-offline.png` + logcat. |
| QA-25 | Regression: Home map, all 9 islands, pack grid, intro overlay (first visit + info button), puzzle back/hint/speaker, hint/miss/almost feedback, stars shown, reset dialog, stickers, settings toggles. | All existing flows unchanged; existing tags (`play-button`, `world-*`, `puzzle-card-*`, `pack-back`, `puzzle-back`, `hint-button`, `speaker-button`, `settings-*`, `daily-*`, `sticker*`) work. | `QA-25-regress-*.png` log. |
| QA-26 | Crash/log scan for full session. | No FATAL EXCEPTION / ANR; clean logcat around solve/review transitions. | `QA-26-logcat.txt`. |

## Entry / Exit Gates

**Entry:** developer flow + tags/tests implemented; `testDebugUnitTest` green; debug APK installs
on emulator-5580; Sprint 11 plan/ux criteria available; evidence dir ready.

**Exit / PASS:** QA-01..QA-26 pass (or only documented P2/P3); 56+ unit tests and 157 puzzle
validations green; review flow works for MATE1 and all other kinds; daily + persistence intact;
TalkBack labels, reduced motion/high contrast, small-screen checked; release APK builds,
installs, launches; merged manifest has no INTERNET; no crashes/ANRs; evidence indexed;
`qa-report.md` filled with verdict.

**Blockers (no release):** P0 review flow missing/broken on MATE1, resets board to unsolved,
shows blank/wrong solution, Back traps or skips to wrong screen, daily/progress corruption,
double-recording, crash/ANR, regressions in existing flows, INTERNET permission introduced,
tests/puzzle validation failing. **P1:** missing tags/TalkBack labels, layout clipping,
audio overlap/settings ignored, inconsistent daily celebration Back route. **May defer:**
cosmetic spacing/icon polish, added animations, landscape, tablet/large-screen layout,
process-death restoration of transient review state (document as known gap).

## Evidence & Report Conventions

- Folder: `chessie/sprints/sprint-11/evidence/` (create; keep like sprint-10). Files named
  `QA-XX-<slug>.{png,xml,txt,log}`; screenshots full-res; include `README.md` with device
  serial/model, APK path + sha256, build/test outputs, seeded-state method, commands.
- Save raw logs: `gradle-test.log`, `build-debug-release.log`, `manifest-permissions.txt`,
  `prefs-before/after.xml`, `logcat-full.txt`. No personal data.
- `chessie/sprints/sprint-11/qa-report.md` format: `# Sprint 11 QA Report — <release>`;
  **Verdict** line (SHIP / FIX FIRST); summary table (tests, puzzle data, debug/release APK,
  install/cold start, review MATE1/all kinds, Next/Back matrix, daily/persistence, audio,
  a11y/talkback, motion/contrast, small screen, no INTERNET, crashes); defect list
  `QA-XX: severity, steps, expected/actual, evidence`; evidence index; known gaps/deferred;
  recommendation. **Concerns from source audit:** review must preserve solved
  `PuzzleViewModel` state, use actual `lastMove`, synthesize explanations for non-MATE/TACTIC
  kinds, and add a review branch before celebration in `BackHandler`; existing celebration
  Back sends daily to Pack while Next sends Home.
