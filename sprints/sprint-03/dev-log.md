# Sprint 3 — Developer Log ("King in Check")

## Shipped
- **Home:** 8 worlds, new "THE KING'S STORY" row; King in Check open; Checkmate! gated
  behind 5 escapes with a lock label ("0 of 5 escapes").
- **Check lesson:** auto-shown once per install, replay via ⓘ. Mascot card explains
  "Move, block, or take the checker!" with eight safe-neighbour dots on a mini-board.
- **Check-escape gameplay:** king pre-selected, check halo (Cocoa ring + Sky breathing
  ring), dashed attack ray from the checker, legal escapes as dots. Any legal king move
  solves; unsafe taps wobble and keep selection. 15 puzzles in a hand-tuned order.
- **Mate intro:** Checkmate! unlocks after 5 check escapes; auto lesson ("Check plus no
  escape. You win!") and the first 5 mates (Sprint 4 now shows all 50).
- **Star scoring:** 3 clean / 2 with misses or hints / 1 completion; hints never block.
- **Celebration:** "Safe king!" for escapes, "Checkmate!" for mates, with a short
  why-it-works line for mates.

## Tests
`./gradlew :app:testDebugUnitTest --rerun-tasks` → **51 tests, 0 failures**.
New tests:
- check starts with king selected and checker detected (rook h2),
- any safe king move solves, unsafe square misses without moving,
- mate accepts a real mate and an alternative mate,
- a legal non-mate returns `ALMOST` (no miss/wobble, position unchanged).

## Device verification (emulator-5554)
- Clean Home shows 8 worlds and the locked Checkmate card.
- Check intro renders; first puzzle shows check halo, attack ray, six safe dots.
- Solved 5 check puzzles through the UI; Home then showed Checkmate unlocked with NEW
  and 0/50; check progress 5/15.
- Mate intro rendered; `mate-queen-3` solved e6→e8; celebration "Checkmate!" + 3 stars
  + explanation. Evidence in `sprints/sprint-03/evidence/`.

## Deviations
- The 3-chapter TIM lesson, take/block drills, and the stalemate demo are not built;
  data has king-move-only check puzzles. TIM is taught in the lesson copy. Deferred.
- Later check puzzles show safe dots only (not all king squares with unsafe wobble).
- Stalemate is not yet playable; only the concept is mentioned in the mate lesson.

## Fixes folded in
- Pack grid index bug: a captured `baseIndex` produced an out-of-bounds crash for
  grouped packs; each section now captures its own start index.
- Pawn intro no longer auto-shows (replay-only), per QA S2-01.
- Celebration Next remains locked 600 ms.
