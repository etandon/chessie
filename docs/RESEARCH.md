# Chessie — Deep Research Brief

**Product:** A chess *puzzle* app for a 6-year-old. Not a full chess game. Teaches how
pieces move, captures, check, and mate-in-one through short, confidence-building
puzzles. Android, offline-first, no ads, no accounts, no chat.

## 1. Who we are designing for

A six-year-old is typically:
- A **pre-reader / early reader**. Do not depend on written instructions. Pair every
  instruction with a voice prompt, a picture, and an animated demonstration.
- Still developing **fine motor control**. Avoid drag-and-drop; use **tap-then-tap**
  (tap the piece, then tap the destination). Use very large targets and forgiving hit
  areas. Research on touchscreen interaction for children recommends targets well above
  adult minimums and accepting taps that land slightly outside the target.
- **Concrete thinkers**. "The horse jumps in an L" works; "control the center" does not.
- Motivated by **mastery, characters, stickers, and celebration**, not by scores,
  leaderboards, timers, or losing.
- Easily distracted. One clear goal per screen, no extra buttons, no background music
  during instruction.

Sources:
- Google Play "Building for kids" — big touch targets, icons over text, simple
  navigation, sound + visuals + text together, encouraging errors, visual hints.
  https://developers.google.com/building-for-kids/designing-engaging-apps
- Nielsen Norman Group, "Designing for Kids: Cognitive Considerations" — state the goal
  explicitly, tailor instructions, reduce cognitive load, prevent errors.
  https://www.nngroup.com/articles/kids-cognition/
- UXPA, "Playful Interfaces" — children under 5 cannot reliably drag-and-drop; use
  tap-and-tap; children are slow to notice activation, so make feedback large and long.
  https://uxpamagazine.org/playful-interfaces/
- TIDRC framework (Soni et al.) — audio must have meaning; avoid text-only prompts;
  support out-of-bounds touches; separate interactive elements.
- Math.kilowatto UI research for ages 3–6 — target sizes around 23.7 mm / ~90 CSS px
  for the youngest band.
  https://math.kilowatto.com/en/research/mc-20-ui-ages-3-6-kinder/

### Design implications (non-negotiable)
1. **Tap-tap only.** No dragging, no long-press, no double-tap, no multi-touch.
2. **Board squares are the primary target**; on a phone the board fills the width, so
   squares are ~44–48 dp. Legal destinations get a large dot and a pulsing ring.
3. **No failure state.** A wrong tap produces a gentle wobble, a soft sound, and a hint
   after two misses — never a red X, buzzer, or lost life.
4. **Spoken prompts** via Android TextToSpeech, with on-screen text for the parent.
5. **One decision per screen.** Home → pick a world → solve → celebrate → next.
6. **No timers, no leaderboards, no ads, no external links, no data collection.**

## 2. What the market does

- **ChessKid** (Chess.com) — the category leader. Structured levels named after pieces,
  lessons, massive puzzle library, bots, Puzzle Duel, themes, stars, safe social.
  Lessons are sequential; kids level up by mastering content.
  https://www.chesskid.com/learn/articles/complete-guide-to-chesskid
