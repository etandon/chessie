# Sprint 7 UX — "Daily Puzzle & Streaks"

One sun card on the map, one puzzle a day, a seven-dot week, 12 stickers never taken back.
No notifications: tomorrow is a place you can see.

## 1. Principles

1. **Today is a place, not a popup.** One card, same spot.
2. **One pulse.** The next island breathes; this card stays still.
3. **Nothing is lost.** A gap restarts the streak at one; stickers stay.
4. **Collect, don't count.** A sticker is a character, not a score.

## 2. Home — one sun card, one sticker button

The hero title retires; the card replaces it, 🦊 on its corner. Header adds 📖 by the star
bank.

```
│ For grown-ups ⚙️          📖5  ⭐411 │ 48
│ ┌─────────────────────────────────┐ │
│ │ ☀️ Today's puzzle           🔥 2 │ │ 96  DailyCard
│ │ ● ● ○ ○ ○ ○ ○           (▶)     │ │
│ └─────────────────────────────────┘ │
│ 8 islands 2×4, 94–104 dp, unchanged │
│            [   PLAY ▶   ]           │ 84
```

`DailyCard` — full width, 96 dp, Warm, Cocoa 2 dp stroke; 56 dp Sunny disc; `Today's
puzzle` 17 sp bold; 7 dots at 28 dp; 40 dp ▶ disc. Unplayed: 3 dp Grass rim. Played: `✓`
seal and `You played today!` 13 sp replace ▶, rim off. Tap → hub.

Islands: 94 dp at 360×640 (S5 floor now 94, still ≥90 touch), eight visible; 104 when
taller.

## 3. Daily hub

Two taps to play; one screen shows today, week, prize.

```
◀              ☀️ Daily Puzzle        🔥 2   56
              ╭──────────╮
              │ ☀️ DAY 2 │   116
              ╰──────────╯
            2 days in a row!         26
        ● ● ○ ○ ○ ○ ○  28 dp       48
   ╔══════════════════════════════╗
   ║  🎁 A sticker is waiting!      ║ 72
   ╚══════════════════════════════╝
        [   PLAY TODAY ▶   ]       84
        📖 My Stickers      5/12   64
```

Played: `PLAY AGAIN ▶` under a 32 dp `✓ Done today` chip — replay is free and no streak
grows twice. If the picked piece is new (`packId !in introSeen`), PLAY first shows the
existing 2.5 s intro; teaching, not gating. Back 56 → map.

## 4. Streak calendar

Seven 28 dp dots, oldest left, today right; no weekday letters. Done = Sunny + Cocoa ✓;
today = 2 dp Cocoa ring; missed = 20 % outline; future = 12 %. Below: `2 days in a row!`
20 sp; seven swaps once to `A whole week!`. One TalkBack node: "Two days in a row."

One `StreakStrip(dates, today, dot)` at 28 dp on card, hub and celebration.

## 5. Sticker book

`📖 My Stickers 5/12`, 3×4 grid of 88 dp cells, 10 dp gaps, no scroll at 360×640 / font 1.3.
Earned cells speak their name; locked cells speak their hint.

`🌟 First Star` (first solve) · `🖐️ High Five` (5) · `🎈 Ten Balloons` (10) · `🐣 Hello,
Daily!` (first daily) · `🔥 Warm Streak` (3 days) · `🌈 Rainbow` (5) · `👑 Week Crown` (7)
· `🐥 Pawn Party Pro` (all pawns) · `🐴 Knight Rider` (all knights) · `🛡️ Safe King` (all
checks) · `🎉 Checkmate!` (first mate) · `🦊 Daily Friend` (10 dailies).

Earned: Warm disc, Sunny ring, emoji, name. Locked: dashed outline, emoji silhouette, `?`,
hint — goal visible, surprise kept.

**Reveal:** the cell flips 380 ms 0.6→1.06→1.0, ring sweeps 180 ms, `star()`, name caption
2.5 s. Two stack, newest on top: "You won two stickers!". Reduced: 120 ms fade.

## 6. Daily celebration

Extend `CelebrationOverlay` with an optional `daily` block: ⭐⭐⭐ → 7 dots → a 72 dp
sticker card (`🐣 New sticker! Hello, Daily!`) → `Tomorrow has a new puzzle!` 15 sp + 🔊 →
a 72 dp `Back to map ▶`. No Next: a daily is one puzzle. Seven days adds "A whole week!".
Replays skip the reveal and the today-pop.

