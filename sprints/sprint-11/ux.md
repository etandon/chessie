# Sprint 11 UX — "Show Me How I Won" (Review + Full UX Audit)

**Trigger:** after a correct answer — especially Checkmate — Chessie celebrates, then offers
only *Next*. The solved board is covered by the celebration scrim and is never seen again.
**Sprint goal:** give every solved puzzle a child-friendly **Review** state, then fix the
highest-impact UX issues found across all screens without widening scope into new gameplay.

## 1. Principles

1. **A solved board is a place you can return to.** Winning opens two doors: *Next* and
   *Look at it*. Neither hides the other; neither waits for a timer.
2. **Next stays the easiest tap.** Same position, same size, same green. Review is a
   secondary yellow button above it, never a mandatory step or a modal you must dismiss.
3. **Show, don't read.** Every review caption has a 🔊, every highlight has a shape
   (arrow, ring, ✕), and every button has an emoji + ≤ 2 words + a spoken line.
4. **One solved board, two states.** *Celebration* (stars + praise) and *Review* (board +
   why it worked) are two states of the same moment. Back moves between them; it never
   throws the child out to the pack.
5. **No traps, no timers, no failure.** No disabled buttons, no countdown, no gesture-only
   exit, no "wrong" in review. A child can leave from any state with one obvious tap.
6. **Calm is still complete.** Reduced motion removes movement, never information: the
   arrow, ray, ✕, text and voice stay. High contrast keeps every review mark readable.

## 2. Audit summary

| ID | Severity | Area | One-line issue |
|---|---|---|---|
| UX-01 | **P0** | Celebration → all solves | No way to see the solved board or solution after a correct answer |
| UX-02 | **P0** | Home / parent gate | "For grown-ups" opens the reset dialog with no hold gate — two taps wipe progress |
| UX-03 | P1 | Celebration | 600 ms Next lock with no visual disabled state; still runs under reduced motion |
| UX-04 | P1 | Celebration / Daily | Back jumps to Pack (even for daily); hard-coded "Pawn Party ▶"; daily exits to wrong screen |
| UX-05 | P1 | Celebration | Spoken line ignores the title; explanation is 13 sp and never spoken; speaker only praises |
| UX-06 | P1 | Tactic almost | Wrong-solution voice says "The king got away. Look for a check" for hanging-piece/fork puzzles |
| UX-07 | P1 | Miss feedback | With reduced motion + sound off a wrong tap gives zero feedback; wobble has no visual twin |
| UX-08 | P1 | Hints | Hint disappears on a 2.15 s timer; speech is queued and can arrive after the highlight is gone |
| UX-09 | P1 | Piece intro | Intro never speaks `lesson.spoken`, has no speaker button, and mentions "Ask TIM!" with no TIM UI |
| UX-10 | P1 | Pack / replay | Reopened solved puzzles silently restart from move 1; no solved state, no stored winning move |
| UX-11 | P1 | Home map | 9 islands in 5 fixed 102 dp rows overflow the map area at 360×640 |
| UX-12 | P1 | Daily celebration | Daily solve shows no daily reward, streak words, sticker reveal, or "tomorrow" line |
| UX-13 | P1 | All screens | Several child controls are under 48 dp (daily 44, sticker 44, star pill ~36, speaker 44, intro close 44) |
| UX-14 | P1 | All screens | Font 2.0 / 360×640 clips fixed-height headers, single-line buttons and the celebration card |
| UX-15 | P1 | Accessibility | Custom controls lack Role/onClickLabel/focus/pressed feedback; gate hold has no ring or semantics |
| UX-16 | P2 | Contrast / feedback | Last-move overlay is 20 % yellow; high contrast only reaches the main board; low-alpha text |
| UX-17 | P2 | Pack screen | No summary count/next cue; scroll position resets to top after a puzzle; solved tile has no ✓ |
| UX-18 | P2 | Daily hub | Missing done chip, streak sentence, clear week labels; decorative stickers aren't tappable |
| UX-19 | P2 | Settings / reset | Inconsistent reset copy, no tags on Settings reset buttons, row isn't the tap target, dead 🔊 when voice off |
| UX-20 | P2 | Copy / praise | "Pawn power!" praise on queen/checkmate puzzles; casing drift; 9 sp parent link |
| UX-21 | P2 | Daily date | `today` is remembered once; after midnight/resume the hub can still show yesterday |

Counts: **2 P0, 13 P1, 6 P2**. All P0 and P1 findings are in scope for Sprint 11; P2s
are polish unless the developer has time after QA passes the P0/P1 gate.

---

## 3. Detailed audit

Format: **Today** (actual code behaviour), **Why it hurts**, **Do**, **Accept when**.

### UX-01 · P0 · Celebration / every correct solve (especially Checkmate)
- **Today:** `PuzzleScreen` calls `onSolved(stars)` and root sets `celebration`; a centered
  card over a 45 % Cocoa scrim (`Celebration.kt:76–152`) covers the whole board. The card
  shows only `Next ▶` (or `Pawn Party ▶` / `Home ▶`). `detail` is passed only for `MATE1` and
  `TACTIC` (`ChessieApp.kt:303`), is 13 sp (`Celebration.kt:132`), and is not spoken.
  There is no tap, button or state that shows the solved position again. Reopening the
  puzzle creates a fresh `PuzzleViewModel` (`PuzzleScreen.kt:59`) from the initial FEN.
- **Why it hurts:** a 6-year-old who just delivered mate cannot look at *why* it was mate,
  cannot point to the trapped king, and cannot hear the explanation. The one moment where
  chess learning should happen is hidden by the reward. The parent cannot review either.
- **Do:** implement §4 in full (Celebration gets `👀 Look at it`; Review shows read-only
  solved board, strong last-move arrow, mate ray + ✕ escapes, explanation + speaker, Again,
  Next, Back-to-celebration). Persist nothing new for the P0; §4.10 covers the optional P1
  reopened-solution storage.
- **Accept when:** for all 5 puzzle kinds, solving shows `👀 Look at it` next to `Next ▶`;
  tapping it shows the final position with the winning move highlighted and the explanation
  visible and spoken; Back returns to celebration, not Pack; Next works from both states.

### UX-02 · P0 · Home / parent gate (data loss)
- **Today:** the "For grown-ups" text on Home has `clickable { showReset = true }`
  (`HomeScreen.kt:94–106`) and immediately opens the *Start over?* dialog (`288–321`) with a
  one-tap "Start over". Only the ⚙️ button goes through the 2 s hold gate (`109–118`,
  `252–286`). Two taps by a child erase all stars, stickers, streak and daily history.
- **Why it hurts:** irreversible loss of the child's whole adventure, and the parent gate
  is inconsistent. The reset copy also says only "clears every star".
- **Do:** remove the direct reset path from Home. Make the adult entry a single 48 dp target
  (⚙️ + "For grown-ups" as one label, or the gear alone) that opens the existing hold gate;
  keep Reset only inside Settings behind that gate. Fix reset copy (UX-19). Add
  `reset-confirm`/`reset-cancel` tags to Settings as well.
- **Accept when:** a tap on any adult control opens the hold dialog and *no* reset dialog;
  early release cancels; holding 2 s opens Settings; a child cannot clear progress in ≤ 3
  taps from Home; Home no longer imports/shows an un-gated reset dialog.

### UX-03 · P1 · Celebration timing & reduced motion
- **Today:** `LaunchedEffect` delays 600 ms then `nextReady = true` (`Celebration.kt:65–69`),
  and `BigButton(enabled = nextReady)` looks identical while disabled: the first taps do
  nothing. The delay runs even when `LocalReducedMotion` is true (only confetti is skipped),
  although `BackHandler` is already active so Back exits during the lock.
- **Why it hurts:** a 6-year-old taps Next, nothing happens, and they tap again or give up.
  Reduced motion users still wait; prior UX rules say Next is enabled at once with no wait.
- **Do:** delete the 600 ms gate; both `👀 Look at it` and `Next ▶` are enabled on the first
  frame. Confetti is visual only and never intercepts input. Reduced motion: no confetti,
  no card entrance animation; buttons immediate.
