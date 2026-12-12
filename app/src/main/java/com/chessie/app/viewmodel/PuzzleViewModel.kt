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
}

/**
 * Owns everything the puzzle screen needs: board position, selection, legal
 * destinations, misses, hint state, found capture targets, and the star result.
 */
class PuzzleViewModel(private val puzzle: Puzzle) {

    private val initialPosition: Position = puzzle.position ?: Position.start()
    private val captureTargets: Set<Square> = puzzle.targets.toSet()

    var position by mutableStateOf(initialPosition)
        private set
    var pieceSquare by mutableStateOf(puzzle.start ?: initialPosition.kingSquare(Color.WHITE))
        private set
    var selected by mutableStateOf(
        if (puzzle.kind == PuzzleKind.CAPTURE) puzzle.start else null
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
    var hintRequest by mutableStateOf(0)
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

    fun pieceAt(square: Square): Piece? {
        if (puzzle.kind == PuzzleKind.CAPTURE && square in foundTargets) return null
        return position.pieceAt(square)
    }

    fun tapSquare(square: Square): TapOutcome {
        if (solved) return TapOutcome.IGNORED
        return when (puzzle.kind) {
            PuzzleKind.CAPTURE -> tapCapture(square)
            PuzzleKind.MAZE -> tapMaze(square)
            else -> TapOutcome.IGNORED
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
            registerMiss()
            return TapOutcome.MISSED
        }
        position = position.applyUnchecked(move).withSideToMove(Color.WHITE)
        pieceSquare = square
        lastMove = from to square
        selected = null
        movesPlayed++
        if (square == puzzle.target) {
            solve()
            return TapOutcome.MOVED
        }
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
            registerMiss()
            return TapOutcome.MISSED
        }
        val move = position.legalMovesFrom(pawnSquare)
            .firstOrNull { it.to == square && position.pieceAt(square)?.color == Color.BLACK }
        if (move == null) {
            if (position.pieceAt(square)?.color == Color.WHITE) {
                return TapOutcome.IGNORED
            }
            registerMiss()
            return TapOutcome.MISSED
        }
        foundTargets = foundTargets + square
        movesPlayed++
        if (foundTargets.containsAll(captureTargets)) {
            solve()
        }
        return TapOutcome.CAPTURED
    }

    private fun registerMiss() {
        misses++
        wobbleId++
        if (misses % 2 == 0) {
            showHint()
        }
    }

    fun requestHint() {
        if (solved) return
        hintsUsed++
        showHint()
    }

    private fun showHint() {
        val source: Square
        val destination: Square
        if (puzzle.kind == PuzzleKind.CAPTURE) {
            source = puzzle.start ?: return
            destination = puzzle.targets.firstOrNull { it !in foundTargets } ?: return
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