- **MiniChess** (minichessgames.com) — closest to our concept and a strong validation:
  teaches **one piece at a time** through movement mazes ("guide each piece through a
  maze in the fewest moves"), "spot the capture", "spot the attackers", then mini-games
  with few pieces, then real chess. Free, Android app, trophies.
  https://www.minichessgames.com/
- **Play Magnus / Magnus Trainer** — adaptive difficulty, character-driven.
- **Chess for Kids: Learn to Play** (Chess.com) — 350k puzzles, but a full game and
  account system; overwhelming for a 6-year-old.
- **Schackappen** — calm, no-pressure path: story + one piece at a time, adaptive
  difficulty, no one knocked out. https://schackappen.se/en/lesson-support.html

**Gap:** most apps assume reading, offer full games too early, or gate progress behind
accounts/subscriptions. A focused, offline, voice-guided, 6-year-old-first puzzle app
with genuinely correct chess rules is a clear niche.

## 3. Chess pedagogy: the right progression

Synthesized from school-chess curricula (David MacEnulty; ISCED primary-school model;
Chess Camp; USCF scholastic standards):

1. **Pre-checkmate / piece confidence** — one piece alone on the board, move it, capture
   with it. No kings needed conceptually; avoid check rules at first.
2. **Capture and safety** — see what a piece attacks; see what attacks your king.
3. **The king** — check, three escapes (Take, Interpose, Move — "ask TIM"), checkmate
   vs stalemate.
4. **Mate in one** — the core drill for beginners; revisit every session. Start with
   queen and rook mates, then back-rank, then knight/bishop helpers.
5. **Simple tactics with names** — hanging piece, fork, pin, back-rank.
6. **Only then** full games and openings.

Key quotes:
- MacEnulty: "one piece a lesson is reasonable" for small children; "from this point on,
  the students should be given several Mate in One problems as a warm-up at every
  lesson."
- ISCED model: move King first, then pieces in descending value; introduce check,
  checkmate, stalemate as soon as Queen and King are known; alternate rules lessons with
  playing lessons to protect motivation.
- Chess Camp: the younger the student, the longer the pre-checkmate and mate-in-one
  stages should last.

### Our curriculum
| World | Skill | Puzzle types |
|---|---|---|
| 1. Pawn Party | Pawn moves, first captures | Mazes, capture |
| 2. Jumping Knights | Knight L-move | Mazes, capture |
| 3. Sliding Fun | Rook & bishop lines | Mazes, capture |
| 4. Royal Power | Queen & king moves | Mazes, capture |
| 5. King in Check | Check & escape | Check-escape |
| 6. Checkmate! | Mate in one | Mate-in-one, hints |
| 7. Tricky Tricks | Hanging piece, fork, back rank | Themed mate/win |

## 4. Rules correctness is the product

The most important requirement: **the pieces must move correctly and the rules must be
real**. We will implement a complete chess rules engine in Kotlin:
- legal move generation for all pieces, including pins and checks
- castling (rights, empty squares, not through/out of check)
- en passant (including the pin case)
- pawn promotion
- check, checkmate, stalemate, insufficient material, 50-move and threefold draw
- FEN import/export
- **Perft verification** against published node counts (start position, Kiwipete,
  position 3, 4, 5) at multiple depths
- Every bundled puzzle is generated/validated offline with `python-chess`, then
  re-validated in Kotlin unit tests (solution legal, mate actually mates, mazes
  solvable, captures truly legal).

Reference implementations considered: `kchesslib` (Kotlin, Apache-2.0),
`chess-core-kmp`, `chess.kt`, Java `chesslib`. We will write our own small engine to
keep the APK dependency-free and to make the perft suite part of the deliverable.
Puzzle data may be informed by the Lichess puzzle DB (CC0) but will primarily be
generated and curated for simplicity (few pieces, clean mates).
https://database.lichess.org/ (CC0)

## 5. Platform & constraints

- Native Android, Kotlin + Jetpack Compose, minSdk 26, targetSdk 36.
- Offline-first: puzzles bundled as JSON assets; progress in DataStore/SharedPreferences.
- No network permission. No ads. No analytics. No accounts. COPPA-friendly by design.
- Portrait phones first, responsive to tablets/landscape by sprint 9.
- TTS + generated tones (no licensed audio assets). Reduced-motion setting.
- Build with JDK 17, AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01.

## 6. Success criteria for the 10-sprint engagement

A 6-year-old can, with no adult help after the first launch:
1. Open the app and start a puzzle using only pictures and voice.
2. Move a pawn, knight, bishop, rook, queen, and king correctly.
3. Capture the right pieces and avoid illegal moves.
4. Recognize check and find a safe move.
5. Solve a mate-in-one with a hint if needed.
6. Feel celebrated after every puzzle, and want to come back tomorrow.

Parent can: see progress, reset progress, mute sound, and trust that the app is
offline, ad-free, and safe. QA can: build, install, run the engine perft suite, and
reproduce every sprint's acceptance tests.
