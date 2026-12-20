package com.example.triduofit.garmin

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

internal const val SIGNAL_TIMEOUT_MS = 8_000L

internal data class WatchReading(
    val atMs: Long, val bpm: Int?, val wristMg: Int? = null,
    val motion: MotionBatch? = null, val edit: WristEdit? = null, val control: Int? = null
) {
    companion object {
        // Connect IQ gives a dictionary for each message. Never replay a buffered workout.
        fun decode(message: Any?, nowMs: Long): WatchReading? {
            val fields = message as? Map<*, *> ?: return null
            fun integer(key: String) = when (val value = fields[key]) {
                is Int -> value.toLong()
                is Long -> value
                else -> null
            }
            if (integer("v") != 1L) return null
            val seconds = integer("ts") ?: return null
            if (seconds !in (nowMs - SIGNAL_TIMEOUT_MS) / 1000..(nowMs + 2000) / 1000) return null
            val bpm = integer("hr")?.takeIf { it in 1..255 }?.toInt()
            val wrist = integer("mg")?.takeIf { it in 0..64_000 }?.toInt()
            val motion = MotionBatch.decode(fields["xyz"], integer("seq"), integer("end"), seconds)
            return if (bpm == null && wrist == null && motion == null) null
            else WatchReading(seconds * 1000, bpm, wrist, motion, WristEdit.decode(fields["edit"]), fields["key"] as? Int)
        }
    }
}

@Serializable
internal data class EffortStats(
    val beats: Long = 0,
    val heartSamples: Int = 0,
    val peak: Int = 0,
    val movement: Long = 0,
    val motionSamples: Int = 0
) {
    val averageBpm get() = if (heartSamples == 0) null else (beats.toDouble() / heartSamples).roundToInt()
    val averageMg get() = if (motionSamples == 0) null else (movement.toDouble() / motionSamples).roundToInt()

    operator fun plus(other: EffortStats) = EffortStats(
        beats + other.beats, heartSamples + other.heartSamples, maxOf(peak, other.peak),
        movement + other.movement, motionSamples + other.motionSamples
    )

    fun add(reading: WatchReading) = this + EffortStats(
        (reading.bpm ?: 0).toLong(), if (reading.bpm == null) 0 else 1, reading.bpm ?: 0,
        (reading.wristMg ?: 0).toLong(), if (reading.wristMg == null) 0 else 1
    )
}

@Serializable
internal data class ExerciseStats(val name: String, val values: EffortStats, val reps: RepResult? = null)

@Serializable
internal data class Performance(
    val exercises: Map<Int, ExerciseStats> = emptyMap(),
    val lastAtMs: Long = 0,
    val pending: RepDraft? = null,
    val startedAtMs: Long = 0,
    val validatedSeconds: Map<Int, Int> = emptyMap()
) {
    val total get() = exercises.values.fold(EffortStats()) { sum, exercise -> sum + exercise.values }

    fun add(index: Int, name: String, reading: WatchReading, startMs: Long, endMs: Long = Long.MAX_VALUE): Performance {
        if (reading.atMs <= lastAtMs || reading.atMs < startMs || reading.atMs >= endMs) return this
        val stats = exercises[index] ?: ExerciseStats(name, EffortStats())
        val updated = stats.copy(values = stats.values.add(reading))
        return copy(exercises = exercises + (index to updated), lastAtMs = reading.atMs)
    }

    fun withReps(index: Int, name: String, result: RepResult?): Performance {
        if (result == null) return copy(pending = null)
        val entry = exercises[index] ?: ExerciseStats(name, EffortStats())
        return copy(exercises = exercises + (index to entry.copy(reps = result)), pending = null)
    }

    fun encode(): String? = if (exercises.isEmpty() && pending == null && startedAtMs == 0L && validatedSeconds.isEmpty()) null else Json.encodeToString(this)

    companion object {
        fun decode(value: String?): Performance {
            if (value == null) return Performance()
            return try { Json.decodeFromString<Performance>(value) }
            catch (_: IllegalArgumentException) { Performance() }
        }
    }
}
