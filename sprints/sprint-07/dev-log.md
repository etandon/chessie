# Sprint 7 — Developer Log ("Daily Puzzle & Streaks")

## Shipped
- **Daily puzzle:** deterministic from the local date over the 72 piece-world puzzles
  (`floorMod(epochDay, 72)`), fully offline. A daily hub shows the puzzle, a 7-day
  calendar, streak flame, sticker preview and sticker-book link.
- **Streak:** first daily = 1; consecutive local date +1; replaying the same day is a
  no-op; a gap resets gently to 1. Dates are stored as ISO strings; last 30 kept.
- **Stickers:** 12 collectibles (first star, 5/10/20 solves, streaks 2/3/5/7, pawn world,
  knight world, all check escapes, first mate). Stickers persist once earned, even if a
  streak later resets. Sticker book with locked silhouettes, names and counts.
- **Daily celebration:** daily solve records stars and the streak once, ends with a
  "Home ▶" button (not the next puzzle).
- **Home:** Daily Puzzle pill, streak flame, and sticker-book button above the map.
- **Settings reset:** clears stars/daily/stickers but preserves sound, voice and motion.

## Tests
`./gradlew :app:testDebugUnitTest --rerun-tasks` → **54 tests, 0 failures**.
New: daily streak consecutive/same-day/gap; sticker unlock and permanence; reset clears
daily but keeps settings.

## Device verification
- Daily hub rendered; today's king maze solved via tap-tap; celebration 3 stars.
- Home streak became 1; daily hub showed "done", today's calendar star, 1/12 sticker.
- Sticker book rendered 12 slots with First Star unlocked.
- Evidence: `sprints/sprint-07/evidence/`.

## Deferred
- Notifications/reminders (explicitly out).
- Sticker reveal animation; daily-specific praise.
- First-daily and 10-dailies stickers suggested by PM; current 12 cover solves/streaks/worlds.
