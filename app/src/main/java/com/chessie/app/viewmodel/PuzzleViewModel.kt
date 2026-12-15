package com.chessie.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.chessie.app.engine.Color
import com.chessie.app.engine.Move
import com.chessie.app.engine.Piece
import com.chessie.app.engine.Position
import com.chessie.app.engine.Square
import com.chessie.app.puzzles.Puzzle
import com.chessie.app.puzzles.PuzzleKind
import kotlin.math.abs

enum class TapOutcome {
    IGNORED,
    SELECTED,
    DESELECTED,
    MOVED,
    CAPTURED,
    MISSED,
    ALMOST,
}

/**
 * Owns everything the puzzle screen needs: board position, selection, legal
 * destinations, misses, hint state, found capture targets, and the star result.
 */
class PuzzleViewModel(private val puzzle: Puzzle) {

    private val initialPosition: Position = puzzle.position ?: Position.start()
    private val captureTargets: Set<Square> = puzzle.targets.toSet()
    private val checkKing: Square? =
        if (puzzle.kind == PuzzleKind.CHECK) initialPosition.kingSquare(Color.WHITE) else null

    var position by mutableStateOf(initialPosition)
        private set
    var pieceSquare by mutableStateOf(puzzle.start ?: checkKing ?: initialPosition.kingSquare(Color.WHITE))
        private set
    var selected by mutableStateOf(
        when (puzzle.kind) {
            PuzzleKind.CAPTURE -> puzzle.start
            PuzzleKind.CHECK -> checkKing
            else -> null
        }
    )
        private set
    var lastMove by mutableStateOf<Pair<Square, Square>?>(null)
        private set
    var misses by mutableStateOf(0)
        private set
    var movesPlayed by mutableStateOf(0)
        private set
    var hintsUsed by mutableStateOf(0)
        private set
    var foundTargets by mutableStateOf<Set<Square>>(emptySet())
        private set
    var wobbleId by mutableStateOf(0)
        private set
    var missSquare by mutableStateOf<Square?>(null)
        private set
    var hintRequest by mutableStateOf(0)
        private set
    var hintStage by mutableStateOf(0)
        private set
    var almostId by mutableStateOf(0)
        private set
    var hintSource by mutableStateOf<Square?>(null)
        private set
    var hintDestination by mutableStateOf<Square?>(null)
        private set
    var solveStars by mutableStateOf<Int?>(null)
        private set

    val solved: Boolean get() = solveStars != null

    val isCapture: Boolean get() = puzzle.kind == PuzzleKind.CAPTURE

    val destinations: List<Move>
        get() {
            val from = selected ?: return emptyList()
            val moves = position.legalMovesFrom(from)
            return if (puzzle.kind == PuzzleKind.CAPTURE) {
                moves.filter { move ->
                    val captured = position.pieceAt(move.to)
                    move.to !in foundTargets &&
                        captured != null &&
                        captured.color == Color.BLACK &&
                        captured.type != com.chessie.app.engine.PieceType.KING
                }
            } else {
                moves
            }
        }

    fun pieceAt(square: Square): Piece? = position.pieceAt(square)

    /** The black piece currently giving check, for the attack ray. */
    fun checkerSquare(): Square? {
        val king = position.kingSquare(Color.WHITE) ?: return null
        for (rank in 0..7) {
            for (file in 0..7) {
                val from = Square(file, rank)
                val piece = position.pieceAt(from) ?: continue
                if (piece.color != Color.BLACK) continue
                if (attacks(piece, from, king)) return from
            }
        }
        return null
    }

    private fun attacks(piece: Piece, from: Square, to: Square): Boolean {
        val df = to.file - from.file
        val dr = to.rank - from.rank
        val adf = kotlin.math.abs(df)
        val adr = kotlin.math.abs(dr)
        return when (piece.type) {
            com.chessie.app.engine.PieceType.PAWN -> dr == -1 && adf == 1
            com.chessie.app.engine.PieceType.KNIGHT -> (adf == 1 && adr == 2) || (adf == 2 && adr == 1)
            com.chessie.app.engine.PieceType.KING -> adf <= 1 && adr <= 1 && (adf + adr > 0)
            com.chessie.app.engine.PieceType.ROOK ->
                (df == 0 || dr == 0) && pathClear(from, to)
            com.chessie.app.engine.PieceType.BISHOP ->
                adf == adr && pathClear(from, to)
            com.chessie.app.engine.PieceType.QUEEN ->
                (df == 0 || dr == 0 || adf == adr) && pathClear(from, to)
        }
    }

