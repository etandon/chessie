# Sprint 5 — Developer Log ("Adventure Map")

## Shipped
- **Home is now a map:** 8 islands in a serpentine 2×4 path with a dashed trail,
  numbered island badges, emoji art, star sockets, `solved/total`, and a completed flag.
- **Island states:** open, next (Sunny ring + 🦊), complete (🚩), gated Checkmate!
  (🔒 + "n of 5"), NEW. No colour-only state.
- **Star sockets:** 1 at first solve, 2 at half, 3 at all; exact count underneath.
  The top-right bank sums best stars.
- **Smart PLAY:** opens the first open island with an unsolved puzzle (skips the gated
  Checkmate until 5 safe kings), so it always follows the fox. "PLAY AGAIN" when all
  complete.
- **Checkmate bridge:** still gated at 5 check escapes; gated tap speaks "Escape n of 5
  safe kings first!" and does not open.
- **Parent reset:** "For grown-ups" link opens a calm confirm dialog with "Keep my stars"
  / "Start over"; reset clears stars, intros, last pack, then returns to a clean map.
- **Large font:** at font scale ≥1.5 island names collapse so the map and progress stay
  readable; island numbers use a larger badge and stay inside their circle.
- **Path:** one static Canvas cubic trail with dashed Cocoa strokes and Sunny waypoint
  dots; no particles or per-frame allocations.

## Verification
- Map renders all 8 islands in one portrait screen; path and states visible.
- Tapping an island opens its pack; back returns to the map.
- Checkmate unlock and NEW behavior after 5 check escapes.
- PLAY opened Pawn Party's first unsolved puzzle (fox island), not the last-played one.
- Parent reset confirmed: stars 0, progress cleared, intros replayed.
- Font 2.0 map fits; names collapse; numbers readable; PLAY visible.

## Deferred / notes
- No animated island bob, draw-in path, or plank-fill animation (static map with pulse
  on the next ring); reduced-motion is inherently safe.
- Parent reset uses a two-button confirm, not a 3-second hold; the full parent gate is S9.
- Checkmate progress sockets derive from solved count; exact counts remain text.

## Evidence
`sprints/sprint-05/evidence/` — map, reset dialog, PLAY target, font-2.0 map, clean map.
