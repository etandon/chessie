package com.chessie.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechQueueTest {

    private fun playOf(commands: List<SpeechCommand>): SpeechRequest? =
        commands.filterIsInstance<SpeechCommand.PlayClip>().singleOrNull()?.request

    private fun ttsOf(commands: List<SpeechCommand>): SpeechRequest? =
        commands.filterIsInstance<SpeechCommand.SpeakTts>().singleOrNull()?.request

    @Test
    fun flushStopsCurrentStartsNewAndClearsPending() {
        val q = SpeechQueue()
        val firstCommands = q.speak("One line.", flush = true)
        assertTrue(firstCommands.contains(SpeechCommand.StopClip))
        assertTrue(firstCommands.contains(SpeechCommand.StopTts))
        val first = playOf(firstCommands)!!
        assertEquals(SpeechMode.CLIP, first.mode)
        assertEquals("One line.", q.current!!.text)
        assertEquals(ClipPath.sha256Hex("One line."), first.hash)
        assertEquals(ClipPath.assetPath("One line."), first.clipPath)

        assertEquals(emptyList<SpeechCommand>(), q.speak("Queued line.", flush = false))
        assertNotNull(q.pending)
        assertEquals(emptyList<SpeechCommand>(), q.speak("Newer queued line.", flush = false))
        assertEquals("Newer queued line.", q.pending!!.text)

        val nextCommands = q.speak("Fresh line.", flush = true)
        assertEquals(
            listOf(SpeechCommand.StopClip, SpeechCommand.StopTts),
            nextCommands.take(2),
        )
        val fresh = playOf(nextCommands)!!
        assertEquals("Fresh line.", fresh.text)
        assertTrue(fresh.token > first.token)
        assertTrue(fresh.id > first.id)
        assertEquals("Fresh line.", q.current!!.text)
        assertNull(q.pending)
    }

    @Test
    fun appendWhenIdleStartsImmediately() {
        val q = SpeechQueue()
        val commands = q.speak("Finish the one before!", flush = false)
        val request = playOf(commands)!!
        assertEquals("Finish the one before!", request.text)
        assertEquals(request, q.current)
        assertNull(q.pending)
    }

    @Test
    fun completionDrainsSinglePendingNewestFirst() {
        val q = SpeechQueue()
        val first = playOf(q.speak("First.", flush = true))!!
        assertEquals(emptyList<SpeechCommand>(), q.speak("Old pending.", flush = false))
        assertEquals(emptyList<SpeechCommand>(), q.speak("New pending.", flush = false))

        val advance = q.onClipComplete(first.id, first.token)
        val second = playOf(advance)!!
        assertEquals("New pending.", second.text)
        assertTrue(second.id > first.id)
        assertTrue(second.token > first.token)
        assertEquals(second, q.current)
        assertNull(q.pending)

        val done = q.onClipComplete(second.id, second.token)
        assertEquals(emptyList<SpeechCommand>(), done)
        assertNull(q.current)
        // Old pending line was replaced and never spoke.
        assertEquals(emptyList<SpeechCommand>(), q.onClipComplete(first.id, first.token))
    }

    @Test
    fun staleCallbacksAreIgnoredAfterFlush() {
        val q = SpeechQueue()
        val first = playOf(q.speak("Stale source.", flush = true))!!
        val second = playOf(q.speak("Current source.", flush = true))!!

        assertEquals(emptyList<SpeechCommand>(), q.onClipComplete(first.id, first.token))
        assertEquals(emptyList<SpeechCommand>(), q.onClipError(first.id, first.token))
        assertEquals(emptyList<SpeechCommand>(), q.onTtsComplete(first.id, first.token))
        assertEquals(emptyList<SpeechCommand>(), q.onTtsError(first.id, first.token))
        // Wrong mode / wrong id guards.
        assertEquals(emptyList<SpeechCommand>(), q.onTtsComplete(second.id, second.token))
        assertEquals(emptyList<SpeechCommand>(), q.onClipComplete(second.id + 1, second.token))
        assertEquals(emptyList<SpeechCommand>(), q.onClipComplete(second.id, second.token + 1))
        assertEquals(second, q.current)
    }

    @Test
    fun clipErrorFallsBackOnceMarksHashBadAndDoesNotLoop() {
        val q = SpeechQueue()
        val clip = playOf(q.speak("Broken clip.", flush = true))!!
        val commands = q.onClipError(clip.id, clip.token)
        assertEquals(SpeechCommand.StopClip, commands.first())
        val fallback = ttsOf(commands)!!
        assertEquals(SpeechMode.TTS, fallback.mode)
        assertEquals("Broken clip.", fallback.text)
        assertEquals(clip.hash, fallback.hash)
        assertTrue(fallback.fallbackAttempted)
        assertTrue(fallback.token > clip.token)
        assertTrue(q.isHashBad(clip.hash))
        assertEquals(fallback, q.current)

        // Repeated or stale clip callbacks cannot trigger another fallback.
        assertEquals(emptyList<SpeechCommand>(), q.onClipError(clip.id, clip.token))
        assertEquals(emptyList<SpeechCommand>(), q.onClipComplete(clip.id, clip.token))
        assertEquals(emptyList<SpeechCommand>(), q.onClipError(fallback.id, fallback.token))

        // TTS error is terminal for this utterance: no retry, no new SpeakTts.
        val afterTtsError = q.onTtsError(fallback.id, fallback.token)
        assertEquals(emptyList<SpeechCommand>(), afterTtsError)
        assertNull(q.current)

        // Future requests for the same text go straight to one TTS attempt.
        val secondCommands = q.speak("Broken clip.", flush = true)
        assertNull(playOf(secondCommands))
        assertEquals(1, secondCommands.count { it is SpeechCommand.SpeakTts })
        val secondTts = ttsOf(secondCommands)!!
        assertEquals(SpeechMode.TTS, secondTts.mode)
        assertTrue(secondTts.fallbackAttempted)
    }

    @Test
    fun ttsCompletionAndErrorBothDrainPendingWithoutRetry() {
        val q = SpeechQueue()
        val clip = playOf(q.speak("Fallback one.", flush = true))!!
        val fallback = ttsOf(q.onClipError(clip.id, clip.token))!!
        assertEquals(emptyList<SpeechCommand>(), q.speak("After fallback.", flush = false))
        val advanced = playOf(q.onTtsComplete(fallback.id, fallback.token))!!
        assertEquals("After fallback.", advanced.text)
        assertTrue(q.onClipComplete(advanced.id, advanced.token).isEmpty())

        val q2 = SpeechQueue()
        val clip2 = playOf(q2.speak("Fallback two.", flush = true))!!
        val fallback2 = ttsOf(q2.onClipError(clip2.id, clip2.token))!!
        assertEquals(emptyList<SpeechCommand>(), q2.speak("After failed fallback.", flush = false))
        val next = playOf(q2.onTtsError(fallback2.id, fallback2.token))!!
        assertEquals("After failed fallback.", next.text)
        assertNotNull(q2.current)
    }

    @Test
    fun flushDuringTtsClearsPendingAndStopsTts() {
        val q = SpeechQueue()
        val clip = playOf(q.speak("Fallback source.", flush = true))!!
        val fallback = ttsOf(q.onClipError(clip.id, clip.token))!!
        assertEquals(emptyList<SpeechCommand>(), q.speak("Hidden pending.", flush = false))
        val commands = q.speak("Interrupting clip.", flush = true)
        assertEquals(SpeechCommand.StopClip, commands[0])
        assertEquals(SpeechCommand.StopTts, commands[1])
        val interrupting = playOf(commands)!!
        assertEquals("Interrupting clip.", interrupting.text)
        assertNull(q.pending)
        // Late TTS callbacks from the interrupted fallback are ignored.
        assertEquals(emptyList<SpeechCommand>(), q.onTtsComplete(fallback.id, fallback.token))
        assertEquals(emptyList<SpeechCommand>(), q.onTtsError(fallback.id, fallback.token))
        assertEquals(interrupting, q.current)
    }

    @Test
    fun rapidFlushTapsLeaveOnlyLastLineActive() {
        val q = SpeechQueue()
        val initial = playOf(q.speak("Tap 0.", flush = true))!!
        var lastCommands: List<SpeechCommand> = emptyList()
        for (i in 1..10) {
            lastCommands = q.speak("Tap $i.", flush = true)
            assertNull(q.pending)
            assertEquals("Tap $i.", q.current!!.text)
        }
        val last = playOf(lastCommands)!!
        assertEquals("Tap 10.", last.text)
        assertTrue(last.token > initial.token)
        for (i in 0..9) {
            val staleToken = initial.token
            assertEquals(emptyList<SpeechCommand>(), q.onClipComplete(initial.id, staleToken))
        }
        assertEquals(last, q.current)
        assertEquals(emptyList<SpeechCommand>(), q.onClipComplete(last.id, last.token))
        assertNull(q.current)
    }

    @Test
    fun disableSilencesClearsAndDoesNotReplay() {
        val q = SpeechQueue()
        val first = playOf(q.speak("Playing now.", flush = true))!!
        assertEquals(emptyList<SpeechCommand>(), q.speak("Pending now.", flush = false))
        assertEquals(
            listOf(SpeechCommand.StopClip, SpeechCommand.StopTts),
            q.setEnabled(false),
        )
        assertNull(q.current)
        assertNull(q.pending)
        assertFalse(q.enabled)
        assertEquals(emptyList<SpeechCommand>(), q.speak("While disabled.", flush = true))
        assertEquals(emptyList<SpeechCommand>(), q.setEnabled(false).toList())
        // Re-enable is silent: no replay of stopped line.
        assertEquals(emptyList<SpeechCommand>(), q.setEnabled(true))
        assertNull(q.current)
        assertNull(q.pending)
        assertTrue(q.enabled)
        assertEquals(emptyList<SpeechCommand>(), q.onClipComplete(first.id, first.token))
        // Speaking works again.
        val next = playOf(q.speak("After re-enable.", flush = true))!!
        assertEquals("After re-enable.", next.text)
    }

    @Test
    fun disableWhileTtsFallbackActiveClearsEverything() {
        val q = SpeechQueue()
        val clip = playOf(q.speak("TTS being active.", flush = true))!!
        val fallback = ttsOf(q.onClipError(clip.id, clip.token))!!
        assertEquals(emptyList<SpeechCommand>(), q.speak("Pending behind TTS.", flush = false))
        assertEquals(
            listOf(SpeechCommand.StopClip, SpeechCommand.StopTts),
            q.setEnabled(false),
        )
        assertNull(q.current)
        assertNull(q.pending)
        assertEquals(emptyList<SpeechCommand>(), q.onTtsComplete(fallback.id, fallback.token))
    }

    @Test
    fun stopClearsAllAndStopsClipAndTts() {
        val q = SpeechQueue()
        val first = playOf(q.speak("Stoppable.", flush = true))!!
        assertEquals(emptyList<SpeechCommand>(), q.speak("Pending.", flush = false))
        assertEquals(
            listOf(SpeechCommand.StopClip, SpeechCommand.StopTts),
            q.stop(),
        )
        assertNull(q.current)
        assertNull(q.pending)
        assertEquals(emptyList<SpeechCommand>(), q.onClipComplete(first.id, first.token))
        // Stop is not terminal; later speech works.
        val next = playOf(q.speak("Again.", flush = true))!!
        assertEquals("Again.", next.text)
    }

    @Test
    fun shutdownIsTerminalAndIdempotent() {
        val q = SpeechQueue()
        val first = playOf(q.speak("Last line.", flush = true))!!
        assertEquals(emptyList<SpeechCommand>(), q.speak("Pending.", flush = false))
        assertEquals(
            listOf(SpeechCommand.StopClip, SpeechCommand.StopTts),
            q.shutdown(),
        )
        assertTrue(q.closed)
        assertFalse(q.enabled)
        assertNull(q.current)
        assertNull(q.pending)
        assertEquals(emptyList<SpeechCommand>(), q.shutdown())
        assertEquals(emptyList<SpeechCommand>(), q.speak("After shutdown.", flush = true))
        assertEquals(emptyList<SpeechCommand>(), q.speak("After shutdown.", flush = false))
        assertEquals(emptyList<SpeechCommand>(), q.setEnabled(false))
        assertEquals(emptyList<SpeechCommand>(), q.setEnabled(true))
        assertEquals(emptyList<SpeechCommand>(), q.stop())
        assertEquals(emptyList<SpeechCommand>(), q.onClipComplete(first.id, first.token))
        assertEquals(emptyList<SpeechCommand>(), q.onClipError(first.id, first.token))
        assertEquals(emptyList<SpeechCommand>(), q.onTtsComplete(first.id, first.token))
        assertEquals(emptyList<SpeechCommand>(), q.onTtsError(first.id, first.token))
    }

    @Test
    fun blankSpeechIsIgnored() {
        val q = SpeechQueue()
        assertEquals(emptyList<SpeechCommand>(), q.speak("", flush = true))
        assertEquals(emptyList<SpeechCommand>(), q.speak("   ", flush = false))
        assertNull(q.current)
        assertNull(q.pending)
        assertFalse(q.speak("Valid.", flush = true).isEmpty())
    }
}
