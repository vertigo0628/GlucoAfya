package com.glucoafya.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// ── ConsentScreen ─────────────────────────────────────────────────────────────

@Composable
fun ConsentScreen(onConsent: () -> Unit) {
    val scrollState = rememberScrollState()

    var purposeExpanded   by remember { mutableStateOf(false) }
    var dataExpanded      by remember { mutableStateOf(false) }
    var aiExpanded        by remember { mutableStateOf(false) }
    var privacyExpanded   by remember { mutableStateOf(false) }

    var agreed            by remember { mutableStateOf(false) }
    var signatureName     by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "GlucoAfya Study Consent Form",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = "Please read each section below before agreeing to participate.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // ── Section 1: Purpose ────────────────────────────────────────────────
        ConsentSection(
            title = "Purpose of the App",
            expanded = purposeExpanded,
            onToggle = { purposeExpanded = !purposeExpanded }
        ) {
            Text(
                text = "GlucoAfya is a clinical research application designed to help individuals " +
                    "living with diabetes track and manage their blood glucose levels. The app " +
                    "enables you to log glucose readings at different times of day, observe " +
                    "trends over time, and receive evidence-based guidance on dietary choices. " +
                    "By participating in this study, you contribute to research aimed at " +
                    "improving diabetes management outcomes across East African communities. " +
                    "Your participation is entirely voluntary and you may withdraw at any time.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = true
            )
        }

        // ── Section 2: Data Collection ────────────────────────────────────────
        ConsentSection(
            title = "Data Collection",
            expanded = dataExpanded,
            onToggle = { dataExpanded = !dataExpanded }
        ) {
            Text(
                text = "The following data are collected during your use of GlucoAfya:\n\n" +
                    "- Blood glucose readings (mg/dL) with timestamps and measurement context " +
                    "(fasting, before meal, after meal, bedtime, or random).\n" +
                    "- Meal logs including descriptions of food consumed and estimated " +
                    "carbohydrate content.\n" +
                    "- Medication logs including medication name and whether a dose was taken.\n" +
                    "- Optional free-text notes attached to any reading.\n\n" +
                    "No biometric data, location, or contact information is collected. All " +
                    "data entry is performed manually by you.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = true
            )
        }

        // ── Section 3: AI Features ────────────────────────────────────────────
        ConsentSection(
            title = "AI Features",
            expanded = aiExpanded,
            onToggle = { aiExpanded = !aiExpanded }
        ) {
            Text(
                text = "GlucoAfya uses an AI model (NVIDIA Nemotron) to analyse meal " +
                    "descriptions and predict the likely impact on your blood glucose. When " +
                    "you submit a meal for analysis, the meal description text and your most " +
                    "recent glucose reading are sent to NVIDIA's API over an encrypted " +
                    "connection. No other personal information is included in this request.\n\n" +
                    "NVIDIA processes this data solely to generate a prediction and does not " +
                    "retain or share it with any further third party. No other third-party " +
                    "services receive your data. The AI analysis feature is optional; you " +
                    "may use the app without it. AI predictions are not a substitute for " +
                    "professional medical advice.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = true
            )
        }

        // ── Section 4: Privacy ────────────────────────────────────────────────
        ConsentSection(
            title = "Privacy",
            expanded = privacyExpanded,
            onToggle = { privacyExpanded = !privacyExpanded }
        ) {
            Text(
                text = "All glucose readings, meal logs, and medication records are stored " +
                    "exclusively on this device in an encrypted local database. Data is not " +
                    "uploaded to any cloud server, research database, or external service " +
                    "other than the optional NVIDIA AI request described above.\n\n" +
                    "You may delete all stored data at any time by uninstalling the " +
                    "application or clearing the app's data in your device settings. The " +
                    "research team does not have remote access to your device or its data. " +
                    "You retain full ownership and control of all information entered into " +
                    "the application.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = true
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        // ── Agreement checkbox ────────────────────────────────────────────────
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            Checkbox(
                checked = agreed,
                onCheckedChange = { agreed = it }
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "I have read and agree to participate in the GlucoAfya study under " +
                    "the terms described above.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = true,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        // ── Signature field ───────────────────────────────────────────────────
        OutlinedTextField(
            value = signatureName,
            onValueChange = { signatureName = it },
            label = { Text("Signature") },
            placeholder = { Text("Type your full name as signature") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // ── Continue button ───────────────────────────────────────────────────
        val canContinue = agreed && signatureName.isNotBlank()
        Button(
            onClick = onConsent,
            enabled = canContinue,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        ) {
            Text("Continue to Dashboard")
        }

        Spacer(Modifier.height(16.dp))
    }
}

// ── Reusable collapsible consent section card ─────────────────────────────────

@Composable
private fun ConsentSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp
                                  else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    content()
                }
            }
        }
    }
}
