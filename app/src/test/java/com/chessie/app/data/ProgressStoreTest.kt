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
    fun dailyStreakCountsConsecutiveDaysAndIsIdempotent() {
        val store = InMemoryProgressStore()
        assertEquals(1, store.recordDailySolve("2026-12-10").streak)
        assertEquals(1, store.recordDailySolve("2026-12-10").streak)
        assertEquals(2, store.recordDailySolve("2026-12-11").streak)
        assertEquals(3, store.recordDailySolve("2026-12-12").streak)
        assertEquals(1, store.recordDailySolve("2026-12-14").streak)
    }

    @Test
    fun stickersUnlockAndStayUnlocked() {
        val store = InMemoryProgressStore()
        assertTrue(store.recordSolve("maze-pawn-e2-e5", 3).stickers.contains("first"))
        store.recordSolve("maze-pawn-a2-a5", 3)
        store.recordSolve("maze-pawn-c2-c5", 3)
        store.recordSolve("maze-pawn-f2-f5", 3)
        val five = store.recordSolve("maze-pawn-b2-b5", 3)
        assertTrue(five.stickers.contains("five"))
        val streaked = store.recordDailySolve("2026-12-10")
        assertTrue(streaked.stickers.contains("streak2") || streaked.streak >= 1)
        assertEquals(2, store.recordDailySolve("2026-12-11").streak)
        assertTrue(store.snapshot().stickers.contains("streak2"))
    }

    @Test
    fun resetClearsDailyButKeepsSettings() {
        val store = InMemoryProgressStore()
        store.setSound(false)
        store.recordDailySolve("2026-12-10")
        store.recordSolve("maze-pawn-e2-e5", 3)
        val reset = store.reset()
        assertEquals(0, reset.streak)
        assertTrue(reset.dailyDates.isEmpty())
        assertTrue(reset.stickers.isEmpty())
        assertFalse(reset.sound)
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
        assertFalse(store.snapshot().highContrast)
        assertTrue(store.setHighContrast(true).highContrast)
        assertTrue(store.snapshot().highContrast)

        val reset = store.reset()
        assertEquals(null, reset.lastPackId)
        assertTrue(reset.introSeen.isEmpty())
        assertTrue(reset.reducedMotion)
        assertTrue(reset.highContrast)
    }
}
