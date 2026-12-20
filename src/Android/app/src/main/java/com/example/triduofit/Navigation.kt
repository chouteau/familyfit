package com.example.triduofit

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.triduofit.data.WorkoutProgramRepository
import com.example.triduofit.family.FamilyHubScreen
import com.example.triduofit.family.FamilyRepository
import com.example.triduofit.ui.home.HomeScreen
import com.example.triduofit.ui.settings.SettingsScreen
import com.example.triduofit.ui.workout.WorkoutScreen
import com.example.triduofit.ui.workout.WorkoutSuccessScreen

@Composable
fun MainNavigation() {
    com.example.triduofit.garmin.WatchProvider { FamilyNavigation() }
}

@Composable
private fun FamilyNavigation() {
    val context = LocalContext.current
    val backStack = rememberNavBackStack(FamilyNavKey)
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val cover = (configuration.screenHeightDp < 500 && configuration.screenWidthDp < 500) ||
        (android.os.Build.MODEL.startsWith("SM-F766") && androidx.compose.ui.platform.LocalView.current.display?.displayId == 1)
    val workoutRepo = remember { WorkoutProgramRepository() }
    val repository = remember { FamilyRepository(context.applicationContext) }
    var checked by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(cover) {
        if (backStack.lastOrNull() == FamilyNavKey) {
            val resume = cover || (!checked && try {
                repository.hasGymStep()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            })
            if (resume && backStack.lastOrNull() == FamilyNavKey) backStack.add(GymNavKey)
        }
        checked = true
    }
    val view = LocalView.current
    val darkBackground = backStack.lastOrNull() == FamilyNavKey || backStack.lastOrNull() == GymNavKey
    DisposableEffect(view, darkBackground) {
        val bars = (view.context as? android.app.Activity)?.window?.let { WindowCompat.getInsetsController(it, view) }
        val light = bars?.isAppearanceLightStatusBars
        val navigation = bars?.isAppearanceLightNavigationBars
        bars?.isAppearanceLightStatusBars = !darkBackground
        bars?.isAppearanceLightNavigationBars = !darkBackground
        onDispose {
            if (light != null) bars.isAppearanceLightStatusBars = light
            if (navigation != null) bars.isAppearanceLightNavigationBars = navigation
        }
    }
    if (!checked) return
    NavDisplay(backStack = backStack, onBack = { if (backStack.size > 1) backStack.removeLastOrNull() }, entryProvider = entryProvider {
        entry<FamilyNavKey> {
            FamilyHubScreen(repository, onGym = { backStack.add(GymNavKey) },
                onLocalCoach = { backStack.add(HomeNavKey) },
                onOpenSettings = { backStack.add(SettingsNavKey) },
                onResume = { backStack.add(WorkoutNavKey(it)) })
        }
        entry<GymNavKey> { com.example.triduofit.gym.GymScreen(repository) { backStack.removeLastOrNull() } }
        entry<HomeNavKey> { HomeScreen(onStartWorkout = { session -> backStack.add(WorkoutNavKey(session.id)) }, onOpenSettings = { backStack.add(SettingsNavKey) }) }
        entry<WorkoutNavKey> { key ->
            var active by remember { mutableStateOf<com.example.triduofit.model.WorkoutSession?>(null) }
            var loaded by remember { mutableStateOf(false) }
            LaunchedEffect(key.sessionId) {
                active = repository.activeSession()?.takeIf { it.id == key.sessionId }
                loaded = true
            }
            val session = active ?: workoutRepo.getWeeklySplitSessions().firstOrNull { it.id == key.sessionId }
                ?: workoutRepo.getDedicatedPosterSession().takeIf { it.id == key.sessionId }
            if (!loaded) CircularProgressIndicator()
            else if (session != null) WorkoutScreen(session, onBack = { backStack.removeLastOrNull() }, onWorkoutCompleted = { complete -> backStack.removeLastOrNull(); backStack.add(SuccessNavKey(complete)) })
            else LaunchedEffect(key.sessionId) { backStack.clear(); backStack.add(FamilyNavKey) }
        }
        entry<SuccessNavKey> { key ->
            WorkoutSuccessScreen(completed = key.completed, onContinue = { backStack.clear(); backStack.add(FamilyNavKey) })
        }
        entry<SettingsNavKey> { SettingsScreen(onBack = { backStack.removeLastOrNull() }) }
    })
}
