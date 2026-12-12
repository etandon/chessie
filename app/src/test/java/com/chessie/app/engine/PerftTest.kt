package com.chessie.app.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class PerftTest {

    @Test
    fun startPosition() {
        val position = Position.start()
        val before = position.toFen()
        assertEquals(20L, Perft.nodes(position, 1))
        assertEquals(400L, Perft.nodes(position, 2))
        assertEquals(8_902L, Perft.nodes(position, 3))
        assertEquals(197_281L, Perft.nodes(position, 4))
        assertEquals(before, position.toFen())
    }

    @Test
    fun kiwipete() {
        val position = Position.fromFen(
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"
        )
        val before = position.toFen()
        assertEquals(48L, Perft.nodes(position, 1))
        assertEquals(2_039L, Perft.nodes(position, 2))
        assertEquals(97_862L, Perft.nodes(position, 3))
        assertEquals(before, position.toFen())
    }

    @Test
    fun positionThree() {
        val position = Position.fromFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1")
        assertEquals(43_238L, Perft.nodes(position, 4))
    }

    @Test
    fun positionFour() {
        val position = Position.fromFen(
            "r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1"
        )
        assertEquals(9_467L, Perft.nodes(position, 3))
    }

    @Test
    fun positionFive() {
        val position = Position.fromFen(
            "rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8"
        )
        assertEquals(62_379L, Perft.nodes(position, 3))
    }

    @Test
    fun childPositionsDoNotMutateParent() {
        val position = Position.start()
        val before = position.toFen()
        val child = position.applyUnchecked(position.legalMoves().first())
        child.applyUnchecked(child.legalMoves().first())
        assertEquals(before, position.toFen())
    }
}
