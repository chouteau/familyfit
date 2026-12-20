package com.example.triduofit.gym

import org.junit.Assert.*
import org.junit.Test

class GymPlanTest {
    @Test fun activeEffortSurvivesRecreationAndManualPauseStaysPaused() {
        val active = GymProgress(position = 0, elapsedMs = 3500).startEffort(10000, 600000)
        val restored = active.clockAt(15000, 100, 600000)
        assertEquals(8500L, restored.read(100, 600000))
        val paused = active.pauseEffort(restored.read(1100, 600000))
        assertEquals(9500L, paused.clockAt(90000, 500, 600000).read(8000, 600000))
    }

    @Test fun elapsedEffortCapsAtLimitAndDoesNotCarryIntoRecovery() {
        val active = GymProgress(position = 0).startEffort(10000, 600000)
        val elapsed = active.clockAt(700000, 10, 600000).read(50, 600000)
        assertEquals(600000L, elapsed)
        assertEquals(0L, active.pauseEffort(elapsed).startEffort(710000, 600000).elapsedMs)
        val recovery = active.completeStep(710000)
        assertEquals(0L, recovery.effortStartedAtMs)
        assertThrows(IllegalArgumentException::class.java) { recovery.startEffort(711000, 600000) }
    }

    @Test fun catalogCoversAllGymStationsAndUsesUniqueVideoNames() {
        val ids = exerciseCatalog.map { it.id }
        assertEquals(61, ids.size)
        assertEquals(ids.size, ids.distinct().size)
        assertTrue(ids.all { it.matches(Regex("[a-z][a-z0-9_]*")) })
        val used = gymSessions.flatMap { it.stations }.flatMap { listOfNotNull(it.machine, it.alternative) }
        assertEquals((used + coreMachines).toSet(), exerciseCatalog.mapNotNull { it.machine }.toSet())
        assertTrue(exerciseCatalog.all { it.instruction.isNotBlank() })
    }

    @Test fun allBundledClipsAreMappedOnce() {
        val files = java.io.File("src/main/res/raw").listFiles()!!.filter {
            it.name.startsWith("gym_") && it.extension == "mp4"
        }
        val bundled = files.map { it.nameWithoutExtension.removePrefix("gym_") }.toSet()
        val mappings = exerciseCatalog.flatMap { it.clipIds }.filter { it in bundled }
        assertEquals(60, bundled.size)
        assertEquals(bundled, mappings.toSet())
        assertEquals(bundled.size, mappings.size)
        assertEquals(setOf("curl", "squat", "ell_fixed", "rower_legs", "calf_seated"),
            exerciseCatalog.filter { it.id !in bundled }.map { it.id }.toSet())
    }

    @Test fun eachStationHasInstructionsAndExample() {
        assertEquals(7, gymSessions.map { it.title }.distinct().size)
        gymSessions.forEach { session ->
            assertTrue(session.stations.isNotEmpty())
            session.stations.forEach {
                assertTrue(it.machine.example.isNotBlank() && it.machine.setup.isNotBlank())
                assertTrue(it.target.isNotBlank())
            }
        }
    }

    @Test fun lighterSessionsKeepCardioAndReduceStrength() {
        val session = gymSessions.first()
        assertEquals(7, session.steps(true).size)
        assertEquals(13, session.steps(false).size)
        assertEquals("Squat au banc", session.stations[2].alternative?.name)
    }

    @Test fun everyCircuitAlternatesUpperLowerEvenAcrossRounds() {
        for (session in gymSessions) {
            assertEquals(7, session.stations.map { it.machine.id }.distinct().size)
            val first = session.stations.first()
            assertEquals(Phase.WARMUP, first.phase)
            assertEquals(600, first.seconds)
            assertTrue(first.machine.id in setOf("bike", "ell", "rower"))
            for (light in listOf(true, false)) {
                val steps = session.steps(light)
                assertEquals(Step(0, 1, 1), steps.first())
                val rounds = if (light) 1 else 2
                assertEquals(1 + 6 * rounds, steps.size)
                steps.drop(1).forEachIndexed { index, step ->
                    assertEquals(Step(index % 6 + 1, index / 6 + 1, rounds), step)
                    val station = session.stations[step.index]
                    val expected = if (index % 2 == 0) Phase.UPPER else Phase.LOWER
                    assertEquals(expected, station.phase)
                    val group = exerciseCatalog.single { it.id == station.machine.id }.group
                    if (expected == Phase.LOWER) assertEquals("Jambes", group)
                    else assertTrue(group in setOf("Pectoraux", "Dos", "Bras", "Épaules"))
                }
            }
        }
    }

