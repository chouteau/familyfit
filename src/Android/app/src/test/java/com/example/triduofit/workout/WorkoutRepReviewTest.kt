package com.example.triduofit.workout

import com.example.triduofit.model.AnimationType
import com.example.triduofit.model.EquipmentType
import com.example.triduofit.model.Exercise
import com.example.triduofit.model.TargetType
import org.junit.Assert.*
import org.junit.Test

class WorkoutRepReviewTest {
    private val exercise = Exercise(
        "squat", "Squat", EquipmentType.BODYWEIGHT, "Jambes", TargetType.REPETITIONS, 10,
        voiceCue = "", postureTip = "", animationType = AnimationType.BODYWEIGHT_SQUAT
    )
    private val active = WorkoutUiState(stepState = StepState.EXERCISING, currentExercise = exercise,
        currentExerciseIndex = 1, totalExercises = 2, completedIndices = listOf(0))

    @Test fun lastSetCanBeReviewedBeforeFinishingSkippingOrLeaving() {
        SetAction.entries.forEach { action ->
            assertTrue(active.shouldReview(action, available = true))
            assertFalse(active.shouldReview(action, available = false))
        }
    }

    @Test fun goStartsOrResumesWithoutOpeningReview() {
        val waiting = active.copy(stepState = StepState.WAITING_FOR_GO)
        SetAction.entries.forEach { assertFalse(waiting.shouldReview(it, true)) }
        val paused = active.copy(stepState = StepState.PAUSED)
        assertFalse(paused.shouldReview(SetAction.FINISH, true))
        assertTrue(paused.shouldReview(SetAction.SKIP, true))
        assertTrue(paused.shouldReview(SetAction.EXIT, true))
    }

    @Test fun timedOrAlreadyProcessedSetsNeverPrompt() {
        val states = listOf(
            active.copy(currentExercise = exercise.copy(targetType = TargetType.TIME_SECONDS)),
            active.copy(completedIndices = listOf(0, 1)),
            active.copy(skippedIndices = listOf(1)),
            active.copy(stepState = StepState.COMPLETED)
        )
        states.forEach { state ->
            SetAction.entries.forEach { assertFalse(state.shouldReview(it, true)) }
        }
    }
}
