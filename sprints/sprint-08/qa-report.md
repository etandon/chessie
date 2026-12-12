# Sprint 8 UX — "Tricky Tricks"

- Map: a ninth island, same serpentine path, title “Tricky Tricks”, 0/20 sockets.
  Checkmate keeps its 5-escape bridge; tactics is open from launch.
- Pack: one band “🧩 TRICKS”, 20 tiles, sequential unlock, intro via ⓘ.
- Puzzle: instruction states the idea (“Take the piece that is not defended!”, “Find the
  fork!”, “Find the back-rank mate!”); no extra chips. Legal dots only after selecting a
  piece. Wrong idea -> soft ALMOST, no wobble; hint pulses source then destination.
- Celebration: “Tricky trick!”, explanation line, usual stars/Next.
- Copy: never “wrong/error/fail”; “Almost! Look for a free piece, a fork, or a mate.”
- Accessibility: same 51 dp squares, content descriptions, not colour-only.

# Sprint 8 QA Report

**Verdict: PASS.**
- 55/55 tests; 157 puzzles, 20 tactics validated.
- On-device: map 9 islands; tactics intro; pack; Rxa8 hanging queen -> Tricky trick!
  3 stars.
- No P0/P1. P3: no pin/skewer puzzles yet; tactics not included in stickers/daily pool.