## 7. Replay, missed day, clock change

| Case | Behaviour |
|---|---|
| Played today | ✓, PLAY AGAIN, no streak/sticker; stars keep best |
| Gap 2+ days | streak → 1; empty dots; "A new start! Day one." No red, no "lost" |
| Clock back | `lastDaily > today` ⇒ no credit, no sticker |
| Jump >7 days | streak → 1; travel cannot farm a week |
| Timezone | local `LocalDate` ISO strings, never timestamps |
| Midnight | date captured at open; a late finish credits that date |
| Replay ×20 | credited once |
| Reset | clears streak, dates, stickers; settings survive |

## 8. Copy

| Text | Spoken |
|---|---|
| ☀️ Today's puzzle | "Your puzzle for today!" |
| 🔥 2 | "Two days in a row!" |
| PLAY TODAY ▶ | "Let's play today's puzzle!" |
| PLAY AGAIN ▶ | "Play it again!" |
| ✓ You played today! | "You played today. Come back tomorrow!" |
| 📖 My Stickers 5/12 | "My stickers. Five of twelve." |
| ? Pawn Party Pro | "Finish all the pawn puzzles!" |
| New sticker! | "New sticker! Hello, Daily!" |
| Tomorrow has a new puzzle! | "Tomorrow has a new puzzle!" |

Lines ≤ 8 words; never "wrong", "lost", "broken", "failed".

## 9. Motion & accessibility

| Motion | Full | Reduced |
|---|---|---|
| Sun, flames | static | static |
| Sticker reveal | flip, spring, confetti | 120 ms fade |
| Today's dot | 160 ms pop + `star()` | instant |
| Celebration | S4 confetti, 600 ms gate | none, Back at once |

Targets: card 96, 📖 48, PLAY 232×84, back 56, sticker 88. Card is one `Role.Button`:
"Today's puzzle. Two day streak. Not played yet." Sticker cells are buttons,
`onClickLabel = "Hear the sticker"`; locked reads its hint. Focus: 📖 → stars → card →
islands → PLAY; book: back → 12 cells; hub: back → strip → PLAY → stickers. Never colour
alone: ✓, counts, `?`, hints. Font 2.0: "Daily", no names, dots 28 dp, book scrolls.

## 10. Scope guard

**In:** card, hub, streak rules, strip, 12 stickers + book, reveals, daily celebration,
replay/gap/clock rules, resume refresh, a11y, reduced motion, tests.
**Out:** notifications, WorkManager, widgets; new puzzles or pool edits; tactics (S8);
profiles, parent gate, tablet (S9); accounts, cloud, leaderboards, localisation.

## 11. Developer handoff

**State:** `streak: Int`, `lastDaily: String?`, `dailyDates: Set<String>` (last 30),
`stickers: Set<String>`; `reset()` clears all four; `recordSolve` tops up stickers;
`recordDailySolve(date)` implements §7, idempotent per date.

**Logic:** `DailyPuzzle.pick(date, packs)` over the frozen 72-id pool,
`floorMod(epochDay * 61 + 7, 72)`, never yesterday; `Stickers.unlockedFor(completed,
streak, dailies)` returns §5's union (add `dailies` for Hello, Daily!/Daily Friend).

**UI:** `ui/components/{DailyCard,StreakStrip,StickerCell,StickerReveal}.kt`;
`ui/screens/{DailyScreen,StickerBookScreen}.kt`; `CelebrationOverlay(daily: DailyExtra? =
null)`. `Screen.Daily`/`Screen.Stickers`; Stickers→Daily→Home on Back. `HomeScreen` gains
`onDaily`, `onStickers`.

**Wiring:** `today = LocalDate.now()` refreshed on `ON_RESUME`; card → Daily; PLAY opens
`Puzzle(isDaily = true, openedOn = today)`; `onSolved` calls `recordSolve` then
`recordDailySolve(openedOn)` when uncredited, then shows the daily overlay.

**Tags:** `daily-card`, `daily-screen`, `daily-play`, `daily-stickers`, `streak-strip`,
`sticker-book`, `sticker-<id>`, `sticker-reveal`, `daily-celebration`.

**Tests:** streak (consecutive, gap→1, same-date no-op, clock-back, +30), pick stable over
400 dates / 3 zones / reinstall, 20 replays credit once, 12 stickers max and never revoked,
reset keeps settings, islands ≥94 with eight visible at 360×640 / font 2.0, static reveal.
