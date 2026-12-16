package com.chessie.app.puzzles

import com.chessie.app.engine.Color
import com.chessie.app.engine.PieceType
import com.chessie.app.engine.Position
import com.chessie.app.engine.Square

/**
 * Pure state and copy logic for the post-solve celebration / solution review
 * flow. Kept free of Compose/Android types so it can be unit-tested and shared
 * by the UI and tests.
 */
data class SolvedSnapshot(
    val stars: Int,
    val lastMove: Pair<Square, Square>?,
    val position: Position,
    val foundTargets: Set<Square>,
)

enum class SolvePhase {
    CELEBRATION,
    REVIEW,
}

data class SolveSession(
    val packId: String,
    val puzzleId: String,
    val isDaily: Boolean,
    val phase: SolvePhase = SolvePhase.CELEBRATION,
) {
    fun openReview(): SolveSession = copy(phase = SolvePhase.REVIEW)

    fun closeReview(): SolveSession = copy(phase = SolvePhase.CELEBRATION)
}

sealed interface NavTarget {
    data class Puzzle(
        val packId: String,
        val puzzleId: String,
        val isDaily: Boolean = false,
        val openSolved: Boolean = false,
    ) : NavTarget

    data class Pack(val packId: String) : NavTarget

    data object Daily : NavTarget

    data object Home : NavTarget
}

sealed interface SolveBackOutcome {
    data class KeepSession(val session: SolveSession) : SolveBackOutcome

    data class Leave(val target: NavTarget) : SolveBackOutcome
}

enum class StickerOrigin {
    HOME,
    DAILY,
}

object SolveFlow {
    /** System Back inside review only closes the review; celebration stays put. */
    fun systemBack(session: SolveSession): SolveBackOutcome =
        when (session.phase) {
            SolvePhase.REVIEW -> SolveBackOutcome.KeepSession(session.closeReview())
            SolvePhase.CELEBRATION -> SolveBackOutcome.Leave(celebrationBackTarget(session))
        }

    /** Back on the celebration returns to the puzzle's own context. */
    fun celebrationBackTarget(session: SolveSession): NavTarget =
        if (session.isDaily) NavTarget.Daily else NavTarget.Pack(session.packId)

    /** Next from celebration or review follows the same route. */
    fun nextTarget(packId: String, nextPuzzleId: String?, isDaily: Boolean): NavTarget =
        when {
            isDaily -> NavTarget.Home
            nextPuzzleId != null -> NavTarget.Puzzle(packId, nextPuzzleId)
            else -> NavTarget.Pack(packId)
        }

    /** Back from a puzzle screen returns to Daily for daily puzzles, never Pack. */
    fun puzzleBackTarget(packId: String, isDaily: Boolean): NavTarget =
        if (isDaily) NavTarget.Daily else NavTarget.Pack(packId)

    fun stickersBackTarget(origin: StickerOrigin): NavTarget =
        when (origin) {
            StickerOrigin.HOME -> NavTarget.Home
            StickerOrigin.DAILY -> NavTarget.Daily
        }

    /** Label for the celebration/review continue button. */
    fun nextButtonLabel(pack: PuzzlePack?, isDaily: Boolean, hasNext: Boolean): String =
        when {
            isDaily -> "HOME ▶"
            hasNext -> "NEXT ▶"
            else -> "DONE ▶"
        }

    fun nextButtonSpoken(isDaily: Boolean, hasNext: Boolean): String =
        when {
            isDaily -> "Home!"
            hasNext -> "Next puzzle!"
            else -> "All done! Back to puzzles."
        }

    fun nextButtonShort(isDaily: Boolean, hasNext: Boolean): String =
        when {
            isDaily -> "Home"
            hasNext -> "Next"
            else -> "Done"
        }

    fun nextButtonOnClickLabel(isDaily: Boolean, hasNext: Boolean): String =
        when {
            isDaily -> "Go home"
            hasNext -> "Go to next puzzle"
            else -> "Back to puzzles"
        }
}

object ParentGate {
    const val HOLD_MILLIS: Long = 2000L
    const val COPY: String = "Hold the button for 2 seconds to open settings."
    const val HOLD_DESCRIPTION: String = "Hold for two seconds to open grown-ups settings"
}

fun nextPuzzleId(pack: PuzzlePack?, puzzleId: String): String? {
    val index = pack?.puzzles?.indexOfFirst { it.id == puzzleId } ?: -1
    if (index < 0) return null
    return pack?.puzzles?.getOrNull(index + 1)?.id
}

fun solveTitle(kind: PuzzleKind): String = when (kind) {
    PuzzleKind.MATE1 -> "Checkmate!"
    PuzzleKind.CHECK -> "Safe king!"
    PuzzleKind.TACTIC -> "Tricky trick!"
    else -> "You did it!"
}

data class ReviewLine(val text: String, val spoken: String)

data class DailyCelebration(
    val streak: Int,
    val newStickerId: String? = null,
)

private fun pieceName(type: PieceType?): String = when (type) {
    PieceType.PAWN -> "pawn"
    PieceType.KNIGHT -> "knight"
    PieceType.BISHOP -> "bishop"
    PieceType.ROOK -> "rook"
    PieceType.QUEEN -> "queen"
    PieceType.KING -> "king"
    null -> "piece"
}

