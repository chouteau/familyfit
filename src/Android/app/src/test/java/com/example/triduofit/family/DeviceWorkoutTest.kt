package com.example.triduofit.family

import com.example.triduofit.garmin.*
import com.example.triduofit.gym.GymProgress
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class DeviceWorkoutTest {
    @Test fun onlyConfirmedStationsSurviveRestartAndSkipping() {
        val gym = GymProgress(position = 0).startEffort(1000, 600000)
            .measure(WatchReading(2000, 88)).completeStep(9000).moveTo(2)
        val restored = gym.copy(performance = Performance.decode(gym.performance.encode()))
        val workout = restored.deviceWorkout(30000)!!
        assertEquals(8, workout.exercises.single().durationSeconds)
        assertTrue(workout.partial)
        val payload = Json.encodeToString(workout)
        assertFalse(payload.contains("heart"))
        assertFalse(payload.contains("programDayId"))
        assertEquals(1, Json.parseToJsonElement(payload).jsonObject["exercises"]!!.jsonArray.single()
            .jsonObject["completedSets"]!!.jsonPrimitive.int)
        assertNull(restored.moveTo(-1).deviceWorkout(31000))
    }

    @Test fun watchReadingWithoutConfirmationIsNotASet() {
        val gym = GymProgress(position = 1).startEffort(1000, 45000).measure(WatchReading(2000, 100))
        assertNull(gym.moveTo(2).deviceWorkout(11000))
    }

    @Test fun homeNeverSubstitutesTargetsForActualRepetitions() {
        val session = FamilyDay("d", "p", "2026-10-12", "Renforcement",
            exercises = listOf(ServerExercise("press", "Presse", targetType = "repetitions", target = 20))).nativeSession()
        val checkpoint = WorkoutCheckpoint(completedIndices = listOf(0, 2), skippedIndices = listOf(1))
        val stats = Performance().withReps(2, "Presse", RepResult(15, 13))
        val workout = session.deviceWorkout(checkpoint, stats, 1000, 60000)!!
        assertEquals(listOf(null, 15), workout.exercises.map { it.repetitions })
        assertTrue(workout.partial)
        val exit = session.deviceWorkout(WorkoutCheckpoint(currentExerciseIndex = 2), stats, 1000, 5000)!!
        assertEquals(15, exit.exercises.single().repetitions)
        assertTrue(exit.partial)
        assertNull(session.deviceWorkout(WorkoutCheckpoint(), stats, 1000, 5000))
    }

    @Test fun originMustBeHttpsAndCannotContainCredentialsOrPaths() {
        assertEquals("https://example.org:7065", serverOrigin("https://EXAMPLE.org:7065/"))
        listOf("", "https://example.org:", "https://example.org:0", "http://example.org", "https://user@example.org", "https://example.org/api",
            "https://example.org?x", "https://example.org#foo").forEach {
            assertTrue(runCatching { serverOrigin(it) }.isFailure)
        }
    }
}
