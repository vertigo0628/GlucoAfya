# GlucoAfya

**GlucoAfya** is a clinical diabetes telemetry, meal glycemic prediction, and patient-physician reporting Android application built with Kotlin and Jetpack Compose. Inspired by the Apple ResearchKit **GlucoSuccess** study framework and aligned with American Diabetes Association (ADA) clinical guidelines, it helps patients and clinicians track blood glucose, evaluate meal impacts via natural language or voice dictation, manage prescribed medications, and generate structured EHR-ready clinical summaries.

---

## Key Features

### 1. Dashboard & Glucose Telemetry
- **Live Glycemic Metrics:** Tracks mean blood glucose (`mg/dL` and `mmol/L`), Time-in-Range (`70–140 mg/dL`), estimated HbA1c, and reading counts across meal contexts (`Fasting`, `Before Meal`, `Post-Meal 1hr`, `Post-Meal 2hr`, `Bedtime`, `Random`).
- **Custom Canvas Glucose Chart:** Visualizes glucose trends with target-band shading, reference gridlines, status-coded data points (`LOW`, `NORMAL`, `ELEVATED`, `HIGH`), and timestamps.
- **Quick Reading Logger:** Log new blood glucose readings with meal context and clinical notes, persisted immediately to local storage.

### 2. Daily Activities & AI Meal Glycemic Predictor
- **Natural Language & Voice Dictation:** Describe meals by typing or using on-device Android `SpeechRecognizer` voice dictation (`RECORD_AUDIO` permission).
- **Glycemic Impact Forecasting:** Estimates carbohydrate content (`g`), glycemic index category, expected post-prandial spike (`mg/dL`), physiological guidance, and evidence-based post-meal actions (e.g., 15–20 minute post-meal ambulation, fiber/protein sequencing, and 2-hour post-prandial checks).
- **Non-Food Safety Guardrails:** Detects inedible or non-nutritive inputs (e.g., rocks, plastic, metal) and prevents them from being logged into dietary telemetry.
- **Offline Clinical Fallback:** Uses a ResearchKit-grounded local clinical NLP evaluation engine when network connectivity is unavailable.
- **Medication Adherence Checklist:** Toggle prescribed daily doses as taken or scheduled and review logged meals.

### 3. Doctor Summary & EHR Export
- **Dynamic Clinical Telemetry Report:** Automatically updates statistical glycemic summaries, logged readings, medication adherence, and meal counts as new data is recorded.
- **Physician Assessment Notes:** Supports both manual editing and **AI Draft** generation tailored to the patient's real telemetry and active prescriptions.
- **Shareable Report:** Formats a structured clinical summary report for consultation and EHR sharing.

### 4. Patient Profile & Digital Consent
- **Read-Only View by Default:** Cleanly displays patient demographics, hospital/clinic, study cohort, target glucose range, active doctor prescriptions, and an enclosed **Digitally Verified Signature** card.
- **Edit Mode (`Edit Profile`):** Toggle into edit mode to update patient details, customize target ranges, add or remove doctor prescriptions (`+ Add Prescription`), and update the participant's legal typed signature.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3, Custom Canvas components
- **Architecture:** Reactive `StateFlow` repository pattern (`GlucoseRepository`)
- **Persistence:** Local `SharedPreferences` (`glucoafya_storage_v1`) with `org.json` serialization
- **Networking:** OkHttp (`4.12.0`) for AI inference
- **Voice Input:** Android `SpeechRecognizer` API
- **Android SDK:** `minSdk 26` | `targetSdk 37` | `compileSdk 37` | Java 11

---

## Project Structure

```text
app/src/main/java/connect/kotlin/glucoafya/
├── MainActivity.kt                      # Bottom navigation host (Dashboard, Activities, Summary, Profile)
├── data/
│   ├── model/
│   │   └── GlucoseModels.kt             # Domain models & clinical enums
│   └── repository/
│       ├── GlucoseRepository.kt         # StateFlow state management & SharedPreferences persistence
│       └── NvidiaAiService.kt           # AI glycemic analysis, physician drafts & offline clinical engine
└── ui/
    ├── components/
    │   └── GlucoseChart.kt              # Custom Canvas glucose trend chart
    ├── screens/
    │   ├── DashboardScreen.kt           # Overview metrics, chart & reading logger
    │   ├── ActivitiesScreen.kt          # Regimen checklist & meal logs
    │   ├── AiPredictorScreen.kt         # Voice/text meal glycemic predictor card
    │   ├── DoctorSummaryScreen.kt       # Clinical summary, AI/manual physician notes & export
    │   └── ProfileScreen.kt             # Read-only/editable patient profile, prescriptions & signature
    └── theme/                           # Matte clinical teal/slate Material 3 theme
```

---

## Permissions

Declared in `app/src/main/AndroidManifest.xml`:
- `android.permission.INTERNET` — Required for cloud AI meal analysis and physician assessment drafting.
- `android.permission.RECORD_AUDIO` — Required for voice dictation in the AI Meal Glycemic Predictor.

---

## Getting Started & Building

### Prerequisites
- Android Studio (with Android SDK 37 installed)
- JDK 11 or newer

### Build Debug APK
```bash
./gradlew assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

### Build Release APK
```bash
./gradlew assembleRelease
```
Or in Android Studio: **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

Output: `app/build/outputs/apk/release/app-release.apk`

---

## Clinical Disclaimer

GlucoAfya is designed for clinical research tracking and educational decision support. Estimated HbA1c, carbohydrate counts, and glycemic forecasts do not replace laboratory diagnostics or professional medical advice from a licensed healthcare provider.
# GlucoAfya
