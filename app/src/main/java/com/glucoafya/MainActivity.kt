package com.glucoafya

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.glucoafya.data.db.GlucoseDatabase
import com.glucoafya.data.repository.GlucoseRepository
import com.glucoafya.ui.screens.*
import com.glucoafya.ui.theme.GlucoAfyaTheme

// ── Navigation destinations ───────────────────────────────────────────────────

sealed class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    object Consent : NavDestination("consent", "Consent", Icons.Default.Assignment)
    object Dashboard : NavDestination("dashboard", "Dashboard", Icons.Default.MonitorHeart)
    object Activities : NavDestination("activities", "Activities", Icons.Default.FitnessCenter)
    object AiPredictor : NavDestination("ai_predictor", "AI Predict", Icons.Default.Psychology)
    object DoctorSummary : NavDestination("doctor_summary", "Summary", Icons.Default.MedicalServices)
}

// ── Activity ──────────────────────────────────────────────────────────────────

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = GlucoseDatabase.getInstance(this)
        val repository = GlucoseRepository(db)

        setContent {
            GlucoAfyaTheme {
                GlucoAfyaApp(repository = repository)
            }
        }
    }
}

// ── Root composable ───────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlucoAfyaApp(repository: GlucoseRepository) {
    var currentDestination by remember { mutableStateOf<NavDestination>(NavDestination.Consent) }
    var consentGiven by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val bottomBarDestinations = remember {
        listOf(
            NavDestination.Dashboard,
            NavDestination.Activities,
            NavDestination.AiPredictor,
            NavDestination.DoctorSummary
        )
    }

    // Seed default medications once on first launch
    LaunchedEffect(Unit) {
        repository.ensureDefaultMedications()
    }

    // Show consent screen until the user accepts
    if (!consentGiven) {
        ConsentScreen(
            onConsent = {
                consentGiven = true
                currentDestination = NavDestination.Dashboard
            }
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                bottomBarDestinations.forEach { dest ->
                    NavigationBarItem(
                        selected = currentDestination == dest,
                        onClick = { currentDestination = dest },
                        icon = { Icon(imageVector = dest.icon, contentDescription = dest.label) },
                        label = { Text(text = dest.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            when (currentDestination) {
                NavDestination.Dashboard -> DashboardScreen(
                    repository = repository
                )
                NavDestination.Activities -> ActivitiesScreen(
                    repository = repository,
                    onNavigateToAiPredictor = {
                        currentDestination = NavDestination.AiPredictor
                    }
                )
                NavDestination.AiPredictor -> AiPredictorScreen(
                    repository = repository
                )
                NavDestination.DoctorSummary -> DoctorSummaryScreen(
                    repository = repository
                )
                // Fallback: should not occur after consent, but guard defensively
                else -> DashboardScreen(
                    repository = repository
                )
            }
        }
    }
}
