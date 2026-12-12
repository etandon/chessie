package com.chessie.app.engine

internal object MoveGenerator {

    fun legalMoves(pos: Position): List<Move> {
        val pseudo = pseudoLegal(pos)
        val out = ArrayList<Move>(pseudo.size)
        val us = pos.sideToMove
        for (move in pseudo) {
            val next = pos.applyUnchecked(move)
            val king = next.kingSquare(us) ?: continue
            if (!next.isSquareAttacked(king, us.opposite())) out.add(move)
        }
        return out
    }

    fun pseudoLegal(pos: Position): List<Move> {
        val out = ArrayList<Move>(64)
        val us = pos.sideToMove
        for (rank in 0..7) {
            for (file in 0..7) {
                val code = pos.codeAt(file, rank)
                if (code == EMPTY || codeColor(code) != us) continue
                val from = Square(file, rank)
                when (codeType(code)) {
                    PieceType.PAWN -> addPawnMoves(out, pos, from, us)
                    PieceType.KNIGHT -> addStepMoves(out, pos, from, us, KNIGHT_DF, KNIGHT_DR, 8)
                    PieceType.KING -> {
                        addStepMoves(out, pos, from, us, KING_DF, KING_DR, 8)
                        addCastleMoves(out, pos, from, us)
                    }
                    PieceType.BISHOP -> addSlidingMoves(out, pos, from, us, BISHOP_DF, BISHOP_DR)
                    PieceType.ROOK -> addSlidingMoves(out, pos, from, us, ROOK_DF, ROOK_DR)
                    PieceType.QUEEN -> {
                        addSlidingMoves(out, pos, from, us, ROOK_DF, ROOK_DR)
                        addSlidingMoves(out, pos, from, us, BISHOP_DF, BISHOP_DR)
                    }
                }
            }
        }
        return out
    }

    private fun addPawnMoves(out: MutableList<Move>, pos: Position, from: Square, us: Color) {
        val file = from.file
        val rank = from.rank
        val dir = if (us == Color.WHITE) 1 else -1
        val startRank = if (us == Color.WHITE) 1 else 6
        val promotionRank = if (us == Color.WHITE) 7 else 0
        val oneRank = rank + dir

        if (oneRank in 0..7 && pos.codeAt(file, oneRank) == EMPTY) {
            val to = Square(file, oneRank)
            if (oneRank == promotionRank) {
                addPromotions(out, from, to, captured = null)
            } else {
                out.add(Move(from, to))
                val twoRank = rank + 2 * dir
                if (rank == startRank && twoRank in 0..7 && pos.codeAt(file, twoRank) == EMPTY) {
                    out.add(Move(from, Square(file, twoRank)))
                }
            }
        }

        if (oneRank !in 0..7) return
        for (df in intArrayOf(-1, 1)) {
            val targetFile = file + df
            if (targetFile !in 0..7) continue
            val targetCode = pos.codeAt(targetFile, oneRank)
            val to = Square(targetFile, oneRank)
            if (targetCode != EMPTY) {
                if (codeColor(targetCode) == us || codeType(targetCode) == PieceType.KING) continue
                val captured = codeToPiece(targetCode)
                if (oneRank == promotionRank) {
                    addPromotions(out, from, to, captured)
                } else {
                    out.add(Move(from, to, captured = captured))
                }
            } else {
                val ep = pos.enPassant ?: continue
                if (ep.file != targetFile || ep.rank != oneRank) continue
                val capturedCode = pos.codeAt(targetFile, rank)
                if (capturedCode != EMPTY &&
                    codeColor(capturedCode) != us &&
                    codeType(capturedCode) == PieceType.PAWN
                ) {
                    out.add(Move(from, to, isEnPassant = true, captured = codeToPiece(capturedCode)))
                }
            }
        }
    }

    private fun addPromotions(
        out: MutableList<Move>,
        from: Square,
        to: Square,
        captured: Piece?,
    ) {
        for (type in PROMOTION_TYPES) {
            out.add(Move(from, to, promotion = type, captured = captured))
        }
    }

    private val PROMOTION_TYPES = arrayOf(
        PieceType.QUEEN,
        PieceType.ROOK,
        PieceType.BISHOP,
        PieceType.KNIGHT,
    )

    private fun addStepMoves(
        out: MutableList<Move>,
        pos: Position,
        from: Square,
        us: Color,
        df: IntArray,
        dr: IntArray,
        count: Int,
    ) {
        for (i in 0 until count) {
            val f = from.file + df[i]
            val r = from.rank + dr[i]
            if (f !in 0..7 || r !in 0..7) continue
            val code = pos.codeAt(f, r)
            if (code != EMPTY) {
                if (codeColor(code) == us || codeType(code) == PieceType.KING) continue
                out.add(Move(from, Square(f, r), captured = codeToPiece(code)))
            } else {
                out.add(Move(from, Square(f, r)))
            }
        }
    }

    private fun addSlidingMoves(
        out: MutableList<Move>,
        pos: Position,
        from: Square,
        us: Color,
        df: IntArray,
        dr: IntArray,
    ) {
        for (i in 0 until 4) {
            var f = from.file + df[i]
            var r = from.rank + dr[i]
            while (f in 0..7 && r in 0..7) {
                val code = pos.codeAt(f, r)
                if (code == EMPTY) {
                    out.add(Move(from, Square(f, r)))
                } else {
                    if (codeColor(code) != us && codeType(code) != PieceType.KING) {
                        out.add(Move(from, Square(f, r), captured = codeToPiece(code)))
                    }
                    break
                }
                f += df[i]
                r += dr[i]
            }
        }
    }

    private fun addCastleMoves(out: MutableList<Move>, pos: Position, from: Square, us: Color) {
        val homeRank = if (us == Color.WHITE) 0 else 7
        if (from.file != 4 || from.rank != homeRank) return
        if (pos.isInCheck(us)) return
        val them = us.opposite()
        val rookCode = pieceCode(us, PieceType.ROOK)
        val kingSideRight = if (us == Color.WHITE) WK_CASTLE else BK_CASTLE
        val queenSideRight = if (us == Color.WHITE) WQ_CASTLE else BQ_CASTLE

        if (pos.castling and kingSideRight != 0 &&
            pos.codeAt(7, homeRank) == rookCode &&
            pos.codeAt(5, homeRank) == EMPTY &&
            pos.codeAt(6, homeRank) == EMPTY &&
            !pos.isSquareAttacked(Square(5, homeRank), them) &&
            !pos.isSquareAttacked(Square(6, homeRank), them)
        ) {
            out.add(
                Move(
                    from = Square(4, homeRank),
                    to = Square(6, homeRank),
                    isCastle = true,
                )
            )
        }

        if (pos.castling and queenSideRight != 0 &&
            pos.codeAt(0, homeRank) == rookCode &&
            pos.codeAt(1, homeRank) == EMPTY &&
            pos.codeAt(2, homeRank) == EMPTY &&
            pos.codeAt(3, homeRank) == EMPTY &&
            !pos.isSquareAttacked(Square(3, homeRank), them) &&
            !pos.isSquareAttacked(Square(2, homeRank), them)
        ) {
            out.add(
                Move(
                    from = Square(4, homeRank),
                    to = Square(2, homeRank),
                    isCastle = true,
                )
            )
        }
    }
}
