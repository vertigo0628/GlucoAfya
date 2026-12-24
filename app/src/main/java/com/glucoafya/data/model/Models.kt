package com.glucoafya.data.model

// ── Enums ────────────────────────────────────────────────────────────────────

enum class GlucoseContext {
    FASTING,
    BEFORE_MEAL,
    AFTER_MEAL,
    BEDTIME,
    RANDOM
}

enum class GlucoseStatus {
    LOW,
    NORMAL,
    HIGH,
    VERY_HIGH;

    companion object {
        fun fromValue(mg: Int): GlucoseStatus = when {
            mg < 70   -> LOW
            mg <= 140 -> NORMAL
            mg <= 250 -> HIGH
            else      -> VERY_HIGH
        }
    }
}

// ── Domain Models ─────────────────────────────────────────────────────────────

data class GlucoseRecord(
    val id: Long = 0,
    val valueMgDl: Int,
    val context: GlucoseContext,
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String = ""
)

data class MealLog(
    val id: Long = 0,
    val description: String,
    val estimatedCarbs: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val aiPrediction: String = "",
    val glycemicImpact: String = ""
)

data class MedicationLog(
    val id: Long = 0,
    val name: String,
    val taken: Boolean = false,
    val doseTime: Long = System.currentTimeMillis()
)

data class AiPredictionResult(
    val mealDescription: String,
    val predictedSpike: Int,
    val glycemicImpact: String,
    val recommendation: String,
    val confidence: Float
)

data class DoctorSummary(
    val generatedAt: Long,
    val avgGlucose: Double,
    val hba1cEstimate: Double,
    val timeInRange: Double,
    val totalReadings: Int,
    val highReadings: Int,
    val lowReadings: Int,
    val mealLogs: List<MealLog>,
    val medications: List<MedicationLog>,
    val rawJson: String
)
