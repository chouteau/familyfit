package com.example.triduofit.gym

import com.example.triduofit.garmin.LiveCardio
import com.example.triduofit.garmin.LocalWatch
import com.example.triduofit.garmin.RepCounter
import com.example.triduofit.garmin.RepLine

import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.graphics.ImageDecoder
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.triduofit.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

internal val Ember = Color(0xFFFF832E)
internal val Ink = Color(0xFF101215)
private val panel = Color(0xFF22262C)
private val muted = Color(0xFFC1C7CE)

internal fun clockText(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0) + 999) / 1000
    return String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)
}

internal data class EffortClock(val elapsed: Long, val start: Long? = null) {
    fun read(now: Long, limit: Long) =
        (elapsed + (start?.let { (now - it).coerceAtLeast(0) } ?: 0L)).coerceIn(0L, limit)
}

@Composable
internal fun Equipment(machine: Machine, modifier: Modifier, clubPhoto: Boolean, square: Boolean = false) {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(null, machine, clubPhoto) {
        value = withContext(Dispatchers.IO) {
            val name = when (machine.id) {
                "dip" -> "chin"
                "pec" -> "rear"
                else -> machine.id
            }
            val photo = File(context.filesDir, "gym/$name.jpg")
            val local = if (clubPhoto && photo.isFile && Build.VERSION.SDK_INT >= 28) runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(photo)) { decoder, info, _ ->
                    decoder.setTargetSampleSize((info.size.width / 640).coerceAtLeast(1))
                }
            }.getOrNull() else null
            val poster = when (name) {
                "extension" -> R.drawable.poster_extension
                "abduct" -> R.drawable.poster_abduct
                "adduct" -> R.drawable.poster_adduct
                "lying_curl" -> R.drawable.poster_lying_curl
                "calf_stand" -> R.drawable.poster_calf_stand
                else -> null
            }
            (local ?: poster?.let { android.graphics.BitmapFactory.decodeResource(context.resources, it) } ?: run {
                context.resources.openRawResource(R.drawable.gym_machines).use { stream ->
                    @Suppress("DEPRECATION")
                    val sheet = BitmapRegionDecoder.newInstance(stream, false)!!
                    try {
                        val w = sheet.width / 4
                        val h = sheet.height / 4
                        val x = machine.tile % 4 * w
                        val y = machine.tile / 4 * h
                        sheet.decodeRegion(Rect(x + 3, y + 3, x + w - 3, y + h - 3), null)
                    } finally { sheet.recycle() }
                }
            }).asImageBitmap()
        }
    }
    Box(modifier.background(Ink), contentAlignment = Alignment.Center) {
        image?.let {
            Image(it, machine.name, Modifier.fillMaxSize(),
                contentScale = if (clubPhoto && (machine.id !in listOf("bike","ell","rower") || !square)) ContentScale.Fit else ContentScale.Crop)
        }
    }
}

@Composable
private fun Dial(remaining: Long, total: Long, running: Boolean, modifier: Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val fraction = remaining.toFloat() / total
        Canvas(Modifier.fillMaxSize().padding(5.dp)) {
            val thickness = 6.dp.toPx()
            val stroke = Stroke(thickness, cap = StrokeCap.Round)
            drawCircle(Color(0xff333940),style = stroke)
            drawArc(Ember, -90f, fraction * 360f, false, style = stroke)
            val a = Math.toRadians(360.0 * fraction - 90)
            drawCircle(Ember, thickness * .74f, center + Offset(kotlin.math.cos(a).toFloat(),
                kotlin.math.sin(a).toFloat()) * (size.minDimension / 2))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(when {
                remaining == 0L -> "BRAVO !"
                running -> "EN COURS"
                remaining < total -> "EN PAUSE"
                else -> "OBJECTIF"
            }, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 1.sp,
                color = Ember, fontWeight = FontWeight.Bold)
            val size = (this@BoxWithConstraints.maxWidth.value * .263f / androidx.compose.ui.platform.LocalDensity.current.fontScale).sp
            Text(clockText(remaining), fontSize = size, lineHeight = size * 1.14f,
                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                letterSpacing = (-1).sp, fontWeight = FontWeight.Black, color = Color.White)
        }
    }
}

