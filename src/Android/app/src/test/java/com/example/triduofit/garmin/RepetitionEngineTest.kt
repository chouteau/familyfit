package com.example.triduofit.garmin

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class RepetitionEngineTest {
    private val start = 1_800_000_000_000L

    private fun trace(
        reps: Int, frames: Int = 15, offset: Int = 0,
        axis: Int = 0, amplitude: Int = 400, second: Boolean = false
    ): List<MotionBatch> {
        val n = reps * frames
        return (10..n step 10).map { end ->
            val count = minOf(end, 20)
            val axes = IntArray(count * 6)
            for (i in 0 until count) {
                val angle = 2.0 * PI * (end - count + i) / frames
                axes[i * 6 + 2] = 1000
                axes[i * 6 + axis] += (amplitude * sin(angle)).roundToInt()
                if (second) axes[i * 6 + 4] = (120 * sin(angle * 2)).roundToInt()
            }
            MotionBatch(start + (offset + end) * 200L, (offset + end).toLong(), axes)
        }
    }

    private fun RepetitionEngine.feed(packets: List<MotionBatch>, from: Long = start, until: Long = Long.MAX_VALUE) {
        packets.forEach { accept(it, from, until) }
    }

    @Test fun overlappingAndReplayedPacketsCountEachMovementOnce() {
        for (axis in 0..5) {
            for (period in listOf(8, 10, 15, 20, 25)) {
                val engine = RepetitionEngine(RepProfile())
                val data = trace(10, period, axis = axis, amplitude = if (axis < 3) 400 else 90)
                engine.feed(data)
                engine.feed(data.reversed())
                assertEquals("axis=$axis frames=$period", 10, engine.estimate())
                assertEquals(period * 10, engine.snapshot()!!.samples)
            }
        }
    }

    @Test fun noiseIsNotASetAndNoSignalDoesNotTeachTheCounter() {
        val profile = RepProfile()
        val engine = RepetitionEngine(profile)
        engine.feed(trace(10, amplitude = 20))
        assertNull(engine.estimate())
        assertSame(profile, profile.learn(engine.snapshot()!!, 12))
        val still = RepetitionEngine(profile)
        still.feed(trace(10, amplitude = 0))
        assertNull(still.estimate())
    }

    @Test fun oneMissedPacketIsRecoveredButLongSilenceIsNotFilledIn() {
        val data = trace(10, 10)
        val recovered = RepetitionEngine(RepProfile())
        recovered.feed(data.filterIndexed { idx, _ -> idx != 4 })
        assertEquals(10, recovered.estimate())
        assertFalse(recovered.snapshot()!!.interrupted)
        val broken = RepetitionEngine(RepProfile())
        broken.feed(data.take(3) + data.takeLast(2))
        assertTrue(broken.snapshot()!!.interrupted)
        assertTrue(broken.estimate()!! < 10)
        assertEquals(0, RepProfile().learn(broken.snapshot()!!, 10).sets)
    }

    @Test fun wholeSecondJitterDoesNotDropFramesAndLateStartPreventsLearning() {
        val batches = trace(6, 10)
        val jitter = batches.mapIndexed { i, b ->
            if (i == 1) MotionBatch(b.endMs + 1000, b.sequence, b.axes) else b
        }
        val engine = RepetitionEngine(RepProfile())
        engine.feed(jitter)
        assertEquals(60, engine.snapshot()!!.samples)
        assertFalse(engine.snapshot()!!.interrupted)
        assertEquals(6, engine.estimate())
        val late = RepetitionEngine(RepProfile())
        late.feed(batches.drop(3))
        assertTrue(late.snapshot()!!.interrupted)
    }

    @Test fun clipsBeforeStartAfterStopAndDuringPause() {
        val packets = trace(14, 10)
        val engine = RepetitionEngine(RepProfile())
        engine.feed(packets.take(7), start + 2100, start + 10_000)
        assertEquals(4, engine.estimate())
        engine.feed(packets.drop(7), start + 16_100, start + 26_000)
        assertEquals(9, engine.estimate())
        assertEquals(90, engine.snapshot()!!.samples)
        assertFalse(engine.snapshot()!!.interrupted)
    }

    @Test fun correctedSetSelectsTheSignalThatMatchedActualRepsNextTime() {
        // An exercise with one forearm excursion and two wrist rotations.
        val sample = trace(8, 20, amplitude = 95, second = true)
        val initial = RepetitionEngine(RepProfile())
        initial.feed(sample)
        assertEquals(16, initial.estimate())
        val profile = RepProfile().learn(initial.snapshot()!!, 8)
        assertEquals(1, profile.sets)
        val personalized = RepetitionEngine(profile)
        personalized.feed(trace(6, 20, amplitude = 95, second = true))
        assertEquals(6, personalized.estimate())
        val otherMachine = RepetitionEngine(RepProfile())
        otherMachine.feed(sample)
        assertEquals(16, otherMachine.estimate())
    }

    @Test fun restoresDuringPauseAndPersistsCorrectedCountAlongsideHeartRate() {
        val first = RepetitionEngine(RepProfile())
        first.feed(trace(4))
        val progress = Performance(pending = first.snapshot())
        val restored = RepetitionEngine(RepProfile(), Performance.decode(progress.encode()).pending)
        restored.feed(trace(6, offset = 60), start + 12_001)
        assertEquals(10, restored.estimate())
        val recorded = progress.add(0, "Tirage", WatchReading(start, 133, 34), start)
            .withReps(0, "Tirage", RepResult(11, 10))
        val saved = Performance.decode(recorded.encode())
        assertEquals(133, saved.total.averageBpm)
        assertEquals(RepResult(11, 10), saved.exercises.getValue(0).reps)
        assertNull(saved.pending)
        assertEquals(11, saved.add(0, "Tirage", WatchReading(start + 2000, 130, 41), start)
            .exercises.getValue(0).reps?.actual)
    }

    @Test fun legacyAndMalformedTracesPreserveCardio() {
        val header = mapOf("v" to 1, "ts" to start / 1000, "mg" to 48, "hr" to 100)
        val fields = header + mapOf("seq" to 20, "end" to start / 1000)
        val payload = List(120) { i -> i }
        val batch = WatchReading.decode(fields + ("xyz" to payload), start)!!.motion!!
        assertEquals(20, batch.size)
        assertEquals(119, batch.axes.last())
        for (value in listOf(payload.drop(1), payload + 3, listOf("err"), List(120) { 80000 }, null)) {
            assertEquals(WatchReading(start, 100, 48), WatchReading.decode(fields + ("xyz" to value), start))
        }
        assertNull(WatchReading.decode(header, start)!!.motion)
        assertNull(WatchReading.decode(fields + mapOf("xyz" to payload, "end" to start / 1000 - 20), start)!!.motion)
    }

    @Test fun wristAdjustmentsAreIdempotentAndScopedToTheSeries() {
        val c = RepCounter(true, RepProfile(), null) {}
        c.segment(true, start, Long.MAX_VALUE, start)
        trace(8).forEach { c.accept(WatchReading(it.endMs, null, motion = it)) }
        val id = c.watchId
        val edit = WristEdit(id, 3, 1)
        c.adjust(edit)
        c.adjust(edit)
        c.adjust(WristEdit(id, 2, 2))
        assertEquals(9, c.count)
        assertEquals(8, c.estimate)
        val restored = RepCounter(true, RepProfile(), c.snapshot()) {}
        assertEquals(9, restored.count)
        c.reviewing = true
        c.adjust(WristEdit(id, 4, 0))
        assertEquals(8, c.count)
        c.reset()
        c.adjust(edit)
        assertNull(c.count)
    }

    @Test fun wristEditsRequireValidFieldsAndNeverReplaceRawEstimate() {
        val c = RepCounter(true, RepProfile(), null) {}
        assertNull(WristEdit.decode(listOf(c.watchId, 1, 1000)))
        assertNull(WristEdit.decode(listOf(c.watchId, -1, 1)))
        assertNull(WristEdit.decode(listOf(c.watchId, "1", 1)))
        c.reviewing = true
        c.adjust(WristEdit.decode(listOf(c.watchId, 1, 5))!!)
        assertEquals(RepResult(5, null), c.confirm(c.count))
    }

    @Test fun startPauseAndResumeIgnorePreviousButtonPackets() {
        var actions = 0
        val ready = WristControl(true)
        val active = WristControl(true)
        val paused = WristControl(true)
        ready.accept(ready.key) { actions++ }
        ready.accept(ready.key) { fail() }
        active.accept(ready.key) { fail() }
        active.accept(active.key) { actions++ }
        paused.accept(active.key) { fail() }
        paused.accept(paused.key) { actions++ }
        WristControl(false).accept(0) { fail() }
        assertEquals(3, actions)
    }

    @Test fun exerciseAndKeyRoundTrip() {
        val packet = WristState(3, "ready", -1, 0, 0, 0, "Développé couché", 562).packet(start)
        assertEquals("Développé couché", packet["name"])
        val incoming = mapOf("ts" to start / 1000, "v" to 1, "mg" to 1, "key" to packet["key"])
        assertEquals(562, WatchReading.decode(incoming, start)?.control)
    }
}
