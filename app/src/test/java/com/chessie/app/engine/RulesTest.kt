package com.chessie.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {

    private fun position(fen: String) = Position.fromFen(fen)

    private fun hasMove(position: Position, uci: String): Boolean =
        position.legalMoves().any { it.toUci() == uci }

    @Test
    fun pinnedBishopCannotLeavePinLine() {
        val position = position("4r1k1/8/8/8/8/8/4B3/4K3 w - - 0 1")
        val e2 = Square.parse("e2")!!
        assertTrue(position.legalMovesFrom(e2).isEmpty())
    }

    @Test
    fun cannotCastleThroughAttackedSquare() {
        val position = position("r3k2r/8/8/1b6/8/8/8/R3K2R w KQkq - 0 1")
        assertFalse(hasMove(position, "e1g1"))
        assertTrue(hasMove(position, "e1c1"))
    }

    @Test
    fun castlingRightsUpdateWhenRookMoves() {
        val kiwipete = position(
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"
        )
        val after = kiwipete.apply(
            Move(Square.parse("a1")!!, Square.parse("b1")!!)
        )
        assertEquals(WK_CASTLE or BK_CASTLE or BQ_CASTLE, after.castling)

        val blocked = position("r3k2r/8/8/8/8/8/8/R2QKN1R w KQkq - 0 1")
        assertFalse(hasMove(blocked, "e1g1"))
        assertFalse(hasMove(blocked, "e1c1"))
    }

    @Test
    fun castlingWorksBothSides() {
        val position = position("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        assertTrue(hasMove(position, "e1g1"))
        assertTrue(hasMove(position, "e1c1"))

        val kingSide = position.apply(Move(Square.parse("e1")!!, Square.parse("g1")!!))
        assertEquals(Piece(Color.WHITE, PieceType.KING), kingSide.pieceAt(Square.parse("g1")!!))
        assertEquals(Piece(Color.WHITE, PieceType.ROOK), kingSide.pieceAt(Square.parse("f1")!!))
        assertEquals(BK_CASTLE or BQ_CASTLE, kingSide.castling)

        val queenSide = position.apply(Move(Square.parse("e1")!!, Square.parse("c1")!!))
        assertEquals(Piece(Color.WHITE, PieceType.KING), queenSide.pieceAt(Square.parse("c1")!!))
        assertEquals(Piece(Color.WHITE, PieceType.ROOK), queenSide.pieceAt(Square.parse("d1")!!))
    }

    @Test
    fun enPassantCapture() {
        val position = position("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1")
        val move = position.legalMoves().first { it.toUci() == "e5d6" }
        assertTrue(move.isEnPassant)

        val after = position.apply(move)
        assertNull(after.pieceAt(Square.parse("d5")!!))
        assertEquals(Piece(Color.WHITE, PieceType.PAWN), after.pieceAt(Square.parse("d6")!!))
        assertEquals(Color.BLACK, after.sideToMove)
    }

    @Test
    fun enPassantThatExposesKingIsIllegal() {
        val position = position("k7/8/8/KPp4r/8/8/8/8 w - c6 0 1")
        assertFalse(hasMove(position, "b5c6"))
    }

    @Test
    fun promotionOffersAllFourPieces() {
        val position = position("1n6/P7/8/8/8/8/8/K6k w - - 0 1")
        val a7 = Square.parse("a7")!!
        val straight = position.legalMovesFrom(a7).filter { it.to == Square.parse("a8")!! }
        assertEquals(4, straight.size)
        assertEquals(
            setOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT),
            straight.map { it.promotion }.toSet()
        )
        assertTrue(straight.all { it.captured == null })

        val capture = position.legalMovesFrom(a7).filter { it.to == Square.parse("b8")!! }
        assertEquals(4, capture.size)
        assertEquals(
            setOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT),
            capture.map { it.promotion }.toSet()
        )
        assertTrue(capture.all { it.captured == Piece(Color.BLACK, PieceType.KNIGHT) })
    }

    @Test
    fun foolsMate() {
        val position = position(
            "rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3"
        )
        assertTrue(position.isInCheck(Color.WHITE))
        assertTrue(position.legalMoves().isEmpty())
        assertTrue(position.isCheckmate())
        assertEquals(GameStatus.CHECKMATE, position.status())
    }

    @Test
    fun stalemate() {
        val position = position("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertFalse(position.isInCheck(Color.BLACK))
        assertTrue(position.legalMoves().isEmpty())
        assertTrue(position.isStalemate())
        assertEquals(GameStatus.STALEMATE, position.status())
    }

    @Test
    fun scholarsMate() {
        val position = position(
            "r1bqkb1r/pppp1Qpp/2n2n2/4p3/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 0 4"
        )
        assertTrue(position.isInCheck(Color.BLACK))
        assertTrue(position.isCheckmate())
        assertEquals(GameStatus.CHECKMATE, position.status())
    }

    @Test
    fun illegalMoveThrowsAndLeavesOriginUntouched() {
        val position = position(Position.START_FEN)
        val before = position.toFen()
        assertThrows(IllegalArgumentException::class.java) {
            position.apply(Move(Square.parse("e2")!!, Square.parse("e5")!!))
        }
        assertEquals(before, position.toFen())
    }

    @Test
    fun insufficientMaterial() {
        assertTrue(position("7k/8/8/8/8/8/8/K7 w - - 0 1").isInsufficientMaterial())
        assertTrue(position("7k/8/8/8/8/8/8/KB6 w - - 0 1").isInsufficientMaterial())
        assertFalse(position("7k/8/8/8/8/8/8/KR6 w - - 0 1").isInsufficientMaterial())
        assertFalse(position(Position.START_FEN).isInsufficientMaterial())
        assertEquals(GameStatus.DRAW, position("7k/8/8/8/8/8/8/K7 w - - 0 1").status())
    }

    @Test
    fun fiftyMoveAndThreefoldDraws() {
        val quiet = position("7k/8/8/8/8/8/8/K7 w - - 100 50")
        assertTrue(quiet.isFiftyMoveDraw())

        val start = Position.start()
        val fen = start.toFen()
        assertFalse(start.isThreefoldRepetition(listOf(fen)))
        assertTrue(start.isThreefoldRepetition(listOf(fen, fen)))
    }

    @Test
    fun kingSquareAndCheckState() {
        assertNotNull(Position.start().kingSquare(Color.WHITE))
        assertEquals(Square.parse("e1"), Position.start().kingSquare(Color.WHITE))
        assertEquals(Square.parse("e8"), Position.start().kingSquare(Color.BLACK))
        assertEquals(GameStatus.ONGOING, Position.start().status())
    }
}
