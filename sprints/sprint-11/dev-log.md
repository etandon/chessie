# Sprint 11 — Developer Log ("Show Me How I Won")

## Result
- **69 unit tests, 0 failures** (all 56 baseline tests still green + 13 new tests in
  `ReviewLogicTest`).
- **`./gradlew :app:assembleDebug` green**:
  `chessie/app/build/outputs/apk/debug/app-debug.apk` (9.5 MB).
- **No INTERNET permission**, no new dependencies/assets/services; puzzle data and engine
  rules untouched (157 puzzles still validated by the existing tests).
- APK installed and launched on the attached device; Home verified via uiautomator
  (`sprints/sprint-11/evidence/smoke-home.png` + `smoke-home.xml`). Note: the attached
  emulator serial was `emulator-5586` (not `emulator-5580`) and was intermittently shared
  with another running app/session, so full emulator QA was left to QA as planned.

## P0 — Post-solve solution review (UX-01)
- **Celebration card v2** (`ui/screens/Celebration.kt`):
  - Added `👀 Look at it` (Sunny + 2dp Cocoa border, 64dp high, full width,
    `testTag("celebration-review")`, TalkBack `"Look at it. See how you won."` /
    onClickLabel `"Open review"`, immediately enabled).
  - Primary `NEXT ▶` / `DONE ▶` / `HOME ▶` (72dp, Grass, `testTag("celebration-next")`)
    is also **immediately enabled** — removed the 600 ms `delay`/disabled gate per UX-03.
  - Card is `heightIn(max = safe height − 24dp)` + `verticalScroll`; Mascot shrinks to
    64dp at font ≥ 1.5; detail is 15sp/20sp (max 3 lines); speaker is 48dp and replays the
    same full celebration line (`"$title You got N stars! $praise"`); title is a heading +
    polite live region; scrim uses a non-semantic sibling pointer-input layer so it never
    steals taps or creates a blank TalkBack node.
  - Daily solve block added (UX-12): streak line (`🔥 N days in a row!` / `A new start! Day
    one.`), new-sticker card only when `recordDailySolve` unlocks a new sticker (computed by
    diffing snapshots), and `Tomorrow has a new puzzle!` + 48dp speaker.
  - `fresh` flag: returning to Celebration from Review does not replay confetti or re-speak
    the celebration line.
- **Review screen** (`ui/screens/ReviewScreen.kt`, full-screen Cream,
  `testTag("review-screen")`):
  - Header (`heightIn(min = 64dp)`): 56dp `review-back` ("Back to your stars"), kind title
    (`review-title`, `heading()`), compact `StarRow` (`review-stars`, "N of 3 stars").
  - Explanation card (`review-explanation`, Warm r24, polite live region): mascot static,
    18sp/22sp text with scrollable max height, 48dp `review-speaker` ("Hear why you won").
    Text and spoken copy come from the same pure `ReviewLine` so they cannot drift.
  - Read-only board wrapper (`review-board`) is **one TalkBack node** with a
    `contentDescription` summary (`buildBoardSummary`: actual move, checkmate/no-escape,
    safe king, capture count, star reached). No square clickables, no dots, no hints, no
    wobble; taps do nothing. `ChessBoard(reviewMode = true)` draws:
    - strong last-move squares: Sunny 40% + Cream/Cocoa inset double ring;
    - Cocoa arrow with Cream halo (draws 0→1 over 450 ms on `🔁 Again`; static on entry);
    - mate/check: black-king halo + dashed ray from the actual winning piece square
      (`lastMove.to` — corrected from the UX handoff typo `lastMove.from`) to the king;
    - mate escape ✕ badges on all in-bounds black-king neighbours (Cocoa with Cream halo;
      centred on empty squares, top-right on occupied squares);
    - capture: source square ring + ghosted target pieces (no arrow);
    - maze: static target star (no pulse) + arrow.
  - Footer: 72dp `🔁 Again` (`review-replay`, Warm + 2dp Cocoa border, "Show it again" /
    "Replay the winning move"; collapses to 72×72 icon-only at font ≥ 1.5) + weighted
    primary `BigButton` (`review-next`, Grass, 72dp) using the same label/destination as
    Celebration (`NEXT ▶`, `DONE ▶`, `HOME ▶`).
  - `🔁 Again` re-speaks the review line and replays the arrow sweep when motion is allowed;
    reduced motion keeps all marks static and speaks only.
  - On review entry the review line is spoken once with `flush = true` (includes
    `"No way out!"` for mates).
