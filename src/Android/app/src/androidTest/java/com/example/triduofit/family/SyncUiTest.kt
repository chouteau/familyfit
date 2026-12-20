package com.example.triduofit.family

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.triduofit.theme.HeavyFitTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SyncUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun siteIsSavedIndependentlyAndReopenedBeforePairing() {
        val context = compose.activity.applicationContext
        val prefs = context.getSharedPreferences("heavyfit.sync", android.content.Context.MODE_PRIVATE)
        val oldSite = prefs.getString("server", null)
        org.junit.Assume.assumeTrue(prefs.all.keys.all { it == "server" })
        try {
            prefs.edit().remove("server").apply()
            compose.setContent { HeavyFitTheme { SyncButton("") } }
            compose.onNodeWithText("Synchronisation").performClick()
            compose.onNodeWithText("Adresse du site").performTextInput("http://example.org")
            compose.onNodeWithText("Enregistrer le site").assertIsNotEnabled()
            compose.onNodeWithText("Adresse du site").performTextReplacement("https://EXAMPLE.org/")
            compose.onNodeWithText("Enregistrer le site").performScrollTo().performClick()
            compose.onNodeWithText("Fermer").performClick()
            assertEquals("https://example.org", WorkoutSync(context).server)
            assertNull(WorkoutSync(context).activeScope)
            compose.onNodeWithText("Synchronisation").performClick()
            compose.onNodeWithText("https://example.org").assertIsDisplayed()
            compose.onNodeWithText("Modifier le site").performClick()
            compose.onNodeWithText("Adresse du site").performTextReplacement("https://other.example.org")
            compose.onNodeWithText("Annuler").performScrollTo().performClick()
            assertEquals("https://example.org", WorkoutSync(context).server)
        } finally {
            prefs.edit().putString("server", oldSite).apply()
        }
    }

    @Test fun changingSiteRequiresConfirmationAndClearsOnlyAssociation() {
        val context = compose.activity.applicationContext
        val prefs = context.getSharedPreferences("heavyfit.sync", android.content.Context.MODE_PRIVATE)
        val oldSite = prefs.getString("server", null)
        org.junit.Assume.assumeTrue(prefs.all.keys.all { it == "server" })
        try {
            prefs.edit().putString("server", "https://example.org").putString("member", "1")
                .putString("nickname", "Alex").putBoolean("enabled", true).apply()
            val sync = WorkoutSync(context)
            sync.configure("https://EXAMPLE.org/")
            assertEquals("https://example.org|1", sync.activeScope)
            assertTrue(runCatching { sync.configure("https://other.example.org") }.isFailure)
            assertEquals("https://example.org|1", sync.activeScope)
            sync.configure("https://other.example.org", confirmUnlink = true)
            assertNull(sync.activeScope)
            assertNull(sync.nickname)
            assertEquals("https://other.example.org", sync.server)
            sync.unlink()
            assertEquals("https://other.example.org", sync.server)
        } finally {
            prefs.edit().clear().putString("server", oldSite).apply()
        }
    }

    @Test fun nameIsSavedWithoutEnablingSynchronization() {
        val context = compose.activity.applicationContext
        val profile = context.getSharedPreferences("heavyfit.profile", android.content.Context.MODE_PRIVATE)
        val oldName = profile.getString("nickname", null)
        val repository = FamilyRepository(context)
        val sync = WorkoutSync(context)
        val before = sync.activeScope
        try {
            profile.edit().remove("nickname").apply()
            compose.setContent {
                HeavyFitTheme {
                    FamilyHubScreen(repository, {}, {}, {}, {})
                }
            }
            compose.onNodeWithText("Valider").assertIsNotEnabled()
            compose.onNodeWithText("Nom ou pseudo").performTextInput("  Alex  ")
            compose.onNodeWithText("Valider").performClick()
            compose.onNodeWithText("Bonjour Alex").assertIsDisplayed()
            assertEquals("Alex", profile.getString("nickname", null))
            compose.onNodeWithText("Modifier").performClick()
            compose.onNodeWithText("Nom ou pseudo").performTextReplacement("Cam")
            compose.onNodeWithText("Valider").performClick()
            compose.onNodeWithText("Bonjour Cam").assertIsDisplayed()
            compose.onNodeWithText("Synchronisation").performScrollTo().performClick()
            if (sync.server.isBlank()) compose.onNodeWithText("Enregistrer le site").assertIsNotEnabled()
            else if (sync.nickname == null) compose.onNodeWithText("Vérifier le profil").assertIsNotEnabled()
            compose.onNodeWithText("Fermer").performClick()
            assertEquals(before, sync.activeScope)
        } finally {
            profile.edit().putString("nickname", oldName).apply()
        }
    }
}
