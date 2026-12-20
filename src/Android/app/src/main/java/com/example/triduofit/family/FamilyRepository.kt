package com.example.triduofit.family

import android.content.Context
import androidx.room.withTransaction
import com.example.triduofit.gym.GymProgress
import com.example.triduofit.gym.gymSessions
import com.example.triduofit.gym.steps
import com.example.triduofit.garmin.Performance
import com.example.triduofit.model.WorkoutSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// La ligne 1 conserve la position dans le programme historique.
private const val CIRCUIT_PROGRESS = 2

internal class FamilyRepository(context: Context) {
    private val sync = WorkoutSync(context.applicationContext)
    private val db = FamilyDatabase.get(context)
    private val dao = db.dao()
    private val previous = context.getSharedPreferences("basic-fit", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun loadGym(): GymProgress = withContext(Dispatchers.IO) {
        val saved = db.withTransaction {
            dao.gym(CIRCUIT_PROGRESS) ?: (dao.gym()?.copy(
                id = CIRCUIT_PROGRESS, position = -1, elapsedMs = 0
            ) ?: GymRecord(
                id = CIRCUIT_PROGRESS,
                session = previous.getInt("session", previous.getInt("day", -1)),
                position = -1,
                light = previous.getBoolean("light", true)
            )).also { dao.saveGym(it) }
        }
        // L'import est validé par SQLite avant de retirer les anciennes préférences.
        if (previous.all.isNotEmpty()) previous.edit().clear().apply()
        val workout = gymSessions.getOrNull(saved.session)
        if (workout == null) GymProgress(light = saved.light)
        else GymProgress(saved.session, saved.position.coerceIn(-1, workout.steps(saved.light).size), saved.light,
            saved.elapsedMs, saved.recoveryUntilMs.takeIf { it > System.currentTimeMillis() } ?: 0L,
            saved.effortStartedAtMs, Performance.decode(saved.performanceJson))
    }

    suspend fun saveGym(value: GymProgress, finished: GymProgress?) {
        db.withTransaction {
            dao.saveGym(GymRecord(id = CIRCUIT_PROGRESS, session = value.session, position = value.position,
                light = value.light, elapsedMs = value.elapsedMs, recoveryUntilMs = value.recoveryUntilMs,
                effortStartedAtMs = value.effortStartedAtMs, performanceJson = value.performance.encode()))
            if (finished != null) {
                dao.record(WorkoutRecord(title = finished.workout.title, details = "Basic-Fit",
                    performanceJson = finished.performance.encode()))
                enqueue { finished.deviceWorkout(it) }
            }
        }
        if (finished != null) sync.schedule()
    }

    private suspend fun enqueue(build: (Long) -> DeviceWorkout?) {
        val scope = sync.activeScope ?: return
        val now = System.currentTimeMillis()
        val workout = build(now) ?: return
        dao.enqueue(OutboxEntity(workout.id, scope, json.encodeToString(workout), now))
    }

    suspend fun hasGymStep(): Boolean {
        val record = dao.gym(CIRCUIT_PROGRESS) ?: return false
        val session = gymSessions.getOrNull(record.session) ?: return false
        return record.position in session.steps(record.light).indices
    }

    suspend fun recent() = dao.recent()

    suspend fun activeSession() = dao.active()?.let { json.decodeFromString<WorkoutSession>(it.sessionJson) }

    suspend fun finish(session: WorkoutSession, checkpoint: WorkoutCheckpoint, result: Performance, startedAtMs: Long) {
        db.withTransaction {
            dao.record(WorkoutRecord(title = session.title, details = json.encodeToString(checkpoint),
                performanceJson = result.encode()))
            enqueue { session.deviceWorkout(checkpoint, result, startedAtMs, it) }
            val active = dao.active()
            if (active != null && json.decodeFromString<WorkoutSession>(active.sessionJson).id == session.id) {
                dao.deleteActive(active.id)
            }
        }
        sync.schedule()
    }

    suspend fun checkpoint(session: WorkoutSession): WorkoutCheckpoint? {
        val active = dao.active() ?: return null
        if (json.decodeFromString<WorkoutSession>(active.sessionJson).id != session.id) return null
        return json.decodeFromString(active.checkpointJson)
    }
}
