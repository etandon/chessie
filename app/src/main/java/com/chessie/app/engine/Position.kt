package com.chessie.app.engine

internal const val EMPTY = 0
internal const val WK_CASTLE = 1
internal const val WQ_CASTLE = 2
internal const val BK_CASTLE = 4
internal const val BQ_CASTLE = 8

internal val KNIGHT_DF = intArrayOf(1, 2, 2, 1, -1, -2, -2, -1)
internal val KNIGHT_DR = intArrayOf(2, 1, -1, -2, -2, -1, 1, 2)
internal val KING_DF = intArrayOf(-1, 0, 1, -1, 1, -1, 0, 1)
internal val KING_DR = intArrayOf(-1, -1, -1, 0, 0, 1, 1, 1)
internal val ROOK_DF = intArrayOf(1, -1, 0, 0)
internal val ROOK_DR = intArrayOf(0, 0, 1, -1)
internal val BISHOP_DF = intArrayOf(1, 1, -1, -1)
internal val BISHOP_DR = intArrayOf(1, -1, 1, -1)

internal fun pieceCode(color: Color, type: PieceType): Int =
    (if (color == Color.WHITE) 0 else 6) + type.ordinal + 1

internal fun codeColor(code: Int): Color = if (code <= 6) Color.WHITE else Color.BLACK

internal fun codeType(code: Int): PieceType = PieceType.entries[(code - 1) % 6]

internal fun codeToPiece(code: Int): Piece? =
    if (code == EMPTY) null else Piece(codeColor(code), codeType(code))

/**
 * Immutable chess position. Every mutation-style operation returns a new
 * Position; [squares] is never exposed outside the engine module.
 */
