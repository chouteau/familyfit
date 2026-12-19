package com.example.triduofit.gym

import com.example.triduofit.family.FamilyRepository
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun GymScreen(repository: FamilyRepository, onExit: () -> Unit) {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? android.app.Activity)?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        val light = bars?.isAppearanceLightStatusBars
        val navigation = bars?.isAppearanceLightNavigationBars
        bars?.isAppearanceLightStatusBars = false
        bars?.isAppearanceLightNavigationBars = false
        onDispose {
            if (light != null) bars.isAppearanceLightStatusBars = light
            if (navigation != null) bars.isAppearanceLightNavigationBars = navigation
        }
    }
    MaterialTheme(colorScheme = darkColorScheme(primary = Ember, onPrimary = Ink, secondaryContainer = Ember, onSecondaryContainer = Ink, background = Ink, surface = Ink)) {
        Surface(color = Ink, contentColor = androidx.compose.ui.graphics.Color.White) {
            GymContent(repository, onExit)
        }
    }
}

@Composable
private fun GymContent(repository: FamilyRepository, onExit: () -> Unit) {
    var current by remember { mutableStateOf<GymProgress?>(null) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(attempt) {
        try { current = repository.loadGym() }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { failed = true }
    }
    if (failed) {
        AlertDialog(onDismissRequest = { failed = false; if (current == null) onExit() },
            title = { Text("Stockage indisponible") },
            text = { Text("Vérifie l’espace libre sur ton téléphone puis réessaie.") },
            confirmButton = { TextButton(onClick = { failed = false; attempt++ }) { Text("Recharger") } })
    }
    val progress = current
    if (progress == null) { CircularProgressIndicator(); return }
    fun save(value: GymProgress, finished: String? = null) {
        if (saving) return
        saving = true
        scope.launch {
            try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                    repository.saveGym(value, finished)
                }
                current = value
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { failed = true }
            finally { saving = false }
        }
    }
    val activity = LocalView.current.context as? android.app.Activity
    val steps = progress.workout.steps(progress.light)
    fun leavePlayer(action: () -> Unit) {
        if (saving) return
        val lock = activity?.getSystemService(android.app.KeyguardManager::class.java)
        if (activity != null && lock != null && (lock.isKeyguardLocked || lock.isDeviceLocked)) {
            // Let Android authenticate before showing the hub, programme or history.
            lock.requestDismissKeyguard(activity, object : android.app.KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    if (!activity.isDestroyed && !activity.isFinishing && !lock.isDeviceLocked) action()
                }
            })
        } else action()
    }
    fun changeStep(next: GymProgress) {
        if (next.position in steps.indices) save(next) else leavePlayer { save(next) }
    }
    fun move(to: Int) = changeStep(progress.moveTo(to))
    BackHandler { leavePlayer(onExit) }
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        val compact = maxHeight < 500.dp
        val wide = Modifier.fillMaxWidth()
        val colors = MaterialTheme.colorScheme
        val type = MaterialTheme.typography
        val session = progress.workout
        val position = progress.position
        val label = "Séance " + (progress.session + 1)
        val step = steps.getOrNull(position)
        if (step != null) {
            FollowCoverDisplay()
            key(progress.session, position) {
                val station = session.stations[step.index]
                if (progress.recoveryUntilMs > 0L) {
                    RecoveryScreen(station, step, progress, saving,
                        onExtend = { save(progress.extendRecovery(System.currentTimeMillis())) },
                        onReady = { move(position) })
                } else {
                    ExercisePlayer(station, step, progress, saving,
                        onClockChange = { save(it) },
                        onComplete = { changeStep(progress.completeStep(System.currentTimeMillis())) },
                        onMove = ::move, onExit = { leavePlayer(onExit) })
                }
            }
            return@BoxWithConstraints
        }
        val scroll = key(progress.session, position) { rememberScrollState() }
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(if (compact) 12.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 12.dp)) {
            if (!progress.inProgress) {
                Text("Basic-Fit · " + label, color = colors.primary, style = type.titleMedium)
                Text(session.title, style = type.headlineSmall)
                Text("Échauffement · 10 min", color = Ember, fontWeight = FontWeight.Bold)
                Text(session.stations.first().machine.name + " · 3 min très faciles, 4 min en progression, 3 min modérées.")
                Text("Travail · Haut puis bas du corps", color = Ember, fontWeight = FontWeight.Bold)
                if (session.stations.any { it.sets > 1 }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FilterChip(selected = progress.light, onClick = { save(progress.copy(light = true)) },
                            label = { Text("1 tour") })
                        FilterChip(selected = !progress.light, onClick = { save(progress.copy(light = false)) },
                            label = { Text("2 tours") })
                    }
                }
                Button(onClick = { move(0) }, modifier = wide) { Text("Démarrer l’échauffement") }
                Text("Après chaque série, récupère 1 min 30 et découvre le prochain mouvement. Tu peux ajuster la pause." +
                    if (progress.light) "" else " Reprends les six appareils au deuxième tour.")
                session.stations.drop(1).forEach { station ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Equipment(station.machine, Modifier.size(66.dp).clip(RoundedCornerShape(12.dp)), false)
                        Column(Modifier.weight(1f)) {
                            Text(station.machine.name, style = type.titleMedium)
                            Text(station.phase.label + " · " + station.target, style = type.bodyMedium, color = Ember)
                            station.alternative?.let { Text("Autre option · " + it.name, style = type.bodySmall) }
                        }
                    }
                }
                Text("Garde quelques répétitions en réserve. Après un effort intense, laisse-toi récupérer avant de reprendre.")
                Text("En cardio, reste capable de parler. Arrête en cas de douleur ou de malaise.")
                TextButton(onClick = onExit) { Text("Accueil") }
            } else {
                Text("Fin de séance", style = type.headlineSmall)
                Text("À suivre · " + gymSessions[progress.nextIndex].title)
                Button(onClick = { save(progress.finish(), session.title) }, modifier = wide) { Text("Terminer") }
                TextButton(onClick = { move(steps.lastIndex) }) { Text("Retour au dernier exercice") }
            }
        }
    }
}
