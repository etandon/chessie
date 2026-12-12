# Sprint 4 — Developer Log ("Mate in One")

## Shipped
- **Full 50 mate-in-one pack.** Tiles 1–5 stay the Sprint 3 queen intro; the rest are
  ordered by piece count, then by number of mating lines (more forgiving first):
  rook mates before queen+pawn and rook+pawn sets. Pack is grouped into five bands of
  ten ("MATES 1–10" … "MATES 41–50") and unlocks sequentially.
- **Home:** Checkmate! card shows `0/50` progress and a NEW chip once the 5-escape gate
  opens; still gate-aware, all other worlds open.
- **Hint ladder (mate):** press 1 highlights the checking piece ("look for a check"),
  press 2 highlights the mating piece, press 3 reveals the destination. Auto-hint after
  two "almost" attempts. A hint costs stars but never blocks.
- **"Almost!" handling:** a legal non-mating move is `ALMOST` (not a miss): no wobble,
  board unchanged, selection kept, spoken "Almost! The king got away." Two almosts
  trigger a hint.
- **Any mate accepted:** solve whenever the resulting position is checkmate, including
  alternative mates not listed in the JSON. Illegal moves still wobble.
- **Why it works:** the celebration shows the puzzle's explanation under the praise
  (e.g. "The queen traps the king. Checkmate!") and the title is "Checkmate!".
- **Celebration Next lock:** 600 ms, so rapid taps cannot skip the reward.

## Tests
`./gradlew :app:testDebugUnitTest --rerun-tasks` → **51 tests, 0 failures**.
New/changed:
- accepts a listed mate and an alternative mate,
- legal non-mate returns `ALMOST`, leaves position unchanged, increments almost count,
- all 50 mate FENs/solutions validated by `PuzzleDataTest` (legal + checkmate).
The 50-puzzle display order does not change ids or FENs; progress is per puzzle id.

## Device verification
- Mate pack shows 5 bands × 10 tiles; tile 1 unlocked; tile 2+ sequential.
- `mate-queen-3` solved e6→e8; celebration "Checkmate!", 3 stars, why line.
- Pack header reads "Checkmate!", intro auto-shows once, ⓘ replays.

## Deferred
- 3-beat animated why-strip (currently one explanatory line).
- Ghost destination preview at hint level 3 (reveals the square).
- Medal strip per 5 mates / home medal row (progress is dots + count).
- Star scoring is best-only; no separate 50-complete celebration yet.

## Evidence
`sprints/sprint-03/evidence/s3-mate-intro.png` (pack bands), `s3-mate-solved.png`
(celebration), `sprints/sprint-04/evidence/current-screen.png` (50-tile pack).