    private fun pathClear(from: Square, to: Square): Boolean {
        val df = Integer.signum(to.file - from.file)
        val dr = Integer.signum(to.rank - from.rank)
        var f = from.file + df
        var r = from.rank + dr
        while (f != to.file || r != to.rank) {
            if (position.pieceAt(Square(f, r)) != null) return false
            f += df
            r += dr
        }
        return true
    }

    fun tapSquare(square: Square): TapOutcome {
        if (solved) return TapOutcome.IGNORED
        return when (puzzle.kind) {
            PuzzleKind.CAPTURE -> tapCapture(square)
            PuzzleKind.MAZE -> tapMaze(square)
            PuzzleKind.CHECK -> tapChecking(square)
            PuzzleKind.MATE1 -> tapMate(square)
            PuzzleKind.TACTIC -> tapTactic(square)
        }
    }

    private fun tapMaze(square: Square): TapOutcome {
        val current = pieceSquare ?: return TapOutcome.IGNORED
        if (selected == square) {
            selected = null
            return TapOutcome.DESELECTED
        }
        if (square == current) {
            selected = current
            return TapOutcome.SELECTED
        }
        val from = selected ?: return TapOutcome.IGNORED
        val move = position.legalMovesFrom(from).firstOrNull { it.to == square }
        if (move == null) {
            if (position.pieceAt(square)?.color == Color.WHITE) {
                return TapOutcome.IGNORED
            }
            registerMiss(square)
            return TapOutcome.MISSED
        }
        position = position.applyUnchecked(move).withSideToMove(Color.WHITE)
        pieceSquare = square
        lastMove = from to square
        selected = null
        hintSource = null
        hintDestination = null
        movesPlayed++
        if (square == puzzle.target) {
            solve()
            return TapOutcome.MOVED
        }
        return TapOutcome.MOVED
    }

    private fun tapChecking(square: Square): TapOutcome = tapOneMove(square, requireMate = false)

    private fun tapMate(square: Square): TapOutcome = tapOneMove(square, requireMate = true)

    private fun tapTactic(square: Square): TapOutcome {
        if (selected == square) {
            selected = null
            return TapOutcome.DESELECTED
        }
        if (selected == null) {
            if (position.pieceAt(square)?.color == Color.WHITE) {
                selected = square
                return TapOutcome.SELECTED
            }
            registerMiss(square)
            return TapOutcome.MISSED
        }
        val from = selected ?: return TapOutcome.IGNORED
        val move = position.legalMovesFrom(from).firstOrNull { it.to == square }
        if (move == null) {
            if (position.pieceAt(square)?.color == Color.WHITE) {
                selected = square
                return TapOutcome.SELECTED
            }
            registerMiss(square)
            return TapOutcome.MISSED
        }
        val next = position.applyUnchecked(move)
        if (move.toUci() !in puzzle.solutions && !next.isCheckmate()) {
            almostId++
            if (almostId % 2 == 0) showHint()
            return TapOutcome.ALMOST
        }
        position = next
        lastMove = from to square
        selected = null
        hintSource = null
        hintDestination = null
        movesPlayed++
        solve()
        return TapOutcome.MOVED
    }

    private fun tapOneMove(square: Square, requireMate: Boolean): TapOutcome {
        if (selected == square) {
            selected = null
            return TapOutcome.DESELECTED
        }
        if (selected == null) {
            if (position.pieceAt(square)?.color == Color.WHITE) {
                selected = square
                return TapOutcome.SELECTED
            }
            registerMiss(square)
            return TapOutcome.MISSED
        }
        val from = selected ?: return TapOutcome.IGNORED
        val move = position.legalMovesFrom(from).firstOrNull { it.to == square }
        if (move == null) {
            if (position.pieceAt(square)?.color == Color.WHITE) {
                selected = square
                return TapOutcome.SELECTED
            }
            registerMiss(square)
            return TapOutcome.MISSED
        }
        val next = position.applyUnchecked(move)
        if (requireMate && !next.isCheckmate()) {
            almostId++
            if (almostId % 2 == 0) showHint()
            return TapOutcome.ALMOST
        }
        position = next
        lastMove = from to square
        selected = null
        hintSource = null
        hintDestination = null
        hintStage = 0
        movesPlayed++
        solve()
        return TapOutcome.MOVED
    }

