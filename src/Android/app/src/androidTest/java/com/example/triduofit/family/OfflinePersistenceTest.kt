package com.example.triduofit.family

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflinePersistenceTest {
    @Test fun progressAndHistorySurviveClosingAndReopeningDatabase() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "familyfit-offline-test-${java.util.UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, FamilyDatabase::class.java, name).build()
        try {
            val progress = GymRecord(session = 5, position = 3, light = false, elapsedMs = 6350)
            val recovery = progress.copy(id = 2, position = 4, elapsedMs = 0, recoveryUntilMs = 1234567890123L)
            val active = progress.copy(id = 3, effortStartedAtMs = 1770000000000L)
            db.dao().saveGym(active)
            db.dao().saveGym(progress)
            db.dao().saveGym(recovery)
            db.dao().record(WorkoutRecord(title = "Tractions", details = "Basic-Fit"))
            db.close()
            db = Room.databaseBuilder(context, FamilyDatabase::class.java, name).build()
            assertEquals(active, db.dao().gym(3))
            assertEquals(progress, db.dao().gym())
            assertEquals(recovery, db.dao().gym(2))
            assertEquals("Tractions", db.dao().recent().single().title)
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
