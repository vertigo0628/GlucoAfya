package connect.kotlin.glucoafya.data.model

// ── Enums ─────────────────────────────────────────────────────────────────────

enum class MealContext {
    FASTING, BEFORE_MEAL, POST_MEAL_1HR, POST_MEAL_2HR, BEDTIME, RANDOM
}

enum class GlucoseStatus {
    LOW, NORMAL, ELEVATED, HIGH;

    companion object {
        fun fromValue(mg: Int): GlucoseStatus = when {
            mg < 70   -> LOW
            mg <= 130 -> NORMAL
            mg <= 180 -> ELEVATED
            else      -> HIGH
        }
    }
}

// ── Domain Models ─────────────────────────────────────────────────────────────

data class PatientProfile(
    val name: String = "Amina Otieno",
    val patientId: String = "GA-84920",
    val cohort: String = "Type 2 Diabetes Study Cohort",
    val hospitalClinic: String = "Kenyatta National Hospital",
    val age: String = "48",
    val targetRangeMin: Int = 70,
    val targetRangeMax: Int = 140,
    val signatureName: String = "Amina Otieno",
    val signatureDate: String = "20 Nov 2026",
    val isConsentSigned: Boolean = true
)

data class GlucoseRecord(
    val id: String,
    val valueMgDl: Int,
    val context: MealContext,
    val timestamp: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val note: String = ""
) {
    val status: GlucoseStatus get() = GlucoseStatus.fromValue(valueMgDl)
    val valueMmolL: Float get() = String.format("%.1f", valueMgDl / 18.0182f).toFloat()
}

data class MealLog(
    val id: String,
    val foodDescription: String,
    val estimatedCarbsGrams: Int,
    val timestamp: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val isPredicted: Boolean = false,
    val aiPrediction: String = "",
    val glycemicImpact: String = ""
)

data class MedicationLog(
    val id: String,
    val medicationName: String,
    val dosage: String,
    val timestamp: String,
    val isTaken: Boolean = true
)

data class AiPredictionResult(
    val mealName: String,
    val estimatedCarbsGrams: Int,
    val glycemicIndex: String,
    val predictedSpikeMgDl: String,
    val clinicalGuidance: String,
    val recommendedPostMealAction: String,
    val modelUsed: String
)

data class ClinicalDoctorSummary(
    val patientId: String,
    val participantStudyCohort: String,
    val reportingPeriod: String,
    val totalReadings: Int,
    val meanGlucoseMgDl: Int,
    val estimatedHbA1cPercent: Float,
    val timeInRangePercent: Int,
    val timeAboveRangePercent: Int,
    val timeBelowRangePercent: Int,
    val medicationAdherencePercent: Int,
    val loggedMealsCount: Int,
    val clinicalRecommendationNotes: String
)
