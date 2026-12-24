package com.glucoafya.data.repository

import com.glucoafya.data.db.*
import com.glucoafya.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

// ── Entity ↔ Model mappings ───────────────────────────────────────────────────

private fun GlucoseEntity.toModel(): GlucoseRecord = GlucoseRecord(
    id = id,
    valueMgDl = valueMgDl,
    context = runCatching { GlucoseContext.valueOf(contextName) }.getOrDefault(GlucoseContext.RANDOM),
    timestamp = timestamp,
    notes = notes
)

private fun List<GlucoseEntity>.toModel(): List<GlucoseRecord> = map { it.toModel() }

private fun MealEntity.toModel(): MealLog = MealLog(
    id = id,
    description = description,
    estimatedCarbs = estimatedCarbs,
    timestamp = timestamp,
    aiPrediction = aiPrediction,
    glycemicImpact = glycemicImpact
)

private fun List<MealEntity>.toModel(): List<MealLog> = map { it.toModel() }

private fun MedicationEntity.toModel(): MedicationLog = MedicationLog(
    id = id,
    name = name,
    taken = taken,
    doseTime = doseTime
)

private fun List<MedicationEntity>.toModel(): List<MedicationLog> = map { it.toModel() }

// ── Repository ────────────────────────────────────────────────────────────────

class GlucoseRepository(private val db: GlucoseDatabase) {

    val glucoseRecords: Flow<List<GlucoseRecord>> =
        db.glucoseDao().getAllGlucose().map { it.toModel() }

    val mealLogs: Flow<List<MealLog>> =
        db.mealDao().getAllMeals().map { it.toModel() }

    val medications: Flow<List<MedicationLog>> =
        db.medicationDao().getAllMedications().map { it.toModel() }

    suspend fun addGlucoseReading(
        valueMgDl: Int,
        context: GlucoseContext,
        notes: String = ""
    ): Long = db.glucoseDao().insertGlucose(
        GlucoseEntity(
            valueMgDl = valueMgDl,
            contextName = context.name,
            timestamp = System.currentTimeMillis(),
            notes = notes
        )
    )

    suspend fun addMealLog(
        description: String,
        estimatedCarbs: Int,
        aiPrediction: String = "",
        glycemicImpact: String = ""
    ): Long = db.mealDao().insertMeal(
        MealEntity(
            description = description,
            estimatedCarbs = estimatedCarbs,
            timestamp = System.currentTimeMillis(),
            aiPrediction = aiPrediction,
            glycemicImpact = glycemicImpact
        )
    )

    suspend fun updateMealWithAi(
        mealId: Long,
        aiPrediction: String,
        glycemicImpact: String
    ) {
        val meals = db.mealDao().getAllMeals().first()
        val entity = meals.find { it.id == mealId } ?: return
        db.mealDao().updateMeal(
            entity.copy(aiPrediction = aiPrediction, glycemicImpact = glycemicImpact)
        )
    }

    suspend fun ensureDefaultMedications() {
        val existing = db.medicationDao().getAllMedications().first()
        if (existing.isEmpty()) {
            val defaults = listOf("Metformin", "Insulin", "Glibenclamide")
            defaults.forEach { name ->
                db.medicationDao().insertMedication(
                    MedicationEntity(
                        name = name,
                        taken = false,
                        doseTime = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun addMedication(name: String): Long = db.medicationDao().insertMedication(
        MedicationEntity(
            name     = name,
            taken    = false,
            doseTime = System.currentTimeMillis()
        )
    )

    suspend fun toggleMedication(med: MedicationLog) {
        db.medicationDao().updateMedication(
            MedicationEntity(
                id = med.id,
                name = med.name,
                taken = !med.taken,
                doseTime = med.doseTime
            )
        )
    }

    fun generateDoctorSummary(
        records: List<GlucoseRecord>,
        meals: List<MealLog>,
        meds: List<MedicationLog>
    ): DoctorSummary {
        val total = records.size
        val avgGlucose = if (total > 0) records.sumOf { it.valueMgDl } / total.toDouble() else 0.0
        // Estimated HbA1c from average glucose: (avgGlucose + 46.7) / 28.7
        val hba1cEstimate = if (avgGlucose > 0) (avgGlucose + 46.7) / 28.7 else 0.0
        val inRange = records.count { it.valueMgDl in 70..140 }
        val timeInRange = if (total > 0) inRange / total.toDouble() * 100.0 else 0.0
        val highReadings = records.count { it.valueMgDl > 140 }
        val lowReadings = records.count { it.valueMgDl < 70 }

        val rawJson = JSONObject().apply {
            put("generatedAt", System.currentTimeMillis())
            put("avgGlucose", avgGlucose)
            put("hba1cEstimate", hba1cEstimate)
            put("timeInRange", timeInRange)
            put("totalReadings", total)
            put("highReadings", highReadings)
            put("lowReadings", lowReadings)
            put("meals", JSONArray(meals.map { m ->
                JSONObject().apply {
                    put("id", m.id)
                    put("description", m.description)
                    put("estimatedCarbs", m.estimatedCarbs)
                    put("aiPrediction", m.aiPrediction)
                    put("glycemicImpact", m.glycemicImpact)
                }
            }))
            put("medications", JSONArray(meds.map { med ->
                JSONObject().apply {
                    put("id", med.id)
                    put("name", med.name)
                    put("taken", med.taken)
                }
            }))
        }.toString(2)

        return DoctorSummary(
            generatedAt = System.currentTimeMillis(),
            avgGlucose = avgGlucose,
            hba1cEstimate = hba1cEstimate,
            timeInRange = timeInRange,
            totalReadings = total,
            highReadings = highReadings,
            lowReadings = lowReadings,
            mealLogs = meals,
            medications = meds,
            rawJson = rawJson
        )
    }
}
