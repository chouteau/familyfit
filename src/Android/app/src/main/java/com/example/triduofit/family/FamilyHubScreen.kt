package com.example.triduofit.family

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun FamilyHubScreen(
    repository: FamilyRepository,
    onGym: () -> Unit,
    onLocalCoach: () -> Unit,
    onOpenSettings: () -> Unit,
    onResume: (String) -> Unit
) {
    var library by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    if (library) {
        com.example.triduofit.gym.ExerciseLibrary { library = false }
        return
    }
    var recent by remember { mutableStateOf(emptyList<WorkoutRecord>()) }
    var active by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }
    LaunchedEffect(repository) {
        try {
            recent = repository.recent()
            active = repository.activeSession()?.id
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { error = true }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("FamilyFit", style = MaterialTheme.typography.headlineLarge)
        val wide = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        Button(onClick = onGym, modifier = wide) { Text("Ma séance Basic-Fit") }
        OutlinedButton(onClick = { library = true }, modifier = wide) { Text("Bibliothèque des exercices") }
        active?.let { id ->
            OutlinedButton(onClick = { onResume(id) }, modifier = wide) { Text("Reprendre mon entraînement") }
        }
        OutlinedButton(onClick = onLocalCoach, modifier = wide) { Text("Coach à la maison") }
        OutlinedButton(onClick = onOpenSettings, modifier = wide) { Text("Voix et musique") }
        if (error) Text("Impossible de lire les séances enregistrées.", color = MaterialTheme.colorScheme.error)
        if (recent.isNotEmpty()) {
            Text("Mes dernières séances", style = MaterialTheme.typography.titleLarge)
            recent.forEach { Text(it.title) }
        }
    }
}