- **Accept when:** UI automation taps Next/Look at it 0 ms after the card appears and both
  respond; no `delay(` exists in `Celebration.kt`; reduced motion shows no confetti; there is
  no disabled-looking state.

### UX-04 · P1 · Celebration / Daily navigation and `doneLabel`
- **Today:** system Back while celebrating always sets `screen = Screen.Pack(packId)`
  (`ChessieApp.kt:166–168`), including for a daily puzzle (whose source is the Daily hub).
  `doneLabel = if (state.isDaily) "Home ▶" else "Pawn Party ▶"` (`349`) is shown on the last
  puzzle of *every* pack: Jumping Knights, Checkmate!, Tricky Tricks all end with
  "Pawn Party ▶". Back from a daily `PuzzleScreen` goes to `Screen.Pack` too (`292`, `171`).
- **Why it hurts:** wrong labels break trust and reading; daily children land in an
  unrelated piece pack and lose the daily hub/streak context.
- **Do:** centralise celebration exit. Normal puzzle end → `Screen.Pack(packId)`; daily
  → `Screen.Daily` on Back (Next stays Home per current design, label `Home ▶`). Pack-end
  primary button label becomes `Done ▶` (spoken "All done! Back to puzzles.") and goes to
  Pack. Daily puzzle Back (mid-play) → `Screen.Daily`. Apply the same rules from Review (§4).
- **Accept when:** last puzzle of Knights/Checkmate!/Tricks never shows "Pawn Party";
  system Back on daily celebration → Daily hub; system Back mid-daily → Daily hub; Next on
  daily celebration/review → Home; pack-end Next → that pack's screen.

### UX-05 · P1 · Celebration voice does not match what is shown
- **Today:** auto-speech is hard-coded `"You did it! $stars $starWord! $spokenPraise"`
  (`Celebration.kt:70–73`) even when the title is "Checkmate!", "Safe king!" or "Tricky
  trick!". The speaker button replays only `spokenPraise` (`124–126`). `detail` (the actual
  explanation) is never spoken and is 13 sp with 76 % alpha (`128–137`).
- **Why it hurts:** a pre-reader hears generic praise and cannot access the teaching text;
  the visible title and audio disagree.
- **Do:** build the celebration line from the kind: `"Checkmate! You got 3 stars! Yay!"`,
  `"Safe king! ..."`, `"Tricky trick! ..."`. Speaker button (`48 dp`, contentDescription
  "Hear that again") replays the whole celebration line. Keep the short explanation
  visible at 15 sp (lineHeight 20 sp) for mate/tactic; the full spoken explanation lives in
  Review (§4).
- **Accept when:** solving a mate auto-speaks a line starting "Checkmate!"; the speaker
  button repeats the same full line; check and tactic titles are spoken; `detail` is ≥ 15 sp.

### UX-06 · P1 · Tactic "Almost" copy and missing visual "Almost"
- **Today:** `almostId` effect always speaks `"Almost! The king got away. Look for a
  check."` (`PuzzleScreen.kt:73–75`) for both `MATE1` and `TACTIC` (`PuzzleViewModel.kt:213`,
  `252`). On a hanging-piece or fork puzzle the king was never in check. There is no
  caption or visual "Almost" for either kind; the attempted move simply isn't applied.
- **Why it hurts:** the audio teaches the wrong lesson and the child cannot tell whether
  their tap registered.
- **Do:** per-kind line: `MATE1` keeps "Almost! The king got away. Look for a check."
  `TACTIC`: "Almost! Look for a trick." Show a transient caption on the instruction card
  ("Almost! Try another move.") for 2 s, same pattern for both; no wobble/no failure red.
- **Accept when:** a legal non-solution tactic move speaks the tactic line, never "king got
  away"; a visible "Almost!" caption appears for both kinds and clears on next move.

### UX-07 · P1 · Wrong-tap feedback depends on motion or sound
- **Today:** miss = `wobbleId++` (`PuzzleViewModel.kt:301–307`) → whole-board 350 ms shake
  (`ChessBoard.kt:74–91`) + `gentleRetry()` tone (`PuzzleScreen.kt:70–72`). Under
  `LocalReducedMotion` the shake is skipped entirely (`75`); `gentleRetry()` is silent when
  sound is off. No spoken line and no visual twin on the tapped square.
- **Why it hurts:** reduced-motion + muted (or quiet mode) means a wrong tap is
  indistinguishable from a dead screen; the child repeats it and loses stars without
  knowing why. Also the whole board shakes, not the square they touched.
- **Do:** always give a non-motion mark: 3 dp Berry/Cocoa outline (or ✕ badge) on the tapped
  square for 500 ms; reduced motion uses this only (no shake). Speak "Hmm. Try another
  square." on the first miss in a row (first only per hint cycle; never scold). Keep tone.
  Expose `missSquare` from the ViewModel.
- **Accept when:** at reduced motion + sound off tapping an illegal/empty square shows a
  visible outline for ~500 ms with no shake; spoken retry occurs on first miss with voice on;
  CAPTURE misses and CHECK misses behave the same.

### UX-08 · P1 · Hint timing and audio race
- **Today:** requesting a hint triggers `audio.speak(puzzle.hint, flush = false)` then
  `hintPhase = 1`, waits 650 ms, `hintPhase = 2`, waits 1500 ms, then `hintPhase = 0`
  (`PuzzleScreen.kt:76–84`), regardless of whether the child is still looking. Because
  speech is QUEUE_ADD, the hint sentence waits behind instruction/almost/praise speech and
  can start *after* the rings vanish. Rapid hint taps queue multiple lines. Reduced motion
  still runs the 650/1500 sequence (`hintPhase` ring is static though).
- **Why it hurts:** a 6-year-old looks away, looks back and the hint is gone; or hears
  "Pawn walks straight ahead" seconds after the rings disappeared. Repeated hints lose
  sync with what is visible.
- **Do:** hint visual persists until the next board tap, next hint, or Back (no timer).
  Speak with `flush = true`; cancel any queued speech. At reduced motion show source and
  destination together immediately (static rings). Show a one-line hint caption in the
  instruction card while active so muted voice users still get words. Next hint tap
  advances the mate stages and replaces the line. Do not render hint during celebration/review.
- **Accept when:** hint rings stay >10 s without input; tapping the board clears them;
  spoken hint begins immediately even if instruction was speaking; reduced motion shows
  both rings at once; at most one hint utterance queued.

### UX-09 · P1 · Piece intro is silent, unreplayable, and mentions missing UI
- **Today:** `PieceIntroOverlay(pack, onClose, onTry)` (`ChessieApp.kt:315–327`,
  `PieceIntro.kt:164–249`) has no `audio` parameter and never speaks `lesson.spoken`
  (defined per pack at `PieceIntro.kt:70–126`). Home only speaks the pack title before the
  overlay. There is no speaker button on the intro. The check lesson says "Ask TIM!"
  (`110`), but the TIM chips/lesson from the S3 spec are not in the build. Close is 44 dp;
  the demo ignores high contrast (`274`, hard-coded board colours).
- **Why it hurts:** a pre-reader sees a 21 sp title + 14 sp caption they cannot read and a
  silent animation; the intro fails its only job. "Ask TIM!" is unexplained vocabulary.
- **Do:** pass `audio`; on open speak the title + spoken lesson with `flush = true`; add a
  48 dp 🔊 ("Hear the lesson") and 52 sp caption that mirrors speech; rewrite the check
  spoken/caption without "TIM": "Move away, block the checker, or take it." Close 48 dp;
  demo respects `LocalHighContrast` and `LocalReducedMotion`.
- **Accept when:** opening any non-pawn pack's intro speaks its lesson once; speaker replays;
  no string contains "TIM"; close target ≥ 48 dp; intro readable at font 1.3 and scrolls if
  needed at font 2.0.