- **ViewModel preservation:** `PuzzleScreen` stays mounted in `Screen.Puzzle` beneath the
  celebration; entering review only changes a phase flag and delegates rendering to
  `ReviewScreen` using the existing solved `PuzzleViewModel` (`position`, `lastMove`,
  `foundTargets`, `solveStars`). No new ViewModel, no reset, no extra `onSolved`.
- **Navigation matrix** (pure logic in `puzzles/ReviewLogic.kt`, used by the root):
  - Next/Done from Celebration or Review: daily → Home; otherwise next puzzle in pack; last
    puzzle → Pack.
  - System/UI Back in Review → Celebration (same stars, no confetti/speech replay).
  - System Back on Celebration → Pack for normal puzzles, **Daily hub** for daily puzzles.
  - Back from a daily Puzzle screen and from Sticker Book opened from Daily → Daily hub;
    Sticker Book from Home → Home.
  - `doneLabel`: UX §4.4 supersedes the initial prompt's pack-named example — pack-end
    label is now `DONE ▶` (never `Pawn Party ▶` on other packs), daily `HOME ▶`, otherwise
    `NEXT ▶`, with spoken/short/onClickLabel helpers unit-tested.

## P1 fixes
- **UX-02 parent gate / reset path:** Home "For grown-ups" is now one 48dp target that
  opens the same hold gate as the gear (never the reset dialog); Home's un-gated reset
  dialog removed. Reset lives only inside gated Settings; Settings reset dialog has
  `reset-confirm`/`reset-cancel` tags and accurate shared copy. Gate timing is
  `ParentGate.HOLD_MILLIS = 2000L` (was 1600 ms), copy matches, confirm button shows a
  three-dot hold progress indicator, describes itself for TalkBack, cancels on early
  release.
- **UX-03 celebration timing/reduced motion:** no `delay(` in `Celebration.kt`; both
  buttons live on frame one; no disabled-look state; confetti only when fresh and motion
  enabled; card scrolls instead of clipping.
- **UX-04 navigation/labels:** context-correct Back/Next/Done as above.
- **UX-05 celebration voice:** auto-speech and speaker replay now include the kind title and
  full line; detail raised to 15sp/20sp with stronger contrast.
- **UX-06 tactic "Almost":** per-kind spoken line (`"Almost! Look for a trick."` for TACTIC,
  king line for MATE1) and a transient `"Almost! Try another move."` caption
  (`almost-caption`) for 2 s; clears on next board tap/move.
- **UX-07 miss feedback:** `PuzzleViewModel` exposes `missSquare`; `ChessBoard` draws a
  Berry/Cocoa outline on that square for ~500 ms (independent of reduced motion/sound),
  and voice speaks `"Hmm. Try another square."` on the first miss of each hint cycle.
  Whole-board shake remains motion-only.
- **UX-08 hints:** hint stays visible until the next board tap/next hint instead of a
  2.15 s timer; speech uses `flush = true`; both rings show together; a `hint-caption`
  shows the hint text in the instruction card; hints are never rendered under
  celebration/review.
- **UX-09 piece intro:** passes `audio`, speaks `title + lesson.spoken` once on open, adds a
  48dp `intro-speaker` ("Hear the lesson"), caption 16sp with no "TIM" string, close is
  48dp, card scrolls, demo respects `LocalHighContrast` and reduced motion.
- **UX-10 reopened solved puzzles:** `ProgressSnapshot` persists per-puzzle `lastMoves`
  (UCI) and `lastFens` (final FEN; needed to reconstruct multi-move maze positions);
  both are serialized in SharedPrefs JSON and cleared by `reset()`. Completed Pack tiles
  open `SolvedPuzzleScreen` ("You solved this!", stars, `👀 See how you won` when a stored
  move/final position exists or always for CAPTURE, `🔁 Play again ▶`, Back). Review of a
  stored solve reuses `ReviewScreen`; its Back returns to the landing card, its primary
  `DONE ▶` returns to the Pack. Older data without stored moves falls back to replay-only.
