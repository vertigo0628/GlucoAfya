package connect.kotlin.glucoafya.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import connect.kotlin.glucoafya.data.model.MealLog
import connect.kotlin.glucoafya.data.model.MedicationLog
import connect.kotlin.glucoafya.ui.theme.*

@Composable
fun ActivitiesScreen(
    medications: List<MedicationLog>,
    meals: List<MealLog>,
    onToggleMed: (String) -> Unit,
    onLogMealToDiet: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Activities Header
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
                    text = "STUDY REGIMEN & NUTRITION",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TealPrimary,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Daily Regimen & Meal Telemetry",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Track medication adherence and log meals with AI glycemic impact analysis.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    softWrap = true
                )
            }
        }

        // Embedded AI Meal Glycemic Predictor
        AiMealPredictorCard(onLogMealToDiet = onLogMealToDiet)

        // Medication Adherence Card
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
                        text = "Prescribed Medications",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = TextPrimary
                    )

                    val takenCount = medications.count { it.isTaken }
                    val totalCount = medications.size
                    Text(
                        text = "$takenCount / $totalCount Taken",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (takenCount == totalCount && totalCount > 0) StatusNormal else TextSecondary
                    )
                }

                if (medications.isEmpty()) {
                    Text(
                        text = "No medications assigned.",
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = med.medicationName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${med.dosage} · ${med.timestamp}",
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                    softWrap = true
                                )
                            }

                            Checkbox(
                                checked = med.isTaken,
                                onCheckedChange = { onToggleMed(med.id) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = TealPrimary,
                                    uncheckedColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Logged Meals History Card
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
                    text = "Recent Logged Meals",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )

                if (meals.isEmpty()) {
                    Text(
                        text = "No meals logged yet. Use the AI Predictor above to analyze and log meals.",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        softWrap = true
                    )
                } else {
                    meals.forEach { meal ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .background(SlateSubtle.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                .border(1.dp, SlateBorder, RoundedCornerShape(6.dp))
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = meal.foodDescription,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = TextPrimary,
                                        softWrap = true
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${meal.timestamp} · ~${meal.estimatedCarbsGrams}g Carbs",
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        softWrap = true
                                    )
                                }

                                if (meal.isPredicted) {
                                    Box(
                                        modifier = Modifier
                                            .wrapContentSize()
                                            .background(StatusNormalBg, RoundedCornerShape(4.dp))
                                            .border(1.dp, StatusNormal.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "AI Verified",
                                            color = StatusNormal,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}
