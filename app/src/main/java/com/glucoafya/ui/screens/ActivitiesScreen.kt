package com.glucoafya.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.glucoafya.data.model.*
import com.glucoafya.data.repository.GlucoseRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// ── ActivitiesScreen ──────────────────────────────────────────────────────────

@Composable
fun ActivitiesScreen(
    repository: GlucoseRepository,
    onNavigateToAiPredictor: () -> Unit
) {
    val scope             = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val medications by repository.medications.collectAsState(initial = emptyList())
    val mealLogs    by repository.mealLogs.collectAsState(initial = emptyList())

    var showAddMedicationDialog by remember { mutableStateOf(false) }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── Screen title ──────────────────────────────────────────────────
            item {
                Text(
                    text = "Activities",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // ── Medications section ───────────────────────────────────────────
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Medications Today",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = { showAddMedicationDialog = true }) {
                        Text("Add Medication")
                    }
                }
            }

            if (medications.isEmpty()) {
                item {
                    Text(
                        text = "No medications added. Tap 'Add Medication' to track your prescriptions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = true
                    )
                }
            } else {
                items(medications, key = { it.id }) { med ->
                    MedicationCard(
                        medication = med,
                        onToggle = {
                            scope.launch { repository.toggleMedication(med) }
                        }
                    )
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

            val recentMeals = mealLogs.sortedByDescending { it.timestamp }.take(5)
            if (recentMeals.isEmpty()) {
                item {
                    Text(
                        text = "No meals logged yet. Use the button below to log a meal with AI analysis.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = true
                    )
                }
            } else {
                items(recentMeals, key = { it.id }) { meal ->
                    MealCard(meal = meal)
                }
            }

            // ── Log Meal CTA button ───────────────────────────────────────────
            item {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onNavigateToAiPredictor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Log New Meal with AI")
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    // ── Add Medication dialog ─────────────────────────────────────────────────
    if (showAddMedicationDialog) {
        AddMedicationDialog(
            onDismiss = { showAddMedicationDialog = false },
            onAdd     = { name ->
                scope.launch {
                    // Insert a new medication entry via the DAO-backed repository path.
                    // Repository does not expose a standalone addMedication function, so
                    // we reuse ensureDefaultMedications pattern — instead we call toggleMedication
                    // with a fresh entity. Because toggleMedication requires an existing id we
                    // insert through the shared helper below.
                    insertMedication(repository, name)
                    showAddMedicationDialog = false
                    snackbarHostState.showSnackbar("Medication added")
                }
            }
        )
    }
}

// ── Medication card ───────────────────────────────────────────────────────────

@Composable
private fun MedicationCard(
    medication: MedicationLog,
    onToggle: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = medication.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = true
                )
                Spacer(Modifier.height(4.dp))
                if (medication.taken) {
                    Text(
                        text = "Taken at ${formatTime(medication.doseTime)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = "Not yet taken",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = medication.taken,
                onCheckedChange = { onToggle() }
            )
        }
    }
}

// ── Meal card ─────────────────────────────────────────────────────────────────

@Composable
private fun MealCard(meal: MealLog) {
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
                text = "Estimated carbs: ~${meal.estimatedCarbs}g",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (meal.aiPrediction.isNotBlank()) {
                Text(
                    text = "AI Prediction: ${meal.aiPrediction}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = true
                )
                if (meal.glycemicImpact.isNotBlank()) {
                    Text(
                        text = "Glycemic Impact: ${meal.glycemicImpact}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = formatTimestampActivities(meal.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ── Add Medication dialog ─────────────────────────────────────────────────────

@Composable
private fun AddMedicationDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    var medName      by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Medication") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                OutlinedTextField(
                    value = medName,
                    onValueChange = { medName = it; errorMessage = null },
                    label = { Text("Medication name") },
                    placeholder = { Text("e.g. Metformin 500mg") },
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (medName.isBlank()) {
                    errorMessage = "Please enter a medication name"
                } else {
                    onAdd(medName.trim())
                }
            }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ── Helpers ───────────────────────────────────────────────────────────────────

private fun formatTime(ts: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))

private fun formatTimestampActivities(ts: Long): String {
    val now = Calendar.getInstance()
    val cal = Calendar.getInstance().also { it.timeInMillis = ts }
    return if (now.get(Calendar.DATE) == cal.get(Calendar.DATE) &&
               now.get(Calendar.MONTH) == cal.get(Calendar.MONTH) &&
               now.get(Calendar.YEAR) == cal.get(Calendar.YEAR)) {
        "Today " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))
    } else {
        SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(ts))
    }
}

private suspend fun insertMedication(repository: GlucoseRepository, name: String) {
    repository.addMedication(name)
}