- **UX-11 Home map overflow:** map band now uses `BoxWithConstraints` + `verticalScroll`
  with row height matched to content, compact island heights that grow with font scale
  (96dp normal, 108dp at 1.3, 112dp at 1.5+, titles hidden at ≥1.5), so all 9 islands
  (including Tactics) are reachable at 360×640 without colliding with the pinned PLAY
  button. Scroll state is hoisted to `ChessieApp` so returning from a pack keeps position.
- **UX-12 daily celebration:** see Celebration above; daily replay does not increment
  streak or reveal a new sticker.
- **UX-13 touch targets:** parent link, gear, Daily, sticker book, star pill, Daily sticker
  button, celebration speaker, review speaker/replay, intro close, Settings TextButtons and
  reset buttons are all ≥ 48dp; review/celebration primaries are 64–72dp; Back buttons
  56dp; hint 64dp.
- **UX-14 large text / small screen:** `BigButton` scales rendered font down at font ≥ 1.5
  (never clips single-line labels) and shows pressed ring/dim; Celebration/Review cards
  are capped + scrollable; Home/Pack/Puzzle/Daily/Stickers/Settings headers use
  `heightIn(min=…)` and adaptive title sizes; Daily hub is scrollable; instruction text
  allows 6 lines.
- **UX-15 accessibility (partial):** new/changed controls get `Role.Button` /
  `Role.Switch`, contentDescriptions, `onClickLabel`s; Pack tiles merge descendants so
  text is read once; scrims are non-semantic; gate has description + visual hold dots;
  explanations/title use polite live region/heading. Broad pressed/focus ring polish on
  every legacy control and full TalkBack walk stay for QA/next polish (see deferred).
- **UX-16 (partial P2):** normal-play last move raised to 34% Sunny + Cocoa inset ring;
  review marks use Cream/Cocoa high-contrast strokes; intro demo high-contrast fixed;
  small low-alpha parent/nav text contrast raised.
- **UX-18/19/20 (cheap P2s):** Daily hub scrolls, has streak sentence + `✓ Done today`
  chip, preview sticker circles are tappable with labels, buttons use `PLAY TODAY ▶` /
  `PLAY AGAIN ▶`; Settings rows are whole-row toggle targets with shared reset copy;
  `PRAISES` is piece-neutral (`"High five! Great job!"` no longer says "Pawn power!" on
  mate puzzles).
- **UX-21 (partial P2):** `today` refreshes on `ON_RESUME` so the Daily hub/puzzle do not
  stay on yesterday after midnight/resume.

## Files
New:
- `app/src/main/java/com/chessie/app/puzzles/ReviewLogic.kt` — pure `SolveSession`,
  `SolveFlow` navigation/labels, `ReviewLine`/`buildReviewLine`,
  `buildBoardSummary`, `escapeCrossSquares`, `SolvedSnapshot`, `DailyCelebration`,
  `ParentGate` constants, UCI helpers.
- `app/src/main/java/com/chessie/app/ui/screens/ReviewScreen.kt`
- `app/src/main/java/com/chessie/app/ui/screens/SolvedPuzzleScreen.kt`
- `app/src/test/java/com/chessie/app/puzzles/ReviewLogicTest.kt`

Modified:
- `ui/ChessieApp.kt` (review phase, navigation, daily celebration, stored solution landing,
  praise, sticker origin, date refresh, map scroll)
- `ui/screens/Celebration.kt`, `PuzzleScreen.kt`, `HomeScreen.kt`, `PackScreen.kt`,
  `DailyScreen.kt`, `SettingsScreen.kt`, `PieceIntro.kt`
- `ui/components/ChessBoard.kt` (review rendering, escape ✕, arrows, miss square, strong
  last move), `BigButton.kt` (border, descriptions, pressed state, font scaling)
- `viewmodel/PuzzleViewModel.kt` (`missSquare`)
- `data/ProgressStore.kt` (`lastMoves`, `lastFens`, serialization, reset clearing)