    private fun tapCapture(square: Square): TapOutcome {
        val pawnSquare = puzzle.start ?: return TapOutcome.IGNORED
        if (square in foundTargets) return TapOutcome.IGNORED
        if (square == pawnSquare) {
            // Capture puzzles start pre-selected; tapping the pawn keeps the
            // teaching affordance visible instead of hiding the dots.
            selected = pawnSquare
            return TapOutcome.SELECTED
        }
        if (selected == null) {
            selected = pawnSquare
            registerMiss(square)
            return TapOutcome.MISSED
        }
        val move = position.legalMovesFrom(pawnSquare)
            .firstOrNull { it.to == square && position.pieceAt(square)?.color == Color.BLACK }
        if (move == null) {
            if (position.pieceAt(square)?.color == Color.WHITE) {
                return TapOutcome.IGNORED
            }
            registerMiss(square)
            return TapOutcome.MISSED
        }
        foundTargets = foundTargets + square
        hintSource = null
        hintDestination = null
        movesPlayed++
        if (foundTargets.containsAll(captureTargets)) {
            solve()
        }
        return TapOutcome.CAPTURED
    }

    private fun registerMiss(square: Square? = null) {
        misses++
        missSquare = square
        wobbleId++
        if (misses % 2 == 0) {
            showHint()
        }
    }

    fun requestHint() {
        if (solved) return
        hintsUsed++
        if (puzzle.kind == PuzzleKind.MATE1) {
            hintStage = (hintStage % 3) + 1
            showMateHint(hintStage)
        } else {
            showHint()
        }
    }

    private fun showMateHint(stage: Int) {
        if (stage <= 1) {
            val checking = position.legalMoves().firstOrNull { move ->
                position.applyUnchecked(move).isInCheck(Color.BLACK)
            } ?: return
            hintSource = checking.from
            hintDestination = null
            selected = checking.from
            hintRequest++
            return
        }
        val mating = position.legalMoves().firstOrNull { move ->
            position.applyUnchecked(move).isCheckmate()
        } ?: return
        hintSource = mating.from
        hintDestination = if (stage >= 3) mating.to else null
        selected = mating.from
        hintRequest++
    }

    private fun showHint() {
        val source: Square
        val destination: Square
        if (puzzle.kind == PuzzleKind.CAPTURE) {
            source = puzzle.start ?: return
            destination = puzzle.targets.firstOrNull { it !in foundTargets } ?: return
        } else if (puzzle.kind == PuzzleKind.MATE1) {
            showMateHint(maxOf(2, hintStage))
            return
        } else if (puzzle.kind == PuzzleKind.CHECK) {
            source = checkKing ?: selected ?: return
            destination = position.legalMovesFrom(source).firstOrNull()?.to ?: return
            selected = source
        } else if (puzzle.kind == PuzzleKind.TACTIC) {
            val solution = puzzle.solutions.firstOrNull()
            val move = position.legalMoves().firstOrNull { it.toUci() == solution }
                ?: position.legalMoves().firstOrNull()
                ?: return
            source = move.from
            destination = move.to
            selected = source
        } else {
            source = selected ?: pieceSquare ?: return
            val target = puzzle.target ?: return
            val move = position.legalMovesFrom(source)
                .maxByOrNull { move -> -distance(move.to, target) }
                ?: return
            destination = move.to
            selected = source
        }
        hintSource = source
        hintDestination = destination
        hintRequest++
    }

    private fun distance(a: Square, b: Square): Int =
        abs(a.file - b.file) + abs(a.rank - b.rank)

    private fun solve() {
        if (solveStars != null) return
        selected = null
        val maze = puzzle.kind == PuzzleKind.MAZE
        val maxMoves = puzzle.maxMoves ?: 0
        val extraMoves = if (maze && maxMoves > 0) (movesPlayed - maxMoves).coerceAtLeast(0) else 0
        val penalties = misses + hintsUsed + extraMoves
        solveStars = when {
            penalties == 0 -> 3
            penalties <= 2 -> 2
            else -> 1
        }
    }
}