### UX-10 · P1 · Reopened solved puzzles cannot show the solution
- **Today:** completed tiles open `PuzzleScreen` with a new ViewModel on the initial FEN
  (`ChessieApp.kt:135–138`, `PuzzleScreen.kt:59`); nothing records the winning move or the
  solved position. The child is forced to re-solve from move 1 to see the board again,
  and stars can be improved silently. `ProgressSnapshot.completed` stores only stars.
- **Why it hurts:** the review is only available once, at the moment of solving; a child
  who wants to show a parent "the checkmate I found" cannot. Also "replay" is the only
  action, which reads as if the solve was forgotten.
- **Do (P1, after P0):**
  1. Persist `lastMove` (UCI, e.g. `"d4h8"`) per solved puzzle in `ProgressStore`
     (`lastMoves: Map<String,String>`, serialized as `"lastMoves"`; cleared by `reset()`).
     Capture puzzles need no move (targets are in puzzle data).
  2. Opening a completed puzzle shows a **Solved landing** instead of resetting: small
     celebration card "You solved this! ⭐⭐⭐" with `👀 See how you won` (if `lastMove`
     exists, or always for CAPTURE) → the §4 Review screen; and `🔁 Play again ▶` → normal
     puzzle. For older solves with no stored move, show only `🔁 Play again ▶` and stars.
  3. On a replay that earns more stars, keep `recordSolve` best-star behaviour; show stars
     earned this run in the celebration (existing) and best stars on the tile.
- **Accept when:** solving writes `lastMoves[id]`; reopening shows Solved landing with the
  stored move highlighted in Review; `Play again` starts from the initial position; reset
  clears `lastMoves`; older data (no `lastMoves`) still opens replay without crash.

### UX-11 · P1 · Home map overflow at 360×640
- **Today:** `HomeScreen` puts 9 islands into 5 rows of fixed 102 dp height inside a
  `Box.weight(1f)` with `SpaceEvenly` (`HomeScreen.kt:186–236`, `394–413`). At 360×640 the
  map area is roughly 356 dp tall after header/title/daily row/PLAY (fixed ~244 dp of a
  ~600 dp safe area); 5 × ~106 dp ≈ 530 dp. Rows cannot fit and the lower rows (including
  the new Tricks island) are clipped/overlapped by PLAY.
- **Why it hurts:** a world becomes invisible/untappable on a supported small phone.
- **Do:** make the map band scrollable below a height threshold (as the S5 spec said), or
  compute row height `((h − fixed) / 5).coerceIn(84.dp, 104.dp)` with compact tiles; keep
  PLAY pinned and all 9 islands reachable with a single vertical scroll at 360×640. If
  scrollable, show a partial next row as the scroll cue and preserve map scroll when
  returning from a pack.
- **Accept when:** on 360×640 (font 1.0 and 1.3) every island including `world-tactics` can
  be reached and tapped without overlapping header/daily row/PLAY; no clipping at font 2.0
  (titles hidden as today); PLAY remains visible.

### UX-12 · P1 · Daily solve doesn't acknowledge the daily loop
- **Today:** daily solve records stars, then `recordDailySolve(today)`, and shows the same
  generic `CelebrationOverlay` with `Home ▶` (`ChessieApp.kt:293–363`). There is no
  sticker reveal, no "N days in a row!", no "Tomorrow has a new puzzle!" — all specified
  by Sprint 7. `CelebrationOverlay` has no `daily` slot.
- **Why it hurts:** the daily promise is "come back tomorrow"; a child sees no streak,
  no new sticker and no reason for tomorrow.
- **Do:** add optional daily block under the stars in the daily celebration (before the
  buttons): one line `🔥 2 days in a row!` (or `A new start! Day one.`) 18 sp; if a new
  sticker was earned (`before.stickers` vs `after.stickers`), show a 64 dp card
  `🐣 New sticker! Hello, Daily!` with the sticker name; then `Tomorrow has a new puzzle!`
  15 sp + speaker (spoken "Tomorrow has a new puzzle!"); `Home ▶` remains primary and
  `👀 Look at it` stays; total daily-only card height ≤ +132 dp, card still scrollable at
  font 2.0. Replays skip the "new sticker" reveal and streak increment. Compute earned
  stickers by diffing snapshots before/after `recordDailySolve`.
- **Accept when:** first daily solve shows exactly one new-sticker card and "streak 1 / A
  new start!"; consecutive day shows "2 days in a row!"; replay same day shows neither
  increment nor new sticker; daily celebration still offers `👀 Look at it` + `Home ▶`;
  speaker reads "Tomorrow has a new puzzle!".

### UX-13 · P1 · Touch targets under 48 dp
- **Today (measured from code/dims):** Home parent link ~28 dp tall (9 sp + 8 dp pad),
  gear 40 dp, Daily 44 dp (`HomeScreen.kt:145–172`), sticker book 44 dp, star pill ~36 dp
  (vertical pad 6 + 19 sp); Daily hub sticker button ~34 dp (`DailyScreen.kt:162–175`);
  Celebration speaker 44 dp (`Celebration.kt:155–169`); Intro close 44 dp; Settings
  TextButtons rely on default min height.
- **Why it hurts:** 6-year-olds miss small targets; the daily/sticker/star/speaker buttons
  are child-primary controls. Daily and sticker are exactly 44 dp (4 dp short) with 8 dp
  spacing that's fine, but the parent link and star pill are much smaller.
- **Do:** minimum **48×48 dp** hit area for every tappable control (visual can stay
  smaller if wrapped in 48 dp); parent entry 48; gear 48; Daily 48; sticker 48; star pill
  48; Daily sticker button 48; celebration/review speaker 48; intro close 48. Keep PLAY
  232×84, hint 64, back 56.
- **Accept when:** uiautomator bounds for all controls in the list are ≥ 48×48 dp at font
  1.0 and 1.3; no overlap introduced at 360×640.

### UX-14 · P1 · Text scaling 2.0 and 360×640 clip controls
- **Today:** `BigButton` is single-line with fixed horizontal padding (`BigButton.kt:47–57`);
  `PLAY AGAIN ▶` at 22 sp × 2.0 in 232 dp clips. Celebration card has a fixed Column with
  112 dp Mascot + 28 sp title + 46 dp stars + detail + 72 dp button, no scroll or max height
  (`Celebration.kt:85–151`). DailyScreen has no scroll and fixed 46/64/48 rows
  (`DailyScreen.kt:59–195`). Home header is 48 dp containing 19 sp star text; Pack header
  is 72 dp with 24 sp title `maxLines = 1`; Instruction card caps text at 4 lines
  (`PuzzleScreen.kt:229`).
- **Why it hurts:** families using large system fonts (common accessibility setting) get
  clipped buttons and text; adding Review buttons makes the card taller unless handled.
- **Do:** (a) Celebration/Review: `heightIn(max = availableHeight - 24.dp)` +
  `verticalScroll`; mascot 64 dp when `fontScale ≥ 1.5`; (§4). (b) `BigButton`: allow
  `maxLines = 2` and/or reduce font to 20 sp when `fontScale ≥ 1.5`; never clip a button
  label. (c) Headers use `heightIn(min = 64.dp)` not fixed. (d) DailyScreen scrollable.
  (e) Instruction text `maxLines = 6` or wrap with heightIn. (f) At font ≥ 1.5 Pack title
  and Home titles shorten/hide gracefully (Home already hides island names).
- **Accept when:** at 360×640 with font scale 2.0, no text is clipped in Home, Pack header,
  Puzzle instruction, Celebration, Review, Daily hub; every primary button label fully
  visible and tappable; review board remains ≥ 220 dp.

### UX-15 · P1 · TalkBack roles, focus order and pressed feedback
- **Today:** nearly all custom controls use `.clickable(indication = null)` with no
  `role = Role.Button`, no `onClickLabel`, and no pressed/focus visual (back arrows, hint,
  speakers, Daily/Sticker/star buttons, tiles, celebration speaker, BigButton already sets
  role only on itself). `PackScreen` tiles put `contentDescription` on a non-merging
  Column so children text may be read twice. Gate hold uses `pointerInput` only: no
  Role.Button, no contentDescription, no progress ring, code waits **1600 ms** while copy
  says "2 seconds". Icon-only controls announce but don't say what activation does.
  Celebration scrim is clickable with empty action and no semantics. Settings switch rows
  aren't the tap target.
