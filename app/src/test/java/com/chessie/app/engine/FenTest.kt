package com.chessie.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FenTest {

    @Test
    fun startPositionRoundTrips() {
        val fen = Position.START_FEN
        assertEquals(fen, Position.fromFen(fen).toFen())
    }

    @Test
    fun kiwipeteRoundTrips() {
        val fen = "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"
        assertEquals(fen, Position.fromFen(fen).toFen())
    }

    @Test
    fun enPassantRoundTrips() {
        val fen = "4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1"
        assertEquals(fen, Position.fromFen(fen).toFen())
    }

    @Test
    fun castlingRoundTrips() {
        val fen = "r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 7 22"
        val position = Position.fromFen(fen)
        assertEquals(fen, position.toFen())
        assertEquals(WK_CASTLE or WQ_CASTLE or BK_CASTLE or BQ_CASTLE, position.castling)
    }

    @Test
    fun malformedFensThrow() {
        val malformed = listOf(
            "8/8/8/8/8/8/8/7 w - - 0 1",
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR x KQkq - 0 1",
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNX w KQkq - 0 1",
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KZkq - 0 1",
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq z9 0 1",
            "8/8/8/8/8/8/8/8 w - - 0 1",
            "8/8/8/8/8/8/8/8 w -",
        )
        for (fen in malformed) {
            assertThrows("Expected rejection of '$fen'", IllegalArgumentException::class.java) {
                Position.fromFen(fen)
            }
        }
    }
}