    @Test fun warmupCueTracksActiveTimeAcrossPauses() {
        assertTrue(warmupCue(0).startsWith("1/3"))
        assertTrue(warmupCue(179999).startsWith("1/3"))
        assertTrue(warmupCue(180000).startsWith("2/3"))
        assertTrue(warmupCue(419999).startsWith("2/3"))
        val resumed = EffortClock(419000, 900000)
        assertTrue(warmupCue(resumed.read(901000, 600000)).startsWith("3/3"))
        assertTrue(warmupCue(599999).startsWith("3/3"))
        assertTrue(warmupCue(600000).startsWith("Prêt"))
    }

    @Test fun finishingAdvancesOnlyOneSessionAndLoops() {
        var progress = GymProgress(light = false)
        for (i in gymSessions.indices) {
            assertEquals(i, progress.session)
            assertFalse(progress.inProgress)
            val end = progress.workout.steps(progress.light).size
            progress = progress.copy(position = end).finish()
            assertFalse(progress.light)
        }
        assertEquals(GymProgress(light = false), progress)
    }

    @Test(expected = IllegalArgumentException::class)
    fun unfinishedSessionCannotAdvance() {
        GymProgress(position = 1).finish()
    }

    @Test fun recoveryPreviewsExactlyTheNextStationIncludingRoundTwo() {
        for (session in gymSessions.indices) for (light in listOf(true, false)) {
            val steps = gymSessions[session].steps(light)
            for (position in steps.indices) {
                val current = GymProgress(session, position, light, elapsedMs = 41000)
                val next = current.completeStep(1000)
                assertEquals(position + 1, next.position)
                assertEquals(0L, next.elapsedMs)
                if (position == steps.lastIndex) {
                    assertEquals(0L, next.recoveryUntilMs)
                    assertFalse(next.finish().inProgress)
                } else {
                    assertEquals(90000L, next.recoveryRemaining(1000))
                    assertEquals(steps[position + 1], next.workout.steps(next.light)[next.position])
                    assertEquals(current.copy(performance = next.performance).moveTo(position + 1), next.moveTo(next.position))
                    assertEquals(setOf(position), next.performance.validatedSeconds.keys)
                    if (position == 6) assertEquals(Step(1, 2, 2), steps[next.position])
                }
            }
        }
    }

    @Test fun extendingRecoveryDoesNotAdvanceOrStartTheNextEffort() {
        val rest = GymProgress(position = 1).completeStep(2000)
        assertEquals(1000L, rest.recoveryRemaining(91000))
        val longer = rest.extendRecovery(91000)
        assertEquals(31000L, longer.recoveryRemaining(91000))
        assertEquals(0L, longer.recoveryRemaining(122000))
        assertEquals(0L, longer.recoveryRemaining(300000))
        assertEquals(rest.performance, longer.performance)
        assertEquals(GymProgress(position = 2, performance = rest.performance), longer.moveTo(longer.position))
        assertEquals(GymProgress(position = 3, performance = rest.performance), longer.moveTo(3))
    }

    @Test fun clockPausesResumesAndStopsAtZero() {
        val timer = EffortClock(0, 1000)
        val paused = EffortClock(timer.read(3250, 45000))
        assertEquals(2250L, paused.read(80000, 45000))
        val resumed = paused.copy(start = 80000)
        assertEquals(3250L, resumed.read(81000, 45000))
        assertEquals(45000L, resumed.read(150000, 45000))
        assertEquals("00:01", clockText(1))
        assertEquals("00:00", clockText(0))
        assertEquals("08:00", clockText(480000))
    }

    @Test fun everyMovementHasAnImageAndDuration() {
        val stations = gymSessions.flatMap { it.stations }
        for (station in stations) {
            assertTrue(station.seconds > 0)
            val machine = station.machine
            if (machine.tile < 0) {
                assertTrue(java.io.File("src/main/res/drawable-nodpi/poster_${machine.id}.jpg").isFile)
                assertTrue(java.io.File("src/main/res/raw/gym_${machine.id}.mp4").isFile)
            } else assertTrue(machine.tile in 0..15)
        }
    }
}
