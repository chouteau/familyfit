package com.example.triduofit.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.triduofit.audio.AudioCoachService
import com.example.triduofit.audio.TechnoBeatsPlayer
import com.example.triduofit.data.SettingsRepository
import com.example.triduofit.notification.NotificationScheduler
import com.example.triduofit.family.SiteSettings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = remember(context) { SettingsRepository(context) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var musicEnabled by remember { mutableStateOf(settings.isTechnoEnabled()) }
    var bpm by remember { mutableIntStateOf(settings.getTechnoBpm()) }
    var previewingMusic by remember { mutableStateOf(false) }
    var reminderEnabled by remember { mutableStateOf(settings.isDailyReminderEnabled()) }
    val music = remember { TechnoBeatsPlayer() }
    val coach = remember { AudioCoachService(context) { music.setDucking(it) } }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    // No sound survives a tab change, navigation away, or the app going into the background.
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                coach.stop(); music.stop(); previewingMusic = false
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); coach.release(); music.stop() }
    }
    LaunchedEffect(tab) { coach.stop(); music.stop(); previewingMusic = false }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Réglages", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Retour") } }
            )
        }
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets).imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            @Suppress("DEPRECATION")
            TabRow(selectedTabIndex = tab, modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                listOf("Voix", "Musique", "Rappels", "Site").forEachIndexed { index, label ->
                    Tab(selected = tab == index, onClick = { tab = index }, text = { Text(label) })
                }
            }
            key(tab) {
                LazyColumn(
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
                    contentPadding = PaddingValues(24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    when (tab) {
                        0 -> {
                            item { SettingsHeading("La voix de ton coach", "Le coach utilise une voix française installée sur ce téléphone.") }
                            item {
                                Button(onClick = { coach.speak("Respire et garde ton rythme.") },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text("Écouter la voix")
                                }
                            }
                        }
                        1 -> {
                            item { SettingsHeading("Ton rythme, ton ambiance", "Une boucle techno générée sur le téléphone, disponible même sans réseau.") }
                            item {
                                SettingSwitch("Musique pendant la séance", "Le volume baisse quand le coach parle.", musicEnabled) {
                                    musicEnabled = it; settings.setTechnoEnabled(it)
                                    if (!it) { music.stop(); previewingMusic = false }
                                }
                            }
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Cadence", style = MaterialTheme.typography.titleMedium)
                                    Text("$bpm battements par minute", style = MaterialTheme.typography.bodyLarge)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        listOf(130, 135, 140, 145).forEach { value ->
                                            FilterChip(
                                                selected = bpm == value, enabled = musicEnabled,
                                                onClick = { bpm = value; settings.setTechnoBpm(value); music.bpm = value },
                                                label = { Text("$value BPM") }, modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (previewingMusic) music.stop() else { music.bpm = bpm; music.start() }
                                            previewingMusic = !previewingMusic
                                        }, enabled = musicEnabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) { Text(if (previewingMusic) "Arrêter l’aperçu" else "Écouter la musique") }
                                    Text("Tes choix sont enregistrés automatiquement et appliqués à la prochaine séance.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        3 -> item { SiteSettings() }
                        else -> {
                            item { SettingsHeading("Garder le rendez-vous", "Un rappel quotidien pour retrouver ton coach.") }
                            item {
                                SettingSwitch("Rappel quotidien", "À %02d:%02d sur ce téléphone.".format(settings.getReminderHour(), settings.getReminderMinute()), reminderEnabled) {
                                    reminderEnabled = it; settings.setDailyReminderEnabled(it)
                                    NotificationScheduler.scheduleDailyReminder(context)
                                }
                            }
                            item {
                                OutlinedButton(onClick = { NotificationScheduler.sendNotification(context, isTest = true) }, enabled = reminderEnabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text("Tester la notification")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHeading(title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingSwitch(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