## Tests added (`ReviewLogicTest`, 13 tests)
- All 157 puzzles produce nonblank review text, spoken line and board summary.
- Mate review uses bundled explanation verbatim, appends `"No way out!"` only in speech,
  and board summary uses the **actual** move (`e6→e8` vs alternative `e6→c8`).
- Tactic uses bundled explanation; CHECK/CAPTURE/MAZE synthesized lines; capture count;
  safe check summary; maze star summary.
- Mate escape crosses exclude the king square; check puzzles have none; kind titles.
- Solved `PuzzleViewModel` preserves FEN/lastMove/solveStars/foundTargets and ignores
  further taps.
- Miss exposes `missSquare`.
- Review ↔ celebration ↔ back state transitions, daily back/next routes, next/back targets,
  `NEXT ▶`/`DONE ▶`/`HOME ▶` labels + spoken/short/onClick labels, next-puzzle ordering,
  sticker/puzzle back origins, gate 2000ms + copy, stored lastMove/FEN round-trip + reset
  clearing.

## Explicit QA notes / things to verify
- **Emulator:** use the actually attached serial (`emulator-5586` at build time); verify
  the full QA matrix on a quiet emulator. Home screenshot/XML in `evidence/smoke-home.*`.
- **Review tags:** `celebration-review`, `review-screen`,
  `review-title`, `review-explanation`, `review-speaker`, `review-board`, `review-replay`,
  `review-next`, `review-stars`, `review-back`, `almost-caption`, `hint-caption`,
  `daily-speaker`, `daily-done`, `solved-landing`, `solved-review`, `solved-replay`,
  `intro-speaker`, plus all legacy tags preserved.
- **Audio:** verify celebration speech includes `Checkmate!`/`Safe king!`/`Tricky trick!`;
  speaker replays same line; Back from review does **not** re-speak celebration or replay
  confetti; Review entry speaks line once; Again re-speaks line; no star sound on
  review/back/next; voice off silences all.
- **Board review marks:** verify MATE1 double rings + arrow + black-king halo + dashed ray
  from winning piece + ✕ badges (up to 8); CAPTURE source ring + ghosts; MAZE star static;
  CHECK no check halo; TACTIC asset explanation; all high-contrast and reduced-motion.
- **Board single TalkBack node:** verify `review-board` exposes content-desc summary and
  the 64 `square-*` nodes are absent in Review; focus order back → title → explanation →
  speaker → board → Again → Next.
- **Reopened solved landing:** solve a one-move puzzle and a maze; return to Pack; reopen
  tile → landing → See how you won shows stored move/final board; Play again resets;
  reset clears stored moves/fens; old prefs without them still open replay-only.
- **Small screen/font 2.0:** check 360×640 and font 1.3/2.0 on Celebration (both buttons
  reachable, card scrolls), Review (board ≥ ~220dp, explanation scrolls), Home map scroll
  reaches Tactics without overlapping PLAY, Pack/Daily/Settings headers, BigButton labels.
- **Parent gate:** tap either Home adult control → hold dialog only; early release cancels;
  2.0s hold shows filled dots then opens Settings; no ≤3-tap reset from Home.
- **Daily:** first solve shows streak/day-one line, new sticker only if actually earned,
  Tomorrow line + speaker; Home ▶ next → Home; Back from celebration/review → Daily hub;
  mid-daily puzzle Back → Daily; replay same day no double streak/new sticker.

## Deferred / known gaps (P2 unless noted)
- Bottom-layer pressed/focus visual state on every legacy control not added (new controls
  and BigButton have roles/labels/press feedback); full TalkBack focus-return-to-
  `celebration-review` requires Compose focus requester work.
- Settings voice-off dead speaker hiding / TTS-unavailable notice (UX-19) not done.
- Pack polish (header count, restored grid scroll, ✓ badge, named locked copy; UX-17) not
  done.
- Daily week-strip single merged semantics node and "newest sticker" ordering (UX-18
  partial); pack scroll position across process death; `rememberSaveable` restoration of
  screen/review state (UX-21 partial; date refresh on resume is done).
- Full high-contrast tint pass for hint/check/target overlays (UX-16 partial; review marks
  and intro demo covered).
