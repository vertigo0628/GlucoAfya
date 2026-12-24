package com.glucoafya.data.db

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// ── Entities ──────────────────────────────────────────────────────────────────

@Entity(tableName = "glucose_readings")
data class GlucoseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val valueMgDl: Int,
    val contextName: String,
    val timestamp: Long,
    val notes: String
)

@Entity(tableName = "meal_logs")
data class MealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val description: String,
    val estimatedCarbs: Int,
    val timestamp: Long,
    val aiPrediction: String,
    val glycemicImpact: String
)

@Entity(tableName = "medications")
data class MedicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val taken: Boolean,
    val doseTime: Long
)

// ── DAOs ──────────────────────────────────────────────────────────────────────

@Dao
interface GlucoseDao {
    @Query("SELECT * FROM glucose_readings ORDER BY timestamp DESC")
    fun getAllGlucose(): Flow<List<GlucoseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGlucose(entity: GlucoseEntity): Long

    @Query("SELECT * FROM glucose_readings ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentGlucose(limit: Int): Flow<List<GlucoseEntity>>
}

@Dao
interface MealDao {
    @Query("SELECT * FROM meal_logs ORDER BY timestamp DESC")
    fun getAllMeals(): Flow<List<MealEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(entity: MealEntity): Long

    @Update
    suspend fun updateMeal(entity: MealEntity)
}

@Dao
interface MedicationDao {
    @Query("SELECT * FROM medications ORDER BY name ASC")
    fun getAllMedications(): Flow<List<MedicationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedication(entity: MedicationEntity): Long

    @Update
    suspend fun updateMedication(entity: MedicationEntity)

    @Query("DELETE FROM medications")
    suspend fun deleteAll()
}

// ── Database ──────────────────────────────────────────────────────────────────

@Database(
    entities = [GlucoseEntity::class, MealEntity::class, MedicationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GlucoseDatabase : RoomDatabase() {

    abstract fun glucoseDao(): GlucoseDao
    abstract fun mealDao(): MealDao
    abstract fun medicationDao(): MedicationDao

    companion object {
        @Volatile
        private var INSTANCE: GlucoseDatabase? = null

        fun getInstance(context: Context): GlucoseDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GlucoseDatabase::class.java,
                    "glucoafya.db"
                ).build().also { INSTANCE = it }
            }
    }
}
