package com.glucoafya.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.glucoafya.data.model.*
import com.glucoafya.data.repository.GlucoseRepository
import com.glucoafya.data.repository.NvidiaAiService
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// ── DoctorSummaryScreen ───────────────────────────────────────────────────────

@Composable
fun DoctorSummaryScreen(repository: GlucoseRepository) {
    val context           = LocalContext.current
    val scope             = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val glucoseRecords by repository.glucoseRecords.collectAsState(initial = emptyList())
    val mealLogs       by repository.mealLogs.collectAsState(initial = emptyList())
    val medications    by repository.medications.collectAsState(initial = emptyList())

    val summary by remember(glucoseRecords, mealLogs, medications) {
        derivedStateOf {
            repository.generateDoctorSummary(glucoseRecords, mealLogs, medications)
        }
    }

    var clinicalNotes by remember { mutableStateOf<String?>(null) }
    var notesLoading  by remember { mutableStateOf(false) }

    // Load AI clinical notes once data is available
    LaunchedEffect(glucoseRecords.size, mealLogs.size) {
        if (glucoseRecords.isNotEmpty() && clinicalNotes == null && !notesLoading) {
            notesLoading = true
            val notePrompt = buildNotePrompt(summary)
            val latestGlucose = glucoseRecords.maxByOrNull { it.timestamp }?.valueMgDl ?: 100
            val result = NvidiaAiService.predictGlycemicImpact(notePrompt, latestGlucose)
            result.fold(
                onSuccess = { clinicalNotes = it.recommendation },
                onFailure = { clinicalNotes = "Unable to generate clinical notes at this time." }
            )
            notesLoading = false
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── Screen title ──────────────────────────────────────────────────
            item {
                Text(
                    text = "Doctor Summary",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Share this summary with your healthcare provider.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = true
                )
            }

            // ── Summary metrics card ──────────────────────────────────────────
            item {
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        Text(
                            text = "Generated: ${formatDate(summary.generatedAt)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))

                        SummaryMetricRow("Average Glucose", "%.1f mg/dL".format(summary.avgGlucose))
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        SummaryMetricRow("Estimated HbA1c", "%.1f%%".format(summary.hba1cEstimate))
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        SummaryMetricRow("Time in Range (70-140)", "%.0f%%".format(summary.timeInRange))
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        SummaryMetricRow("Total Readings", "${summary.totalReadings}")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        SummaryMetricRow("High Readings (>140)", "${summary.highReadings}")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        SummaryMetricRow("Low Readings (<70)", "${summary.lowReadings}")
                    }
                }
            }

            // ── Medications section ───────────────────────────────────────────
            item {
                Text(
                    text = "Medications",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (medications.isEmpty()) {
                item {
                    Text(
                        text = "No medications recorded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(medications, key = { it.id }) { med ->
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = med.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (med.taken) "Taken" else "Not taken",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (med.taken) "Yes" else "No",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (med.taken) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // ── Recent Meals section ──────────────────────────────────────────
            item {
                Text(
                    text = "Recent Meals",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            val recentMeals = summary.mealLogs.sortedByDescending { it.timestamp }.take(5)
            if (recentMeals.isEmpty()) {
                item {
                    Text(
                        text = "No meals recorded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(recentMeals, key = { it.id }) { meal ->
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = meal.description,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                softWrap = true
                            )
                            Text(
                                text = "Carbs: ~${meal.estimatedCarbs}g",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (meal.aiPrediction.isNotBlank()) {
                                Text(
                                    text = "AI Prediction: ${meal.aiPrediction} (${meal.glycemicImpact})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    softWrap = true
                                )
                            }
                            Text(
                                text = formatDate(meal.timestamp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // ── Clinical Notes section ────────────────────────────────────────
            item {
                Text(
                    text = "Clinical Notes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        when {
                            notesLoading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                    Text(
                                        text = "Generating clinical notes...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            clinicalNotes != null -> {
                                Text(
                                    text = clinicalNotes!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    softWrap = true
                                )
                            }
                            else -> {
                                Text(
                                    text = "Record glucose readings to generate AI clinical notes.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // ── Action buttons ────────────────────────────────────────────────
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Share Summary
                    Button(
                        onClick = {
                            val text = buildSummaryText(summary, clinicalNotes)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "GlucoAfya Doctor Summary")
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Share Summary")
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Share Summary")
                    }

                    // Export JSON
                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "GlucoAfya Data Export (JSON)")
                                putExtra(Intent.EXTRA_TEXT, summary.rawJson)
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Export JSON")
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Export JSON")
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

// ── Metric row composable ─────────────────────────────────────────────────────

@Composable
private fun SummaryMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            softWrap = true
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// ── Text builders ─────────────────────────────────────────────────────────────

private fun buildSummaryText(summary: DoctorSummary, clinicalNotes: String?): String {
    val sb = StringBuilder()
    sb.appendLine("GlucoAfya Doctor Summary")
    sb.appendLine("Generated: ${formatDate(summary.generatedAt)}")
    sb.appendLine()
    sb.appendLine("--- Metrics ---")
    sb.appendLine("Average Glucose:    %.1f mg/dL".format(summary.avgGlucose))
    sb.appendLine("Estimated HbA1c:    %.1f%%".format(summary.hba1cEstimate))
    sb.appendLine("Time in Range:      %.0f%%".format(summary.timeInRange))
    sb.appendLine("Total Readings:     ${summary.totalReadings}")
    sb.appendLine("High Readings:      ${summary.highReadings}")
    sb.appendLine("Low Readings:       ${summary.lowReadings}")
    sb.appendLine()
    sb.appendLine("--- Medications ---")
    summary.medications.forEach { med ->
        sb.appendLine("${med.name}: ${if (med.taken) "Taken" else "Not taken"}")
    }
    sb.appendLine()
    sb.appendLine("--- Recent Meals ---")
    summary.mealLogs.sortedByDescending { it.timestamp }.take(5).forEach { meal ->
        sb.appendLine("${meal.description} (~${meal.estimatedCarbs}g carbs)")
        if (meal.aiPrediction.isNotBlank()) {
            sb.appendLine("  AI Prediction: ${meal.aiPrediction} (${meal.glycemicImpact})")
        }
    }
    if (!clinicalNotes.isNullOrBlank()) {
        sb.appendLine()
        sb.appendLine("--- Clinical Notes ---")
        sb.appendLine(clinicalNotes)
    }
    return sb.toString()
}

private fun buildNotePrompt(summary: DoctorSummary): String =
    "Patient diabetes summary: Average glucose ${summary.avgGlucose.toInt()} mg/dL, " +
    "estimated HbA1c ${summary.hba1cEstimate.format(1)}%, " +
    "time in range ${summary.timeInRange.toInt()}%, " +
    "${summary.totalReadings} total readings, " +
    "${summary.highReadings} high, ${summary.lowReadings} low. " +
    "Write one clinical summary paragraph for a physician."

private fun Double.format(decimals: Int) = "%.${decimals}f".format(this)

private fun formatDate(ts: Long): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(ts))
