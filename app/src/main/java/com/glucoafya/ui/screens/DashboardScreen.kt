package com.glucoafya.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.glucoafya.data.model.*
import com.glucoafya.data.repository.GlucoseRepository
import com.glucoafya.ui.components.GlucoseChartVico
import com.glucoafya.ui.components.GlucoseReadingRow
import com.glucoafya.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// ── DashboardScreen ───────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(repository: GlucoseRepository) {
    val glucoseRecords by repository.glucoseRecords.collectAsState(initial = emptyList())

    val snackbarHostState = remember { SnackbarHostState() }
    val scope             = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }

    // Computed stats from real records
    val meanGlucose  = if (glucoseRecords.isEmpty()) 0
                       else glucoseRecords.map { it.valueMgDl }.average().toInt()
    val inRange      = glucoseRecords.count { it.valueMgDl in 70..140 }
    val tirPercent   = if (glucoseRecords.isEmpty()) 0
                       else (inRange * 100) / glucoseRecords.size
    val estHba1c     = if (meanGlucose > 0)
                           String.format("%.1f", (meanGlucose + 46.7) / 28.7)
                       else "--"

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        LazyColumn(
            modifier       = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── Current Glucose card ──────────────────────────────────────────
            item {
                val latest = glucoseRecords.maxByOrNull { it.timestamp }
                CurrentGlucoseCard(
                    record      = latest,
                    onAddReading = { showAddDialog = true }
                )
            }

            // ── 7-Day Trend chart card ────────────────────────────────────────
            item {
                val sevenDaysAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
                val chartRecords = glucoseRecords.filter { it.timestamp >= sevenDaysAgo }
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text       = "7-Day Trend",
                            style      = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color      = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        GlucoseChartVico(
                            records  = chartRecords,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // ── Metrics row (3 tiles) ─────────────────────────────────────────
            item {
                Row(
                    modifier            = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricCard(
                        label    = "Avg Glucose",
                        value    = if (meanGlucose > 0) "$meanGlucose" else "--",
                        unit     = if (meanGlucose > 0) "mg/dL" else "",
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label    = "Time in Range",
                        value    = if (glucoseRecords.isNotEmpty()) "$tirPercent" else "--",
                        unit     = if (glucoseRecords.isNotEmpty()) "%" else "",
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label    = "Est. HbA1c",
                        value    = estHba1c,
                        unit     = if (estHba1c != "--") "%" else "",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ── Recent Readings header ────────────────────────────────────────
            item {
                Text(
                    text       = "Recent Readings",
                    style      = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color      = MaterialTheme.colorScheme.onBackground,
                    modifier   = Modifier.padding(top = 4.dp)
                )
            }

            // ── Reading rows (last 5) ─────────────────────────────────────────
            val recentReadings = glucoseRecords.sortedByDescending { it.timestamp }.take(5)
            if (recentReadings.isEmpty()) {
                item {
                    Text(
                        text     = "No readings recorded yet. Tap 'Add Reading' to begin.",
                        style    = MaterialTheme.typography.bodyMedium,
                        color    = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = true
                    )
                }
            } else {
                items(recentReadings, key = { it.id }) { record ->
                    GlucoseReadingRow(record = record)
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    // ── Add Reading dialog ────────────────────────────────────────────────────
    if (showAddDialog) {
        AddReadingDialog(
            onDismiss = { showAddDialog = false },
            onSave    = { value, ctx, notes ->
                scope.launch {
                    repository.addGlucoseReading(value, ctx, notes)
                    showAddDialog = false
                    snackbarHostState.showSnackbar("Reading saved")
                }
            }
        )
    }
}

// ── Current Glucose card ──────────────────────────────────────────────────────

@Composable
private fun CurrentGlucoseCard(
    record: GlucoseRecord?,
    onAddReading: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text  = "Current Glucose",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                softWrap = true
            )
            Spacer(Modifier.height(8.dp))

            if (record != null) {
                val status = GlucoseStatus.fromValue(record.valueMgDl)
                Text(
                    text       = "${record.valueMgDl} mg/dL",
                    style      = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color      = MaterialTheme.colorScheme.onSurface,
                    softWrap   = true
                )
                Spacer(Modifier.height(4.dp))
                // Status badge — wrapContentSize, never fixed width
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                    color = statusBadgeBackground(status),
                    modifier = Modifier.wrapContentSize()
                ) {
                    Text(
                        text     = statusLabel(status),
                        style    = MaterialTheme.typography.labelMedium,
                        color    = statusColor(status),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        softWrap = true
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text     = formatTimestamp(record.timestamp),
                    style    = MaterialTheme.typography.bodySmall,
                    color    = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = true
                )
            } else {
                Text(
                    text       = "-- mg/dL",
                    style      = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color      = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap   = true
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text     = "No readings yet",
                    style    = MaterialTheme.typography.bodyMedium,
                    color    = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = true
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(onClick = onAddReading) {
                    Icon(
                        imageVector    = Icons.Default.Add,
                        contentDescription = null,
                        modifier       = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Add Reading")
                }
            }
        }
    }
}

// ── Metric card ───────────────────────────────────────────────────────────────

@Composable
private fun MetricCard(
    label: String,
    value: String,
    unit: String = "",
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.wrapContentHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment      = Alignment.Bottom,
                horizontalArrangement  = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text       = value,
                    style      = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color      = MaterialTheme.colorScheme.onSurface,
                    softWrap   = true
                )
                if (unit.isNotEmpty()) {
                    Text(
                        text     = unit,
                        style    = MaterialTheme.typography.bodySmall,
                        color    = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp),
                        softWrap = true
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text     = label,
                style    = MaterialTheme.typography.bodySmall,
                color    = MaterialTheme.colorScheme.onSurfaceVariant,
                softWrap = true
            )
        }
    }
}

// ── Add Reading dialog ────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddReadingDialog(
    onDismiss: () -> Unit,
    onSave: (Int, GlucoseContext, String) -> Unit
) {
    var glucoseText  by remember { mutableStateOf("") }
    var selectedCtx  by remember { mutableStateOf(GlucoseContext.RANDOM) }
    var notes        by remember { mutableStateOf("") }
    var ctxExpanded  by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Glucose Reading") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value           = glucoseText,
                    onValueChange   = { glucoseText = it; errorMessage = null },
                    label           = { Text("Glucose (mg/dL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError         = errorMessage != null,
                    supportingText  = errorMessage?.let { { Text(it) } },
                    modifier        = Modifier.fillMaxWidth(),
                    singleLine      = true
                )

                ExposedDropdownMenuBox(
                    expanded        = ctxExpanded,
                    onExpandedChange = { ctxExpanded = it }
                ) {
                    OutlinedTextField(
                        value         = contextLabel(selectedCtx),
                        onValueChange = {},
                        readOnly      = true,
                        label         = { Text("Context") },
                        trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ctxExpanded) },
                        modifier      = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded        = ctxExpanded,
                        onDismissRequest = { ctxExpanded = false }
                    ) {
                        GlucoseContext.entries.forEach { ctx ->
                            DropdownMenuItem(
                                text    = { Text(contextLabel(ctx)) },
                                onClick = { selectedCtx = ctx; ctxExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value         = notes,
                    onValueChange = { notes = it },
                    label         = { Text("Notes (optional)") },
                    modifier      = Modifier.fillMaxWidth(),
                    maxLines      = 3
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val value = glucoseText.trim().toIntOrNull()
                if (value == null || value <= 0) {
                    errorMessage = "Enter a valid glucose value"
                } else {
                    onSave(value, selectedCtx, notes.trim())
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ── Helpers ───────────────────────────────────────────────────────────────────

@Composable
private fun statusColor(status: GlucoseStatus) = when (status) {
    GlucoseStatus.LOW       -> GlucoseLow
    GlucoseStatus.NORMAL    -> GlucoseNormal
    GlucoseStatus.HIGH      -> GlucoseHigh
    GlucoseStatus.VERY_HIGH -> GlucoseVeryHigh
}

@Composable
private fun statusBadgeBackground(status: GlucoseStatus) = when (status) {
    GlucoseStatus.LOW       -> androidx.compose.ui.graphics.Color(0xFFBBDEFB)
    GlucoseStatus.NORMAL    -> androidx.compose.ui.graphics.Color(0xFFC8E6C9)
    GlucoseStatus.HIGH      -> androidx.compose.ui.graphics.Color(0xFFFFE0B2)
    GlucoseStatus.VERY_HIGH -> androidx.compose.ui.graphics.Color(0xFFFFCDD2)
}

private fun statusLabel(status: GlucoseStatus) = when (status) {
    GlucoseStatus.LOW       -> "Low"
    GlucoseStatus.NORMAL    -> "Normal"
    GlucoseStatus.HIGH      -> "High"
    GlucoseStatus.VERY_HIGH -> "Very High"
}

private fun contextLabel(ctx: GlucoseContext) = when (ctx) {
    GlucoseContext.FASTING      -> "Fasting"
    GlucoseContext.BEFORE_MEAL  -> "Before Meal"
    GlucoseContext.AFTER_MEAL   -> "After Meal"
    GlucoseContext.BEDTIME      -> "Bedtime"
    GlucoseContext.RANDOM       -> "Random"
}

private fun formatTimestamp(ts: Long): String {
    val now = Calendar.getInstance()
    val cal = Calendar.getInstance().also { it.timeInMillis = ts }
    return if (now.get(Calendar.DATE)  == cal.get(Calendar.DATE)  &&
               now.get(Calendar.MONTH) == cal.get(Calendar.MONTH) &&
               now.get(Calendar.YEAR)  == cal.get(Calendar.YEAR)) {
        "Today " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))
    } else {
        SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(ts))
    }
}
