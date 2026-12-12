# Sprint 2 — Developer Log ("All the Pieces")

## Shipped
- **All six worlds playable**: Pawn Party, Jumping Knights, Magic Bishops, Castle
  Rooks, Queen's Castle, Brave Kings. Home is a 2×3 grid; every world is open; the
  first unfinished world carries the Sunny "next" chip.
- **Piece introduction card** per world: short caption + spoken line, an 8×8 mini-board
  with pulsing movement targets, and "Try it!". Auto-shown once per world; replay via
  the ⓘ button in the pack header. `introSeen` is persisted.
- **137 puzzles** (was 133): +4 append-only mazes (bishop ×1, rook ×2, queen ×1) so
  every world is exactly 6 mazes + 6 captures. Existing 133 ids/FENs unchanged.
- **PLAY resumes** the last-played world's next unfinished puzzle; `lastPackId` is
  persisted, including across force-stop.
- **Sliding-piece captures**: pre-selected hero, only legal capture targets ringed
  (Cocoa outer + Berry inner), empty squares get no dots. Captured targets remain as
  30 % ghosts with a Sunny ring so a sliding line visibly stops; ghost taps are ignored.
- **Pack screen**: two bands (⭐ MAZES / 🎯 CAPTURES), continuous numbering 1–12,
  sequential unlock across the boundary, ⓘ movement card.
- **QA carry-in fixed**: instruction text now wraps to 4 lines and stays fully visible
  at font scale 2.0; Home world titles wrap without losing subtitles; legal dots are
  Cocoa 92 % with a dark selected/target outline; celebration Next is locked for
  600 ms so rapid taps cannot skip the reward.
- **Hint rings clear** as soon as the child moves.

## Data
- Generator now accepts `CHESSIE_PUZZLE_OUT` and extra safe starts. Regeneration
  produced 137 puzzles with **0 errors**, existing 133 byte-identical (verified by id
  and JSON diff).
- `PuzzleDataTest` updated to 137 total and 12 per piece world (6 maze + 6 capture).

## Tests
`./gradlew :app:testDebugUnitTest --rerun-tasks` → **45 tests, 0 failures, 0 errors**.
Suites: Perft 6, Fen 5, Rules 14, PuzzleData 9, ProgressStore 4, ViewModel 7.
Engine perft remains exact (startpos d4 197,281; Kiwipete d3 97,862; positions 3–5).

## Device verification (emulator-5554, 1080×2400, API 35)
- Six-world Home, intro cards, knight mazes 1–6, knight capture with 3 targets and
  decoys, bishop mazes 1–6, bishop capture with 2 targets and ghost, celebration,
  per-pack unlock, PLAY resume, font scale 2.0 Home + puzzle, contrast rings.
- Cold start ~1.5 s; no crash/ANR; offline unchanged; no `INTERNET` permission.

## Deviations / notes
- No ghost-pawn path demo; the piece intro card now carries the movement lesson, and
  target-star tap replay is deferred. (QA Sprint 1 P3.)
- Piece intro animation is a pulsing target map rather than a full piece-travel arc;
  the movement pattern is correct and the caption/voice carry the rule.
- `mavenLocal()` remains in `settings.gradle.kts` as an environment TLS workaround for
  the test-only `org.json` artifact.
- Emulator is API 35; compile/target are 36.

## Evidence
`sprints/sprint-02/evidence/` — home, knight intro, knight solve, capture rings, bishop
capture, ghost target, font-2.0 home and puzzle, resumed-progress home.
