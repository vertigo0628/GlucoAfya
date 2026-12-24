package connect.kotlin.glucoafya.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import connect.kotlin.glucoafya.data.model.AiPredictionResult
import connect.kotlin.glucoafya.data.repository.NvidiaAiService
import connect.kotlin.glucoafya.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun AiMealPredictorCard(
    onLogMealToDiet: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mealInput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var predictionResult by remember { mutableStateOf<AiPredictionResult?>(null) }
    var savedMessage by remember { mutableStateOf<String?>(null) }

    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startSpeechRecognition(
                context = context,
                onReady = { speechRecognizer = it },
                onResult = { text ->
                    mealInput = text
                    isListening = false
                },
                onError = { isListening = false }
            )
            isListening = true
        }
    }

    fun startListening() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            startSpeechRecognition(
                context = context,
                onReady = { speechRecognizer = it },
                onResult = { text ->
                    mealInput = text
                    isListening = false
                },
                onError = { isListening = false }
            )
            isListening = true
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Meal Input Box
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
                            text = "AI MEAL GLYCEMIC PREDICTOR",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary,
                            letterSpacing = 1.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Predict Post-Meal Glucose Impact",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = TextPrimary
                        )
                    }

                    // Voice Dictate Button
                    OutlinedButton(
                        onClick = {
                            if (isListening) {
                                speechRecognizer?.stopListening()
                                isListening = false
                            } else {
                                startListening()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        MicIcon(tint = if (isListening) StatusAlert else TealPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isListening) "Stop" else "Voice Dictate",
                            fontSize = 12.sp,
                            color = if (isListening) StatusAlert else TealPrimary
                        )
                    }
                }

                if (isListening) {
                    Text(
                        text = "Listening... Speak your meal now",
                        fontSize = 12.sp,
                        color = TealPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }

                OutlinedTextField(
                    value = mealInput,
                    onValueChange = {
                        mealInput = it
                        savedMessage = null
                    },
                    placeholder = {
                        Text(
                            text = "Type meal description or use Voice Dictate...",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5
                )

                Button(
                    onClick = {
                        scope.launch {
                            isLoading = true
                            savedMessage = null
                            predictionResult = NvidiaAiService.predictGlycemicImpact(
                                mealText = mealInput.trim()
                            )
                            isLoading = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    enabled = mealInput.isNotBlank() && !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Analyzing meal impact...", fontSize = 13.sp)
                    } else {
                        Text("Analyze Glycemic Impact", fontSize = 13.sp)
                    }
                }
            }
        }

        // Prediction Result Box
        predictionResult?.let { result ->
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
                            text = "GLYCEMIC FORECAST",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary,
                            letterSpacing = 1.sp
                        )
                        val isInedible = result.glycemicIndex.contains("Inedible", ignoreCase = true) ||
                                         result.glycemicIndex.contains("Non-Nutritive", ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .wrapContentSize()
                                .background(
                                    if (isInedible) StatusAlert.copy(alpha = 0.15f) else StatusWarningBg,
                                    RoundedCornerShape(4.dp)
                                )
                                .border(
                                    1.dp,
                                    if (isInedible) StatusAlert.copy(alpha = 0.5f) else StatusWarning.copy(alpha = 0.4f),
                                    RoundedCornerShape(4.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = result.glycemicIndex,
                                color = if (isInedible) StatusAlert else StatusWarning,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .wrapContentHeight()
                                .background(SlateSubtle.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                .border(1.dp, SlateBorder, RoundedCornerShape(6.dp))
                                .padding(10.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text("Carb Estimate", fontSize = 11.sp, color = TextSecondary)
                                Text(
                                    "${result.estimatedCarbsGrams}g",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .wrapContentHeight()
                                .background(SlateSubtle.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                .border(1.dp, SlateBorder, RoundedCornerShape(6.dp))
                                .padding(10.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text("Expected Spike", fontSize = 11.sp, color = TextSecondary)
                                Text(
                                    result.predictedSpikeMgDl,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusWarning,
                                    softWrap = true
                                )
                            }
                        }
                    }

                    Text(
                        text = "Physiological Guidance:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = result.clinicalGuidance,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp,
                        softWrap = true
                    )

                    Text(
                        text = "Actionable Recommendation:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = result.recommendedPostMealAction,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp,
                        softWrap = true
                    )

                    val isInedibleEntry = result.glycemicIndex.contains("Inedible", ignoreCase = true) ||
                                          result.glycemicIndex.contains("Non-Nutritive", ignoreCase = true)

                    if (!isInedibleEntry) {
                        if (savedMessage == null) {
                            OutlinedButton(
                                onClick = {
                                    onLogMealToDiet(result.mealName, result.estimatedCarbsGrams)
                                    savedMessage = "Meal recorded in daily activities log."
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("Save Meal to Study Log", fontSize = 12.sp)
                            }
                        } else {
                            Text(
                                text = savedMessage ?: "",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TealPrimary
                            )
                        }
                    } else {
                        Text(
                            text = "Non-food substance detected. Entry cannot be logged into dietary telemetry.",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = StatusAlert
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AiPredictorScreen(
    onLogMealToDiet: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBackground)
            .padding(16.dp)
    ) {
        AiMealPredictorCard(onLogMealToDiet = onLogMealToDiet)
    }
}

@Composable
private fun MicIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(16.dp)) {
        val w = size.width
        val h = size.height

        // Capsule body
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.32f, h * 0.10f),
            size = Size(w * 0.36f, h * 0.48f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.18f, w * 0.18f)
        )

        // Arc holder
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.18f, h * 0.25f),
            size = Size(w * 0.64f, h * 0.40f),
            style = Stroke(width = 2.dp.toPx())
        )

        // Stem
        drawLine(
            color = tint,
            start = Offset(w * 0.5f, h * 0.65f),
            end = Offset(w * 0.5f, h * 0.88f),
            strokeWidth = 2.dp.toPx()
        )

        // Base
        drawLine(
            color = tint,
            start = Offset(w * 0.28f, h * 0.88f),
            end = Offset(w * 0.72f, h * 0.88f),
            strokeWidth = 2.dp.toPx()
        )
    }
}

private fun startSpeechRecognition(
    context: Context,
    onReady: (SpeechRecognizer) -> Unit,
    onResult: (String) -> Unit,
    onError: () -> Unit
) {
    val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
    onReady(recognizer)

    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
    }

    recognizer.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onError(error: Int) { onError() }
        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val spokenText = matches?.firstOrNull() ?: ""
            if (spokenText.isNotBlank()) {
                onResult(spokenText)
            } else {
                onError()
            }
        }
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    })

    recognizer.startListening(intent)
}
