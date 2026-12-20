package com.example.triduofit.garmin

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.sqrt

// Old watch builds send only hr and mg. New builds additionally send up to four
// seconds of overlapping motion, 5 frames per second, oldest first.
internal class MotionBatch(val endMs: Long, val sequence: Long, val axes: IntArray) {
    val size get() = axes.size / 6

    companion object {
        fun decode(raw: Any?, seq: Long?, end: Long?, timestamp: Long): MotionBatch? {
            val values = raw as? List<*> ?: return null
            if (values.size !in 30..120 || values.size % 30 != 0) return null
            if (seq == null || seq !in (values.size / 6).toLong()..Int.MAX_VALUE.toLong()) return null
            if (end == null || end !in timestamp - 3..timestamp) return null
            val axes = IntArray(values.size)
            for (i in values.indices) {
                val n = when (val value = values[i]) {
                    is Int -> value.toLong()
                    is Long -> value
                    else -> return null
                }
                if (n !in -64_000L..64_000L) return null
                axes[i] = n.toInt()
            }
            return MotionBatch(end * 1000, seq, axes)
        }
    }
}

@Serializable
internal data class RepResult(val actual: Int, val estimated: Int?)

// Only aggregate evidence survives app recreation. Raw samples are never persisted.
@Serializable
internal data class RepDraft(
    val counts: List<Int>,
    val samples: Int,
    val interrupted: Boolean,
    val lastMs: Long,
    val lastSeq: Long,
    val correction: Int? = null
)

// For a given exercise, learn which signal, sensitivity and number of oscillations
// per repetition best agreed with the user's confirmed sets. No target count is used.
@Serializable
internal data class RepProfile(val sets: Int = 0, val errors: List<Double> = emptyList()) {
    fun learn(draft: RepDraft, actual: Int): RepProfile {
        if (actual !in 2..999 || draft.interrupted || draft.samples < actual * 4 ||
            draft.counts.none { it >= 2 && abs(it - actual) <= actual * 0.6 }) return this
        val weight = sets.coerceIn(0, 5)
        val next = draft.counts.mapIndexed { i, count ->
            val error = (abs(count - actual).toDouble() / actual).coerceAtMost(1.0)
            ((errors.getOrNull(i) ?: 0.0) * weight + error) / (weight + 1)
        }
        return RepProfile(sets + 1, next)
    }
}

// One signed axis, with a dead band around each successive extremum. A full
// repetition needs an excursion AND a return, never just a jolt or a timer tick.
private class CycleDetector(private val threshold: Int) {
    private var filtered = 0.0
    private var extreme = 0.0
    private var rising: Boolean? = null
    private var frame = 0
    private var lastTurn = 0
    private var lastCycle = 0
    private var half = false
    private var intervals = 0
    private var sumPeriod = 0.0
    private var sumSquares = 0.0
    private var amplitude = 0.0
    var cycles = 0
        private set

    fun split() {
        frame = 0
        rising = null
        lastTurn = 0
        lastCycle = 0
        half = false
    }

    fun accept(raw: Int) {
        frame++
        if (frame == 1) {
            filtered = raw.toDouble()
            extreme = filtered
            return
        }
        filtered += (raw - filtered) * 0.65
        val delta = filtered - extreme
        if ((rising == true && delta > 0) || (rising == false && delta < 0)) {
            extreme = filtered
            return
        }
        if (abs(delta) < threshold || frame - lastTurn < 2) return
        if (frame - lastTurn > 25) {
            half = false
            lastCycle = 0
        }
        rising = delta > 0
        extreme = filtered
        lastTurn = frame
        half = !half
        if (half) return
        if (lastCycle > 0) {
            val period = frame - lastCycle
            intervals++
            sumPeriod += period
            sumSquares += period * period
        }
        lastCycle = frame
        cycles++
        amplitude += abs(delta) / threshold
    }

    fun regularity(): Double {
        if (intervals < 2) return 0.0
        val cv = sqrt((sumSquares * intervals / (sumPeriod * sumPeriod) - 1).coerceAtLeast(0.0))
        return 1.0 - cv.coerceAtMost(1.0)
    }

    fun strength() = if (cycles == 0) 0.0 else (amplitude / cycles).coerceAtMost(3.0) / 3.0
}

internal class RepetitionEngine(private val profile: RepProfile, restored: RepDraft? = null) {
    // Each axis has three sensitivities in mg or degrees/s. An additional set
    // of candidates handles exercises with two acceleration peaks per cycle.
    private val detectors = List(18) { i ->
        val levels = if (i < 9) intArrayOf(55, 125, 270) else intArrayOf(10, 25, 55)
        CycleDetector(levels[i % 3])
    }
    private val base = restored?.counts?.takeIf { it.size == detectors.size * 2 }
    private var samples = restored?.samples ?: 0
    private var lastSeq = restored?.lastSeq ?: 0L
    private var lastMs = restored?.lastMs ?: 0L
    private var interrupted = restored?.interrupted ?: false
    private var segment = 0L

    fun accept(batch: MotionBatch, startMs: Long, stopMs: Long) {
        if (startMs <= 0 || stopMs <= startMs) return
        // Garmin timestamps are rounded to whole seconds. While sequence numbers
        // agree, keep a continuous 200 ms clock across overlapping packets.
        val predicted = lastMs + (batch.sequence - lastSeq) * 200L
        val continued = lastMs != 0L && abs(predicted - batch.endMs) <= 1000L
        val end = if (continued) predicted else batch.endMs
        if (end <= lastMs) return
        var inSegment = segment == startMs
        for (i in 0 until batch.size) {
            val seq = batch.sequence - batch.size + i + 1
            val time = end - (batch.size - 1 - i) * 200L
            if (time < startMs || time > stopMs || time <= lastMs || (continued && seq <= lastSeq)) continue
            if (!inSegment || time - lastMs > 600) {
                if ((inSegment && lastMs > 0) || (!inSegment && time - maxOf(startMs, lastMs) > 3000L)) {
                    interrupted = true
                }
                detectors.forEach { it.split() }
                inSegment = true
                segment = startMs
            }
            detectors.forEachIndexed { index, detector -> detector.accept(batch.axes[i * 6 + index / 3]) }
            lastSeq = seq
            lastMs = time
            samples++
        }
    }

    fun snapshot(): RepDraft? {
        if (samples == 0) return null
        val counts = List(detectors.size * 2) { i ->
            val cycles = detectors[i % detectors.size].cycles
            (base?.get(i) ?: 0) + if (i < detectors.size) cycles else cycles / 2
        }
        return RepDraft(counts, samples, interrupted, lastMs, lastSeq)
    }

    fun estimate(): Int? {
        val draft = snapshot() ?: return null
        val eligible = draft.counts.indices.filter { i ->
            draft.counts[i] in 2..999 && (i < detectors.size || profile.sets > 0)
        }
        val best = eligible.maxByOrNull { i ->
            val detector = detectors[i % detectors.size]
            val count = draft.counts[i]
            val agreement = draft.counts.take(detectors.size).count { abs(it - count) <= 1 }
            val sensitivity = i % 3
            val quality = 0.55 * detector.regularity() + 0.15 * detector.strength() +
                0.08 * sensitivity + 0.04 * agreement.coerceAtMost(6)
            val penalty = (profile.errors.getOrNull(i) ?: 0.0) * 2.5
            quality - penalty - (if (i >= detectors.size) 0.35 else 0.0)
        } ?: return null
        return draft.counts[best]
    }
}
