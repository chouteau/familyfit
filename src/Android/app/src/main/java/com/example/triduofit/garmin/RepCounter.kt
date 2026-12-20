package com.example.triduofit.garmin

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal class RepProfiles(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("rep-profiles-v1", Context.MODE_PRIVATE)

    fun load(key: String): RepProfile {
        val raw = prefs.getString(key, null) ?: return RepProfile()
        return try { Json.decodeFromString<RepProfile>(raw) }
        catch (_: IllegalArgumentException) { RepProfile() }
    }

    fun save(key: String, profile: RepProfile) {
        prefs.edit().putString(key, Json.encodeToString(profile)).apply()
    }

    fun clear() { prefs.edit().clear().apply() }
}

internal class RepCounter(
    val available: Boolean,
    private val profile: RepProfile,
    restored: RepDraft?,
    private val store: (RepProfile) -> Unit
) {
    private var engine = RepetitionEngine(profile, restored)
    var estimate by mutableStateOf(engine.estimate())
        private set
    var watchId by mutableIntStateOf(kotlin.random.Random.nextInt(1, Int.MAX_VALUE))
        private set
    var revision by mutableIntStateOf(0)
        private set
    var offset by mutableIntStateOf(0)
        private set
    private var correction by mutableStateOf(restored?.correction)
    private var frozen by mutableStateOf<Int?>(null)
    val count: Int? get() = frozen ?: correction?.let { ((estimate ?: 0) + it).coerceIn(0, 999) } ?: estimate

    fun adjust(edit: WristEdit) {
        if (!available || confirmed || watchId != edit.id || edit.revision <= revision) return
        val total = ((count ?: 0) + edit.offset - offset).coerceIn(0, 999)
        correction = total - (estimate ?: 0)
        if (reviewing) frozen = total
        revision = edit.revision
        offset = edit.offset
    }
    private var checking by mutableStateOf(false)
    var reviewing: Boolean
        get() = checking
        set(value) {
            checking = value
            if (!value) {
                frozen?.let { correction = it - (estimate ?: 0) }
                frozen = null
            }
        }
    var interrupted by mutableStateOf(restored?.interrupted == true)
        private set
    val learnedSets get() = profile.sets
    private var start = 0L
    private var end = 0L
    private var stopped = false
    private var confirmed = false

    fun segment(running: Boolean, startedAtMs: Long, limitMs: Long, now: Long) {
        if (running && !reviewing) {
            stopped = false
            start = startedAtMs
            end = limitMs
        } else if (start > 0 && !stopped) {
            // The final watch packet can arrive just after Pause or Terminé.
            stopped = true
            end = minOf(end, now)
            interrupted = snapshot()?.interrupted == true
        }
    }

    fun accept(reading: WatchReading) {
        if (!available || confirmed || (start <= 0 && !reviewing)) return
        if (start > 0) reading.motion?.let { engine.accept(it, start, end) }
        estimate = engine.estimate()
        reading.edit?.let(::adjust)
        interrupted = snapshot()?.interrupted == true
    }

    fun snapshot(): RepDraft? {
        val draft = engine.snapshot()?.copy(correction = correction) ?: return null
        return if (stopped && end - draft.lastMs > 3500L) draft.copy(interrupted = true) else draft
    }

    fun reset() {
        engine = RepetitionEngine(profile)
        start = 0L
        end = 0L
        stopped = false
        interrupted = false
        estimate = null
        watchId = kotlin.random.Random.nextInt(1, Int.MAX_VALUE)
        correction = null
        frozen = null
        revision = 0
        offset = 0
        confirmed = false
    }

    fun confirm(actual: Int?): RepResult? {
        if (actual == null) return null
        require(actual in 0..999)
        val data = snapshot()
        if (!confirmed && data != null) {
            val next = profile.learn(data, actual)
            if (next != profile) store(next)
        }
        confirmed = true
        return RepResult(actual, estimate)
    }
}

@Composable
internal fun rememberRepCounter(
    exerciseKey: String,
    enabled: Boolean,
    running: Boolean,
    startedAtMs: Long,
    limitMs: Long = Long.MAX_VALUE,
    pending: RepDraft? = null
): RepCounter {
    val context = LocalContext.current.applicationContext
    val monitor = LocalWatch.current
    val linked = monitor?.selected?.mode == WatchMode.CONNECT_IQ
    val available = enabled && (linked || pending != null)
    val profiles = remember(context) { RepProfiles(context) }
    fun create(draft: RepDraft?) = RepCounter(available, profiles.load(exerciseKey), draft) {
        profiles.save(exerciseKey, it)
    }
    val counter = rememberSaveable(exerciseKey, available, saver = Saver<RepCounter, String>(
        save = { counter -> counter.snapshot()?.let { Json.encodeToString(it) } },
        restore = { create(Json.decodeFromString<RepDraft>(it)) }
    )) { create(pending) }
    val review = counter.reviewing
    SideEffect { counter.segment(running && !review, startedAtMs, limitMs, System.currentTimeMillis()) }
    if (available) CollectReadings(counter::accept)
    return counter
}
