package connect.kotlin.glucoafya.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import connect.kotlin.glucoafya.data.model.MedicationLog
import connect.kotlin.glucoafya.data.model.PatientProfile
import connect.kotlin.glucoafya.ui.theme.*

@Composable
fun ProfileScreen(
    profile: PatientProfile,
    medications: List<MedicationLog> = emptyList(),
    onSaveProfile: (PatientProfile) -> Unit,
    onAddMedication: (String, String, String) -> Unit,
    onDeleteMedication: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isEditing by remember { mutableStateOf(false) }

    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var patientId by remember(profile.patientId) { mutableStateOf(profile.patientId) }
    var cohort by remember(profile.cohort) { mutableStateOf(profile.cohort) }
    var hospital by remember(profile.hospitalClinic) { mutableStateOf(profile.hospitalClinic) }
    var age by remember(profile.age) { mutableStateOf(profile.age) }
    var targetMin by remember(profile.targetRangeMin) { mutableStateOf(profile.targetRangeMin.toString()) }
    var targetMax by remember(profile.targetRangeMax) { mutableStateOf(profile.targetRangeMax.toString()) }
    var signatureName by remember(profile.signatureName) { mutableStateOf(profile.signatureName) }
    var signatureDate by remember(profile.signatureDate) { mutableStateOf(profile.signatureDate) }

    var showAddMedDialog by remember { mutableStateOf(false) }

    fun commitProfileChanges() {
        val updated = profile.copy(
            name = name.trim().ifBlank { "Patient" },
            patientId = patientId.trim().ifBlank { "GA-0000" },
            cohort = cohort.trim().ifBlank { "Type 2 Diabetes Study Cohort" },
            hospitalClinic = hospital.trim().ifBlank { "Kenyatta National Hospital" },
            age = age.trim().ifBlank { "45" },
            targetRangeMin = targetMin.toIntOrNull() ?: 70,
            targetRangeMax = targetMax.toIntOrNull() ?: 140,
            signatureName = signatureName.trim().ifBlank { name.trim() },
            signatureDate = signatureDate.ifBlank { "20 Nov 2026" },
            isConsentSigned = true
        )
        onSaveProfile(updated)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Patient Header with "Edit Profile" / "Done" Toggle Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .background(SlateSurface, RoundedCornerShape(8.dp))
                .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PATIENT PROFILE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealPrimary,
                        letterSpacing = 1.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isEditing) name.ifBlank { "Patient Record" } else profile.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        softWrap = true
                    )
                    Text(
                        text = "ID: ${if (isEditing) patientId else profile.patientId} · Age: ${if (isEditing) age else profile.age}y",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                // Edit Profile / Done action
                if (isEditing) {
                    Button(
                        onClick = {
                            commitProfileChanges()
                            isEditing = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Done",
                            fontSize = 13.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            name = profile.name
                            patientId = profile.patientId
                            cohort = profile.cohort
                            hospital = profile.hospitalClinic
                            age = profile.age
                            targetMin = profile.targetRangeMin.toString()
                            targetMax = profile.targetRangeMax.toString()
                            signatureName = profile.signatureName
                            signatureDate = profile.signatureDate
                            isEditing = true
                        },
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Edit Profile",
                            fontSize = 12.sp,
                            color = TealPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Clinical Information Card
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Clinical Information",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                    if (isEditing) {
                        Text(
                            text = "Editing details",
                            fontSize = 11.sp,
                            color = TealPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (isEditing) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Patient Full Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = patientId,
                            onValueChange = { patientId = it },
                            label = { Text("Hospital Patient ID") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = age,
                            onValueChange = { age = it.filter { c -> c.isDigit() } },
                            label = { Text("Age") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(90.dp),
                            singleLine = true
                        )
                    }

                    OutlinedTextField(
                        value = hospital,
                        onValueChange = { hospital = it },
                        label = { Text("Hospital / Clinic") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = cohort,
                        onValueChange = { cohort = it },
                        label = { Text("Study Cohort") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = targetMin,
                            onValueChange = { targetMin = it.filter { c -> c.isDigit() } },
                            label = { Text("Min Glucose (mg/dL)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = targetMax,
                            onValueChange = { targetMax = it.filter { c -> c.isDigit() } },
                            label = { Text("Max Glucose (mg/dL)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                } else {
                    ProfileReadRow("Full Name", profile.name)
                    ProfileReadRow("Hospital Patient ID", profile.patientId)
                    ProfileReadRow("Age", "${profile.age} years")
                    ProfileReadRow("Hospital / Clinic", profile.hospitalClinic)
                    ProfileReadRow("Study Cohort", profile.cohort)
                    ProfileReadRow("Target Range", "${profile.targetRangeMin} - ${profile.targetRangeMax} mg/dL")
                }
            }
        }

        // Doctor Prescriptions Card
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Doctor Prescriptions (${medications.size})",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "Prescribed medication regimen",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }

                    // "+ Add Prescription" button only accessible when in editing mode
                    if (isEditing) {
                        Button(
                            onClick = { showAddMedDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("+ Add Prescription", fontSize = 11.sp, color = Color.White)
                        }
                    }
                }

                if (medications.isEmpty()) {
                    Text(
                        text = if (isEditing) {
                            "No prescriptions recorded. Tap '+ Add Prescription' above to assign medication."
                        } else {
                            "No active prescriptions currently on record."
                        },
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                } else {
                    medications.forEach { med ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SlateSubtle.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                .border(1.dp, SlateBorder, RoundedCornerShape(6.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = med.medicationName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = med.dosage,
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    softWrap = true
                                )
                            }

                            if (isEditing) {
                                TextButton(
                                    onClick = { onDeleteMedication(med.id) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("Remove", color = StatusAlert, fontSize = 11.sp)
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .background(TealPrimary.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (med.isTaken) "Taken" else "Scheduled",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (med.isTaken) TealPrimary else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Digital Signature Card - Enclosed in Styled Certificate Container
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Participant Digital Consent & Signature",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )

                if (isEditing) {
                    Text(
                        text = "Edit the participant's typed signature for legal consent and study protocol:",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )

                    OutlinedTextField(
                        value = signatureName,
                        onValueChange = { signatureName = it },
                        label = { Text("Participant Legal Typed Signature") },
                        placeholder = { Text("e.g. Amina Otieno") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(4.dp))
                } else {
                    Text(
                        text = "Clinical consent on record for study participation and glycemic telemetry:",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                // Enclosed Signature Display Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SlateSubtle.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .border(1.dp, if (isEditing) TealPrimary.copy(alpha = 0.5f) else SlateBorder, RoundedCornerShape(8.dp))
                        .padding(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Verification Header Badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(TealPrimary, CircleShape)
                                )
                                Text(
                                    text = "DIGITALLY VERIFIED SIGNATURE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealPrimary,
                                    letterSpacing = 0.8.sp
                                )
                            }

                            Text(
                                text = "Verified & Active",
                                fontSize = 10.sp,
                                color = StatusNormal,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Handwritten Styled Signature Text Enclosed
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val displaySignature = if (isEditing) {
                                signatureName.ifBlank { name.ifBlank { "Participant" } }
                            } else {
                                profile.signatureName.ifBlank { profile.name }
                            }

                            Text(
                                text = displaySignature,
                                fontFamily = FontFamily.Cursive,
                                fontStyle = FontStyle.Italic,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealPrimary
                            )
                        }

                        // Baseline signature separator line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(SlateBorder)
                        )

                        // Signer metadata details
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Authorized Signer",
                                    fontSize = 10.sp,
                                    color = TextSecondary
                                )
                                Text(
                                    text = if (isEditing) signatureName.ifBlank { name } else profile.signatureName.ifBlank { profile.name },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Record Date",
                                    fontSize = 10.sp,
                                    color = TextSecondary
                                )
                                Text(
                                    text = profile.signatureDate.ifBlank { "20 Nov 2026" },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary
                                )
                            }
                        }

                        Text(
                            text = "Participant has signed digital consent for identity confirmation, clinical glucose tracking, and research study analytics under the GlucoAfya protocol.",
                            fontSize = 10.sp,
                            color = TextSecondary,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }

    // Modal Dialog to Add Doctor Prescription (Only triggered when in editing mode)
    if (showAddMedDialog) {
        var medName by remember { mutableStateOf("") }
        var dosage by remember { mutableStateOf("") }
        var schedule by remember { mutableStateOf("Twice daily") }
        var errorMsg by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddMedDialog = false }) {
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Add Doctor Prescription",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary
                    )

                    OutlinedTextField(
                        value = medName,
                        onValueChange = { medName = it; errorMsg = "" },
                        label = { Text("Medication Name (e.g. Metformin)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = dosage,
                        onValueChange = { dosage = it; errorMsg = "" },
                        label = { Text("Dosage (e.g. 500 mg)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = schedule,
                        onValueChange = { schedule = it },
                        label = { Text("Instructions (e.g. With meals, Morning)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    if (errorMsg.isNotBlank()) {
                        Text(errorMsg, color = StatusAlert, fontSize = 11.sp)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddMedDialog = false }) {
                            Text("Cancel", color = TextSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (medName.isBlank() || dosage.isBlank()) {
                                    errorMsg = "Please fill in medication name and dosage."
                                } else {
                                    onAddMedication(medName.trim(), dosage.trim(), schedule.trim())
                                    showAddMedDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                        ) {
                            Text("Add Prescription", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileReadRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, color = TextSecondary)
        Text(
            text = value.ifBlank { "--" },
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            softWrap = true
        )
    }
}