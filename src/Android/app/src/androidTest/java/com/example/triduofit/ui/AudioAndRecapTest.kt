package com.example.triduofit.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import androidx.core.view.WindowCompat
import com.example.triduofit.MainNavigation
import com.example.triduofit.data.SettingsRepository
import com.example.triduofit.theme.TriDuofitTheme
import com.example.triduofit.ui.settings.SettingsScreen
import com.example.triduofit.ui.workout.WorkoutSuccessScreen
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File

class AudioAndRecapTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var previous: Map<String, *>

    @Before fun savePreferences() {
        previous = context.getSharedPreferences("triduofit_settings", Context.MODE_PRIVATE).all.toMap()
        compose.runOnUiThread {
            WindowCompat.getInsetsController(compose.activity.window, compose.activity.window.decorView).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
        }
    }

    @After fun restorePreferences() {
        val editor = context.getSharedPreferences("triduofit_settings", Context.MODE_PRIVATE).edit().clear()
        previous.forEach { (key, value) ->
            when (value) {
                is String -> editor.putString(key, value)
                is Int -> editor.putInt(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
            }
        }
        editor.commit()
    }

    @Test fun partialRecap_hasAlignedStatsAndSeparatedAction() {
        var continued = false
        compose.setContent { TriDuofitTheme { WorkoutSuccessScreen(false) { continued = true } } }
        assertStatsAlign()
        val summary = compose.onNodeWithTag("family_summary").fetchSemanticsNode().boundsInRoot
        val button = compose.onNodeWithTag("continue_button").fetchSemanticsNode().boundsInRoot
        assertTrue("Action must have its own space", button.top - summary.bottom >= 20 * context.resources.displayMetrics.density)
        compose.onNodeWithText("Effort conservé").assertIsDisplayed()
        screenshot("phone-recap-partial")
        compose.onNodeWithText("Continuer").performClick()
        compose.runOnIdle { assertTrue(continued) }
    }

    @Test fun completedRecap_preservesReward() {
        compose.setContent { TriDuofitTheme { WorkoutSuccessScreen(true) {} } }
        assertStatsAlign()
        compose.onNodeWithText("+60 XP").assertIsDisplayed()
        compose.onNodeWithText("Séance terminée !").assertIsDisplayed()
        screenshot("phone-recap-completed")
    }

    @Test fun smallScreenAndLargeFont_keepActionReachableAndSummaryScrollable() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.3f)) {
                TriDuofitTheme { Box(Modifier.requiredSize(320.dp, 568.dp)) { WorkoutSuccessScreen(false) {} } }
            }
        }
        compose.onNodeWithText("Continuer").assertIsDisplayed()
        compose.onNodeWithTag("family_summary").performScrollTo().assertIsDisplayed()
        assertStatsAlign()
        screenshot("phone-recap-large-font")
    }

    @Test fun audioSettings_localVoiceMusicAndCadence() {
        val settings = SettingsRepository(context)
        settings.setTechnoEnabled(true)
        compose.setContent { TriDuofitTheme { SettingsScreen {} } }
        compose.onNodeWithText("Écouter la voix").assertIsDisplayed()
        screenshot("phone-settings-voice")
        compose.onNodeWithText("Musique").performClick()
        compose.onNodeWithText("145 BPM").performClick()
        assertEquals(145, settings.getTechnoBpm())
        screenshot("phone-settings-music")
        compose.onNodeWithText("Écouter la musique").performClick()
        compose.onNodeWithText("Arrêter l’aperçu").assertIsDisplayed()
        compose.onNodeWithText("Voix").performClick()
        compose.onNodeWithText("Musique").performClick()
        compose.onNodeWithText("Écouter la musique").assertIsDisplayed()
        compose.onNodeWithText("Musique pendant la séance").performClick()
        assertFalse(settings.isTechnoEnabled())
        compose.onNodeWithText("Écouter la musique").assertIsNotEnabled()
        compose.onNodeWithText("Musique pendant la séance").performClick()
        compose.onNodeWithText("Voix").performClick()
        compose.onNodeWithText("Écouter la voix").assertExists()
        compose.onNodeWithText("Musique").performClick()
        compose.onNodeWithText("145 BPM").assertIsSelected()
    }

    @Test fun familyHome_opensSettingsDirectlyAndReturns() {
        compose.setContent { TriDuofitTheme { MainNavigation() } }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Voix et musique").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Voix et musique").performClick()
        compose.onNodeWithText("La voix de ton coach").assertIsDisplayed()
        compose.onNodeWithText("Retour").performClick()
        compose.onNodeWithText("FamilyFit").assertIsDisplayed()
        screenshot("phone-family-home")
    }

    private fun assertStatsAlign() {
        val streak = compose.onNodeWithTag("streak_stat").fetchSemanticsNode().boundsInRoot
        val xp = compose.onNodeWithTag("xp_stat").fetchSemanticsNode().boundsInRoot
        assertEquals(streak.top, xp.top, 1f)
        assertEquals(streak.bottom, xp.bottom, 1f)
        assertEquals(streak.width, xp.width, 1f)
    }

    private fun screenshot(name: String) {
        compose.waitForIdle()
        // Synchronize with the rendered frame, not just the semantics tree.
        compose.onRoot().captureToImage()
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        Thread.sleep(200)
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val bitmap = automation.takeScreenshot()
        val output = File(context.getExternalFilesDir(null), "ui-review/$name.png")
        output.parentFile!!.mkdirs()
        output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
