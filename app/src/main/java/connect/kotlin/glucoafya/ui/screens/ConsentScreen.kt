package connect.kotlin.glucoafya.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import connect.kotlin.glucoafya.ui.theme.*

@Composable
fun ConsentScreen(
    onConsentComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var participantName by remember { mutableStateOf("Patient Participant") }
    var agreedToTelemetry by remember { mutableStateOf(true) }
    var agreedToAiProcessing by remember { mutableStateOf(true) }
    var agreedToDoctorSharing by remember { mutableStateOf(true) }

    val signaturePoints = remember { mutableStateListOf<Offset>() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Study Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .background(SlateSurface, RoundedCornerShape(8.dp))
                .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "PARTICIPANT INFORMED CONSENT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TealPrimary,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "GlucoAfya Health Protocol",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Please review the participant authorizations below before accessing your daily health registry.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    softWrap = true
                )
            }
        }

        // Terms and Permissions Checklist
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Study Authorizations",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )

                ConsentCheckboxRow(
                    title = "Glucose Telemetry Tracking",
                    description = "Allow logging of blood sugar values and meal events for calculating time in range.",
                    checked = agreedToTelemetry,
                    onCheckedChange = { agreedToTelemetry = it }
                )

                ConsentCheckboxRow(
                    title = "AI Glycemic Forecasting",
                    description = "Allow meal descriptions to be evaluated by NVIDIA NIM models for spike predictions.",
                    checked = agreedToAiProcessing,
                    onCheckedChange = { agreedToAiProcessing = it }
                )

                ConsentCheckboxRow(
                    title = "Clinical Summary Sharing",
                    description = "Authorize the export of your glycemic trends to your treating physician.",
                    checked = agreedToDoctorSharing,
                    onCheckedChange = { agreedToDoctorSharing = it }
                )
            }
        }

        // Signature Card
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
                    text = "Participant Digital Signature",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )

                OutlinedTextField(
                    value = participantName,
                    onValueChange = { participantName = it },
                    label = { Text("Full Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text(
                    text = "Sign below with your finger:",
                    fontSize = 11.sp,
                    color = TextSecondary
                )

                // Interactive touch signature canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .background(SlateSubtle.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .border(1.dp, SlateBorder, RoundedCornerShape(6.dp))
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                signaturePoints.add(change.position)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (signaturePoints.size >= 2) {
                            val path = Path()
                            path.moveTo(signaturePoints.first().x, signaturePoints.first().y)
                            for (i in 1 until signaturePoints.size) {
                                path.lineTo(signaturePoints[i].x, signaturePoints[i].y)
                            }
                            drawPath(
                                path = path,
                                color = TealPrimary,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }

                    if (signaturePoints.isEmpty()) {
                        Text(
                            text = "Draw signature here",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = { signaturePoints.clear() },
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Clear", fontSize = 11.sp)
                    }
                }
            }
        }

        // Completion Button
        val canProceed = agreedToTelemetry && agreedToAiProcessing && agreedToDoctorSharing && participantName.isNotBlank()
        Button(
            onClick = onConsentComplete,
            colors = ButtonDefaults.buttonColors(
                containerColor = TealPrimary,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.fillMaxWidth(),
            enabled = canProceed
        ) {
            Text("Acknowledge & Open Dashboard", fontSize = 13.sp)
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun ConsentCheckboxRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = TealPrimary,
                uncheckedColor = TextSecondary
            )
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = TextPrimary
            )
            Text(
                text = description,
                fontSize = 11.sp,
                color = TextSecondary,
                softWrap = true
            )
        }
    }
}
