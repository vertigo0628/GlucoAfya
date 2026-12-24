package connect.kotlin.glucoafya.data.repository

import android.content.Context
import android.content.SharedPreferences
import connect.kotlin.glucoafya.data.model.ClinicalDoctorSummary
import connect.kotlin.glucoafya.data.model.GlucoseRecord
import connect.kotlin.glucoafya.data.model.MealContext
import connect.kotlin.glucoafya.data.model.MealLog
import connect.kotlin.glucoafya.data.model.MedicationLog
import connect.kotlin.glucoafya.data.model.PatientProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GlucoseRepository(context: Context? = null) {

    private val prefs: SharedPreferences? = context?.applicationContext?.getSharedPreferences(
        "glucoafya_storage_v1",
        Context.MODE_PRIVATE
    )

    private val timeSdf = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
    private fun now() = timeSdf.format(Date())

    private val _patientProfile = MutableStateFlow(loadProfile())
    val patientProfile: StateFlow<PatientProfile> = _patientProfile.asStateFlow()

    private val _glucoseRecords = MutableStateFlow(loadRecords())
    val glucoseRecords: StateFlow<List<GlucoseRecord>> = _glucoseRecords.asStateFlow()

    private val _mealLogs = MutableStateFlow(loadMeals())
    val mealLogs: StateFlow<List<MealLog>> = _mealLogs.asStateFlow()

    private val _medicationLogs = MutableStateFlow(loadMedications())
    val medicationLogs: StateFlow<List<MedicationLog>> = _medicationLogs.asStateFlow()

    private val _physicianNotes = MutableStateFlow(loadPhysicianNotes())
    val physicianNotes: StateFlow<String> = _physicianNotes.asStateFlow()

    // ── Persistence Helpers ───────────────────────────────────────────────────

    private fun loadPhysicianNotes(): String {
        return prefs?.getString("physician_notes", "") ?: ""
    }

    private fun loadProfile(): PatientProfile {
        val raw = prefs?.getString("patient_profile", null) ?: return PatientProfile()
        return try {
            val json = JSONObject(raw)
            PatientProfile(
                name = json.optString("name", "Amina Otieno"),
                patientId = json.optString("patientId", "GA-84920"),
                cohort = json.optString("cohort", "Type 2 Diabetes Study Cohort"),
                hospitalClinic = json.optString("hospitalClinic", "Kenyatta National Hospital"),
                age = json.optString("age", "48"),
                targetRangeMin = json.optInt("targetRangeMin", 70),
                targetRangeMax = json.optInt("targetRangeMax", 140),
                signatureName = json.optString("signatureName", "Amina Otieno"),
                signatureDate = json.optString("signatureDate", "20 Nov 2026"),
                isConsentSigned = json.optBoolean("isConsentSigned", true)
            )
        } catch (e: Exception) {
            PatientProfile()
        }
    }

    private fun persistProfile(profile: PatientProfile) {
        val json = JSONObject().apply {
            put("name", profile.name)
            put("patientId", profile.patientId)
            put("cohort", profile.cohort)
            put("hospitalClinic", profile.hospitalClinic)
            put("age", profile.age)
            put("targetRangeMin", profile.targetRangeMin)
            put("targetRangeMax", profile.targetRangeMax)
            put("signatureName", profile.signatureName)
            put("signatureDate", profile.signatureDate)
            put("isConsentSigned", profile.isConsentSigned)
        }
        prefs?.edit()?.putString("patient_profile", json.toString())?.apply()
    }

    private fun loadRecords(): List<GlucoseRecord> {
        val raw = prefs?.getString("glucose_records", null)
        if (raw != null) {
            try {
                val array = JSONArray(raw)
                val list = mutableListOf<GlucoseRecord>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    list.add(
                        GlucoseRecord(
                            id = obj.optString("id", System.currentTimeMillis().toString()),
                            valueMgDl = obj.optInt("valueMgDl", 120),
                            context = try {
                                MealContext.valueOf(obj.optString("context", "FASTING"))
                            } catch (e: Exception) {
                                MealContext.FASTING
                            },
                            timestamp = obj.optString("timestamp", now()),
                            timestampMs = obj.optLong("timestampMs", System.currentTimeMillis()),
                            note = obj.optString("note", "")
                        )
                    )
                }
                if (list.isNotEmpty()) return list
            } catch (e: Exception) {
                // fallback
            }
        }
        return listOf(
            GlucoseRecord("1", 112, MealContext.FASTING, "Today, 07:15 AM", System.currentTimeMillis() - 36_000_000, "Fasting wake-up reading"),
            GlucoseRecord("2", 148, MealContext.POST_MEAL_2HR, "Today, 01:30 PM", System.currentTimeMillis() - 14_400_000, "Post-lunch reading"),
            GlucoseRecord("3", 125, MealContext.BEFORE_MEAL, "Yesterday, 06:45 PM", System.currentTimeMillis() - 86_400_000, "Pre-dinner check"),
            GlucoseRecord("4", 162, MealContext.POST_MEAL_2HR, "Yesterday, 09:00 PM", System.currentTimeMillis() - 100_000_000, "Post-dinner reading"),
            GlucoseRecord("5", 108, MealContext.FASTING, "2 days ago, 07:05 AM", System.currentTimeMillis() - 172_800_000, "Normal baseline fasting")
        )
    }

    private fun persistRecords(records: List<GlucoseRecord>) {
        val array = JSONArray()
        records.forEach { r ->
            val obj = JSONObject().apply {
                put("id", r.id)
                put("valueMgDl", r.valueMgDl)
                put("context", r.context.name)
                put("timestamp", r.timestamp)
                put("timestampMs", r.timestampMs)
                put("note", r.note)
            }
            array.put(obj)
        }
        prefs?.edit()?.putString("glucose_records", array.toString())?.apply()
    }

    private fun loadMeals(): List<MealLog> {
        val raw = prefs?.getString("meal_logs", null)
        if (raw != null) {
            try {
                val array = JSONArray(raw)
                val list = mutableListOf<MealLog>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    list.add(
                        MealLog(
                            id = obj.optString("id", System.currentTimeMillis().toString()),
                            foodDescription = obj.optString("foodDescription", ""),
                            estimatedCarbsGrams = obj.optInt("estimatedCarbsGrams", 0),
                            timestamp = obj.optString("timestamp", now()),
                            timestampMs = obj.optLong("timestampMs", System.currentTimeMillis()),
                            isPredicted = obj.optBoolean("isPredicted", false),
                            aiPrediction = obj.optString("aiPrediction", ""),
                            glycemicImpact = obj.optString("glycemicImpact", "")
                        )
                    )
                }
                if (list.isNotEmpty()) return list
            } catch (e: Exception) {
                // fallback
            }
        }
        return listOf(
            MealLog("m1", "Ugali, Sukuma Wiki & Boiled Beef", 65, "Today, 12:45 PM", System.currentTimeMillis() - 18_000_000, isPredicted = true),
            MealLog("m2", "Oat porridge & boiled egg", 35, "Today, 07:30 AM", System.currentTimeMillis() - 36_000_000, isPredicted = true),
            MealLog("m3", "Rice, Yellow beans & vegetable stew", 60, "Yesterday, 07:45 PM", System.currentTimeMillis() - 86_400_000, isPredicted = true)
        )
    }

    private fun persistMeals(meals: List<MealLog>) {
        val array = JSONArray()
        meals.forEach { m ->
            val obj = JSONObject().apply {
                put("id", m.id)
                put("foodDescription", m.foodDescription)
                put("estimatedCarbsGrams", m.estimatedCarbsGrams)
                put("timestamp", m.timestamp)
                put("timestampMs", m.timestampMs)
                put("isPredicted", m.isPredicted)
                put("aiPrediction", m.aiPrediction)
                put("glycemicImpact", m.glycemicImpact)
            }
            array.put(obj)
        }
        prefs?.edit()?.putString("meal_logs", array.toString())?.apply()
    }

    private fun loadMedications(): List<MedicationLog> {
        val raw = prefs?.getString("medications", null)
        if (raw != null) {
            try {
                val array = JSONArray(raw)
                val list = mutableListOf<MedicationLog>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    list.add(
                        MedicationLog(
                            id = obj.optString("id", System.currentTimeMillis().toString()),
                            medicationName = obj.optString("medicationName", ""),
                            dosage = obj.optString("dosage", ""),
                            timestamp = obj.optString("timestamp", now()),
                            isTaken = obj.optBoolean("isTaken", false)
                        )
                    )
                }
                if (list.isNotEmpty()) return list
            } catch (e: Exception) {
                // fallback
            }
        }
        return listOf(
            MedicationLog("med1", "Metformin", "500 mg (Twice daily)", "08:00 AM", isTaken = true),
            MedicationLog("med2", "Glimepiride", "2 mg (Morning)", "08:00 AM", isTaken = true),
            MedicationLog("med3", "Metformin", "500 mg (Dinner)", "08:00 PM", isTaken = false)
        )
    }

    private fun persistMedications(meds: List<MedicationLog>) {
        val array = JSONArray()
        meds.forEach { m ->
            val obj = JSONObject().apply {
                put("id", m.id)
                put("medicationName", m.medicationName)
                put("dosage", m.dosage)
                put("timestamp", m.timestamp)
                put("isTaken", m.isTaken)
            }
            array.put(obj)
        }
        prefs?.edit()?.putString("medications", array.toString())?.apply()
    }

    // ── Public Mutators (Reactive + Durable) ──────────────────────────────────

    fun updateProfile(profile: PatientProfile) {
        _patientProfile.value = profile
        persistProfile(profile)
    }

    fun updatePhysicianNotes(notes: String) {
        _physicianNotes.value = notes.trim()
        prefs?.edit()?.putString("physician_notes", notes.trim())?.apply()
    }

    fun addGlucoseReading(valueMgDl: Int, context: MealContext, note: String) {
        val newRecord = GlucoseRecord(
            id = System.currentTimeMillis().toString(),
            valueMgDl = valueMgDl,
            context = context,
            timestamp = now(),
            timestampMs = System.currentTimeMillis(),
            note = note
        )
        _glucoseRecords.update { current ->
            val updated = listOf(newRecord) + current
            persistRecords(updated)
            updated
        }
    }

    fun addMeal(description: String, carbsGrams: Int) {
        val newMeal = MealLog(
            id = System.currentTimeMillis().toString(),
            foodDescription = description,
            estimatedCarbsGrams = carbsGrams,
            timestamp = now(),
            timestampMs = System.currentTimeMillis(),
            isPredicted = true
        )
        _mealLogs.update { current ->
            val updated = listOf(newMeal) + current
            persistMeals(updated)
            updated
        }
    }

    fun toggleMedication(id: String) {
        _medicationLogs.update { current ->
            val updated = current.map { if (it.id == id) it.copy(isTaken = !it.isTaken) else it }
            persistMedications(updated)
            updated
        }
    }

    fun addMedication(name: String, dosage: String, schedule: String = "Daily") {
        val newMed = MedicationLog(
            id = System.currentTimeMillis().toString(),
            medicationName = name.trim(),
            dosage = "$dosage ($schedule)".trim(),
            timestamp = now(),
            isTaken = false
        )
        _medicationLogs.update { current ->
            val updated = current + listOf(newMed)
            persistMedications(updated)
            updated
        }
    }

    fun deleteMedication(id: String) {
        _medicationLogs.update { current ->
            val updated = current.filter { it.id != id }
            persistMedications(updated)
            updated
        }
    }

    suspend fun generateAiPhysicianAssessment(): String {
        val profile = _patientProfile.value
        val records = _glucoseRecords.value
        val meds = _medicationLogs.value
        val meals = _mealLogs.value

        val total = records.size
        val mean = if (total > 0) records.map { it.valueMgDl }.average().toInt() else 120
        val inRange = records.count { it.valueMgDl in 70..140 }
        val tirPercent = if (total > 0) (inRange * 100) / total else 85
        val highs = records.count { it.valueMgDl > 180 }
        val lows = records.count { it.valueMgDl < 70 }
        val estA1c = ((mean + 46.7f) / 28.7f)
        val medAdherence = if (meds.isEmpty()) 100 else (meds.count { it.isTaken } * 100) / meds.size

        val prompt = "Patient: ${profile.name}, Age ${profile.age}. Cohort: ${profile.cohort} at ${profile.hospitalClinic}. 7-day Telemetry Summary: Total logged readings: $total. Mean Blood Glucose: $mean mg/dL (Est. HbA1c: ${"%.1f".format(estA1c)}%). Time In Range (70-140 mg/dL): $tirPercent%. High readings (>180 mg/dL): $highs. Hypoglycemic events (<70 mg/dL): $lows. Prescribed medications: ${meds.joinToString { "${it.medicationName} ${it.dosage}" }}. Medication Adherence: $medAdherence%. Recent logged meals: ${meals.take(3).joinToString { it.foodDescription }}. Formulate an articulate, professional physician assessment and clinical recommendations based on ResearchKit GlucoSuccess and ADA clinical protocols."

        val note = NvidiaAiService.generatePhysicianAssessment(
            telemetryPrompt = prompt,
            fallbackNote = generateDynamicClinicalNotes()
        )
        updatePhysicianNotes(note)
        return note
    }

    fun generateDynamicClinicalNotes(): String {
        val profile = _patientProfile.value
        val records = _glucoseRecords.value
        val meds = _medicationLogs.value
        val meals = _mealLogs.value

        val total = records.size
        val mean = if (total > 0) records.map { it.valueMgDl }.average().toInt() else 120
        val inRange = records.count { it.valueMgDl in 70..140 }
        val tirPercent = if (total > 0) (inRange * 100) / total else 85
        val aboveRange = records.count { it.valueMgDl > 140 }
        val highs180 = records.count { it.valueMgDl > 180 }
        val lows70 = records.count { it.valueMgDl < 70 }
        val estA1c = ((mean + 46.7f) / 28.7f)

        val medAdherence = if (meds.isEmpty()) 100 else (meds.count { it.isTaken } * 100) / meds.size

        val sb = StringBuilder()
        sb.append("Clinical Evaluation for ${profile.name} (Age ${profile.age}, ID: ${profile.patientId}): ")
        sb.append("Over $total recorded telemetry readings, the patient demonstrates a mean glucose of ${mean} mg/dL, yielding an estimated HbA1c of ${"%.1f".format(estA1c)}%. ")

        if (tirPercent >= 70) {
            sb.append("Overall glycemic stability meets international clinical consensus with $tirPercent% Time-in-Range (standard benchmark >= 70%). ")
        } else {
            sb.append("Glycemic control is sub-target with $tirPercent% Time-in-Range, indicating elevated glycemic variability and post-prandial exposure. ")
        }

        if (lows70 > 0) {
            sb.append("CRITICAL: $lows70 hypoglycemic episode(s) (<70 mg/dL) recorded. Prompt review of sulfonylurea dosing or fasting intervals is strongly indicated to avert acute neuroglycopenia. ")
        } else {
            sb.append("Hypoglycemia risk remains well managed with zero recorded readings below 70 mg/dL. ")
        }

        if (highs180 > 0) {
            sb.append("Recurrent post-prandial hyperglycemia observed ($highs180 excursion(s) exceeding 180 mg/dL). Per ResearchKit GlucoSuccess study findings, immediate initiation of a 15-20 minute light post-meal ambulation is recommended to stimulate non-insulin GLUT-4 muscular glucose uptake, paired with dietary carbohydrate portion division. ")
        } else if (aboveRange > 0) {
            sb.append("Minor post-prandial elevations observed ($aboveRange readings between 141-180 mg/dL). Emphasize soluble fiber intake before starches. ")
        }

        if (meds.isNotEmpty()) {
            if (medAdherence >= 80) {
                sb.append("Medication adherence is robust at $medAdherence% across prescribed regimens (${meds.joinToString { it.medicationName }}). Maintain current pharmacotherapy. ")
            } else {
                sb.append("Medication adherence is suboptimal ($medAdherence%). Clinical reinforcement of daily medication timing is required. ")
            }
        }

        sb.append("Target follow-up: Continue daily meal and 2-hour post-prandial telemetry logging for longitudinal cohort evaluation.")

        return sb.toString()
    }

    fun generateClinicalDoctorSummary(): ClinicalDoctorSummary {
        val profile = _patientProfile.value
        val records = _glucoseRecords.value
        val total = records.size
        val mean = if (total > 0) records.map { it.valueMgDl }.average().toInt() else 120
        val inRange = records.count { it.valueMgDl in 70..140 }
        val aboveRange = records.count { it.valueMgDl > 140 }
        val belowRange = records.count { it.valueMgDl < 70 }
        val tirPercent = if (total > 0) (inRange * 100) / total else 85
        val tarPercent = if (total > 0) (aboveRange * 100) / total else 15
        val tbrPercent = if (total > 0) (belowRange * 100) / total else 0
        val estA1c = ((mean + 46.7f) / 28.7f)

        val notes = if (_physicianNotes.value.isNotBlank()) {
            _physicianNotes.value
        } else {
            generateDynamicClinicalNotes()
        }

        return ClinicalDoctorSummary(
            patientId = profile.patientId,
            participantStudyCohort = "${profile.cohort} - ${profile.hospitalClinic}",
            reportingPeriod = "Past 7 Days",
            totalReadings = total,
            meanGlucoseMgDl = mean,
            estimatedHbA1cPercent = String.format("%.1f", estA1c).toFloat(),
            timeInRangePercent = tirPercent,
            timeAboveRangePercent = tarPercent,
            timeBelowRangePercent = tbrPercent,
            medicationAdherencePercent = run {
                val meds = _medicationLogs.value
                if (meds.isEmpty()) 100
                else (meds.count { it.isTaken } * 100) / meds.size
            },
            loggedMealsCount = _mealLogs.value.size,
            clinicalRecommendationNotes = notes
        )
    }
}
