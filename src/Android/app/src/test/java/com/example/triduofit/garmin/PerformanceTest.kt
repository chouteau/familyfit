package com.example.triduofit.garmin

import com.example.triduofit.gym.GymProgress
import com.example.triduofit.gym.steps
import org.junit.Assert.*
import org.junit.Test

class PerformanceTest {
    private val now = 1_800_000_000_000L
    private val message = mapOf("v" to 1, "ts" to (now / 1000).toInt(), "hr" to 108, "mg" to 35)

    @Test fun validatesVersionTimeAndUnitsBeforeDisplayingData() {
        assertEquals(WatchReading(now, 108, 35), WatchReading.decode(message, now))
        assertEquals(WatchReading(now, null, 0), WatchReading.decode(message + mapOf("hr" to 0, "mg" to 0), now))
        assertEquals(WatchReading(now, 108), WatchReading.decode(message + ("mg" to -1), now))
        assertNull(WatchReading.decode(message + mapOf("mg" to -1, "hr" to 0), now))
        assertNull(WatchReading.decode(message + ("ts" to Long.MAX_VALUE), now))
        assertNull(WatchReading.decode(message + ("v" to 2), now))
        assertNull(WatchReading.decode(message + ("ts" to "123"), now))
        assertNull(WatchReading.decode(message, now + 9_000))
        assertNull(WatchReading.decode(message, now - 3_000))
        assertNull(WatchReading.decode(listOf(145), now))
    }

    @Test fun computesAveragesFromValidSamplesWithoutFillingGapsOrDoubleCounting() {
        val first = Performance().add(0, "Vélo", WatchReading(now, 100, 0), now)
            .add(0, "Vélo", WatchReading(now + 2_000, 110, null), now)
        val next = first.add(1, "Rowing", WatchReading(now + 20_000, 150, 100), now)
            .add(1, "Rowing", WatchReading(now + 22_000, null, 200), now)
        assertSame(next, next.add(1, "Rowing", WatchReading(now + 22_000, 170), now))
        assertSame(next, next.add(1, "Rowing", WatchReading(now, 170), now))
        assertEquals(105, next.exercises.getValue(0).values.averageBpm)
        assertEquals(120, next.total.averageBpm)
        assertEquals(150, next.total.peak)
        assertEquals(100, next.total.averageMg)
        assertEquals(3, next.total.motionSamples)
        assertEquals(3, next.total.heartSamples)
        assertEquals(next, Performance.decode(next.encode()))
        assertNull(Performance.decode(null).encode())
        assertNull(Performance.decode("invalide").encode())
    }

    @Test fun gymCountsOnlyTimedEffortIncludingWarmupAndResumes() {
        val ready = GymProgress(position = 0)
        val first = WatchReading(now + 1000, 100, 45)
        assertEquals(ready, ready.measure(first))
        val active = ready.startEffort(now, 600_000)
        assertEquals(active, active.measure(WatchReading(now - 1000, 90)))
        val measured = active.measure(first)
        assertEquals(measured, measured.measure(WatchReading(now + 600_000, 140)))
        val paused = measured.pauseEffort(599_000)
        assertEquals(paused, paused.measure(WatchReading(now + 601_000, 140)))
        val resumed = paused.startEffort(now + 610_000, 600_000).measure(WatchReading(now + 610_500, 140))
        assertEquals(120, resumed.performance.total.averageBpm)
        assertEquals(resumed, resumed.measure(WatchReading(now + 611_000, 155)))
        val recovering = resumed.completeStep(now + 611_000)
        assertEquals(recovering, recovering.measure(WatchReading(now + 620_000, 90)))
        assertNull(recovering.moveTo(-1).performance.encode())
    }

    @Test fun allStationsAndBothRoundsHaveSeparateResultsAndTheNextSessionStartsEmpty() {
        var gym = GymProgress(light = false)
        val steps = gym.workout.steps(false)
        steps.forEachIndexed { index, step ->
            val start = now + index * 700_000
            val station = gym.workout.stations[step.index]
            gym = gym.moveTo(index).startEffort(start, station.seconds * 1000L)
                .measure(WatchReading(start + 1000, 100 + index))
            assertEquals(100 + index, gym.performance.exercises.getValue(index).values.averageBpm)
        }
        assertEquals(steps.size, gym.performance.exercises.size)
        assertNull(gym.moveTo(steps.size).finish().performance.encode())
    }
}
