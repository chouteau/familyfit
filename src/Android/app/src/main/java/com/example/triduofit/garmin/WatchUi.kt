package com.example.triduofit.garmin

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun WatchButton(content: @Composable (String, () -> Unit) -> Unit = { label, open ->
    OutlinedButton(onClick = open, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(label) }
}) {
    val monitor = LocalWatch.current ?: return
    var open by rememberSaveable { mutableStateOf(false) }
    val label = "Montre Garmin" + when {
        monitor.selected == null -> ""
        monitor.latest?.bpm != null -> "  ·  ${monitor.latest?.bpm} bpm"
        monitor.latest?.wristMg != null -> "  ·  Mouvements reçus"
        else -> "  ·  En attente"
    }
    content(label) { open = true }
    if (open) WatchSetup(monitor) {
        if (monitor.searching != null) monitor.restart()
        open = false
    }
}

@Composable
private fun WatchSetup(monitor: WatchMonitor, dismiss: () -> Unit) {
    val context = LocalContext.current
    var denied by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        denied = !hasBluetoothPermissions(context)
        if (!denied) monitor.restart(WatchMode.BLUETOOTH)
    }
    val device = monitor.selected
    val searching = monitor.searching
    val scroll = rememberScrollState()
    LaunchedEffect(searching, device) { scroll.scrollTo(0) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Montre Garmin") },
        text = {
            Column(Modifier.verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (searching == null && device != null) {
                    Text(device.name, style = MaterialTheme.typography.titleMedium)
                    Text(if (device.mode == WatchMode.CONNECT_IQ) "Cardio et mouvements · Connect IQ" else "Cardio seul · Bluetooth")
                    LiveCardio()
                    if (device.mode == WatchMode.CONNECT_IQ && monitor.latest != null) {
                        Text(if (monitor.latest?.motion != null) "Capteurs prêts pour le comptage."
                            else "Mouvements détaillés absents. Pour compter les répétitions, ouvre HeavyFit Reps sur la montre.")
                    }
                }
                if (monitor.status.isNotEmpty()) Text(monitor.status, fontWeight = FontWeight.Bold)
                if (device != null && searching == null && monitor.latest == null) {
                    if (device.mode == WatchMode.CONNECT_IQ) {
                        Button(onClick = monitor::openWatchApp, modifier = Modifier.fillMaxWidth()) {
                            Text("Ouvrir sur la montre")
                        }
                    }
                    TextButton(onClick = { monitor.restart() }) { Text("Relancer la connexion") }
                }
                if (searching != null) {
                    monitor.devices.forEach { (id, name) ->
                        Button(onClick = { monitor.select(WatchDevice(searching, id, name)) },
                            modifier = Modifier.fillMaxWidth()) { Text("$name  ·  ${id.takeLast(5)}") }
                    }
                }
                Text("Cardio seul", style = MaterialTheme.typography.titleMedium)
                Text("Sur la fēnix, affiche le widget cardio. Maintiens MENU, ouvre les options de fréquence cardiaque, choisis la diffusion et appuie sur START.")
                if (Build.VERSION.SDK_INT < 31) Text("Android demande la localisation pour la recherche Bluetooth. HeavyFit ne relève pas ta position.")
                OutlinedButton(onClick = {
                    denied = false
                    if (hasBluetoothPermissions(context)) monitor.restart(WatchMode.BLUETOOTH)
                    else request.launch(heartRatePermissions())
                }, modifier = Modifier.fillMaxWidth()) { Text("Chercher en Bluetooth") }
                if (denied) Text("Autorisation refusée. Tu peux la rétablir dans les paramètres de HeavyFit.", color = MaterialTheme.colorScheme.error)
                Text("Cardio et mouvements", style = MaterialTheme.typography.titleMedium)
                Text("Associe la montre dans Garmin Connect puis ouvre HeavyFit Reps sur la montre. Arrête la diffusion cardio seule.")
                OutlinedButton(onClick = { monitor.restart(WatchMode.CONNECT_IQ) },
                    modifier = Modifier.fillMaxWidth()) { Text("Choisir dans Garmin Connect") }
                Text("Le mouvement indique l’accélération du poignet en milli-g (mg). Il peut rester faible si tu tiens une poignée fixe.")
                Text("La montre envoie les mouvements pendant que HeavyFit est au premier plan. Tes corrections personnalisent le compteur par exercice. Le téléphone conserve les bilans et les réglages appris, sans garder les mouvements bruts.")
                ForgetProfilesButton()
            }
        },
        dismissButton = {
            if (device != null) TextButton(onClick = { monitor.select(null); dismiss() }) { Text("Oublier") }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("Fermer") } }
    )
}

@Composable
internal fun LiveCardio() {
    val monitor = LocalWatch.current ?: return
    val selected = monitor.selected ?: return
    CardioLine(monitor.latest, selected.mode == WatchMode.CONNECT_IQ)
}

@Composable
internal fun CardioLine(reading: WatchReading?, withMotion: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text("♥ ${reading?.bpm ?: "—"} bpm", color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Black, fontSize = 20.sp, lineHeight = 24.sp,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
        if (reading == null) Text("En attente du signal", style = MaterialTheme.typography.labelMedium)
        else if (withMotion) Text("Poignet  ${reading.wristMg ?: "—"} mg",
            fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

private fun EffortStats.label(): String = buildList {
    averageBpm?.let { add("Moy. $it · Max. $peak bpm") }
    averageMg?.let { add("Poignet $it mg") }
}.joinToString("  ·  ")

@Composable
internal fun PerformanceReport(performance: Performance) {
    if (performance.exercises.isEmpty()) return
    var expanded by rememberSaveable(performance.lastAtMs) { mutableStateOf(false) }
    Column {
        val reps = performance.exercises.values.mapNotNull { it.reps?.actual }
        if (reps.isNotEmpty()) Text("${reps.sum()} répétitions validées", style = MaterialTheme.typography.titleMedium)
        val total = performance.total.label()
        if (total.isNotBlank()) Text(total, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        TextButton(onClick = { expanded = !expanded }) {
            Text(if (expanded) "Masquer les exercices" else "Détail par exercice")
        }
        if (expanded) performance.exercises.toSortedMap().forEach { (_, exercise) ->
            Text(exercise.name, fontWeight = FontWeight.SemiBold)
            exercise.reps?.let { result ->
                val origin = when (result.estimated) {
                    null -> "saisie manuelle"
                    result.actual -> "comptage confirmé"
                    else -> "estimation corrigée · ${result.estimated} détectées"
                }
                Text("${result.actual} répétitions · $origin", fontWeight = FontWeight.Medium)
            }
            val label = exercise.values.label()
            if (label.isNotBlank()) Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
        }
    }
}