@Composable
internal fun MovementDemo(machine: Machine, running: Boolean, elapsed: Long, modifier: Modifier) {
    val context = LocalContext.current
    val clip = remember(machine.id) { context.exerciseClip(machine.id) }
    val frame = modifier.background(panel)
    val fallback: @Composable () -> Unit = {
        if (machine.tile < 0) Equipment(machine, frame, false) else Movement(machine, elapsed, frame)
    }
    if (clip == null) fallback()
    else ExerciseVideo(clip, machine.name, running, elapsed, frame, fallback)
}

@Composable
internal fun ExercisePlayer(
    station: Station, step: Step, progress: GymProgress, saving: Boolean,
    onClockChange: (GymProgress) -> Unit, onComplete: () -> Unit, onMove: (Int) -> Unit, onExit: () -> Unit,
    counter: RepCounter? = null
) {
    val machine = station.machine
    val total = station.seconds * 1000L
    val owner = LocalLifecycleOwner.current
    val clock = remember(progress.elapsedMs, progress.effortStartedAtMs, total) {
        progress.clockAt(System.currentTimeMillis(), SystemClock.elapsedRealtime(), total)
    }
    var now by remember(clock) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var visible by remember { mutableStateOf(false) }
    var details by rememberSaveable { mutableStateOf(false) }
    val warming = station.phase == Phase.WARMUP
    val elapsed = clock.read(now, total)
    val running = clock.start != null && elapsed < total
    val updateClock by rememberUpdatedState(onClockChange)
    val latestProgress by rememberUpdatedState(progress)
    fun pause() {
        if (running && !saving) {
            onClockChange(progress.pauseEffort(clock.read(SystemClock.elapsedRealtime(), total)))
        }
    }
    fun start() {
        if (elapsed == total) counter?.reset()
        onClockChange(progress.startEffort(System.currentTimeMillis(), total))
    }
    if (counter != null) {
        com.example.triduofit.garmin.WristCoach(counter, running, !running && elapsed > 0,
            machine.name, effortUntil = progress.effortStartedAtMs + total - progress.elapsedMs,
            enabled = visible && !details && !saving && elapsed < total) {
            if (!saving && !counter.reviewing && !details) {
                if (running) pause() else start()
            }
        }
    }
    val view = LocalView.current
    DisposableEffect(running) {
        val before = view.keepScreenOn
        if (running) view.keepScreenOn = true
        onDispose { view.keepScreenOn = before }
    }
    LaunchedEffect(owner, clock) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            now = SystemClock.elapsedRealtime()
            visible = true
            try {
                if (clock.start != null) {
                    while (clock.read(now, total) < total) {
                        delay(32)
                        now = SystemClock.elapsedRealtime()
                    }
                    updateClock(latestProgress.pauseEffort(total))
                }
                kotlinx.coroutines.awaitCancellation()
            } finally {
                visible = false
            }
        }
    }
    BackHandler {
        when {
            details -> details = false
            running -> pause()
            !saving -> onExit()
        }
    }
    if (details) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { details = false }) { Text("‹  Retour à l’exercice") }
            LiveCardio()
            Text(machine.name, style = MaterialTheme.typography.headlineSmall)
            Equipment(machine, Modifier.fillMaxWidth().height(238.dp), true)
            if (warming) Text("3 min très faciles · 4 min en accélérant doucement · 3 min à allure modérée. Tu dois pouvoir parler.")
            Text("Réglage", color = Ember, fontWeight = FontWeight.Bold)
            Text(machine.setup)
            Text("Mouvement", color = Ember, fontWeight = FontWeight.Bold)
            Text(machine.example)
            station.alternative?.let {
                Text(it.name, color = Ember, fontWeight = FontWeight.Bold)
                Text(it.setup + " " + it.example)
            }
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 500.dp
        val header = if (LocalWatch.current?.selected != null) 204.dp else 174.dp
        val diameter = minOf((maxWidth - 40.dp) / 2, if (compact) (maxHeight - header).coerceIn(104.dp, 174.dp) else 212.dp)
        val scroll = rememberScrollState()
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 14.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 15.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (warming) "ÉCHAUFFEMENT" else "TRAVAIL · " + step.index + "/" + (progress.workout.stations.size - 1),
                    color = Ember, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp)
                Text(if (warming) "Séance " + (progress.session + 1) else "Tour " + step.number + "/" + step.total,
                    color = muted, fontSize = 13.sp, lineHeight = 17.sp)
            }
            Text(machine.name, fontSize = if (compact) 23.sp else 31.sp, fontWeight = FontWeight.Black,
                lineHeight = if (compact) 26.sp else 35.sp, letterSpacing = (-.5).sp)
            Text(if (warming) warmupCue(elapsed) else station.phase.label + " · " + station.target,
                color = if (warming) Ember else muted, fontSize = 15.sp, lineHeight = 17.sp,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            if (compact && counter?.available == true) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    val bpm = LocalWatch.current?.latest?.bpm
                    Text("♥ ${bpm ?: "—"} bpm", color = Ember, fontWeight = FontWeight.Black, fontSize = 19.sp)
                    Text("${counter.count ?: "—"} " + if (counter.count == counter.estimate) "rép. estimées" else "rép. corrigées", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            } else {
                LiveCardio()
                if (counter != null) RepLine(counter)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically) {
                val tile = Modifier.size(diameter).clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = !saving, onClickLabel = "Voir la fiche") { pause(); details = true }
                if (visible && (running || elapsed in 1 until total)) {
                    MovementDemo(machine, running, elapsed, tile)
                }
                else Equipment(machine, tile, machine.id in listOf("bike","ell","rower"), square = true)
                Dial(total-elapsed, total, running, Modifier.size(diameter))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                @Composable fun Control(title: String, enabled: Boolean, background: Color, fg: Color, action: () -> Unit) {
                    Button(onClick = action, enabled = enabled && !saving, modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(3.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = background, contentColor = fg,
                            disabledContainerColor = panel, disabledContentColor = Color(0xffa3aab3))) {
                        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Control(if (elapsed == total) "Refaire" else "Start", !running, Ember, Ink) {
                    start()
                }
                Control("Pause", running, Ember, Ink) { pause() }
                Control("Terminé", true, Color(0xfff6f7fa), Ink) {
                    if (counter?.available == true) {
                        pause()
                        counter.reviewing = true
                    } else onComplete()
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(enabled = !saving, onClick = { pause(); details = true }) { Text("Photo et réglages") }
                if (!running) TextButton(onClick = { if (!saving) onExit() }) { Text("Accueil", color = muted) }
                else Text(if (warming) "Reste à l’aise" else "En douceur", color = muted,
                    modifier = Modifier.align(Alignment.CenterVertically))
            }
            if (!compact) {
                if (warming) Text("3 min très faciles · 4 min en progression · 3 min modérées", color = Ember)
                Text(machine.example, style = MaterialTheme.typography.bodyLarge, color = muted)
                Equipment(machine, Modifier.fillMaxWidth().height(200.dp), true)
            }
            if (!running) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(enabled = !saving && (!warming || elapsed == 0L), onClick = { onMove(progress.position-1) }) {
                    Text(if (warming) "Programme" else "Précédent")
                }
                TextButton(enabled = !saving, onClick = { onMove(progress.position + 1) }) { Text("Passer") }
            }
        }
    }
}
