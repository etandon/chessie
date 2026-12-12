# Sprint 7 — "Daily Puzzle & Streaks"

**Exit:** an offline daily loop that survives dates, time zones and clock changes.

## 1. Goal and JTBD

S7 gives Chessie a reason to be opened tomorrow — no notifications, scores or guilt.

**JTBD:** *"When I open Chessie, give me one special puzzle that is mine today, and
something to collect for coming back, so I want to return tomorrow."*

## 2. Scope

**MUST**
- **Daily card** on Home: sun, "Today's puzzle", streak flames, solved-today state.
- Deterministic daily pick, fully offline.
- One credited solve per local date; replay is free and keeps stars.
- **Streak**: +1 consecutive days, reset after a gap; replay is a no-op.
- **7-day calendar** (last 7 dates) on card and celebration.
- **Sticker book**: 12 stickers, stored unlocks, grid screen from Home.
- Sticker at solve; "Come back tomorrow!"; no notification.
- Refresh "today" on resume.
- Parent reset clears streak, dates, stickers; keeps settings.

**SHOULD:** spoken sticker names/streak counts; "New start!" copy; sticker pop.

**WON'T:** notifications/WorkManager; new puzzle JSON, engine, packs, tactics (S8);
profiles, parent gate, accessibility/tablet (S9); release (S10); accounts, network, ads,
timers, "streak lost" screens, penalties.

## 3. Daily selection

- **Pool:** the 72 movement/capture puzzles (worlds 1–6), sorted by id, frozen in
  `DailyPuzzle.POOL_IDS`. Later puzzles (S8) never join, so dates map to the same puzzle.
- `index = floorMod(epochDay * 61 + 7, 72)`: same date → same puzzle everywhere; no
  back-to-back repeat; a favourite returns every 72 days.
- Opens directly, **not gated**; every puzzle has voice, hint and a reachable win.
- Stars use `recordSolve`; the card then shows ✓ and "You played today!".

## 4. Streak rules

Date = device **local** date (`LocalDate.now()`), no network. First credited solve of `d`:

- Never played, or gap > 1 day → streak = 1 (gentle reset).
- `last == d` → unchanged, no credit.
- `last == d − 1` → streak + 1.
- `last > d` (clock back) → unchanged, no credit.
- Jump forward > 7 days → streak = 1 (no farming).

- Capture the date at **open**; finishing after midnight credits the opening date, so a
  late solve is never lost.
- **No punishment:** no red or "you lost". A missed day is a soft empty dot; voice says
  "A new start!" Streak 0 is never shown.
- Real counts display; the calendar shows the last 7 dates.

## 5. Sticker unlock table (12)

Evaluated after every solve; stored union prevents duplicates.

| Sticker | Unlock |
|---|---|
| 🌟 First Star | first solve |
| 🖐️ High Five | 5 solved |
| 🎈 Ten Balloons | 10 solved |
| 🐣 Hello, Daily! | first daily |
| 🔥 Warm Streak | 3 days |
| 🌈 Rainbow Streak | 5 days |
| 👑 Week Crown | 7 days |
| 🐥 Pawn Party Pro | all pawns (12) |
| 🐴 Knight Rider | all knights (12) |
| 🛡️ Safe King | all check (15) |
| 🎉 Checkmate! | first mate |
| 🦊 Daily Friend | 10 dailies |

Unearned slots show a silhouette and "?"; earned stickers speak their name.

## 6. User stories

1. **Today.** I open Chessie, see a sun card, and one tap starts today's puzzle.
2. **Replay.** I replay freely; stars never drop, my streak does not grow twice.
3. **Streak.** Flames count my days; seven dots show this week.
4. **Miss a day.** I return after a week: "A new start!", streak 1, everything else kept.
5. **Stickers.** My book has 12 places; I hear what to do next.
6. **Tomorrow.** Chessie says "Come back tomorrow!" and the button goes Home.

## 7. UX constraints

Daily card first under the star bank: ≥96 dp, one tap. Sticker grid 3×4, cells ≥88 dp, no
scroll at 360×640/font 1.3. Calendar dots ≥28 dp with a ✓, never colour alone. All strings
spoken. No timers or badges; reduced motion static.

## 8. Metrics, risks, DoD

**Metrics.** Kid starts the daily in ≤3 taps/10 s, replays and accepts "played today",
finds the sticker book. System: same date → same id across 400 dates and 3 time zones;
streak cases green; no double credit in 20 replays; clock-back and +30-day jumps safe;
reset keeps settings; S4–S6, tests, perft, APK green.

**Risks → mitigations.** *Time zone/travel*: local date, refreshed on resume, captured at
open. *Clock changes*: backward → no credit; forward > 7 days → reset. *Replay*: credit
keyed to date; stars keep best. *Streak guilt*: no red or "lost" copy; stickers never
revoked. *Midnight*: credit the opening date. *Home clutter*: one card, one button.

**DoD.** Daily card + frozen pool; streak cases; calendar on card and celebration; 12
stickers + book; tomorrow line; resume refresh; reset; no text-only state; tests/perft/APK
green; offline; tagged `sprint-07`.

## 9. Developer handoff

**State (`ProgressSnapshot`).** Add `streak: Int = 0`, `lastDaily: String? = null`,
`dailyDates: Set<String> = emptySet()` (keep 30), `stickers: Set<String> = emptySet()`.
Persist all four; old JSON migrates to empty. `recordSolve` unchanged.

```kotlin
object DailyPuzzle {
    val POOL_IDS: List<String>       // 72, sorted, frozen
    fun pick(date: LocalDate, packs: List<PuzzlePack>): DailyRef?
}
fun nextStreak(streak: Int, last: String?, today: LocalDate): Int
fun stickersFor(completed: Map<String, Int>, streak: Int, dailies: Int): Set<String>
```

**Store.** `recordDailySolve(dateIso)`: no-op when `lastDaily == dateIso`; else streak per
§4 plus the dates/stickers union. Stars stay a separate `recordSolve`. Reset clears all
four fields.

**Screens.** `DailyCard` (Home, `daily-card`), `StreakCalendar` (card + celebration),
`StickerBookScreen` (`Screen.StickerBook`, 3×4, `sticker-<id>`), daily celebration variant
(sticker, calendar, tomorrow line, Home). `Screen.Daily` reuses `PuzzleScreen`; back →
Home; `dateAtOpen` in `rememberSaveable`; refresh `today` on `ON_RESUME`. Packs unchanged.

**Tests.** `DailySelectionTest`: ids exist, same date → same id, 400 dates never repeat the
prior day, pool 72. `StreakTest`: §4 cases, midnight, replay, clock-back, +30 days.
`StickerTest`: triggers, exactly 12, no duplicates, reset, new-id detection.
`ProgressStoreTest`: persist, migrate, settings kept on reset. UI: 3-tap start, replay copy,
12 cells/48 dp, spoken names, 1.3/2.0 fonts, reduced motion, regressions, perft, APK.
