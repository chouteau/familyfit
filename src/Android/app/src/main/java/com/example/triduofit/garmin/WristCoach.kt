package com.example.triduofit.garmin

import androidx.compose.runtime.*
import kotlinx.coroutines.delay

// Revision and cumulative adjustment survive lost or duplicated sensor packets.
internal data class WristEdit(val id: Int, val revision: Int, val offset: Int) {
    companion object {
        fun decode(value: Any?): WristEdit? {
            val items = value as? List<*> ?: return null
            if (items.size != 3 || items.any { it !is Int }) return null
            return WristEdit(items[0] as Int, items[1] as Int, items[2] as Int)
                .takeIf { it.revision > 0 && it.offset in -999..999 }
        }
    }
}

internal data class WristState(
    val id: Int, val mode: String, val count: Int, val until: Long,
    val revision: Int, val offset: Int, val exercise: String = "", val control: Int = 0
) {
    fun packet(now: Long) = hashMapOf<String, Any>(
        "name" to exercise.take(90), "key" to control, "id" to id, "mode" to mode, "count" to count, "until" to ((until + 999) / 1000).toInt(),
        "rev" to revision, "adj" to offset, "sent" to (now / 1000).toInt()
    )
}

// Each displayed phase authorizes exactly one action. Retries from the watch
// must never turn a delayed start into a pause, even after a full pause/resume.
internal class WristControl(enabled: Boolean) {
    val key = if (enabled) kotlin.random.Random.nextInt(1, Int.MAX_VALUE) else 0
    private var consumed = false

    fun accept(value: Int?, action: () -> Unit) {
        if (key == 0 || value != key || consumed) return
        consumed = true
        action()
    }
}

@Composable
internal fun WristCoach(counter: RepCounter, running: Boolean, paused: Boolean,
                        exercise: String, restUntil: Long = 0L, effortUntil: Long = 0L,
                        enabled: Boolean, onControl: () -> Unit) {
    val monitor = LocalWatch.current ?: return
    if (monitor.selected?.mode != WatchMode.CONNECT_IQ || monitor.latest == null) return
    val mode = when {
        restUntil > 0 -> "rest"
        counter.reviewing -> "check"
        running -> if (counter.available) "reps" else "time"
        paused -> "pause"
        else -> "ready"
    }
    val allowed = enabled && !counter.reviewing
    val control = remember(counter.watchId, mode, allowed) { WristControl(allowed) }
    CollectReadings { control.accept(it.control, onControl) }
    val state = WristState(counter.watchId, mode, counter.count ?: -1,
        if (restUntil > 0) restUntil else if (running) effortUntil else 0,
        counter.revision, counter.offset, exercise, control.key)
    LaunchedEffect(monitor, state) {
        while (true) {
            monitor.sendCoach(state)
            delay(4000)
        }
    }
    DisposableEffect(monitor) {
        onDispose { monitor.sendCoach(WristState(0, "idle", -1, 0, 0, 0)) }
    }
}
