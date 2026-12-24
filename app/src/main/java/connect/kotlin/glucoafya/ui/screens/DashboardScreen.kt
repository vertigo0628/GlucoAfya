package connect.kotlin.glucoafya.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import connect.kotlin.glucoafya.data.model.GlucoseRecord
import connect.kotlin.glucoafya.data.model.GlucoseStatus
import connect.kotlin.glucoafya.data.model.MealContext
import connect.kotlin.glucoafya.data.model.PatientProfile
import connect.kotlin.glucoafya.ui.components.GlucoseTrendChart
import connect.kotlin.glucoafya.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    records: List<GlucoseRecord>,
    patientProfile: PatientProfile = PatientProfile(),
    onAddReading: (Int, MealContext, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    // ── Live computed stats from actual data ──────────────────────────────────
    val latest = records.firstOrNull()
    val meanGlucose = if (records.isEmpty()) 0 else records.map { it.valueMgDl }.average().toInt()
    val inRange = records.count { it.valueMgDl in 70..140 }
    val tirPercent = if (records.isEmpty()) 0 else (inRange * 100) / records.size
    val estHba1cStr = if (meanGlucose > 0)
        String.format("%.1f%%", (meanGlucose + 46.7) / 28.7)
    else "--"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        // ── Header ────────────────────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GlucoAfya · ${patientProfile.name}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = TextPrimary,
                    softWrap = true
                )
                Text(
                    text = "${patientProfile.patientId} · ${patientProfile.cohort}",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    softWrap = true
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealPrimary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text("+ Log Reading", fontSize = 12.sp)
            }
        }

        // ── Latest Reading card ───────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .background(SlateSurface, RoundedCornerShape(8.dp))
                .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LATEST READING",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary,
                        letterSpacing = 1.sp
                    )
                    if (latest != null) {
                        val (statusText, statusColor, statusBg) = when (latest.status) {
                            GlucoseStatus.LOW      -> Triple("Low", StatusAlert, StatusAlertBg)
                            GlucoseStatus.NORMAL   -> Triple("Normal", StatusNormal, StatusNormalBg)
                            GlucoseStatus.ELEVATED -> Triple("Elevated", StatusWarning, StatusWarningBg)
                            GlucoseStatus.HIGH     -> Triple("High", StatusAlert, StatusAlertBg)
                        }
                        Box(
                            modifier = Modifier
                                .wrapContentSize()
                                .background(statusBg, RoundedCornerShape(4.dp))
                                .border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = statusText,
                                color = statusColor,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (latest != null) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${latest.valueMgDl}",
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "mg/dL",
                            fontSize = 16.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                    Text(
                        text = "${latest.context.name.replace('_', ' ')} - ${latest.timestamp}",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        softWrap = true
                    )
                    if (latest.note.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = latest.note,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            softWrap = true
                        )
                    }
                } else {
                    Text(
                        text = "-- mg/dL",
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "No readings yet. Tap '+ Log Blood Sugar' to get started.",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        softWrap = true
                    )
                }
            }
        }

        // ── 7-Day Trend Chart ─────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .background(SlateSurface, RoundedCornerShape(8.dp))
                .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Glucose Trend (7-Day)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = "Target: 70-180 mg/dL",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.height(12.dp))
                // Chart manages its own canvas height - no fixed Box wrapper needed
                val sevenDaysAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
                GlucoseTrendChart(
                    records = records.filter { it.timestampMs >= sevenDaysAgo },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // ── Metric Tiles row ──────────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                title = "Time In Range",
                value = if (records.isNotEmpty()) "$tirPercent%" else "--",
                subtitle = "Target > 70%",
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                title = "Est. HbA1c",
                value = estHba1cStr,
                subtitle = "Nathan equation",
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                title = "Mean Glucose",
                value = if (meanGlucose > 0) "$meanGlucose" else "--",
                subtitle = "mg/dL average",
                modifier = Modifier.weight(1f)
            )
        }

        // ── Recent Readings list ──────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .background(SlateSurface, RoundedCornerShape(8.dp))
                .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Text(
                    text = "Recent Readings",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )
                Spacer(Modifier.height(10.dp))

                if (records.isEmpty()) {
                    Text(
                        text = "No readings logged yet.",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        softWrap = true
                    )
                } else {
                    records.take(5).forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = SlateBorder,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        ReadingRow(record = item)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }

    // ── Add Reading Dialog ────────────────────────────────────────────────────
    if (showAddDialog) {
        AddReadingDialog(
            onDismiss = { showAddDialog = false },
            onSave = { value, context, note ->
                onAddReading(value, context, note)
                showAddDialog = false
            }
        )
    }
}

// ── ReadingRow ─────────────────────────────────────────────────────────────────

@Composable
private fun ReadingRow(record: GlucoseRecord) {
    val statusColor = when (record.status) {
        GlucoseStatus.LOW      -> StatusAlert
        GlucoseStatus.NORMAL   -> StatusNormal
        GlucoseStatus.ELEVATED -> StatusWarning
        GlucoseStatus.HIGH     -> StatusAlert
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${record.valueMgDl} mg/dL",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = TextPrimary
            )
            Text(
                text = "${record.context.name.replace('_', ' ')} - ${record.timestamp}",
                fontSize = 12.sp,
                color = TextSecondary,
                softWrap = true
            )
            if (record.note.isNotBlank()) {
                Text(
                    text = record.note,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    softWrap = true
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = record.status.name,
            color = statusColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp
        )
    }
}

// ── MetricTile ────────────────────────────────────────────────────────────────

@Composable
private fun MetricTile(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .wrapContentHeight()
            .background(SlateSurface, RoundedCornerShape(8.dp))
            .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                fontSize = 11.sp,
                color = TextSecondary,
                fontWeight = FontWeight.Medium,
                softWrap = true
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                softWrap = true
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = TextSecondary,
                softWrap = true
            )
        }
    }
}

// ── Add Reading Dialog ────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddReadingDialog(
    onDismiss: () -> Unit,
    onSave: (Int, MealContext, String) -> Unit
) {
    var inputMgDl by remember { mutableStateOf("") }
    var selectedContext by remember { mutableStateOf(MealContext.FASTING) }
    var noteInput by remember { mutableStateOf("") }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .background(SlateSurface, RoundedCornerShape(8.dp))
                .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Log Blood Sugar Reading",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimary
                )

                OutlinedTextField(
                    value = inputMgDl,
                    onValueChange = { inputMgDl = it.filter { c -> c.isDigit() }; errorMsg = "" },
                    label = { Text("Blood Glucose (mg/dL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = errorMsg.isNotEmpty(),
                    supportingText = if (errorMsg.isNotEmpty()) {{ Text(errorMsg) }} else null,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedContext.name.replace('_', ' '),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Measurement Context") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        MealContext.entries.forEach { ctx ->
                            DropdownMenuItem(
                                text = { Text(ctx.name.replace('_', ' ')) },
                                onClick = { selectedContext = ctx; dropdownExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val v = inputMgDl.trim().toIntOrNull()
                            if (v == null || v <= 0) {
                                errorMsg = "Enter a valid glucose value"
                            } else {
                                onSave(v, selectedContext, noteInput.trim())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Text("Save", color = Color.White)
                    }
                }
            }
        }
    }
}
