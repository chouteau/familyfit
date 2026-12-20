package com.example.triduofit.family

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.triduofit.garmin.Performance
import com.example.triduofit.garmin.WatchReading
import org.json.JSONObject
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflinePersistenceTest {
    @Test fun upgradeFromVersionFivePreservesOldRecordsAndAllowsNewMeasurements() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "familyfit-upgrade-${java.util.UUID.randomUUID()}.db"
        val schema = InstrumentationRegistry.getInstrumentation().context.assets
            .open("com.example.triduofit.family.FamilyDatabase/5.json").bufferedReader().use { it.readText() }
        val entities = JSONObject(schema).getJSONObject("database").getJSONArray("entities")
        try {
            context.openOrCreateDatabase(name, 0, null).use { old ->
                repeat(entities.length()) { index ->
                    val entity = entities.getJSONObject(index)
                    old.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", entity.getString("tableName")))
                }
                old.execSQL("INSERT INTO gym_progress(id,session,position,light,elapsedMs) VALUES(2,1,3,1,1842)")
                old.execSQL("INSERT INTO workout_history(title,details) VALUES('Avant','Basic-Fit')")
                old.version = 5
            }
            val db = Room.databaseBuilder(context, FamilyDatabase::class.java, name).build()
            try {
                val old = db.dao().gym(2)!!
                assertEquals(GymRecord(2, 1, 3, true, 1842), old)
                assertEquals(WorkoutRecord(1, "Avant", "Basic-Fit"), db.dao().recent().single())
                val stats = Performance().add(3, "Tirage", WatchReading(7654, 117, 41), 7000)
                db.dao().saveGym(old.copy(performanceJson = stats.encode()))
                db.dao().record(WorkoutRecord(title = "Après", details = "Basic-Fit", performanceJson = stats.encode()))
                assertEquals(stats, Performance.decode(db.dao().gym(2)!!.performanceJson))
                assertEquals(stats, Performance.decode(db.dao().recent().first().performanceJson))
            } finally { db.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun progressAndHistorySurviveClosingAndReopeningDatabase() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "familyfit-offline-test-${java.util.UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, FamilyDatabase::class.java, name).build()
        try {
            val progress = GymRecord(session = 5, position = 3, light = false, elapsedMs = 6350)
            val recovery = progress.copy(id = 2, position = 4, elapsedMs = 0, recoveryUntilMs = 1234567890123L)
            val stats = Performance().add(1, "Tractions", WatchReading(1770000001000L, 141, 38), 1770000000000L)
            val active = progress.copy(id = 3, effortStartedAtMs = 1770000000000L, performanceJson = stats.encode())
            db.dao().saveGym(active)
            db.dao().saveGym(progress)
            db.dao().saveGym(recovery)
            db.dao().record(WorkoutRecord(title = "Tractions", details = "Basic-Fit", performanceJson = stats.encode()))
            db.close()
            db = Room.databaseBuilder(context, FamilyDatabase::class.java, name).build()
            assertEquals(active, db.dao().gym(3))
            assertEquals(progress, db.dao().gym())
            assertEquals(recovery, db.dao().gym(2))
            assertEquals("Tractions", db.dao().recent().single().title)
            assertEquals(stats, Performance.decode(db.dao().recent().single().performanceJson))
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
