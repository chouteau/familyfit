package com.example.triduofit.family

import com.example.triduofit.garmin.Performance
import com.example.triduofit.gym.GymProgress
import com.example.triduofit.gym.steps
import com.example.triduofit.model.TargetType
import com.example.triduofit.model.WorkoutSession
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

@Serializable
internal data class PerformedExercise(
    val exerciseId: String,
    val name: String,
    val completedSets: Int,
    val repetitions: Int? = null,
    val durationSeconds: Int? = null
)

@Serializable
internal data class DeviceWorkout(
    val id: String,
    val startedAtUtc: String,
    val finishedAtUtc: String,
    val title: String,
    val partial: Boolean,
    val exercises: List<PerformedExercise>
)

private fun workout(start: Long, end: Long, title: String, total: Int, exercises: List<PerformedExercise>): DeviceWorkout? {
    if (exercises.isEmpty() || start <= 0 || start > end) return null
    return DeviceWorkout(UUID.randomUUID().toString(), Instant.ofEpochMilli(start).toString(),
        Instant.ofEpochMilli(end).toString(), title, exercises.size < total, exercises)
}

internal fun GymProgress.deviceWorkout(end: Long): DeviceWorkout? {
    val steps = workout.steps(light)
    val exercises = steps.mapIndexedNotNull { index, step ->
        val seconds = performance.validatedSeconds[index] ?: return@mapIndexedNotNull null
        val machine = workout.stations[step.index].machine
        val name = machine.name + if (step.total > 1) " · Tour ${step.number}" else ""
        PerformedExercise(machine.id, name, 1, performance.exercises[index]?.reps?.actual, seconds.takeIf { it > 0 })
    }
    return workout(performance.startedAtMs, end, "Basic-Fit · " + workout.title, steps.size, exercises)
}

internal fun WorkoutSession.deviceWorkout(checkpoint: WorkoutCheckpoint, result: Performance, start: Long, end: Long): DeviceWorkout? {
    val completed = checkpoint.completedIndices.toSet()
    val performed = exercises.mapIndexedNotNull { index, exercise ->
        val actual = result.exercises[index]?.reps?.actual
        val confirmedOnExit = index == checkpoint.currentExerciseIndex && index !in checkpoint.skippedIndices &&
            actual != null && actual > 0
        if (index !in completed && !confirmedOnExit) return@mapIndexedNotNull null
        // Only a completed timed interval has run down to zero. A rep target isn't a measured count.
        val duration = if (exercise.targetType == TargetType.TIME_SECONDS) exercise.durationSeconds else null
        PerformedExercise(exercise.id, exercise.name, 1, actual, duration)
    }
    return workout(start, end, "Maison · $title", exercises.size, performed)
        ?.copy(partial = completed.size < exercises.size)
}
