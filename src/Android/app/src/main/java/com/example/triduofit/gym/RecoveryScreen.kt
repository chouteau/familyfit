package com.example.triduofit.gym

import com.example.triduofit.garmin.LiveCardio
import com.example.triduofit.garmin.LocalWatch

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

@Composable
internal fun RecoveryScreen(
    station: Station, step: Step, progress: GymProgress, saving: Boolean,
    onExtend: () -> Unit, onReady: () -> Unit
) {
    val machine = station.machine
    val owner = LocalLifecycleOwner.current
    val view = LocalView.current
    val ready by rememberUpdatedState(onReady)
    val busy by rememberUpdatedState(saving)
    val previewStart = remember { SystemClock.elapsedRealtime() }
    var previewMs by remember { mutableLongStateOf(0L) }
    var remaining by remember(progress.recoveryUntilMs) {
        mutableLongStateOf(progress.recoveryRemaining(System.currentTimeMillis()))
    }
    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = previous }
    }
    LaunchedEffect(progress.recoveryUntilMs, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                remaining = progress.recoveryRemaining(System.currentTimeMillis())
                if (remaining == 0L) {
                    if (!busy) ready()
                    break
                }
                previewMs = SystemClock.elapsedRealtime() - previewStart
                delay(minOf(remaining, 50L))
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 500.dp
        val header = if (LocalWatch.current?.selected != null) 220.dp else 190.dp
        val size = minOf((maxWidth - 36.dp) / 2,
            if (compact) (maxHeight - header).coerceIn(100.dp, 168.dp) else 240.dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("RÉCUPÉRATION", color = Ember, fontWeight = FontWeight.Bold,
                        fontSize = 14.sp, lineHeight = 17.sp, letterSpacing = 1.sp)
                    Text("Tour ${step.number}/${step.total}  ·  Poste ${step.index}/${progress.workout.stations.lastIndex}",
                        fontSize = 13.sp, lineHeight = 16.sp)
                }
                Text(clockText(remaining), fontSize = if (compact) 38.sp else 46.sp,
                    fontWeight = FontWeight.Black, color = Ember,
                    style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"))
            }
            LiveCardio()
            Text("À suivre · " + machine.name, fontSize = if (compact) 19.sp else 24.sp,
                lineHeight = if (compact) 22.sp else 28.sp, fontWeight = FontWeight.Bold)
            Text(station.phase.label + " · " + station.target, fontSize = 14.sp,
                lineHeight = 17.sp, color = Color(0xFFCED3DB))
            val tile = Modifier.size(size).clip(RoundedCornerShape(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Equipment(machine, tile, clubPhoto = true, square = true)
                MovementDemo(machine, true, previewMs, tile)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val control = Modifier.weight(1f).heightIn(min = 48.dp)
                OutlinedButton(onClick = onExtend, enabled = !saving, modifier = control) { Text("+30 s") }
                Button(onClick = onReady, enabled = !saving, modifier = control) { Text("Suivant") }
            }
            Text(machine.example, style = MaterialTheme.typography.bodyLarge)
            Text(machine.setup, color = Color(0xFFCED3DB))
            station.alternative?.let { Text("Autre option · " + it.name, color = Ember) }
        }
    }
}
