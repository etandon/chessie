# Chessie — Technical Specification (v1)

## Stack
- Kotlin 2.0.21, Jetpack Compose (BOM 2024.12.01), Material 3
- AGP 8.7.3, JDK 17, compileSdk/targetSdk 36, minSdk 26
- No network permission. No third-party runtime services.
- `kotlinx-serialization-json` only for reading bundled puzzle assets.
- Build:
  `JAVA_HOME=/opt/homebrew/opt/openjdk@17 ANDROID_HOME=/opt/homebrew/share/android-commandlinetools ./gradlew :app:assembleDebug`
  Tests: `./gradlew :app:testDebugUnitTest`

## Package layout
```
com.chessie.app
  MainActivity.kt
  engine/        Board, Move, Square, Piece, Color, Fen, MoveGenerator, Perft, GameStatus
  puzzles/       Puzzle, PuzzlePack, PuzzleRepository
  data/          ProgressStore, SettingsStore
  audio/         SoundPlayer, Voice
  ui/theme/      Theme.kt (colors, type)
  ui/components/ ChessBoard, Mascot, BigButton, StarRow, Celebration
  ui/screens/    HomeScreen, PackScreen, PuzzleScreen, SettingsScreen
  ui/            ChessieApp (root state + navigation)
  viewmodel/     PuzzleViewModel
```

## Engine contract

```kotlin
enum class Color { WHITE, BLACK }
enum class PieceType { PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING }
data class Piece(val color: Color, val type: PieceType)
data class Square(val file: Int, val rank: Int) { // file 0=a..7=h, rank 0=1..7=8
    val algebraic: String
    companion object { fun parse(s: String): Square? }
}
data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastle: Boolean = false,
    val captured: Piece? = null,
) { fun toUci(): String }

class Position private constructor(
    val board: List<Piece?>,          // 64, index = rank*8 + file
    val sideToMove: Color,
    val castling: Int,                // bit 1 WK, 2 WQ, 4 BK, 8 BQ
    val enPassant: Square?,
    val halfmove: Int,
    val fullmove: Int,
) {
    companion object {
        fun start(): Position
        fun fromFen(fen: String): Position   // throws IllegalArgumentException
    }
    fun pieceAt(sq: Square): Piece?
    fun toFen(): String
    fun legalMoves(): List<Move>
    fun legalMovesFrom(sq: Square): List<Move>
    fun apply(move: Move): Position         // validates move is legal
    fun applyUnchecked(move: Move): Position // used internally/perft
    fun isInCheck(color: Color = sideToMove): Boolean
    fun isSquareAttacked(sq: Square, by: Color): Boolean
    fun isCheckmate(): Boolean
    fun isStalemate(): Boolean
    fun isInsufficientMaterial(): Boolean
    fun isFiftyMoveDraw(): Boolean
    fun isThreefoldRepetition(history: List<String>): Boolean
    fun kingSquare(color: Color): Square?
    fun status(history: List<String> = emptyList()): GameStatus
}

enum class GameStatus { ONGOING, CHECK, CHECKMATE, STALEMATE, DRAW }
object Perft { fun nodes(position: Position, depth: Int): Long }
```

Requirements:
- Full legal move generation: pins, discovered checks, castling through check,
  en passant pin, promotion (all four pieces), check evasion.
- `apply` on an illegal move throws; UI never needs this but tests use it.
- FEN round-trip must preserve startpos and arbitrary puzzle positions.
- No mutation: `Position` is immutable and safe to share across Compose state.

### Perft suite (must pass)
| Position | Depth | Nodes |
|---|---|---|
| startpos | 1 | 20 |
| startpos | 2 | 400 |
| startpos | 3 | 8,902 |
| startpos | 4 | 197,281 |
| Kiwipete `r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1` | 1 | 48 |
| Kiwipete | 2 | 2,039 |
| Kiwipete | 3 | 97,862 |
| Position 3 `8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1` | 4 | 43,238 |
| Position 4 `r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1` | 3 | 9,467 |
| Position 5 `rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8` | 3 | 62,379 |

