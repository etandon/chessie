# Sprint 11 — Plan ("UX Polish & Solution Review")

**Goal:** after a correct solve (starting with Checkmate) let the child/parent review the
solved board and solution before continuing, and run a full UX audit across every
screen/flow to fix real user-facing issues — without changing the child loop or any
non-negotiable.

## Background / problem statement

Today a correct solve calls `onSolved` → `CelebrationState` → `CelebrationOverlay`, a
full-screen scrim over `PuzzleScreen`. The card shows mascot, title, stars, praise,
occasionally an explanation, and a single Next/Done button. Taps on the scrim are
swallowed and `PuzzleViewModel.solved` ignores board taps, so the child never gets to
look at the mating position or replay the solution; Checkmate opens the overlay
immediately after the move. Back from the celebration jumps to Pack (even for a Daily
puzzle); Next opens the next puzzle / Pack; the Done label is hardcoded `"Pawn Party ▶"`
regardless of pack; explanation is passed only for MATE1/TACTIC, so Check/maze/capture
have none to review. Other audit targets already visible in code: Back from a Daily
puzzle goes to Pack, Sticker Book back always goes Home (also when opened from Daily),
Home's "For grown-ups" link opens reset without the hold gate, the gate says 2 seconds
but waits 1600 ms, and several home/pack/settings labels are 9–10sp.

## Scope

**MUST**
- Post-solve solution review for every correct solve (P0 Checkmate/mate1): solved board
  stays visible and unobstructed; last move highlighted; mate/king state clear; short
  explanation visible and spoken; big controls to look again/continue. No reading
  required — speech + visuals first, parent-readable text second.
- Context-correct navigation and Back: Next/Done from review goes to next puzzle, Pack,
  Daily or Home as appropriate; Done label names the current pack; Back never silently
  drops Daily/context.
- Full UX audit of every screen and flow (Home, Pack, Puzzle, Celebration/review, Daily,
  Stickers, Settings/parent gate, system Back, first launch): UX writes `ux.md` with
  prioritized P0/P1/P2 findings; Developer fixes all P0 and real P1 findings; P2s fixed
  when cheap or explicitly parked.
- Preserve all non-negotiables: tap-tap only, no reading required, no failure states,
  no timers, offline/no ads/no accounts/no network permission, correct chess rules,
  157 puzzles still validated.
- Tests: existing 56 unit tests stay green; add tests for review/navigation/viewmodel
  behavior. Debug APK assembles and installs.
- Evidence: before/after screenshots per P0/P1 fix (review flow incl. a Checkmate, Daily,
  parent gate), test output, installed APK path, QA report.

**SHOULD**
- "Show again" replay of the solution move for pre-readers on the review screen.
- Parent-friendly plain-language explanation of why it is mate (in check, no escape)
  with speaker replay.
- Accessibility checks on new/changed UI: TalkBack labels, ≥48dp targets, large font
  scale, reduced-motion and high-contrast variants.
- Copy/behaviour consistency for parent gate (2 s vs 1.6 s), reset entry paths, Daily and
  Sticker Book return paths.

**WON'T**
- No new puzzles or progression mechanics; no engine/rule rewrites unless a verified UX
  bug requires it.
- No accounts, cloud, network, ads, billing, new stickers/daily logic.
- No profiles, tablet/landscape redesign, full TalkBack/speech rewrite, or Play signing
  work — only cheap fixes if audited as P1.

## User stories
- **Child solving Checkmate:** after my winning move I can see the board and my solution
  again (or hear why it worked), then tap one big button to continue.
- **Parent reviewing:** I can see the final position, the move, and a plain explanation;
  the app does not skip past it, and Back/Next behave as expected.
- **Child on other screens:** Home/Pack/Daily/Stickers/Settings never dead-end, Back goes
  where I came from, targets are big and icons/tiles are readable.
- **Parent privacy:** grown-up settings/reset remain protected and consistent.

## Priorities
- **P0:** solution review reachable and default after correct solves (all kinds, mate1
  first); context-correct Back/Next; non-negotiables intact; all tests + debug APK green.
- **P1:** real audit findings affecting a child/parent (e.g. Daily/Sticker back, hardcoded
  Done label, explanation gaps, parent-gate inconsistency, touch targets/labels);
  non-reader replay affordance; a11y on changed UI.
- **P2:** cosmetic typography, home map density/small-screen polish, locked sticker hints
  — only if cheap, else documented and deferred.

## Audit sweep to cover
First launch/Home (including locked Mate island, Play, star pill), Pack (sections, locked
and completed tiles, info), Puzzle for each kind (select, move, wrong tap, hint, Almost),
post-solve review for each kind and last-in-pack, Daily before/after solve, Sticker Book
from Home and Daily, parent gate → Settings → reset, system Back on every screen/overlay,
reduced motion, high contrast, large font scale, TalkBack.

## Definition of Done / success metrics / release gate
- Every correct solve ends on a board-visible review state; child can review/replay and
  continue with no reading; Checkmate shows the mating position and explanation; no
  blocking scrim hides the board.
- Back/Next from review and Daily return to the expected context; Done label matches pack.
- All P0 and accepted P1 audit issues closed or PM-approved with rationale; no open P0;
  UX acceptance checks and QA gate pass.
- 157 puzzles validated, 56+ unit tests green, `assembleDebug` installs on emulator,
  no INTERNET permission or new deps/services; evidence committed in
  `sprints/sprint-11/evidence/`; docs updated; `sprint-11` tagged.
- **Release gate:** PM DoD + QA gate + UX acceptance all pass before tag.

## Risks
- Changing the celebration overlay can break delight, timing, reduced-motion, voice or
  existing test tags; keep celebration delight while exposing review.
- Review must not become a text screen for a 6-year-old; default to speech, icons, big
  buttons, with reading as parent backup.
- Navigation changes can affect Daily streak/double-solve recording and test selectors;
  record a solve once and preserve best stars.
- Audit scope creep; timebox P2 and avoid touching engine/validation unless proven.
- New controls may clip at large font scale/small screens; verify on emulator and safe
  drawing insets. Watch BackHandler priority between intro, review and celebration.
