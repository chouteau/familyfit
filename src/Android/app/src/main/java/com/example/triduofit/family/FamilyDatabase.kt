package com.example.triduofit.family

import android.content.Context
import androidx.room.*


@Entity(tableName = "snapshot") data class SnapshotEntity(@PrimaryKey val memberId: String, val payload: String, val receivedAt: Long)
@Entity(tableName = "outbox") data class OutboxEntity(@PrimaryKey val id: String, val memberId: String, val payload: String, val createdAt: Long, val lastError: String? = null)
@Entity(tableName = "active_workout") data class ActiveWorkoutEntity(@PrimaryKey val key: Int = 1, val id: String, val memberId: String, val sessionJson: String, val dayJson: String?, val startedAt: String, val checkpointJson: String)

// Les anciennes données restent intactes pendant la mise à jour, sans traitement réseau.
@Entity(tableName = "gym_progress")
data class GymRecord(@PrimaryKey val id: Int = 1, val session: Int, val position: Int, val light: Boolean,
    @ColumnInfo(defaultValue = "0") val elapsedMs: Long = 0,
    @ColumnInfo(defaultValue = "0") val recoveryUntilMs: Long = 0,
    @ColumnInfo(defaultValue = "0") val effortStartedAtMs: Long = 0)

@Entity(tableName = "workout_history")
data class WorkoutRecord(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val details: String)

@Dao interface FamilyDao {
    @Query("SELECT * FROM gym_progress WHERE id = :id") suspend fun gym(id: Int = 1): GymRecord?
    @Upsert suspend fun saveGym(record: GymRecord)
    @Insert suspend fun record(result: WorkoutRecord)
    @Query("SELECT * FROM workout_history ORDER BY id DESC LIMIT 10")
    suspend fun recent(): List<WorkoutRecord>

    @Query("SELECT * FROM active_workout WHERE `key` = 1") suspend fun active(): ActiveWorkoutEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveActive(active: ActiveWorkoutEntity)
    @Query("DELETE FROM active_workout WHERE id = :id") suspend fun deleteActive(id: String)
}

@Database(
    entities = [SnapshotEntity::class, OutboxEntity::class, ActiveWorkoutEntity::class, GymRecord::class, WorkoutRecord::class],
    version = 5,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5)],
    exportSchema = true
)
abstract class FamilyDatabase : RoomDatabase() {
    abstract fun dao(): FamilyDao
    companion object {
        @Volatile private var instance: FamilyDatabase? = null
        fun get(context: Context) = instance ?: synchronized(this) { instance ?: Room.databaseBuilder(context.applicationContext, FamilyDatabase::class.java, "familyfit.db").build().also { instance = it } }
    }
}