- **Why it hurts:** TalkBack/switch-access children hear "button" inconsistently or not at
  all, lose focus feedback, and the gate is ambiguous for parents; pressed-state feedback is
  also motor feedback for a 6-year-old.
- **Do:** every control gets `semantics { role = Role.Button; onClickLabel = "…" }`,
  `mergeDescendants` on tiles/cards, visible focused/pressed state (a 2 dp Cocoa ring or
  8 % darken; no ripple needed), 48 dp minimum. Gate: `HoldToOpen` composable with
  `Role.Button`, contentDescription "Hold for two seconds to open grown-ups settings",
  visible ring progress (or 3 shown dots), 2000 ms, haptic/soft tick at completion, copy
  matches duration. Remove clickable from scrim (use pointerInput consume) so TalkBack
  doesn't focus a blank node. Review-specific semantics are in §4.8.
- **Accept when:** TalkBack focus order per screen matches §5; every clickable node
  exposes Role.Button and a meaningful label/onClickLabel; pressed/focus ring visible;
  gate hold speaks "Hold for two seconds", ring fills, releases early cancel, 2 s opens;
  no duplicate tile text reads.

### UX-16 · P2 · Last-move visibility, high contrast scope, low-alpha text
- **Today:** last move is `Sunny.copy(alpha = 0.20f)` on only from/to squares
  (`ChessBoard.kt:130–138`) — barely visible on `#F6E7C8` and invisible for capture
  puzzles (no lastMove). High contrast only changes board square colours (`72–73`); the
  PieceIntro demo ignores it; target/check/hint overlays use the same alphas on dark
  green. Low-alpha text: "For grown-ups" 9 sp @ 55 %, Settings footer 11 sp @ 45 %, stat
  labels 9 sp @ 65 %, "Start the adventure over" @ 70 %.
- **Why it hurts:** low-vision users and a child scanning the board miss the move that
  just happened; high contrast stops at the board edge.
- **Do:** in normal play raise last move to Sunny 32 % + 1.5 dp Cocoa inset ring; add a
  strong `reviewMove` style for Review (§4.5) with Cream/Cocoa double ring under high
  contrast; make PieceIntro demo use the same high-contrast colours; replace parent
  explanatory text below 13 sp with ≥ 13 sp and ≥ 4.5:1 contrast (Cocoa 70 %+ on Cream).
- **Accept when:** screenshot diff shows last move visible on light/dark squares; high
  contrast affects intro demo, review board, and hint/check marks; contrast check passes.

### UX-17 · P2 · Pack screen: progress, scroll, solved cue
- **Today:** header has only title + ⓘ; no "solved/total" summary, no marker for the next
  unfinished tile. `LazyVerticalGrid` has no hoisted state (`PackScreen.kt:125–160`), so
  leaving for a puzzle and coming back resets scroll to the top of a 50-tile mate pack.
  Solved tiles differ only by Warm fill + Sunny border + tiny stars; no ✓ and no review
  affordance (see UX-10). Locked tap says "Finish the one before!".
- **Why it hurts:** long packs become a hunt; replays look identical to new puzzles.
- **Do:** add a 24 dp summary line in the header/subheader `3 of 12 · ★★★` and a small
  `🦊` chevron on the next unfinished tile; hoist grid state (`rememberLazyGridState`)
  keyed by pack and restore on return; add ✓ badge on completed tiles and keep stars; locked
  tap speaks the specific number, e.g. "Finish puzzle 4 first!".
- **Accept when:** returning from puzzle 20 lands at puzzle 20; header count updates after
  solve; completed tile has ✓ + stars; locked copy names the needed puzzle.

### UX-18 · P2 · Daily hub polish
- **Today:** DailyScreen shows week cells as rounded boxes with star icons; semantics are
  "Day 1..7, done/not yet" with oldest = Day 1, not "Two days in a row". No "✓ Done today"
  chip; button casing is sentence case "Play today ▶" vs "PLAY TODAY ▶" style. Sticker
  preview circles are 48 dp decorative but look tappable and have no semantics; the real
  sticker button is ~34 dp tall. Preview picks `takeLast(5)` of unlocked in declaration
  order, not the newest earned. StickerBook Back always goes Home even if opened from
  Daily (`ChessieApp.kt:262`). Replay celebration shows this run's stars, not best.
- **Why it hurts:** the daily hub's job is one glance: did I play, how long is my streak,
  what can I win? Today the child must infer it.
- **Do:** add `✓ Done today` 24 dp chip under the title when `lastDaily == today`; replace
  week semantics with one merged node + visible sentence "2 days in a row!" (20 sp) using
  the 28 dp dot strip style; make sticker circles either tappable (open book) with ≥ 48 dp
  target + contentDescription "Sticker: {name}" or clearly decorative; remember sticker-book
  origin so Back returns Daily when opened from Daily; show best stars on replay chip;
  standardise button text `PLAY TODAY ▶` / `PLAY AGAIN ▶`.
- **Accept when:** hub is scrollable at font 2.0; streak sentence visible; Done chip shown
  only after today's solve; daily→stickers→Back returns Daily; all targets ≥ 48 dp.

### UX-19 · P2 · Settings & reset consistency
- **Today:** Settings reset dialog says "Sound and voice settings stay" (motion/contrast
  also stay) and Home reset says "clears every star" (stickers/streak/daily also cleared).
  Settings reset buttons lack `reset-confirm`/`reset-cancel` tags. Setting rows style the
  whole row as a card but only the Switch toggles (`SettingsScreen.kt:200–232`). With voice
  off, all 🔊 buttons remain visible and do nothing; there is no TTS-unavailable message.
  "Calm motion" and "High-contrast board" titles differ from prior "Reduced motion" copy
  but are understandable.
- **Why it hurts:** parents get incomplete warnings about destructive actions and redundant
  taps; muted children tap dead speakers.
- **Do:** one shared reset copy: "This clears stars, stickers, and daily streaks. Sound,
  voice, calm motion and high contrast stay." Add tags on Settings buttons. Make each
  setting row `toggleable(role = Role.Switch, stateDescription = On/Off)` with the Switch
  non-interactive inside. Hide speaker buttons or swap for a 13 sp "Voice is off" chip when
  `voice == false`; show "Voice is not available on this tablet" if TTS init fails.
- **Accept when:** reset dialogs in both places have identical accurate copy and tags;
  tapping anywhere on a setting row toggles it; voice off removes dead speakers and shows
  the chip.