class Position private constructor(
    internal val squares: IntArray,
    val sideToMove: Color,
    val castling: Int,
    val enPassant: Square?,
    val halfmove: Int,
    val fullmove: Int,
) {
    val board: List<Piece?> get() = List(64) { codeToPiece(squares[it]) }

    fun pieceAt(sq: Square): Piece? = codeToPiece(codeAt(sq.file, sq.rank))

    internal fun codeAt(sq: Square): Int = squares[sq.rank * 8 + sq.file]

    internal fun codeAt(file: Int, rank: Int): Int = squares[rank * 8 + file]

    fun kingSquare(color: Color): Square? {
        val king = pieceCode(color, PieceType.KING)
        for (rank in 0..7) {
            for (file in 0..7) {
                if (squares[rank * 8 + file] == king) return Square(file, rank)
            }
        }
        return null
    }

    fun toFen(): String {
        val out = StringBuilder(90)
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val code = squares[rank * 8 + file]
                if (code == EMPTY) {
                    empty++
                } else {
                    if (empty > 0) {
                        out.append(empty)
                        empty = 0
                    }
                    out.append(fenChar(code))
                }
            }
            if (empty > 0) out.append(empty)
            if (rank > 0) out.append('/')
        }
        out.append(' ').append(if (sideToMove == Color.WHITE) 'w' else 'b').append(' ')
        if (castling == 0) {
            out.append('-')
        } else {
            if (castling and WK_CASTLE != 0) out.append('K')
            if (castling and WQ_CASTLE != 0) out.append('Q')
            if (castling and BK_CASTLE != 0) out.append('k')
            if (castling and BQ_CASTLE != 0) out.append('q')
        }
        out.append(' ')
        out.append(enPassant?.algebraic ?: "-")
        out.append(' ').append(halfmove).append(' ').append(fullmove)
        return out.toString()
    }

    fun legalMoves(): List<Move> = MoveGenerator.legalMoves(this)

    fun legalMovesFrom(sq: Square): List<Move> = legalMoves().filter { it.from == sq }

    /**
     * Applies a move only if it is legal; otherwise throws.
     */
    fun apply(move: Move): Position {
        val canonical = legalMovesFrom(move.from).firstOrNull {
            it.to == move.to && it.promotion == move.promotion
        } ?: throw IllegalArgumentException("Illegal move ${move.toUci()} in ${toFen()}")
        return applyUnchecked(canonical)
    }

    /**
     * Applies a move without validating it. Used by the generator and perft;
     * UI code always uses only moves returned by [legalMoves].
     */
    fun applyUnchecked(move: Move): Position {
        val from = move.from
        val to = move.to
        val movingCode = codeAt(from)
        val movingType = codeType(movingCode)
        val movingColor = codeColor(movingCode)
        val next = squares.copyOf()

        val capturedCode = codeAt(to)
        next[from.rank * 8 + from.file] = EMPTY
        next[to.rank * 8 + to.file] = EMPTY

        val isEnPassant = move.isEnPassant ||
            (movingType == PieceType.PAWN && from.file != to.file && capturedCode == EMPTY)
        if (isEnPassant) {
            val capturedRank = from.rank
            next[capturedRank * 8 + to.file] = EMPTY
        }

        next[to.rank * 8 + to.file] = if (move.promotion != null && movingType == PieceType.PAWN) {
            pieceCode(movingColor, move.promotion)
        } else {
            movingCode
        }

        val isCastle = movingType == PieceType.KING && kotlin.math.abs(to.file - from.file) == 2
        if (isCastle) {
            val rank = from.rank
            if (to.file > from.file) {
                next[rank * 8 + 7] = EMPTY
                next[rank * 8 + 5] = pieceCode(movingColor, PieceType.ROOK)
            } else {
                next[rank * 8 + 0] = EMPTY
                next[rank * 8 + 3] = pieceCode(movingColor, PieceType.ROOK)
            }
        }

        var nextCastling = castling
        if (movingType == PieceType.KING) {
            nextCastling = if (movingColor == Color.WHITE) {
                nextCastling and (BK_CASTLE or BQ_CASTLE)
            } else {
                nextCastling and (WK_CASTLE or WQ_CASTLE)
            }
        } else if (movingType == PieceType.ROOK) {
            nextCastling = nextCastling and rookRightMask(from)
        }
        if (capturedCode != EMPTY && codeType(capturedCode) == PieceType.ROOK) {
            nextCastling = nextCastling and rookRightMask(to)
        }

        val nextEnPassant = if (movingType == PieceType.PAWN && kotlin.math.abs(to.rank - from.rank) == 2) {
            Square(from.file, (from.rank + to.rank) / 2)
        } else {
            null
        }

        val wasCapture = capturedCode != EMPTY || isEnPassant
        val nextHalfmove = if (movingType == PieceType.PAWN || wasCapture) 0 else halfmove + 1
        val nextFullmove = if (sideToMove == Color.BLACK) fullmove + 1 else fullmove

        return Position(
            squares = next,
            sideToMove = sideToMove.opposite(),
            castling = nextCastling,
            enPassant = nextEnPassant,
            halfmove = nextHalfmove,
            fullmove = nextFullmove,
        )
    }

    private fun rookRightMask(sq: Square): Int = when {
        sq.file == 0 && sq.rank == 0 -> WQ_CASTLE.inv()
        sq.file == 7 && sq.rank == 0 -> WK_CASTLE.inv()
        sq.file == 0 && sq.rank == 7 -> BQ_CASTLE.inv()
        sq.file == 7 && sq.rank == 7 -> BK_CASTLE.inv()
        else -> -1
    }

    fun isInCheck(color: Color = sideToMove): Boolean {
        val king = kingSquare(color) ?: return false
        return isSquareAttacked(king, color.opposite())
    }

    fun isSquareAttacked(sq: Square, by: Color): Boolean {
        val file = sq.file
        val rank = sq.rank

        val pawnSourceRank = rank - if (by == Color.WHITE) 1 else -1
        val pawn = pieceCode(by, PieceType.PAWN)
        if (pawnSourceRank in 0..7) {
            if (file > 0 && codeAt(file - 1, pawnSourceRank) == pawn) return true
            if (file < 7 && codeAt(file + 1, pawnSourceRank) == pawn) return true
        }

        val knight = pieceCode(by, PieceType.KNIGHT)
        for (i in 0 until 8) {
            val f = file + KNIGHT_DF[i]
            val r = rank + KNIGHT_DR[i]
            if (f in 0..7 && r in 0..7 && codeAt(f, r) == knight) return true
        }

        val king = pieceCode(by, PieceType.KING)
        for (i in 0 until 8) {
            val f = file + KING_DF[i]
            val r = rank + KING_DR[i]
            if (f in 0..7 && r in 0..7 && codeAt(f, r) == king) return true
        }

        val rook = pieceCode(by, PieceType.ROOK)
        val queen = pieceCode(by, PieceType.QUEEN)
        for (i in 0 until 4) {
            var f = file + ROOK_DF[i]
            var r = rank + ROOK_DR[i]
            while (f in 0..7 && r in 0..7) {
                val code = codeAt(f, r)
                if (code != EMPTY) {
                    if (code == rook || code == queen) return true
                    break
                }
                f += ROOK_DF[i]
                r += ROOK_DR[i]
            }
        }

        val bishop = pieceCode(by, PieceType.BISHOP)
        for (i in 0 until 4) {
            var f = file + BISHOP_DF[i]
            var r = rank + BISHOP_DR[i]
            while (f in 0..7 && r in 0..7) {
                val code = codeAt(f, r)
                if (code != EMPTY) {
                    if (code == bishop || code == queen) return true
                    break
                }
                f += BISHOP_DF[i]
                r += BISHOP_DR[i]
            }
        }

        return false
    }

    fun isCheckmate(): Boolean = isInCheck(sideToMove) && legalMoves().isEmpty()

    fun isStalemate(): Boolean = !isInCheck(sideToMove) && legalMoves().isEmpty()

    fun isInsufficientMaterial(): Boolean {
        var minorCount = 0
        var whiteBishopSquare: Int? = null
        var blackBishopSquare: Int? = null
        for (rank in 0..7) {
            for (file in 0..7) {
                val code = squares[rank * 8 + file]
                if (code == EMPTY) continue
                when (codeType(code)) {
                    PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN -> return false
                    PieceType.KNIGHT -> minorCount++
                    PieceType.BISHOP -> {
                        minorCount++
                        val color = if (codeColor(code) == Color.WHITE) {
                            whiteBishopSquare
                        } else {
                            blackBishopSquare
                        }
                        if (color != null) return false // two bishops on one side
                        if (codeColor(code) == Color.WHITE) {
                            whiteBishopSquare = (file + rank) and 1
                        } else {
                            blackBishopSquare = (file + rank) and 1
                        }
                    }
                    PieceType.KING -> Unit
                }
            }
        }
        if (minorCount <= 1) return true
        return minorCount == 2 &&
            whiteBishopSquare != null &&
            blackBishopSquare != null &&
            whiteBishopSquare == blackBishopSquare
    }

    fun isFiftyMoveDraw(): Boolean = halfmove >= 100

    fun isThreefoldRepetition(history: List<String>): Boolean {
        val key = repetitionKey(toFen())
        val previous = history.count { repetitionKey(it) == key }
        return previous + 1 >= 3
    }

    fun status(history: List<String> = emptyList()): GameStatus {
        val moves = legalMoves()
        val inCheck = isInCheck(sideToMove)
        if (inCheck && moves.isEmpty()) return GameStatus.CHECKMATE
        if (!inCheck && moves.isEmpty()) return GameStatus.STALEMATE
        if (isInsufficientMaterial() || isFiftyMoveDraw() || isThreefoldRepetition(history)) {
            return GameStatus.DRAW
        }
        return if (inCheck) GameStatus.CHECK else GameStatus.ONGOING
    }

    fun withSideToMove(color: Color): Position = Position(
        squares = squares.copyOf(),
        sideToMove = color,
        castling = castling,
        enPassant = enPassant,
        halfmove = halfmove,
        fullmove = fullmove,
    )

    private fun repetitionKey(fen: String): String =
        fen.split(' ').take(4).joinToString(" ")

    companion object {
        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun start(): Position = fromFen(START_FEN)

        fun fromFen(fen: String): Position {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.size >= 4) { "FEN must have at least four fields: $fen" }

            val rankTexts = parts[0].split('/')
            require(rankTexts.size == 8) { "FEN must have eight ranks: $fen" }
            val squares = IntArray(64)
            for ((index, rankText) in rankTexts.withIndex()) {
                val rank = 7 - index
                var file = 0
                for (ch in rankText) {
                    if (ch in '1'..'8') {
                        file += ch - '0'
                    } else {
                        val code = fenCode(ch) ?: throw IllegalArgumentException("Bad FEN piece '$ch'")
                        require(file < 8) { "Too many squares in FEN rank: $rankText" }
                        squares[rank * 8 + file] = code
                        file++
                    }
                    require(file <= 8) { "Too many squares in FEN rank: $rankText" }
                }
                require(file == 8) { "Rank does not contain eight squares: $rankText" }
            }

            val side = when (parts[1]) {
                "w" -> Color.WHITE
                "b" -> Color.BLACK
                else -> throw IllegalArgumentException("Bad side to move '${parts[1]}'")
            }

            var castling = 0
            if (parts[2] != "-") {
                for (ch in parts[2]) {
                    castling = castling or when (ch) {
                        'K' -> WK_CASTLE
                        'Q' -> WQ_CASTLE
                        'k' -> BK_CASTLE
                        'q' -> BQ_CASTLE
                        else -> throw IllegalArgumentException("Bad castling field '${parts[2]}'")
                    }
                }
            }

            val enPassant = if (parts[3] == "-") {
                null
            } else {
                Square.parse(parts[3]) ?: throw IllegalArgumentException("Bad en passant '${parts[3]}'")
            }

            val halfmove = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val fullmove = parts.getOrNull(5)?.toIntOrNull() ?: 1
            require(halfmove >= 0) { "Bad halfmove clock '${parts.getOrNull(4)}'" }
            require(fullmove >= 1) { "Bad fullmove number '${parts.getOrNull(5)}'" }

            var whiteKings = 0
            var blackKings = 0
            for (code in squares) {
                if (code == pieceCode(Color.WHITE, PieceType.KING)) whiteKings++
                if (code == pieceCode(Color.BLACK, PieceType.KING)) blackKings++
            }
            require(whiteKings == 1) { "FEN must contain one white king" }
            require(blackKings == 1) { "FEN must contain one black king" }

            return Position(squares, side, castling, enPassant, halfmove, fullmove)
        }

        private fun fenCode(ch: Char): Int? {
            val lower = ch.lowercaseChar()
            val typeIndex = "pnbrqk".indexOf(lower)
            if (typeIndex < 0) return null
            val color = if (ch.isUpperCase()) Color.WHITE else Color.BLACK
            return pieceCode(color, PieceType.entries[typeIndex])
        }

        private fun fenChar(code: Int): Char {
            val letter = "pnbrqk"[codeType(code).ordinal]
            return if (codeColor(code) == Color.WHITE) letter.uppercaseChar() else letter
        }
    }
}
