package com.grantlittman.wearapp.timer

import com.grantlittman.wearapp.data.model.HapticType
import com.grantlittman.wearapp.data.model.Milestone
import com.grantlittman.wearapp.data.model.Pattern
import com.grantlittman.wearapp.data.model.RepeatingInterval
import com.grantlittman.wearapp.data.model.Signal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TimerEngineTest {
    @Test fun `cue diagnostics measure delayed dispatch and exclude paused time`() = runTest {
        var sleepOffset = 0L
        val events = mutableListOf<Triple<String, Long, Long>>()
        val engine = TimerEngine(RecordingSignals(), backgroundScope,
            elapsedRealtime = { testScheduler.currentTime + sleepOffset },
            onCueRequested = { kind, scheduled, actual -> events.add(Triple(kind, scheduled, actual)) })
        engine.start(pattern())
        runCurrent()
        advanceTimeBy(30_000)
        runCurrent()
        engine.pause()
        advanceTimeBy(90_000)
        engine.resume()
        runCurrent()
        sleepOffset = 35_000
        advanceTimeBy(100)
        runCurrent()
        assertEquals(Triple("interval", 60_000L, 65_100L), events.single())
        sleepOffset += 120_000
        advanceTimeBy(100)
        runCurrent()
        // Completion waits for the preceding signal to finish; include that wait.
        advanceTimeBy(400)
        runCurrent()
        assertEquals(Triple("completion", 180_000L, 185_600L), events.last())
    }

    @Test fun `warning needs substantial gap and stays dismissed until a new session`() = runTest {
        var sleepOffset = 0L
        val engine = TimerEngine(RecordingSignals(), backgroundScope,
            elapsedRealtime = { testScheduler.currentTime + sleepOffset })
        engine.start(pattern(null))
        runCurrent()
        advanceTimeBy(1_001)
        assertFalse(engine.state.value.showTimingWarning)
        sleepOffset += 3_000
        advanceTimeBy(101)
        assertFalse(engine.state.value.showTimingWarning)
        sleepOffset += 10_000
        advanceTimeBy(101)
        assertTrue(engine.state.value.showTimingWarning)
        engine.dismissTimingWarning()
        engine.pause()
        advanceTimeBy(60_000)
        engine.resume()
        runCurrent()
        sleepOffset += 20_000
        advanceTimeBy(101)
        assertFalse(engine.state.value.showTimingWarning)
        engine.stop()
        engine.start(pattern(null))
        runCurrent()
        assertFalse(engine.state.value.showTimingWarning)
        sleepOffset += 20_000
        advanceTimeBy(101)
        assertTrue(engine.state.value.showTimingWarning)
    }

    @Test fun `gap warning survives completion but deliberate pause is not an interruption`() = runTest {
        var sleepOffset = 0L
        val engine = TimerEngine(RecordingSignals(), backgroundScope,
            elapsedRealtime = { testScheduler.currentTime + sleepOffset })
        engine.start(pattern(30_000))
        runCurrent()
        advanceTimeBy(1_001)
        engine.pause()
        sleepOffset += 60_000
        advanceTimeBy(60_000)
        engine.resume()
        runCurrent()
        advanceTimeBy(101)
        assertFalse(engine.state.value.showTimingWarning)
        sleepOffset += 40_000
        advanceTimeBy(101)
        assertTrue(engine.state.value.isFinished)
        assertTrue(engine.state.value.showTimingWarning)
        engine.stop()
        assertFalse(engine.state.value.showTimingWarning)
    }

    private class RecordingSignals : TimerSignals {
        val cues = mutableListOf<Int>()
        var cancellations = 0
        override suspend fun execute(signal: Signal, audioEnabled: Boolean, repeatCount: Int) {
            repeat(repeatCount) {
                cues.add(repeatCount)
                delay(500)
            }
        }
        override fun cancel() { cancellations++ }
    }

    private fun pattern(duration: Long? = 180_000) = Pattern(
        name = "Test", totalDurationMillis = duration,
        repeatingInterval = RepeatingInterval(60_000, Signal(HapticType.TAP))
    )

    @Test fun `minute cues and completion retain execution through final output`() = runTest {
        val output = RecordingSignals()
        var completed = false
        val engine = TimerEngine(output, backgroundScope,
            onCompleted = { completed = true }, elapsedRealtime = { testScheduler.currentTime })
        engine.isAmbient = true
        engine.start(pattern())
        runCurrent()
        advanceTimeBy(120_001)
        assertEquals(listOf(1, 1), output.cues)
        advanceTimeBy(60_000)
        assertFalse(engine.state.value.isRunning)
        assertFalse(completed)
        advanceTimeBy(1_500)
        assertEquals(listOf(1, 1, 3, 3, 3), output.cues)
        assertTrue(completed)
    }

    @Test fun `pause freezes time and resume waits remaining interval`() = runTest {
        val output = RecordingSignals()
        val engine = TimerEngine(output, backgroundScope,
            elapsedRealtime = { testScheduler.currentTime })
        engine.start(pattern())
        runCurrent()
        advanceTimeBy(30_001)
        engine.pause()
        val pausedAt = engine.state.value.elapsedMillis
        advanceTimeBy(180_000)
        assertEquals(pausedAt, engine.state.value.elapsedMillis)
        assertTrue(output.cues.isEmpty())
        engine.resume()
        runCurrent()
        advanceTimeBy(29_999)
        assertTrue(output.cues.isEmpty())
        advanceTimeBy(2)
        assertEquals(listOf(1), output.cues)
    }

    @Test fun `stop cancels remaining completion repeats and callback`() = runTest {
        val output = RecordingSignals()
        var completed = false
        val engine = TimerEngine(output, backgroundScope,
            onCompleted = { completed = true }, elapsedRealtime = { testScheduler.currentTime })
        engine.start(pattern(1_000))
        runCurrent()
        advanceTimeBy(1_001)
        assertEquals(listOf(3), output.cues)
        engine.stop()
        advanceTimeBy(10_000)
        assertEquals(listOf(3), output.cues)
        assertFalse(completed)
        assertNull(engine.state.value.patternId)
    }

    @Test fun `open ended session keeps producing cues beyond four hours`() = runTest {
        val output = RecordingSignals()
        val engine = TimerEngine(output, backgroundScope,
            elapsedRealtime = { testScheduler.currentTime })
        engine.isAmbient = true
        engine.start(pattern(null))
        runCurrent()
        advanceTimeBy(241 * 60_000L + 1)
        assertEquals(241, output.cues.size)
        assertTrue(engine.state.value.isRunning)
    }

    @Test fun `pause cancels milestone repeats without replaying them on resume`() = runTest {
        val output = RecordingSignals()
        val engine = TimerEngine(output, backgroundScope,
            elapsedRealtime = { testScheduler.currentTime })
        engine.start(pattern().copy(milestones = listOf(
            Milestone(1_000, Signal(HapticType.PULSE), repeatCount = 3)
        )))
        runCurrent()
        advanceTimeBy(1_001)
        assertEquals(listOf(3), output.cues)
        engine.pause()
        advanceTimeBy(5_000)
        engine.resume()
        runCurrent()
        advanceTimeBy(5_000)
        assertEquals(listOf(3), output.cues)
        assertTrue(engine.state.value.isRunning)
    }
}
