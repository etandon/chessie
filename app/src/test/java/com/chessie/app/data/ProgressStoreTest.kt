package com.chessie.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressStoreTest {

    @Test
    fun recordsBestStarsWithoutInflation() {
        val store = InMemoryProgressStore()
        var snapshot = store.recordSolve("p1", 3)
        assertEquals(3, snapshot.stars)
        assertEquals(3, snapshot.completed["p1"])

        snapshot = store.recordSolve("p1", 1)
        assertEquals(3, snapshot.stars)
        assertEquals(3, snapshot.completed["p1"])

        snapshot = store.recordSolve("p2", 2)
        assertEquals(5, snapshot.stars)
        assertEquals(2, snapshot.completed["p2"])

        snapshot = store.recordSolve("p2", 3)
        assertEquals(6, snapshot.stars)
    }

    @Test
    fun settingsAndResetAreIndependentOfProgress() {
        val store = InMemoryProgressStore()
        store.recordSolve("p1", 3)
        assertTrue(store.snapshot().sound)
        assertTrue(store.snapshot().voice)

        store.setSound(false)
        store.setVoice(false)
        val muted = store.snapshot()
        assertFalse(muted.sound)
        assertFalse(muted.voice)
        assertEquals(3, muted.stars)

        val reset = store.reset()
        assertEquals(0, reset.stars)
        assertTrue(reset.completed.isEmpty())
        assertFalse(reset.sound)
        assertFalse(reset.voice)
    }

    @Test
    fun starsAreClampedToValidRange() {
        val store = InMemoryProgressStore()
        assertEquals(1, store.recordSolve("zero", 0).completed["zero"])
        assertEquals(3, store.recordSolve("huge", 99).completed["huge"])
        assertEquals(4, store.snapshot().stars)
    }

    @Test
    fun remembersLastPackAndSeenIntros() {
        val store = InMemoryProgressStore()
        assertEquals(null, store.snapshot().lastPackId)
        assertTrue(store.snapshot().introSeen.isEmpty())

        assertEquals("knights", store.setLastPack("knights").lastPackId)
        assertTrue(store.markIntroSeen("knights").introSeen.contains("knights"))
        assertTrue(store.snapshot().introSeen.contains("knights"))
        assertEquals("knights", store.snapshot().lastPackId)
        assertFalse(store.snapshot().reducedMotion)
        assertTrue(store.setReducedMotion(true).reducedMotion)
        assertTrue(store.snapshot().reducedMotion)

        val reset = store.reset()
        assertEquals(null, reset.lastPackId)
        assertTrue(reset.introSeen.isEmpty())
        assertTrue(reset.reducedMotion)
    }
}