private fun pieceName(piece: String): String = when (piece.lowercase()) {
    "pawn" -> "pawn"
    "knight" -> "knight"
    "bishop" -> "bishop"
    "rook" -> "rook"
    "queen" -> "queen"
    "king" -> "king"
    else -> piece.ifBlank { "piece" }
}

private fun colorName(color: Color): String =
    if (color == Color.WHITE) "White" else "Black"

/**
 * Visible and spoken review copy. Uses the bundled explanation verbatim for
 * MATE1/TACTIC (adding "No way out!" to the mate speech) and short synthesized
 * lines for the other kinds. Text and speech travel together so they cannot
 * drift apart.
 */
fun buildReviewLine(puzzle: Puzzle, lastMove: Pair<Square, Square>?): ReviewLine {
    val fallback = ReviewLine("You solved it!", "You solved it! Great job!")
    return when (puzzle.kind) {
        PuzzleKind.MATE1 -> {
            val bundled = puzzle.explanation.trim()
            if (bundled.isEmpty()) {
                fallback
            } else {
                val spoken = if (bundled.contains("no way out", ignoreCase = true) ||
                    bundled.contains("no escape", ignoreCase = true)
                ) {
                    bundled
                } else {
                    "$bundled No way out!"
                }
                ReviewLine(bundled, spoken)
            }
        }
        PuzzleKind.TACTIC -> {
            val bundled = puzzle.explanation.trim()
            if (bundled.isNotEmpty()) ReviewLine(bundled, bundled) else fallback
        }
        PuzzleKind.CHECK -> {
            val line = "Safe! Your king is out of check."
            ReviewLine(line, line)
        }
        PuzzleKind.CAPTURE -> {
            val piece = pieceName(puzzle.piece)
            val line = "You found every piece the $piece can take!"
            ReviewLine(line, line)
        }
        PuzzleKind.MAZE -> {
            val piece = pieceName(puzzle.piece)
            val line = "You walked the $piece to the star!"
            ReviewLine(line, line)
        }
    }
}

/** Convenience for visible-only callers/tests. */
fun buildReviewExplanation(puzzle: Puzzle, lastMove: Pair<Square, Square>?): String =
    buildReviewLine(puzzle, lastMove).text

/** One-node TalkBack description of the solved review board. */
fun buildBoardSummary(puzzle: Puzzle, lastMove: Pair<Square, Square>?): String {
    val from = lastMove?.first
    val to = lastMove?.second
    val mover = from?.let { square ->
        puzzle.position?.pieceAt(square)?.let { "${colorName(it.color)} ${pieceName(it.type)}" }
    } ?: "piece"
    val movePart = if (from != null && to != null) {
        "$mover moved from ${from.algebraic} to ${to.algebraic}."
    } else {
        ""
    }
    return when (puzzle.kind) {
        PuzzleKind.MATE1 -> buildString {
            append("Solved board.")
            if (movePart.isNotEmpty()) append(" $movePart")
            append(" Checkmate. The black king has no escape.")
        }.trim()
        PuzzleKind.CHECK -> if (movePart.isNotEmpty()) {
            "Solved board. ${if (mover == "piece") "White king" else mover} ${movePart.removePrefix("$mover ")} Safe from check."
        } else {
            "Solved board. Your king is safe from check."
        }
        PuzzleKind.CAPTURE -> buildString {
            append("Solved board. All ${puzzle.targets.size} pieces the ${pieceName(puzzle.piece)} can take are marked.")
        }
        PuzzleKind.MAZE -> if (from != null && to != null) {
            "Solved board. The ${pieceName(puzzle.piece)} moved from ${from.algebraic} to ${to.algebraic}. Star reached."
        } else {
            "Solved board. The ${pieceName(puzzle.piece)} reached the star."
        }
        PuzzleKind.TACTIC -> buildString {
            append("Solved board.")
            if (movePart.isNotEmpty()) append(" $movePart")
            append(" Tricky trick solved.")
        }.trim()
    }
}

/** In-bounds king-neighbour squares that get an escape-cross badge on mate review. */
fun escapeCrossSquares(puzzle: Puzzle, lastMove: Pair<Square, Square>?, position: com.chessie.app.engine.Position): List<Square> {
    if (puzzle.kind != PuzzleKind.MATE1) return emptyList()
    val king = position.kingSquare(Color.BLACK) ?: return emptyList()
    val out = ArrayList<Square>()
    for (df in -1..1) {
        for (dr in -1..1) {
            if (df == 0 && dr == 0) continue
            val file = king.file + df
            val rank = king.rank + dr
            if (file in 0..7 && rank in 0..7) out.add(Square(file, rank))
        }
    }
    return out
}

/** UCI representation of a ViewModel lastMove pair. */
fun lastMoveUci(lastMove: Pair<Square, Square>?): String? =
    lastMove?.let { it.first.algebraic + it.second.algebraic }

fun parseUciMove(uci: String?): Pair<Square, Square>? {
    if (uci == null || uci.length < 4) return null
    val from = Square.parse(uci.substring(0, 2)) ?: return null
    val to = Square.parse(uci.substring(2, 4)) ?: return null
    return from to to
}