Also test: fools mate, scholar's mate, en passant, castling both sides, promotion,
stalemate (`7k/5Q2/6K1/8/8/8/8/8 b - - 0 1`), checkmate detection, FEN parsing.

## Puzzle schema (assets/puzzles/puzzles.json)
```json
{
  "version": 1,
  "packs": [{
    "id": "pawns", "title": "Pawn Party", "emoji": "🐣",
    "color": "#FFD166", "description": "...",
    "puzzles": [{
      "id": "maze-pawn-e2-e4",
      "kind": "maze" | "capture" | "mate1" | "check",
      "piece": "pawn",
      "fen": "7k/8/8/8/8/8/4P3/K7 w - - 0 1",
      "start": "e2",
      "target": "e5",
      "maxMoves": 3,
      "targets": ["d5", "f5"],
      "solutions": ["d8h4"],
      "instruction": "Walk the pawn to the star!",
      "hint": "Pawns walk straight ahead.",
      "difficulty": 1,
      "explanation": "..."
    }]
  }]
}
```
Fields are optional per kind. `mate1` may have multiple accepted `solutions`; accept any
move that checkmates, even if not listed. `check` accepts any legal move.

## Gameplay rules
- **Maze:** tap piece, tap highlighted square, piece moves; target reached → success.
  Practice mode keeps White to move after every move. Wrong square → gentle wobble.
  Move counter is advisory; solving in more moves is still success (stars may drop).
- **Capture:** "Tap every piece the X can take." Tap enemy pieces; each correct tap gets
  a chime and a star token; wrong tap wobbles. Complete when all `targets` found.
- **Check:** board starts with White king in check. Only legal moves are accepted;
  any legal move solves. Instruction and voice say "Find a safe move!"
- **Mate in one:** only legal moves accepted; if the move checkmates → success. If it is
  legal but not mate → gentle "Almost! Look for check." and undo after 600 ms.
- **Always:** hint button available; after 2 wrong attempts, pulse the source square,
  then the destination. No timers, no lives, no negative score.

## Board UI
- 8×8, board fills available width (max ~520 dp), square size = width/8.
- Light `#F6E7C8`, dark `#8FBF7F`; selected square yellow ring; legal destinations a
  14 dp dot (or ring if occupied); last move a soft yellow overlay.
- Pieces: Unicode glyphs drawn on Canvas with a thick contrasting outline; white pieces
  cream with cocoa outline, black pieces cocoa with cream outline. Size ≈ 78% square.
- Tap targets: whole square. Accept taps within the square only (board is large enough).
- Board flips? No — white is always at the bottom in v1.
- Coordinates hidden for kids; optional in parent settings later.
- Use `pointerInput` + `detectTapGestures`; map offset → file/rank. Accessibility:
  each square has a content description ("e2, white pawn").

## Persistence
`ProgressStore` (SharedPreferences, JSON string):
```json
{ "completed": {"puzzle-id": 3}, "stars": 12, "streak": 0, "lastDaily": null,
  "stickers": [], "settings": {"sound": true, "voice": true, "reducedMotion": false} }
```
Expose simple getters/setters; inject an in-memory implementation for tests. Sprint 1
only needs `completed`, `stars`, `settings.sound/voice`.

## Navigation
Single-activity Compose state machine (no navigation library):
`Home -> Pack(packId) -> Puzzle(puzzleId) -> Celebration -> Pack/Home`.
Back button returns one level; puzzle exit preserves progress.

## Sprint 1 acceptance
1. App launches to a friendly home with Chessie, star count, and Pawn Party card.
2. Pawn Party opens a grid of 12 puzzles with locked/unlocked/stars.
3. A pawn maze is solvable by tap-tap; illegal moves impossible.
4. A pawn capture puzzle accepts all legal captures and rejects illegal ones.
5. Solving persists stars and unlocks the next puzzle after process death.
6. Engine perft tests pass at startpos d3 and Kiwipete d2 minimum.
7. `assembleDebug` succeeds and installs on the emulator.

## Non-goals for sprint 1
No full game, no black opponent, no online, no accounts, no ads, no timers.
