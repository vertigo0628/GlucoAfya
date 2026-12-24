package com.glucoafya.ui.screens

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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.glucoafya.data.model.AiPredictionResult
import com.glucoafya.data.model.GlucoseContext
import com.glucoafya.data.model.GlucoseRecord
import com.glucoafya.data.model.MealLog
import com.glucoafya.data.repository.GlucoseRepository
import com.glucoafya.data.repository.NvidiaAiService
import com.glucoafya.ui.theme.GlucoseHigh
import com.glucoafya.ui.theme.GlucoseNormal
import com.glucoafya.ui.theme.GlucoseVeryHigh
import kotlinx.coroutines.launch
import java.util.*

// ── AiPredictorScreen ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiPredictorScreen(repository: GlucoseRepository) {
    val context           = LocalContext.current
    val scope             = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val glucoseRecords by repository.glucoseRecords.collectAsState(initial = emptyList())

    var mealInput         by remember { mutableStateOf("") }
    var customApiKey      by remember { mutableStateOf("") }
    var showApiKeyField   by remember { mutableStateOf(false) }
    var isLoading         by remember { mutableStateOf(false) }
    var isListening       by remember { mutableStateOf(false) }
    var predictionResult  by remember { mutableStateOf<AiPredictionResult?>(null) }

    // ── Speech recognizer ─────────────────────────────────────────────────────
    var speechRecognizer: SpeechRecognizer? by remember { mutableStateOf(null) }

    DisposableEffect(Unit) {
        onDispose {
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startListening(context, onReady = { rec -> speechRecognizer = rec }) { recognized ->
                mealInput = recognized
                isListening = false
            }
            isListening = true
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    "Microphone permission is required to use voice input."
                )
            }
        }
    }

    fun onMicClick() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            if (isListening) {
                speechRecognizer?.stopListening()
                isListening = false
            } else {
                startListening(context, onReady = { rec -> speechRecognizer = rec }) { recognized ->
                    mealInput = recognized
                    isListening = false
                }
                isListening = true
            }
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // ── Analyze handler ───────────────────────────────────────────────────────
    fun onAnalyze() {
        if (mealInput.isBlank()) return
        scope.launch {
            isLoading = true
            predictionResult = null
            val latestGlucose = glucoseRecords.maxByOrNull { it.timestamp }?.valueMgDl ?: 100
            val apiKey = if (customApiKey.isNotBlank()) customApiKey else NvidiaAiService.currentApiKey
            val result = NvidiaAiService.predictGlycemicImpact(
                mealDescription = mealInput,
                currentGlucose  = latestGlucose,
                apiKey          = apiKey
            )
            result.fold(
                onSuccess = { predictionResult = it },
                onFailure = {
                    snackbarHostState.showSnackbar("Analysis failed: ${it.message}")
                }
            )
            isLoading = false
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
                    text = "AI Meal Predictor",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Describe what you ate or plan to eat. The AI will estimate the " +
                        "likely effect on your blood glucose.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = true
                )
            }

            // ── Meal description field ────────────────────────────────────────
            item {
                Text(
                    text = "Meal Description",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = mealInput,
                    onValueChange = { mealInput = it },
                    placeholder = { Text("e.g. Two cups of rice with beef stew and kachumbari") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6
                )
            }

            // ── Mic + Analyze row ─────────────────────────────────────────────
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(onClick = { onMicClick() }) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = if (isListening) "Stop listening" else "Start voice input",
                            tint = if (isListening) MaterialTheme.colorScheme.primary
                                   else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = isListening) {
                        Text(
                            text = "Listening...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    Button(
                        onClick = { onAnalyze() },
                        enabled = mealInput.isNotBlank() && !isLoading
                    ) {
                        Text("Analyze")
                    }
                }
            }

            // ── Preset meal chips ─────────────────────────────────────────────
            item {
                val presets = listOf(
                    "Rice + Beans",
                    "Ugali + Sukuma",
                    "Chapati",
                    "Githeri",
                    "Fruit Salad",
                    "Boiled Egg"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = mealInput == preset,
                            onClick  = { mealInput = preset },
                            label    = { Text(preset) }
                        )
                    }
                }
            }

            // ── Custom API key toggle ─────────────────────────────────────────
            item {
                TextButton(onClick = { showApiKeyField = !showApiKeyField }) {
                    Text(if (showApiKeyField) "Hide custom API key" else "Use custom API key")
                }
                AnimatedVisibility(
                    visible = showApiKeyField,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    OutlinedTextField(
                        value = customApiKey,
                        onValueChange = { customApiKey = it },
                        label = { Text("NVIDIA API Key") },
                        placeholder = { Text("nvapi-...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            // ── Loading indicator ─────────────────────────────────────────────
            item {
                AnimatedVisibility(visible = isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Analysing with NVIDIA AI...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ── Prediction result card ────────────────────────────────────────
            item {
                AnimatedVisibility(
                    visible = predictionResult != null,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    predictionResult?.let { result ->
                        PredictionResultCard(
                            result = result,
                            onSaveMeal = {
                                scope.launch {
                                    repository.addMealLog(
                                        description    = result.mealDescription,
                                        estimatedCarbs = estimateCarbs(result.mealDescription),
                                        aiPrediction   = "+${result.predictedSpike} mg/dL",
                                        glycemicImpact = result.glycemicImpact
                                    )
                                    snackbarHostState.showSnackbar("Meal saved")
                                }
                            }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

// ── Prediction result card ────────────────────────────────────────────────────

@Composable
private fun PredictionResultCard(
    result: AiPredictionResult,
    onSaveMeal: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "AI Prediction Result",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider()

            Text(
                text = "Predicted Glucose Spike: +${result.predictedSpike} mg/dL",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = true
            )

            // Glycemic impact badge
            val impactColor = when (result.glycemicImpact.lowercase(Locale.getDefault())) {
                "low"  -> GlucoseNormal
                "high" -> GlucoseHigh
                else   -> GlucoseVeryHigh
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Glycemic Impact:  ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = result.glycemicImpact,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = impactColor
                )
            }

            // Recommendation
            Text(
                text = result.recommendation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = true
            )

            // Confidence bar
            Column {
                Text(
                    text = "Confidence: ${"%.0f".format(result.confidence * 100)}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { result.confidence },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onSaveMeal,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Meal")
            }
        }
    }
}

// ── Speech recognition helper ─────────────────────────────────────────────────

private fun startListening(
    context: Context,
    onReady: (SpeechRecognizer) -> Unit,
    onResult: (String) -> Unit
) {
    val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
    onReady(recognizer)
    recognizer.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onError(error: Int) { onResult("") }
        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            onResult(matches?.firstOrNull() ?: "")
        }
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    })

    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    }
    recognizer.startListening(intent)
}

// ── Carb heuristic ────────────────────────────────────────────────────────────

private fun estimateCarbs(description: String): Int {
    val lower = description.lowercase(Locale.getDefault())
    return when {
        lower.contains("rice")    -> 60
        lower.contains("chapati") -> 45
        lower.contains("ugali")   -> 55
        lower.contains("githeri") -> 50
        lower.contains("fruit")   -> 25
        lower.contains("egg")     -> 2
        else                      -> 35
    }
}
