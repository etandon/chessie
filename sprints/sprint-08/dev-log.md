# Sprint 8 — Plan & Developer Log ("Tricky Tricks")

## Goal
Add a ninth island of short tactics puzzles that turn the piece skills into named ideas:
a free (hanging) piece, a fork, and a back-rank mate.

## Shipped
- **20 new validated tactics** appended to the asset (157 total):
  6 hanging-piece captures, 6 forks, 8 back-rank mates. Every solution is checked by
  python-chess and re-checked in Kotlin.
- **New `PuzzleKind.TACTIC`** with the same tap-tap grammar:
  - select a white piece, tap a destination;
  - the listed winning move (or any checkmate for back-rank puzzles) solves;
  - a legal non-winning move is `ALMOST` (no wobble), and two almosts hint;
  - hint reveals the solution move; stars 3/2/1.
- **Tricky Tricks island** on the map (ninth, 0/20), open from the start; pack grouped
  under “🧩 TRICKS”; intro card explains free piece / fork / back-rank.
- Celebration title “Tricky trick!” plus the puzzle explanation line.

## Data
`tools/generate_tactics.py` builds the pack deterministically and validates:
- every FEN is legal and White is not already in check;
- every solution is legal;
- hanging puzzles capture a real piece,
- forks give check,
- back-rank puzzles are checkmate.
Existing 137 puzzles remain byte-identical (append-only).

## Tests
`./gradlew :app:testDebugUnitTest` → **55 tests, 0 failures**.
`PuzzleDataTest` now asserts 157 total, 9 packs, 20 tactics, and the tactic rules above.

## Device verification
- Map shows 9 islands with Tricky Tricks open and Checkmate gated.
- Tactics intro and pack render; `tactic-hanging-1` solved Rxa8 -> “Tricky trick!”,
  3 stars.
- Evidence: `sprints/sprint-08/evidence/`.

## Deferred
- Pins/skewers/discovered attacks and “why it works” animation.
- Separate tactic medals and a tactics sticker.
