package com.chessie.app.engine

enum class Color {
    WHITE,
    BLACK;

    fun opposite(): Color = if (this == WHITE) BLACK else WHITE
}

enum class PieceType {
    PAWN,
    KNIGHT,
    BISHOP,
    ROOK,
    QUEEN,
    KING
}

data class Piece(val color: Color, val type: PieceType)

/**
 * A board square. File 0 = a, rank 0 = 1 (White's home rank).
 */
data class Square(val file: Int, val rank: Int) {
    init {
        require(file in 0..7 && rank in 0..7) { "Square out of range: ($file,$rank)" }
    }

    val algebraic: String
        get() = "${('a' + file)}${rank + 1}"

    companion object {
        fun parse(text: String): Square? {
            if (text.length != 2) return null
            val file = text[0] - 'a'
            val rank = text[1] - '1'
            if (file !in 0..7 || rank !in 0..7) return null
            return Square(file, rank)
        }

        fun parseOrNull(text: String?): Square? = text?.let { parse(it) }
    }
}

/**
 * A move. [captured] is filled in by the generator so callers can tell a quiet
 * move from a capture without re-reading the board.
 */
data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastle: Boolean = false,
    val captured: Piece? = null,
) {
    fun toUci(): String =
        from.algebraic + to.algebraic + when (promotion) {
            null -> ""
            PieceType.QUEEN -> "q"
            PieceType.ROOK -> "r"
            PieceType.BISHOP -> "b"
            PieceType.KNIGHT -> "n"
            PieceType.PAWN, PieceType.KING -> ""
        }
}

enum class GameStatus {
    ONGOING,
    CHECK,
    CHECKMATE,
    STALEMATE,
    DRAW
}
