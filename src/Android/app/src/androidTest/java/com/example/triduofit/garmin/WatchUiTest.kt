package com.example.triduofit.garmin

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.example.triduofit.theme.HeavyFitTheme
import com.example.triduofit.gym.ExercisePlayer
import com.example.triduofit.gym.GymProgress
import com.example.triduofit.gym.steps
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class WatchUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun automaticTimerStopPreservesMeasurementsReceivedDuringExercise() {
        val result = mutableStateOf<GymProgress?>(null)
        compose.setContent {
            val start = remember { System.currentTimeMillis() }
            val state = remember { mutableStateOf(GymProgress(position = 1).startEffort(start, 3000L)) }
            val gym = state.value
            val step = gym.workout.steps(gym.light)[1]
            ExercisePlayer(gym.workout.stations[step.index].copy(seconds = 3), step, gym, false,
                onClockChange = { result.value = it }, onComplete = {}, onMove = {}, onExit = {})
            LaunchedEffect(Unit) {
                delay(200)
                state.value = state.value.measure(WatchReading(start + 300, 137, 42))
            }
        }
        compose.waitUntil(15_000) { result.value != null }
        assertEquals(137, result.value!!.performance.total.averageBpm)
        assertEquals(3000L, result.value!!.elapsedMs)
    }

    @Test fun connectionOffersBothModesAndClosesWithoutPairing() {
        compose.setContent { HeavyFitTheme { WatchProvider { WatchButton() } } }
        compose.onNodeWithText("Montre Garmin").performClick()
        compose.onNodeWithText("Chercher en Bluetooth").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Choisir dans Garmin Connect").performScrollTo().performClick()
        if (compose.activity.packageManager.getLaunchIntentForPackage("com.garmin.android.apps.connectmobile") == null) {
            compose.waitUntil(5000) {
                compose.onAllNodesWithText("Installe Garmin Connect sur ce téléphone.").fetchSemanticsNodes().isNotEmpty()
            }
        }
        compose.onNodeWithText("Fermer").performClick()
        compose.onNodeWithText("Montre Garmin").assertIsDisplayed()
    }

    @Test fun smallScreenShowsLiveSignalAndPerExerciseRecapThenClearsLostSignal() {
        val reading = mutableStateOf<WatchReading?>(WatchReading(1000L, 126, 54))
        val stats = Performance().add(0, "Rameur", reading.value!!, 0)
        compose.setContent {
            HeavyFitTheme {
                Column(Modifier.requiredWidth(320.dp)) {
                    CardioLine(reading.value, withMotion = true)
                    PerformanceReport(stats)
                }
            }
        }
        compose.onNodeWithText("♥ 126 bpm").assertIsDisplayed()
        compose.onNodeWithText("Poignet  54 mg").assertIsDisplayed()
        compose.onNodeWithText("Détail par exercice").performClick()
        compose.onNodeWithText("Rameur").assertIsDisplayed()
        compose.runOnIdle { reading.value = null }
        compose.onNodeWithText("En attente du signal").assertIsDisplayed()
        compose.onNodeWithText("♥ 126 bpm").assertDoesNotExist()
    }
}
