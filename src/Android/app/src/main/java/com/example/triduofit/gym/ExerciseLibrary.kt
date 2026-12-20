package com.example.triduofit.gym

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun ExerciseLibrary(onExit: () -> Unit) {
    val context = LocalContext.current
    val clips by produceState<Map<String, List<android.net.Uri>>?>(null, context) {
        value = withContext(Dispatchers.IO) {
            exerciseCatalog.associate { item ->
                item.id to item.clipIds.mapNotNull { context.exerciseClip(it) }
            }.filterValues { it.isNotEmpty() }
        }
    }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var group by rememberSaveable { mutableStateOf("Tous") }
    val item = exerciseCatalog.find { it.id == selected }
    val list = key(group) { rememberLazyListState() }
    fun back() { if (item != null) selected = null else onExit() }
    BackHandler { back() }
    MaterialTheme(colorScheme = darkColorScheme(primary = Ember, onPrimary = Ink, surface = Ink)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(horizontal = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = ::back) { Text(if (item == null) "‹ Accueil" else "‹ Liste") }
                    Text(item?.name ?: "Exercices", style = MaterialTheme.typography.titleMedium)
                }
                val videos = clips
                if (item != null) com.example.triduofit.garmin.LiveCardio()
                if (videos == null) CircularProgressIndicator()
                else if (item == null) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (label in listOf("Tous", "Vidéos") + exerciseCatalog.map { it.group }.distinct()) {
                            FilterChip(group == label, { group = label }, { Text(label) })
                        }
                    }
                    val entries = exerciseCatalog.filter { group == "Tous" || group == it.group || (group == "Vidéos" && it.id in videos) }
                    LazyColumn(state = list) {
                        items(entries, key = { it.id }) { entry ->
                            ListItem(headlineContent = { Text(entry.name) },
                                supportingContent = { Text(entry.group) },
                                trailingContent = { Text(when {
                                    entry.id in videos -> if (videos.getValue(entry.id).size > 1)
                                        "▶ " + videos.getValue(entry.id).size + " vidéos" else "▶ Vidéo"
                                    entry.machine != null -> "Animation"
                                    else -> "Fiche"
                                }, color = Ember) },
                                modifier = Modifier.clickable { selected = entry.id })
                        }
                    }
                } else {
                    val variants = videos[item.id].orEmpty()
                    var angle by rememberSaveable(item.id) { mutableIntStateOf(0) }
                    val video = variants.getOrNull(angle)
                    var playing by remember { mutableStateOf(true) }
                    var elapsed by remember { mutableLongStateOf(0L) }
                    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { playing = false }
                    val machine = item.machine
                    LaunchedEffect(playing) {
                        if (playing && video == null && machine != null) {
                            val start = android.os.SystemClock.elapsedRealtime() - elapsed
                            while (true) {
                                elapsed = android.os.SystemClock.elapsedRealtime() - start
                                kotlinx.coroutines.delay(33)
                            }
                        }
                    }
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val size = minOf(maxWidth, (maxHeight - 68.dp).coerceIn(138.dp, 320.dp))
                        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val frame = Modifier.size(size).clip(RoundedCornerShape(18.dp))
                            if (video != null) key(video) {
                                ExerciseVideo(video, item.name, playing, 0L, frame) {
                                    Text("Lecture indisponible")
                                }
                            } else if (machine != null) Movement(machine, elapsed, frame)
                            if (video != null || machine != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Button(onClick = { playing = !playing }) { Text(if (playing) "Pause" else "Reprendre") }
                                    if (variants.size > 1) OutlinedButton(onClick = {
                                        angle = (angle + 1) % variants.size
                                        playing = true
                                    }) { Text("Vidéo ${angle + 1}/${variants.size}  ›") }
                                }
                            }
                            Text(item.gear, color = Ember)
                            machine?.let { Text(it.setup) }
                            Text(machine?.example ?: item.instruction)
                            if (video != null) Text(
                                "Vidéo générée par IA. Pour les réglages, suis le schéma de ton appareil.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}
