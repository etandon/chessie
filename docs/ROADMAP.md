# Chessie — 10-Sprint Roadmap

Each sprint is a vertical slice: playable, testable, and committed/tagged.
Sprint artifacts live in `sprints/sprint-XX/`; the app lives in `app/`.

## Sprint 1 — "Meet the Pieces" (Foundation)
- Kotlin chess engine with full legal moves + FEN + check/checkmate basics.
- Perft tests (startpos + Kiwipete) proving rules correctness.
- Kid home screen: big Play button, Chessie the fox mascot, 3 worlds visible.
- Board UI: tap-tap moves, legal-move dots, last-move highlight, wrong-tap wobble.
- Pawn movement mazes (8) + pawn capture puzzles (6).
- Stars persisted locally; celebration overlay.
- **Exit:** installable APK, pawn puzzles solvable, perft depth 3 passes.

## Sprint 2 — "All the Pieces"
- Knight, bishop, rook, queen, king mazes (6 each) with hand-tuned difficulty.
- Capture puzzles for every piece (20 total); "tap every piece you can take".
- Piece introduction cards with mascot voice + movement animation.
- Puzzle packs screen grouped by piece; completion badges.
- **Exit:** a child can practice every piece's movement and captures.

## Sprint 3 — "King in Check"
- Check, checkmate, stalemate explained with animated demo.
- Check-escape puzzles: "Your king is in check! Find the safe move."
- Legal-move enforcement makes illegal moves impossible; gentle explanation.
- First 5 mate-in-one puzzles (queen/rook mates).
- **Exit:** check feedback is unmistakable; first mates solve correctly.

## Sprint 4 — "Mate in One"
- 40 validated mate-in-one puzzles, easiest first, accepted alternative mates.
- Hint system: highlight checking piece, then the mating square; costs no stars.
- Star scoring (3 = no hint/no miss, 2 = hint, 1 = completed) but always a reward.
- Celebration: confetti, mascot dance, sticker unlock.
- **Exit:** 40 mates, every solution validated in Kotlin tests.

## Sprint 5 — "Adventure Map"
- Illustrated world map with locked/unlocked islands and 1–3 star markers.
- Sequential unlocking within a world; replay any completed puzzle.
- Total star counter and "next puzzle" smart button.
- Progress reset behind parent gate.
- **Exit:** coherent journey from first pawn to first mate; no dead ends.

## Sprint 6 — "Sounds & Voices"
- TextToSpeech prompts ("Tap the pawn", "Where can the knight jump?").
- Generated sound effects: pick-up, place, capture, star, celebrate, gentle wrong.
- Settings: sound, voice, music-free, reduced motion, big board text.
- **Exit:** a pre-reader can complete a new puzzle with audio only.

## Sprint 7 — "Daily Puzzle & Streaks"
- Daily puzzle selection (deterministic by date, offline).
- Streak with a 7-day sticker calendar; no penalty for missing a day beyond reset.
- Sticker book with 12 collectible stickers.
- "Come back tomorrow" nudge on the celebration screen (no notifications).
- **Exit:** daily loop works offline across simulated dates.

## Sprint 8 — "Tricky Tricks"
- Tactics packs: hanging piece, fork, back-rank mate, K+Q and K+R mate patterns.
- 40 more puzzles with named themes and short voice explanations.
- "Why it works" mini-animation after a solve.
- **Exit:** 80+ total puzzles, all validated; themes unlock in order.

## Sprint 9 — "Grown-ups & Everyone"
- Parent gate (hold 3 seconds / solve 4+3) → dashboard: stars, puzzles, streak.
- Multiple child profiles with avatars; per-profile progress.
- Accessibility: colorblind-safe board option, high contrast, large pieces,
  TalkBack labels on every square, tablet/landscape layouts.
- **Exit:** parent and accessibility acceptance tests pass on phone + tablet.

## Sprint 10 — "Release Ready"
- Performance pass (cold start, jank, battery), offline audit.
- Full regression: engine perft, puzzle validation, UI flows, rotation.
- Release build (signed debug for testing), APK + AAB, adaptive icon.
- Privacy policy, store listing copy, screenshots, content rating notes.
- Final QA sign-off and a kid usability checklist.
- **Exit:** shippable build, QA report, and demo screenshots.

## Cross-cutting definitions of done
- `./gradlew test` green; engine perft suite green.
- `./gradlew assembleDebug` produces an installable APK.
- All visible strings also have a spoken form.
- No puzzle can be failed permanently; hints always available.
- Every sprint tagged `sprint-01` … `sprint-10` in git.
