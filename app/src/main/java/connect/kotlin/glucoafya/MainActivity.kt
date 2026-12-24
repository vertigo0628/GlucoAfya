package connect.kotlin.glucoafya

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import connect.kotlin.glucoafya.data.repository.GlucoseRepository
import connect.kotlin.glucoafya.ui.screens.*
import connect.kotlin.glucoafya.ui.theme.*

enum class AppTab(val title: String, val shortBadge: String) {
    DASHBOARD("Dashboard", "D"),
    ACTIVITIES("Activities", "A"),
    DOCTOR_SUMMARY("Summary", "S"),
    PROFILE("Profile", "P")
}

class MainActivity : ComponentActivity() {

    private lateinit var repository: GlucoseRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = GlucoseRepository(this)
        setContent {
            GlucoAfyaTheme {
                MainAppHost(repository)
            }
        }
    }
}

@Composable
fun MainAppHost(repository: GlucoseRepository) {
    var selectedTab by remember { mutableStateOf(AppTab.DASHBOARD) }

    val glucoseRecords by repository.glucoseRecords.collectAsState()
    val mealLogs by repository.mealLogs.collectAsState()
    val medicationLogs by repository.medicationLogs.collectAsState()
    val patientProfile by repository.patientProfile.collectAsState()
    val physicianNotes by repository.physicianNotes.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                containerColor = SlateSurface,
                modifier = Modifier.border(width = 1.dp, color = SlateBorder)
            ) {
                AppTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        label = {
                            Text(
                                text = tab.title,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        icon = {
                            Box(
                                modifier = Modifier.padding(bottom = 2.dp)
                            ) {
                                Text(
                                    text = tab.shortBadge,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isSelected) TealPrimary else TextSecondary
                                )
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedTextColor = TealPrimary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = SlateSubtle
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                AppTab.DASHBOARD -> {
                    DashboardScreen(
                        records = glucoseRecords,
                        patientProfile = patientProfile,
                        onAddReading = { value, context, note ->
                            repository.addGlucoseReading(value, context, note)
                        }
                    )
                }
                AppTab.ACTIVITIES -> {
                    ActivitiesScreen(
                        medications = medicationLogs,
                        meals = mealLogs,
                        onToggleMed = { id -> repository.toggleMedication(id) },
                        onLogMealToDiet = { name, carbs ->
                            repository.addMeal(name, carbs)
                        }
                    )
                }
                AppTab.DOCTOR_SUMMARY -> {
                    DoctorSummaryScreen(
                        summary = repository.generateClinicalDoctorSummary(),
                        records = glucoseRecords,
                        meals = mealLogs,
                        medications = medicationLogs,
                        profile = patientProfile,
                        onUpdateNotes = { newNotes ->
                            repository.updatePhysicianNotes(newNotes)
                        },
                        onGenerateAiNotes = {
                            repository.generateAiPhysicianAssessment()
                        }
                    )
                }
                AppTab.PROFILE -> {
                    ProfileScreen(
                        profile = patientProfile,
                        medications = medicationLogs,
                        onSaveProfile = { updated ->
                            repository.updateProfile(updated)
                        },
                        onAddMedication = { name, dosage, schedule ->
                            repository.addMedication(name, dosage, schedule)
                        },
                        onDeleteMedication = { id ->
                            repository.deleteMedication(id)
                        }
                    )
                }
            }
        }
    }
}