### UX-20 · P2 · Copy & praise consistency
- **Today:** `PRAISES` includes `"High five! Pawn power!"` (`ChessieApp.kt:82–86`) and is
  chosen by pack index `(index % 3)` (`335`), so queen checkmates and rook mates can be
  praised with "Pawn power!". `detail` text is 13 sp. Daily strings use sentence case while
  other primary buttons are caps + ▶. "For grown-ups" is 9 sp (tiny even for parents).
  Explanations in data are 4–12 words ("The rook or queen traps the king on the back rank.
  Checkmate!").
- **Why it hurts:** wrong-themed praise feels random; casing inconsistency makes buttons
  look like different controls; parents squint at the adult entry.
- **Do:** make `PRAISES` piece-neutral: "Yay!", "High five!", "Wow!" (spoken: "Yay! You did
  it!", "High five! Great job!", "Wow! Look at you go!"); keep "Pawn power!" only for the
  pawns pack. Standardise primary button labels `TITLE ▶` (`PLAY TODAY ▶`, `PLAY AGAIN ▶`,
  `NEXT ▶`, `DONE ▶`, `HOME ▶`). Adult entry 12 sp @ 70 % with 48 dp target. New review
  lines ≤ 8 words; use existing asset explanations verbatim as teaching text.
- **Accept when:** a mate solve never speaks "Pawn power!"; button casing matches the
  copy table; parent link ≥ 12 sp and 4.5:1 contrast.

### UX-21 · P2 · Stale daily date and state after resume/process death
- **Today:** `today = remember { LocalDate.now() }` and `dailyRef = remember(repository) {
  DailyPuzzle.pick(today, ...) }` (`ChessieApp.kt:99–100`); nothing refreshes on
  `ON_RESUME`, so leaving the app open overnight keeps yesterday's daily/streak date. All
  navigation is `remember`, not `rememberSaveable`; process death returns to Home
  (completed stars persist; in-progress puzzle/celebration/review is lost).
- **Why it hurts:** a parent opening Chessie the next morning may get yesterday's puzzle
  and a wrong streak; losing a half-solved puzzle on process death is a small frustration.
- **Do:** refresh `today` and `dailyRef` on `Lifecycle.Event.ON_RESUME` (and while
  `screen == Screen.Daily` check date on resume); keep solved-save immediately; optionally
  `rememberSaveable` screen ids for puzzle/pack and `reviewing` flag so rotation/process
  recreation reopens the same solved puzzle if the ViewModel state can be rebuilt
  (celebration snapshot persists in memory only — acceptable to return to the fresh puzzle
  screen with a "Solved" landing from UX-10 rather than losing credit).
- **Accept when:** simulated date change + resume updates Daily card/puzzle; streak
  credit uses the pickup date; process death mid-puzzle returns to Home (accepted) and
  solved stars are intact; daily recorded once.

---

## 4. P0 Design Spec — "Review solution after a correct answer"

### 4.1 Model: one moment, two states

```
SOLVE ──► CELEBRATION (card over dimmed board)
              │  👀 Look at it                    │ Next / Done / Home
              ▼                                  ▼
           REVIEW (full screen, board visible)   navigation (same as today)
              │ ◀ Back / system Back ──► CELEBRATION
              │ 🔁 Again  ──► replay highlight + speech (stay in REVIEW)
              │ Next ──► same destination as celebration Next
```

- **CELEBRATION** is the existing centred card, redesigned with two stacked buttons and
  audio/detail fixes (UX-03, UX-05). The board stays dimmed behind it; nothing on the card
  blocks the child from choosing Next.
- **REVIEW** replaces the modal with a full-screen solved view: header, explanation card,
  read-only board, bottom controls. It is generated from the **final position** (the
  ViewModel's solved state), never by replaying the puzzle from scratch. Stars, streak,
  stickers and persistence are already recorded before Celebration appears; entering,
  leaving or repeating Review never records anything again.
- **No timers anywhere.** Both Celebration buttons are enabled on the first frame; Review
  is static until the child acts or taps 🔁 Again.

### 4.2 Celebration card v2

Size: max width 340 dp, `fillMaxWidth(0.88f)`, rounded 32 dp, Cream, padding 22 h / 20 v,
**max height = safe area − 24 dp, vertical scroll only when content exceeds it**.
Mascot 88 dp at font < 1.5; 64 dp at ≥ 1.5. Title 28 sp bold. Stars 46 dp with
contentDescription "N of 3 stars". Praise 19 sp semi + speaker 48 dp circle.
Detail (mate/tactic only) 15 sp, lineHeight 20 sp, max 3 lines.

```
┌────────────────────────────────────┐  card ≤ 340 / 0.88 w
│                 🦊                 │  88 (64 at font ≥ 1.5)
│             Checkmate!             │  28 bold
│            ★ ★ ★                  │  46, gap 8
│          Yay!   [🔊 48]            │  praise 19 + speaker
│   The queen traps the king.        │  15 sp / 20 (MATE1, TACTIC; optional)
│   Checkmate!                       │
│  ┌──────────────────────────────┐  │
│  │  👀 Look at it               │  │  64 dp, Sunny + 2 dp Cocoa outline
│  └──────────────────────────────┘  │  tag celebration-review
│  ┌──────────────────────────────┐  │
│  │          NEXT ▶              │  │  72 dp, Grass, text 24
│  └──────────────────────────────┘  │  tag celebration-next
└────────────────────────────────────┘  gap 10 between buttons
```

| Element | Spec | TalkBack label / onClickLabel |
|---|---|---|
| Card | `testTag("celebration")`; not dismissible by scrim tap | — |
| Title | kind copy: `Checkmate!`, `Safe king!`, `Tricky trick!`, `You did it!`; `heading()` | reads text |
| Speaker | 48 dp, Cream 65 % circle, `celebration-speaker` | "Hear that again" / "Replay praise" |
| `👀 Look at it` | 64 dp high, full width, Sunny, Cocoa 2 dp border, text 22 sp bold, tag `celebration-review` | "Look at it. See how you won." / "Open review" |
| Primary | 72 dp high, full width, Grass, text 24 sp bold (`NEXT ▶`, `DONE ▶`, or `HOME ▶` for daily), tag `celebration-next`; **always enabled** | text / "Go to next puzzle" (or "Go home") |

- Button order: `👀 Look at it` **above** primary; primary stays the bottom-most, biggest
  control in the thumb zone. No icon-only primary.
- Card buttons are never disabled, never hidden, never mirrored; a tap anywhere outside
  the card does nothing (no accidental dismiss). System Back follows §4.4.
- Spoken on card entry (`flush = true`):
  - Title word = `Checkmate!` / `Safe king!` / `Tricky trick!` / `You did it!`
  - Line = `"${titleWord} You got $stars ${if (stars == 1) "star" else "stars"}! $spokenPraise"`
    e.g. *"Checkmate! You got 3 stars! Yay! You did it!"*
  - Speaker replays exactly the same line. Detail is not auto-spoken on the card (Review
    speaks it); it remains readable for parents.
- Daily celebration adds the daily block from UX-12 **between praise/detail and the
  `👀 Look at it` button**, keeping both buttons at the bottom.

### 4.3 Review screen layout

Full-screen Cream (`testTag("review-screen")`), safe-drawing insets already applied by the
root. Column:

```
┌──────────────────────────────────────┐
│ ◀   🎉 Checkmate!          ★★★      │  header 64 (min, grows with font)
├──────────────────────────────────────┤
│ ┌──────────────────────────────────┐ │  Warm r24, 14 h pad, 12 v pad
│ │ 🦊  The queen traps the king.    │ │  text 18 sp SemiBold, lineHeight 22
│ │     Checkmate!              [🔊] │ │  speaker 48 dp, tag review-speaker
│ └──────────────────────────────────┘ │  tag review-explanation
│                                      │
│            [ READ-ONLY BOARD ]       │  square = min(w-28, h, 520); tag review-board
│   from/to squares Sunny + double     │  static; no dots/hints/selection pulses
│   ring; Cocoa arrow; ♚ halo + ray;  │  mate: ✕ on every king-neighbour square
│   ✕ ✕ ✕                              │
│                                      │
│  ┌────────────┐ ┌─────────────────┐ │
│  │  🔁 Again  │ │      NEXT ▶     │ │  row 72 dp, gap 10, footer pad 14/12
│  └────────────┘ └─────────────────┘ │  112 dp + weight(1f)
│    review-replay     review-next     │
└──────────────────────────────────────┘
```

- **Header** (height `heightIn(min = 64.dp)`, h pad 14): back circle **56 dp**
  (`review-back`, contentDescription "Back to your stars", ◀ 24 sp); title same as
  celebration, 24 sp bold, `maxLines = 1`; spacer weight; compact `StarRow(stars, 20 dp,
  gap 2)` with contentDescription "$stars of 3 stars" (`review-stars`, decorative but
  labelled). Title has `heading()`.
- **Explanation card**: Warm, 24 dp corners, padding 12, horizontal margin 14. Mascot
  40 dp `animate = false`; text 18 sp SemiBold lineHeight 22 sp, weight 1, `maxLines = 4`;
  speaker 48 dp (`review-speaker`, contentDescription "Hear why you won" / onClickLabel
  "Replay explanation"). Card itself has `testTag("review-explanation")` and
  `liveRegion = Polite`.
- **Board area**: `BoxWithConstraints` weight(1f), fill width, padding h14 v8, content
  centred; `boardSize = min(maxWidth, maxHeight, 520.dp)`. The board is rendered by
  `ChessBoard` with the final position, read-only (see §4.5). Tag `review-board` on the
  board wrapper. No hint button exists anywhere on this screen.
- **Footer**: Row h pad 14, bottom 12, `height(72.dp)`, gap 10.
  - `🔁 Again`: width 112 dp, height 72, Warm fill + 2 dp Cocoa outline, text 20 sp bold,
    tag `review-replay`, contentDescription "Show it again", onClickLabel "Replay the
    winning move". At fontScale ≥ 1.5 shrinks to 72×72 showing only `🔁` with the same
    contentDescription so the primary keeps room.
  - Primary `BigButton`: weight 1f, height 72, Grass, text 24 sp bold. Label and
    destination are **identical** to celebration primary: `NEXT ▶` (next puzzle),
    `DONE ▶` (last puzzle of pack → Pack), `HOME ▶` (daily → Home). Tag `review-next`.
- On 360×640/font 1.0: header 64 + explanation ~78 + footer 84 + margins ≈ 240 → board
  ≈ 340–358 dp tall, fits 332 dp width board. At font 2.0 the explanation card grows and
  the board shrinks via `weight(1f)` (min 220 dp); header/footer use `heightIn`, never clip.

### 4.4 State transitions, Back, and Next

| State | Action | Result |
|---|---|---|
| Celebration | Tap `👀 Look at it` | → Review. Auto-speak review line (`flush = true`). No re-recording. |
| Celebration | Tap speaker | Re-speak celebration line; stay. |
| Celebration | Tap primary | Persist nothing new; clear celebration; navigate: next puzzle (has next) / Pack (pack end) / Home (daily). |
| Celebration | System Back | Clear celebration. **Normal:** Pack(packId). **Daily:** Daily hub. Not Home for normal, not source Pack for daily. |
| Review | Tap ◀ `review-back` | → Celebration (same stars/praise). Do not replay confetti or re-speak celebration. TalkBack focus returns to `celebration-review`. |
| Review | System Back | Same as ◀ `review-back` → Celebration. **Never Pack/Home directly from Review.** |
| Review | Tap primary | Same destination as celebration primary (next / Pack / Home). Clears celebration + review. |
| Review | Tap `🔁 Again` | Stay in Review; replay highlight sweep (unless reduced motion) and re-speak review line (`flush = true`). |
| Review | Tap board square | Nothing: no selection, dots, wobble, tone, speech. Board read-only/disabled. |
| Review | Tap speaker | Re-speak review line (`flush = true`); stay. |
| Daily (any state) | Back from Review → Celebration → Back | Daily hub. Next from Celebration/Review → Home. |

Back precedence in the single root `BackHandler`:
`intro != null` → `reviewing` → `celebration != null` → screen back. While reviewing,
`celebration != null` is still true; `reviewing` must be checked first.

`doneLabel` rule (replaces hard-coded "Pawn Party ▶"):
`HOME ▶` if daily; `DONE ▶` if no next puzzle; `NEXT ▶` otherwise. Spoken:
`"Home!"`, `"All done! Back to puzzles."`, `"Next puzzle!"`.

### 4.5 What Review shows on the board

All board review rendering is **static** when the screen opens; only `🔁 Again` animates
(and reduced motion skips that). No selection ring, no legal-move dots, no hint rings, no
target pulse, no wobble. Highlight order in `ChessBoard` canvas: last-move squares → arrow
→ check/ray → ✕ badges → pieces.

| Kind | Final position + marks | Review text (visible 18 sp) | Spoken on open / Again / speaker |
|---|---|---|---|
| `MATE1` | `lastMove` from/to: Sunny 40 % fill on both + **Cream 3 dp + Cocoa 2 dp** inset double ring; Cocoa 4 dp arrow from→to with Cream 2 dp halo and arrowhead; black king = `checkSquare`, `attackFrom = lastMove.from` → static Sky halo ring (2 dp Cocoa inner) + Cocoa dashed ray/arrow to the king; **✕ badge on every in-bounds neighbour of the black king** (up to 8; own square excluded): Cocoa ✕ strokes 3 dp with Cream halo, centred in empty squares, top-right corner on occupied squares | `puzzle.explanation` (e.g. "The queen traps the king. Checkmate!" / "The rook traps the king. Checkmate!") | `"$explanation No way out!"` e.g. *"The queen traps the king. Checkmate! No way out!"* |
| `TACTIC` | Same strong `lastMove` arrow; if final position has `sideToMove` in check → black king halo + ray from `lastMove.from`; no ✕ badges | `puzzle.explanation` ("That piece was hanging. Free material!" / fork / back-rank) | explanation verbatim (`"The forking piece attacks the king and another big piece."`) |
| `CHECK` | Strong `lastMove` arrow (king's safe move); no check halo/ray after the escape; optionally destination gets Grass 25 % tint under the ring | `"Safe! Your king is out of check."` | same |
| `CAPTURE` | No arrow. Source piece (`puzzle.start`) gets 3 dp Cocoa ring (no selection semantics); every target in `puzzle.targets` drawn ghosted (existing 35 % piece + Sunny ring); all targets are already in `foundTargets` | `"You found every piece the ${puzzle.piece} can take!"` | same |
| `MAZE` | Strong `lastMove` arrow; `target` star static (no pulse), Sunny 25 % target tint + Cocoa/Sky ring | `"You walked the ${puzzle.piece} to the star!"` | same |

Fallback copy if a field is blank: "You solved it!" / spoken "You solved it! Great job!"
Color rule: never red/Berry for mate or ✕; ✕ = Cocoa with Cream halo (shape, not color
alone). High contrast: board uses the dark-green/cream palette; rings add Cream outer
stroke so they remain visible on dark green; ray/arrow use Cocoa with Cream halo.

**`🔁 Again` behavior:** re-speaks the review line (`flush = true`); full motion = arrow
draws 0→1 over 450 ms, destination ring scales 0.85→1.0 over 180 ms, ray fades in 180 ms
starting at 250 ms, ✕ badges pop 0.6→1.0 staggered 60 ms from 350 ms. Reduced motion: no
animation at all, only the speech (markings are already visible). Board never resets,
pieces never disappear, no move is re-applied.

### 4.6 Copy & spoken lines

| Where | Text | Spoken |
|---|---|---|
| Celebration review button | `👀 Look at it` | "Look at your move!" (on arriving in Review) |
| Celebration speaker | `🔊` | "You did it! / Checkmate! ..." full celebration line |
| Celebration next (has next) | `NEXT ▶` | "Next puzzle!" |
| Celebration/Review done (pack end) | `DONE ▶` | "All done! Back to puzzles." |
| Celebration/Review daily | `HOME ▶` | "Home!" |
| Review back | `◀` | "Back to your stars" |
| Review speaker | `🔊` | review line verbatim |
| Review again | `🔁 Again` | "Show it again!" → then review line |
| Review mate | explanation | "The queen traps the king. Checkmate! No way out!" |
| Review check | `Safe! Your king is out of check.` | same |
| Review capture | `You found every piece the {piece} can take!` | same |
| Review maze | `You walked the {piece} to the star!` | same |
| Daily block (UX-12) | `Tomorrow has a new puzzle!` | same |
| Daily streak line | `2 days in a row!` / `A new start! Day one.` | same |

Rules: new lines ≤ 8 words; never "wrong", "lost", "failed", "error"; one idea per
sentence; no exclamation stacking beyond existing praise. `{piece}` is lowercase from
`puzzle.piece` (pawn, knight, bishop, rook, queen, king).

### 4.7 Motion, reduced motion, high contrast

| Surface | Full motion | Reduced motion |
|---|---|---|
| Celebration enter | card pops 0.96→1.0 180 ms, confetti 1200 ms, scrim 45 % | instant card, no confetti, scrim 45 % |
| Celebration buttons | enabled at once | enabled at once |
| Review open | crossfade 180 ms from card | instant swap |
| Review highlights | static on entry; arrow/ray/✕ appear instantly when screen opens (entry crossfade only) | static, identical marks |
| `🔁 Again` | 450–650 ms sweep described above | speech only; no movement |
| Back to celebration | instant | instant |

High contrast: board light `#FFF6DC` / dark `#3F6B3A`; review uses same square palette,
Cream outer + Cocoa inner stroke on rings, Cocoa arrow/ray with Cream halo, ✕ Cocoa with
Cream halo, explanation text Cocoa on Warm. Never colour-only: arrow + ring + ✕ + words.

### 4.8 Accessibility / TalkBack

- **Celebration focus order:** title (heading, live region Polite) → stars ("3 of 3
  stars") → speaker (Role.Button, "Hear that again") → `👀 Look at it` (Role.Button,
  contentDescription "Look at it. See how you won.", onClickLabel "Open review") → primary
  (Role.Button, label "Next"/"Done"/"Home", onClickLabel "Go to next puzzle"/"Back to
  puzzles"/"Go home"). No blank scrim node.
- **Review focus order:** back ("Back to your stars", Role.Button) → title → explanation
  text → speaker ("Hear why you won") → **single board node** → `🔁 Again` (Role.Button,
  "Show it again") → primary. Explanation card `liveRegion = Polite`.
- **Board is one node in Review:** `clearAndSetSemantics { contentDescription = summary }`
  on the board wrapper; remove clickable + individual square semantics from all 64 squares
  while `reviewMode = true`. Summary examples:
  - MATE1: `"Solved board. White queen moved from d4 to h8. Checkmate. The black king has no escape."` (piece/colour derived from the mover at `lastMove.from` in the initial position; squares as algebraic).
  - CHECK: `"Solved board. White king moved from e1 to f1. Safe from check."`
  - CAPTURE: `"Solved board. All 3 pieces the knight can take are marked."`
  - MAZE: `"Solved board. The pawn moved from e4 to e5. Star reached."`
  - TACTIC: `"Solved board. White knight moved from e4 to f6. Hanging piece won."` — use generic `"Tricky trick solved."` + move; exact review line.
- Board wrapper has `testTag("review-board")`; it is focusable (contentDescription creates
  a node) but not clickable; no "double tap to activate".
- All new buttons: `Role.Button`, `onClickLabel`, press/focus ring, ≥ 48 dp (primary
  ≥ 72 dp high). `👀 Look at it` and `🔁 Again` are Icon+text, labels remain readable at
  font 2.0 (or icon-only at ≥ 1.5 with same contentDescription).
- Review never steals focus without announcing: on entering, `review-title` is live region
  and TTS speaks the review line (same content). On Back, focus returns to
  `celebration-review`.

### 4.9 No traps, no failure, no accidental loss

- There is **no disabled control** in Celebration or Review; every tap responds immediately.
- Primary Next is always visible on the first frame and never requires dismissing Review.
- Back is always present in Review (56 dp, top-left, same place as other screens) and
  system Back always works; both return one step (Review → Celebration), never backwards
  past the reward. From Celebration, Back exits to Pack/Daily hub (not a trap).
- No destructive action (reset/hint/play again) appears in Celebration/Review; no
  countdown, no "are you sure", no drag, no swipe, no long-press.
- Board taps in Review do nothing and give no error/wobble.
- Tapping `🔁 Again` or speaker repeatedly is safe (flush speech, replay same visual).
- Tapping Next repeatedly navigates once (clear celebration/reviewing on first tap).
- Daily flow keeps the same review: `👀 Look at it` + `HOME ▶`, same Back rules.
- Stars are saved **before** Celebration; repeating Review or backing out never changes
  stars or duplicates streak/sticker/`recordSolve`.

### 4.10 Developer handoff (P0)

**Files / props affected**

- `ui/ChessieApp.kt`
  - `CelebrationState` gains `puzzle: Puzzle` (or fields `piece`, `explanation`,
    `lastMove: Pair<Square, Square>?`, `foundTargets: Set<Square>`, `finalPosition: Position`)
    and keeps `packId`, `puzzleId`, `stars`, `kind`, `isDaily`. Simplest: pass a
    `SolvedSnapshot` (position, lastMove, foundTargets) from `PuzzleScreen.onSolved`.
  - Add `var reviewing by remember { mutableStateOf(false) }`; reset when celebration
    cleared. `BackHandler` branch order: intro → reviewing (`reviewing = false`) →
    celebration (close; daily → `Screen.Daily`, else `Screen.Pack(packId)`) → screens.
  - `PuzzleScreen.onBack` and BackHandler `Screen.Puzzle`: if `current.isDaily` →
    `Screen.Daily`, else Pack.
  - `onSolved(stars, snapshot)` records solve/daily once then sets celebration.
    `CelebrationOverlay(... onReview = { reviewing = true }, reviewing = reviewing, ...)`
    or host both states in one overlay composable so `celebration` stays non-null in Review.
  - Central `finishCelebration()` computes destination from `hasNext`, `isDaily`, `pack`;
    used by `celebration-next` and `review-next`. `doneLabel`: `HOME ▶` / `DONE ▶` /
    `NEXT ▶`. Fix celebration spoken line to include title (`titleWord` map).
  - Daily celebration: diff `progress.stickers` before/after `recordDailySolve` and pass
    `daily = DailyExtra(streak, newSticker?, tomorrow = true)` to overlay (UX-12).
  - PieceIntro: pass `audio = audio`; call speak once with `lesson.spoken` (UX-09).
  - Remove Home direct reset wiring (UX-02).
- `ui/screens/PuzzleScreen.kt`
  - Snapshot final state to `onSolved` in the `solveStars` effect:
    `SolvedSnapshot(position = viewModel.position, lastMove = viewModel.lastMove,
    foundTargets = viewModel.foundTargets)` (position is already final when solve fires).
  - Per-kind `almost` line + caption (UX-06); miss square/caption (UX-07); hint persistence
    + flush speech + caption (UX-08); daily back callback unaffected (root handles).
- `ui/screens/Celebration.kt` (rename/extend; export both `CelebrationOverlay` card and
  `ReviewScreen` or one composable switching on `reviewing`)
  - Remove 600 ms gate/delay; two stacked buttons; 48 dp speaker; 15 sp detail; scrollable
    card with height cap; title-based spoken line; daily block slot; tags.
  - New `ReviewScreen` (could live here or `ui/screens/ReviewScreen.kt`): header,
    explanation card, read-only `ChessBoard` configured from snapshot/puzzle, footer
    `Again` + primary, `ReviewCopy` helper producing text/spoken/board summary per kind.
- `ui/components/ChessBoard.kt`
  - New params (all defaulted so existing calls compile):
    `reviewMode: Boolean = false`, `reviewLastMove: Boolean = false` (strong style),
    `escapeCrosses: List<Square> = emptyList()`, `boardSummary: String? = null`.
  - In `reviewMode`: draw strong last-move squares + arrow; draw ✕ badges; skip
    selection/destinations/hints/wobble; square overlay Boxes become non-clickable and
    semantics cleared; wrapper gets `boardSummary` contentDescription + caller's testTag.
  - Extract colors via `LocalHighContrast` for review strokes (Cream outer/Cocoa inner).
  - Existing normal-play last move can use stronger 32 % + ring (UX-16).
- `viewmodel/PuzzleViewModel.kt`
  - No logic change needed for P0; `position`, `lastMove`, `foundTargets`, `solveStars`
    are already exposed and final at solve time. Expose `finalPosition` alias if cleaner.
  - Optional P1: helper for escape crosses isn't needed in VM; Review computes
    king neighbours from `snapshot.position` (`kingSquare(Color.BLACK)` + 8 neighbours
    inside board, excluding king square).
- `data/ProgressStore.kt` — only for P1 UX-10 (`lastMoves` map, JSON `"lastMoves"`, keep in
  `InMemoryProgressStore` + `SharedPrefsProgressStore`, cleared in `reset()`, tests).
  P0 needs no schema change.
- `audio/ChessieAudio.kt` — no API change; use `speak(line, flush = true)`. Optionally add
  `stop()` for navigation; currently new screen speech flushes.
- Copy source: create `ui/screens/ReviewCopy.kt` (or extend existing strings) with
  `fun reviewLine(puzzle, lastMove): UiText(text, spoken)` and `boardSummary(...)` so text
  and speech cannot drift; add unit tests for all 5 kinds.

**New test tags:** `celebration-review`, `review-screen`, `review-back`, `review-title`,
`review-explanation`, `review-speaker`, `review-board`, `review-replay`, `review-next`,
`review-stars`. Keep `celebration`, `celebration-next`, `celebration-speaker` for
regression.

---

## 5. UX acceptance checks for QA

### 5.1 P0 — Review after a correct answer (must all pass)

- [ ] **All kinds:** solve one of each kind (maze, capture, check, mate, tactic). Celebration
  shows `👀 Look at it` directly above `NEXT ▶` (or `DONE ▶` / `HOME ▶` for daily/pack end);
  both are visible and enabled on the first frame (tap at t=0 works).
- [ ] **Checkmate specifically:** solve any mate; tap `👀 Look at it`; board shows final
  position with from/to rings + arrow, black king halo + dashed ray from the winning piece,
  and ✕ badges on every in-bounds king-neighbour square; explanation reads
  "The queen/rook traps the king. Checkmate!"; spoken line adds "No way out!" and begins
  on entry; speaker repeats it.
- [ ] **Review content per kind:** capture review rings the source piece and ghosts every
  target with Sunny ring; maze review shows target star + last-move arrow and
  "You walked the {piece} to the star!"; check review shows safe king move and "Safe! Your
  king is out of check."; tactic review shows last-move arrow (+ check ray if final check)
  and asset explanation. No hint rings, dots, selection rings, or pulses on open.
- [ ] **Read-only board:** tapping any square in Review changes nothing (no selection,
  dots, wobble, voice, tone) and does not dismiss Review.
- [ ] **Back while reviewing:** ◀ (`review-back`) and system Back both return to the
  Celebration card with same stars/title; they never go to Pack/Home. Repeated Back from
  Celebration goes to Pack (normal) or Daily hub (daily). Focus returns to
  `celebration-review` under TalkBack.
- [ ] **Next from Review:** same destination as Next from Celebration: next puzzle; last
  puzzle → its own Pack with `DONE ▶`; daily → Home with `HOME ▶`. Multi-tap navigates once.
- [ ] **Again:** `🔁 Again` replays highlight sweep + speaks the review line; board never
  resets; under reduced motion no animation occurs, only speech.
- [ ] **No re-recording:** opening Review, backing, reopening, replaying, speaking again
  never increments stars, streak, sticker or daily credit; star count and Pack stars
  unchanged before/after.
- [ ] **Daily:** solve daily → celebration includes daily block (streak line; sticker card
  only if newly earned; "Tomorrow has a new puzzle!"); `👀 Look at it` + `HOME ▶` both work;
  Review Back → celebration → Back → Daily hub; Next from either → Home; replay same day
  does not increment streak or re-show "new sticker".
- [ ] **Reduced motion:** no confetti/entrance; both buttons immediate; review marks all
  present; Again speaks without animation; instant transitions.
- [ ] **High contrast:** enable High-contrast board; open Review for a mate; arrow, double
  rings, ray, ✕ badges are all distinguishable on dark green and cream squares.
- [ ] **Font 2.0 / 360×640:** Celebration and Review at font scale 2.0: no clipped label or
  off-screen button; card scrolls if needed; Review board ≥ 220 dp; header/footer not
  clipped.
- [ ] **TalkBack:** focus order §4.8; `👀 Look at it` announces "Look at it. See how you
  won."; Review board is one node containing "Solved board … Checkmate … no escape";
  64 squares are not individually focusable in Review; again/next/speaker/back labelled.

### 5.2 P1/P2 fixes QA should verify

- [ ] **Gate (UX-02):** tapping "For grown-ups"/⚙️ shows hold dialog, never reset; early
  release cancels; 2.0 s hold with visible ring opens Settings; no ≤ 3-tap path from Home
  clears progress; Settings and Home reset copy both mention stars, stickers, daily
  streaks cleared and settings preserved; Settings reset buttons have tags.
- [ ] **Celebration buttons (UX-03):** no `delay`; Next tap at 0 ms works; no disabled look;
  reduced motion skips confetti; Back active.
- [ ] **Navigation labels (UX-04):** Pack-end celebration in Knights, Checkmate!, Tricks
  shows `DONE ▶` (not "Pawn Party"); daily Back routes to Daily/Home correctly; mid-daily
  Back → Daily hub.
- [ ] **Celebration voice (UX-05):** mate says "Checkmate! …", check says "Safe king! …",
  tactic says "Tricky trick! …"; speaker repeats full line; detail ≥ 15 sp.
- [ ] **Almost (UX-06):** tactic wrong move speaks "Almost! Look for a trick." (not king
  line); visible "Almost!" caption for mate/tactic; clears on next move.
- [ ] **Miss (UX-07):** reduced motion + sound off: wrong tap shows square outline ~500 ms;
  voice on first miss says "Hmm. Try another square."; no whole-board shake when reduced.
- [ ] **Hints (UX-08):** hint rings persist >10 s until next tap; speech starts immediately
  (flush) even if instruction was speaking; reduced motion shows both rings immediately;
  hint caption visible; hint absent in Celebration/Review.
- [ ] **Intro (UX-09):** opening each non-pawn pack intro auto-speaks lesson once; speaker
  replays; no "TIM" in any visible/spoken line; close ≥48 dp; high-contrast demo matches.
- [ ] **Reopened solved (UX-10, if implemented):** solved tile opens Solved landing;
  stored `lastMove` highlighted in Review; Play again resets; old data without `lastMoves`
  falls back; reset clears `lastMoves`.
- [ ] **Home map (UX-11):** 360×640 font 1.0/1.3: all 9 islands reachable/tappable, no
  overlap with PLAY; Tactics tile reachable.
- [ ] **Touch targets (UX-13):** bounds ≥ 48×48 dp for parent link, gear, Daily, sticker,
  star pill, Daily sticker button, celebration/review speaker, intro close, back buttons.
- [ ] **Font 2.0 (UX-14):** Home, Pack header, Puzzle instruction, Celebration, Review,
  Daily hub, Settings show no clipped text/buttons at 360×640; Daily scrolls.
- [ ] **A11y roles (UX-15):** every control Role.Button + label + onClickLabel + visible
  pressed/focus; Pack tiles read once; gate hold has semantics + ring + 2000 ms; scrim not
  focusable.
- [ ] **Contrast / last move (UX-16):** normal play last move visible on light+dark squares
  and capture; high contrast covers intro/review/hint marks; secondary text ≥13 sp and
  ≥4.5:1.
- [ ] **Pack polish (UX-17):** header count updates; return from puzzle restores grid
  scroll; completed tile has ✓; locked tap names the needed number.
- [ ] **Daily hub (UX-18):** Done chip after solve; "N days in a row!" sentence; week strip
  one TalkBack node; sticker book Back returns Daily when opened there; PLAY TODAY casing.
- [ ] **Settings (UX-19):** whole row toggles; voice off hides speakers / shows chip;
  test tags present; TTS failure notice if simulated.
- [ ] **Copy (UX-20):** mate celebration never says "Pawn power!"; primary labels
  `... ▶`; new lines ≤ 8 words; no "wrong/error/fail/danger/lose".
- [ ] **Date (UX-21):** date change + resume updates daily card/puzzle; streak uses pickup
  date; process death preserves solved stars.
- [ ] **Regression:** 56 existing unit tests + new ReviewCopy/escape-cross/progress tests
  green; APK installs; offline; no new permissions; evidence screenshots for celebration
  with both buttons, mate review (all marks), capture review, daily celebration, review at
  font 2.0, review in high contrast, review with reduced motion.
