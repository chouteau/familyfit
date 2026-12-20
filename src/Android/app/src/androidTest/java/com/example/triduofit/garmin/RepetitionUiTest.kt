package com.example.triduofit.garmin

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.example.triduofit.gym.ExercisePlayer
import com.example.triduofit.gym.GymProgress
import com.example.triduofit.gym.steps
import com.example.triduofit.theme.HeavyFitTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.math.*

class RepetitionUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun feed(counter: RepCounter, cycles: Int) {
        counter.segment(true, 1000, Long.MAX_VALUE, 1000)
        repeat(cycles) { cycle ->
            val end = 3000L + cycle * 2000L
            val axes = IntArray(60)
            repeat(10) { i ->
                axes[i * 6] = (350 * sin(i * Math.PI / 5)).roundToInt()
                axes[i * 6 + 2] = 1000
            }
            counter.accept(WatchReading(end, 127, 60, MotionBatch(end, 10L * (cycle + 1), axes)))
        }
    }

    @Test fun correctionsAreSavedAndTrainOnlyTheCurrentExercise() {
        val profiles = RepProfiles(compose.activity)
        val key = "test:" + java.util.UUID.randomUUID()
        val counter = RepCounter(true, profiles.load(key), null) { profiles.save(key, it) }
        feed(counter, 8)
        var result: RepResult? = null
        compose.setContent {
            HeavyFitTheme {
                RepDialog(counter, "Pec Fly", {}, { result = counter.confirm(it) })
            }
        }
        compose.onNodeWithText("8").assertIsDisplayed()
        compose.onNodeWithContentDescription("Retirer une répétition").performClick()
        compose.onNodeWithText("7").assertIsDisplayed()
        compose.onNodeWithContentDescription("Ajouter une répétition").performClick().performClick()
        compose.onNodeWithText("9").assertIsDisplayed()
        compose.onNodeWithText("Valider").performClick()
        compose.runOnIdle {
            assertEquals(RepResult(9, 8), result)
            assertEquals(1, RepProfiles(compose.activity).load(key).sets)
            assertEquals(0, profiles.load("$key-other").sets)
        }
    }

    @Test fun weakSignalAllowsTypingWithoutTraining() {
        val counter = RepCounter(true, RepProfile(), null) { fail("No motion to train on") }
        var result: RepResult? = null
        compose.setContent {
            HeavyFitTheme {
                RepDialog(counter, "Pompes", {}, { result = counter.confirm(it) })
            }
        }
        compose.onNodeWithText("Sans saisie").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextReplacement("12")
        compose.onNodeWithText("Valider").performClick()
        compose.runOnIdle { assertEquals(RepResult(12, null), result) }
    }

    @Test fun compactPlayerKeepsCounterAndControlsVisibleAndReviewsBeforeMoving() {
        val counter = RepCounter(true, RepProfile(), null) {}
        feed(counter, 5)
        val gym = GymProgress(position = 1)
        val step = gym.workout.steps(gym.light)[1]
        compose.setContent {
            HeavyFitTheme {
                Box(Modifier.requiredSize(355.dp, 357.dp)) {
                    ExercisePlayer(gym.workout.stations[step.index], step, gym, false,
                        onClockChange = {}, onComplete = { fail("Review before moving") },
                        onMove = {}, onExit = {}, counter = counter)
                }
            }
        }
        compose.onNodeWithText("5 rép. estimées").assertIsDisplayed()
        compose.onNodeWithText("Pause").assertIsDisplayed()
        compose.onNodeWithText("Terminé").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(counter.reviewing) }
    }

    @Test fun reviewDoesNotCountLaterMotionAndResetStartsAfresh() {
        val counter = RepCounter(true, RepProfile(), null) {}
        feed(counter, 5)
        counter.reviewing = true
        counter.segment(false, 0, 0, 11_000)
        feed(counter, 8)
        assertEquals(5, counter.count)
        counter.reviewing = false
        counter.reset()
        assertNull(counter.count)
        feed(counter, 4)
        assertEquals(4, counter.count)
    }

    @Test fun disconnectedAtEndDoesNotTeachTheCounter() {
        val counter = RepCounter(true, RepProfile(), null) { fail("Training from an incomplete recording") }
        feed(counter, 5)
        counter.segment(false, 0, 0, 20_000)
        assertTrue(counter.interrupted)
        assertEquals(RepResult(8, 5), counter.confirm(8))
    }
}
