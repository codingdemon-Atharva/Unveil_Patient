# Unveil Patient - Technical Architecture & Engineering Documentation

> **Application Name**: Unveil Patient (`UnveilPatient`)  
> **Package Name / Application ID**: `com.example.unveilpatient`  
> **Current Version**: 1.0 (Codebase Version 4)  
> **Platform**: Android (Min SDK 24, Target/Compile SDK 37)

---

## 1. Project Overview

### Application Purpose
**Unveil Patient** is a privacy-first, patient-centric Android application designed to empower individuals to record, reflect upon, and manage their health journeys, symptoms, journal entries, and medical history. It acts as an independent vault and collaborative bridge between patients and healthcare providers.

### Problem It Solves
Traditional healthcare data is often fragmented across paper forms, clinician notes, and generic wellness apps without encryption or patient ownership. Patients struggle to recall chronological symptom timelines or correlate daily emotional and physical states. Furthermore, sharing health data with physicians often involves unsecured transmission or privacy compromises. Unveil Patient solves these problems by providing:
1. **Zero-Knowledge Encrypted Local Storage**: All personal health information (PHI), questionnaires, journal entries, and medical records are stored locally using SQLCipher encrypted SQLite databases secured by the hardware-backed Android Keystore.
2. **Structured Health Tracking**: Comprehensive intake questionnaires (Clinic & Independent paths), daily journaling, and health issue tracking.
3. **On-Device AI Insights**: Privacy-preserving pattern analysis and temporal trend detection powered by an on-device hybrid inference engine (`LiteRT-LM` / rule-based pattern engine) without requiring cloud data transmission unless explicitly authorized.
4. **Secure BLE Doctor Sharing**: A Bluetooth Low Energy (BLE) GATT Peripheral protocol enabling patients to securely transmit approved health data directly to a clinician's device with explicit consent management, AES encryption, chunking, and SHA-256 checksum validation.

### Target Users
- Patients seeking a private, secure repository for personal health tracking and reflection.
- Individuals preparing for clinical consultations who need structured summaries and symptom logs.
- Patients wishing to securely share verified health records and AI-assisted observation summaries with their physicians via offline Bluetooth Low Energy without cloud exposure.

### Main Objectives
- Maintain absolute client-side data sovereignty and privacy.
- Deliver an immersive, polished Material 3 Jetpack Compose user experience.
- Implement robust on-device analytics and secure cryptographic BLE peer-to-peer data transfer.

### Core Features
- **Intake & Questionnaires**: Tailored onboarding flows for clinic waiting rooms (fast intake) and independent self-reflection.
- **Daily Journal**: Mood, category, intensity, and date-tagged reflections with privacy toggles for AI analysis.
- **Health Records**: Document, lab report, and medical note management with export and AI inclusion filters.
- **Health Issues Tracking**: Active symptom and complaint tracking across body systems, frequency, discomfort types, and alleviating/aggravating factors.
- **AI Insights & Analysis**: Patient-controlled neural pattern correlation, temporal trend analysis, and neutral doctor discussion question generation.
- **Doctor Sharing (BLE Peripheral)**: GATT server advertising, session negotiation, explicit consent workflow, AES chunk transmission, and verification.

---

## 2. Application Details

| Parameter | Specification |
|---|---|
| **Application Name** | Unveil Patient |
| **Package Name / Application ID** | `com.example.unveilpatient` |
| **Minimum SDK** | API 24 (Android 7.0 Nougat) |
| **Target SDK** | API 37 |
| **Compile SDK** | API 37 (`release(37)`) |
| **Kotlin Version** | 2.2.10 |
| **Gradle Version** | 8.x (via Gradle wrapper) |
| **Android Gradle Plugin (AGP)** | 9.3.3 |
| **Java Compatibility** | `JavaVersion.VERSION_11` |
| **Jetpack Compose BOM** | `2026.02.01` |
| **Room Database Version** | `2.8.5` with KSP (`2.3.4`) |
| **SQLCipher Version** | `4.21.0` (`net.zetetic:sqlcipher-android`) |
| **Build Configuration** | Debug and Release builds (R8 optimization disabled in release configuration for inspection) |

---

## 3. Technology Stack

- **Language**: Kotlin 2.2.10 (Modern idioms, coroutines, Flows, sealed classes).
- **UI Framework**: Jetpack Compose (Declarative UI, Material 3 design system, custom themes, icons extended).
- **Architecture**: MVVM (Model-View-ViewModel) with Unidirectional Data Flow (UDF), StateFlow, and Repository pattern.
- **Local Database**: Room 2.8.5 with SQLCipher (`net.zetetic:sqlcipher-android`) for transparent SQLite database encryption.
- **Security & Cryptography**: Android Keystore (`AndroidKeyStore`), AES/GCM/NoPadding wrapping key (`DatabaseKeyManager`), and `UnveilCryptoManager` for BLE payload encryption.
- **Concurrency**: Kotlin Coroutines and Flow (`Dispatchers.IO`, `viewModelScope`, `StateFlow`).
- **AI & Inference**: On-device hybrid inference engine (`PatientAnalysisEngine`, `OnDeviceAiProvider`, `CloudAiProvider`) simulating `LiteRT-LM` neural pattern correlation and secure enclave transport.
- **Bluetooth Low Energy (BLE)**: Android Bluetooth LE API (`BluetoothGattServer`, `BluetoothLeAdvertiser`, GATT Server callbacks, characteristic read/write/notify).
- **Testing**: JUnit 4, AndroidX Test JUnit, Espresso Core, Compose UI Test (`ui-test-junit4`, `ui-test-manifest`).

---

## 4. System Architecture

### Overall Architecture
Unveil Patient follows a strict **Clean Architecture / MVVM** layering approach, ensuring separation of concerns between UI components, business logic, data persistence, and secure communication protocols.

```mermaid
graph TD
    UI[Jetpack Compose UI Layer] -->|Observes StateFlow| VM[ViewModels & State Holders]
    VM -->|Calls Repositories| REPO[Repositories]
    REPO -->|Query / Mutate| DAO[Room DAOs]
    DAO -->|Encrypted IO| DB[(SQLCipher Encrypted DB)]
    REPO -->|Encryption / Decryption| CRYPTO[UnveilCryptoManager & Keystore]
    VM -->|Prepare Data| AI[Patient AI Pipeline & Engine]
    REPO -->|GATT Server / BLE Broadcast| BLE[UnveilBleRepository]
```

### Layer Details
1. **UI Layer**: Composed of Jetpack Compose screens (`MainActivity`, `JournalScreen`, `HealthRecordsScreen`, `HealthIssuesScreen`, `AIInsightsScreen`, `DoctorSharingScreen`, `BlePeripheralScreen`). UI state is exposed via `StateFlow` and consumed reactively.
2. **Presentation / ViewModel Layer**: Manages UI state, handles user interactions, executes background coroutines (`viewModelScope`), and coordinates repositories.
3. **Domain & Business Logic Layer**: Contains domain models, `PatientAnalysisEngine` (pattern correlation, anomaly detection, temporal trends), and `DoctorSharingManager` (payload construction, chunking, checksum verification).
4. **Data Layer**: Room DAOs (`PatientDao`, `JournalEntryDao`, `HealthRecordDao`, `HealthIssueDao`), Entity data classes, and Repositories (`PatientRepository`, `HealthIssueRepository`, `HealthRecordRepository`, `JournalRepository`).
5. **Security & Communication Layer**: `DatabaseKeyManager` (Android Keystore integration for SQLCipher keys), `UnveilCryptoManager` (AES session keys), and `UnveilBleRepository` (BLE GATT peripheral server).

---

## 5. Project Directory Structure

```
C:/Users/Atharva/AndroidStudioProjects/UnveilPatient/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── androidTest/java/com/example/unveilpatient/ExampleInstrumentedTest.kt
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/unveilpatient/
│       │   │   ├── MainActivity.kt                # Main container, navigation & AppScreen router
│       │   │   ├── PatientProfile.kt              # Patient data model & profile mappers
│       │   │   ├── ClinicQuestionnaireScreen.kt   # Clinic intake questionnaire UI & logic
│       │   │   ├── IndependentQuestionnaire.kt    # Independent intake questionnaire UI & logic
│       │   │   ├── ai/                            # AI Insights module
│       │   │   │   ├── analysis/PatientAnalysisEngine.kt
│       │   │   │   ├── inference/OnDeviceInferenceManager.kt
│       │   │   │   ├── model/ (AiAnalyticsResult.kt, AiFeedback.kt, AiInsightParser.kt)
│       │   │   │   ├── pipeline/AiPipeline.kt
│       │   │   │   ├── preprocessing/PatientDataPreprocessor.kt
│       │   │   │   ├── provider/PatientAIProvider.kt
│       │   │   │   └── ui/ (AIInsightsRoute.kt, AIInsightsScreen.kt)
│       │   │   ├── data/                          # Data persistence & local storage
│       │   │   │   ├── local/ (UnveilDatabase.kt, DAOs, Entities)
│       │   │   │   └── security/DatabaseKeyManager.kt
│       │   │   ├── doctor/                        # Doctor sharing & BLE module
│       │   │   │   ├── ble/ (BleConnectionState.kt, BleViewModel.kt, UnveilBleProtocol.kt, UnveilBleRepository.kt)
│       │   │   │   ├── protocol/ (ConsultationProtocol.kt, DoctorSharingManager.kt)
│       │   │   │   ├── security/UnveilCryptoManager.kt
│       │   │   │   └── ui/ (BlePeripheralScreen.kt, DoctorSharingRoute.kt, DoctorSharingScreen.kt)
│       │   │   ├── health/ui/ (HealthRecordsRoute.kt, HealthRecordsScreen.kt)
│       │   │   ├── issues/ui/ (HealthIssuesRoute.kt, HealthIssuesScreen.kt)
│       │   │   ├── journal/ui/ (JournalRoute.kt, JournalScreen.kt)
│       │   │   └── ui/theme/ (Color.kt, Theme.kt, Type.kt)
│       │   └── res/
│       └── test/java/com/example/unveilpatient/ExampleUnitTest.kt
├── build.gradle.kts
└── gradle/libs.versions.toml
```

---

## 6. Features and Functionalities

1. **Welcome & Registration Flow**:
   - Welcome Screen with gradient branding.
   - Registration Choice: Clinic (10 min intake) vs. Independent (15–20 min intake).
   - Questionnaire storage into Room database.
2. **Daily Journal**:
   - Create, edit, and view journal entries with categories (Physical, Emotional, Sleep, Appetite, General), mood tags, intensity (1–10 slider), and AI inclusion toggle.
3. **Health Records**:
   - Add and manage medical reports, lab results, and document notes with AI analysis inclusion filtering.
4. **Health Issues Management**:
   - Track active complaints, symptoms, body systems, discomfort types, body locations, frequency, severity, and improving/worsening factors.
5. **AI Insights & Hybrid Engine**:
   - Select between On-Device LiteRT-LM hybrid inference and secure cloud inference (with explicit consent).
   - Generates structured observations, recurring patterns, changes over time, possible associations, limitations, and neutral doctor discussion questions.
6. **Doctor Sharing & BLE Peripheral**:
   - Act as a BLE Peripheral, advertise Unveil service UUID, handle connections from doctor devices, manage explicit patient consent, chunk encrypted payloads, and verify SHA-256 checksums.

---

## 7. User Interface and Navigation

### Screens & Routes
- `WelcomeScreen`: Initial entry point.
- `RegistrationScreen`: Choice between Clinic and Independent routes.
- `ClinicQuestionnaireScreen`: Fast intake questionnaire.
- `IndependentQuestionnaireScreen`: Detailed intake questionnaire.
- `MainDashboardScreen`: Hub with grid navigation (My Profile, Daily Journal, Health Records, My Health Issues, AI Insights, Share with Doctor, Privacy, Settings).
- `ProfileDetails`: Patient summary and editing triggers.
- `JournalRoute` / `JournalScreen`: Journal entry management.
- `HealthRecordsRoute` / `HealthRecordsScreen`: Medical records management.
- `HealthIssuesRoute` / `HealthIssuesScreen`: Symptom and issue tracking.
- `AIInsightsRoute` / `AIInsightsScreen`: AI analysis dashboard.
- `DoctorSharingRoute` / `DoctorSharingScreen` / `BlePeripheralScreen`: BLE sharing and peripheral management.

### Navigation Diagram
```mermaid
graph TD
    Welcome[Welcome Screen] -->|Get Started| Reg[Registration Selection]
    Reg -->|Clinic Intake| ClinicQ[Clinic Questionnaire]
    Reg -->|Independent Intake| IndQ[Independent Questionnaire]
    ClinicQ -->|Submit & Save| Dashboard[Main Dashboard]
    IndQ -->|Submit & Save| Dashboard
    Welcome -->|Already Registered| Dashboard
    
    Dashboard -->|My Profile| Profile[Profile Details]
    Dashboard -->|Daily Journal| Journal[Journal Screen]
    Dashboard -->|Health Records| Records[Health Records Screen]
    Dashboard -->|My Health Issues| Issues[Health Issues Screen]
    Dashboard -->|AI Insights| AI[AI Insights Screen]
    Dashboard -->|Share with Doctor| Doctor[Doctor Sharing & BLE]
    Dashboard -->|Privacy & Consent| Privacy[Privacy Settings]
    Dashboard -->|Settings| Settings[Settings & Sign Out]
    Settings -->|Sign Out| Welcome
```

---

## 8. Database Architecture

- **Technology**: Room 2.8.5 backed by SQLCipher (`net.zetetic:sqlcipher-android`).
- **Database Name**: `unveil_patient.db`
- **Encryption Key**: 32-byte random passphrase wrapped in Android Keystore (`DatabaseKeyManager`).
- **Entities & Tables**:
  1. `patients`: Stores patient profile data, age, gender, occupation, location, marital status, registration type, main concern, body systems JSON, and questionnaire JSON.
  2. `journal_entries`: Stores journal entries with title, description, category, mood, intensity, entry date, and `includeInAiAnalysis` flag.
  3. `health_records`: Stores medical records, category, record date, notes, document metadata, and `includeInAiAnalysis` flag.
  4. `health_issues`: Stores health complaints, body systems, discomfort types, body locations, start date, frequency, intensity, status, improving/worsening factors, and notes.
- **Migrations**: Automated Room migrations (`MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`) ensuring smooth schema evolution.

---

## 9. Data Models

- **`PatientEntity` / `PatientProfile`**: Represents demographic and clinical intake profile.
- **`JournalEntryEntity`**: Represents patient journal entries with mood and intensity metrics.
- **`HealthRecordEntity`**: Represents medical documents and records.
- **`HealthIssueEntity`**: Represents structured symptom complaints and clinical observations.
- **`ConsultationPayloadDto` & Transfer DTOs**: Serialized JSON data structures used in BLE transmission.

---

## 10. Bluetooth Communication

- **BLE Role**: GATT Peripheral (Server) advertising the Unveil consultation service.
- **Service UUID**: `0000FE40-0000-1000-8000-00805F9B34FB` (Unveil BLE Service).
- **Characteristics**:
  - Control Characteristic: `0000FE41-0000-1000-8000-00805F9B34FB` (Read/Write/Notify for session handshake and control).
  - Data Characteristic: `0000FE42-0000-1000-8000-00805F9B34FB` (Read/Write for encrypted data chunks).
- **Workflow**:
  1. **Advertising**: Peripheral advertises service UUID with balanced power mode.
  2. **Connection**: Doctor device connects to GATT server.
  3. **Handshake & Request**: Doctor writes consultation request JSON to Control characteristic.
  4. **Consent Workflow**: Patient reviews requested data categories (Profile, Health Issues, Records, Journal, AI Summary) and explicitly approves or rejects.
  5. **Encryption & Chunking**: Approved data is serialized, encrypted with AES (`UnveilCryptoManager`), hashed with SHA-256 for checksum integrity, and split into 180-byte base64 chunks (`TransferChunkDto`).
  6. **Transmission**: Chunks are transmitted via characteristic notifications to the connected doctor device.

---

## 11. Security and Privacy

- **Database Encryption**: SQLCipher with 256-bit AES encryption keys protected via non-exportable Android Keystore keys (`AES/GCM/NoPadding`).
- **Patient Consent**: Zero data leaves the device without explicit, granular patient consent per category.
- **AI Privacy**: On-device hybrid engine (`LiteRT-LM`) performs analysis locally without cloud transmission. Cloud inference requires explicit user opt-in consent.
- **BLE Security**: Session keys, nonces, and SHA-256 payload checksums ensure secure point-to-point offline data transfer.

---

## 12. AI Functionality

- **Capabilities**: Local neural pattern correlation, temporal trend analysis, high-intensity spike detection, and neutral doctor discussion question generation.
- **Input Data**: Approved journal entries, approved health records, and questionnaire intake data.
- **Processing Workflow**: Preprocessing (`PatientDataPreprocessor`) -> Provider evaluation (`OnDeviceAiProvider` / `CloudAiProvider`) -> Rule & Neural inference (`PatientAnalysisEngine`) -> Structured Insights Output (`AiAnalysisResult`).
- **Safety Limitations**: Strictly observational and educational. Explicitly disclaims medical diagnoses, medical advice, or prescriptions.

---

## 13. Application Workflow

```mermaid
sequenceDiagram
    participant User
    participant App as Unveil App
    participant DB as SQLCipher DB
    participant AI as AI Engine
    participant Doc as Doctor BLE Device

    User->>App: Launch App
    App->>DB: Initialize Encrypted Database (KeyStore)
    DB-->>App: Ready
    App->>User: Show Welcome Screen
    User->>App: Complete Intake Questionnaire
    App->>DB: Save Patient Profile
    User->>App: Navigate Dashboard & Log Journals/Issues
    User->>App: Open AI Insights
    App->>AI: Run Patient Analysis Engine (Approved Data)
    AI-->>App: Display Patterns & Doctor Questions
    User->>App: Open Doctor Sharing
    App->>Doc: Start BLE Peripheral & Advertise Service
    Doc->>App: Connect & Request Data
    App->>User: Prompt Consent Approval
    User->>App: Grant Consent (Profile & Issues)
    App->>Doc: Encrypt, Chunk & Transmit via BLE
```

---

## 14. Permissions

- `BLUETOOTH`, `BLUETOOTH_ADMIN` (Max SDK 30)
- `BLUETOOTH_SCAN` (`usesPermissionFlags="neverForLocation"`), `BLUETOOTH_ADVERTISE`, `BLUETOOTH_CONNECT` (Android 12+)
- `ACCESS_FINE_LOCATION` (Max SDK 30)
- `android.hardware.bluetooth_le` (Required)

---

## 15. Gradle and Dependencies

- Managed via version catalog (`gradle/libs.versions.toml`).
- Key dependencies: AndroidX Core KTX, Lifecycle Runtime KTX, ViewModel Compose, Activity Compose, Compose BOM (`2026.02.01`), Material3, Material Icons Extended, Room (`2.8.5`), SQLCipher (`4.21.0`), SQLite (`2.7.0`).

---

## 16. Installation and Setup

1. **Prerequisites**: Android Studio Ladybug / Koala or newer, JDK 17, Android SDK API 37.
2. **Clone / Open Project**: Open `UnveilPatient` root folder in Android Studio.
3. **Gradle Sync**: Allow Gradle to synchronize dependencies.
4. **Build**: Run `Build > Make Project`.
5. **Run**: Deploy to a physical Android device (API 24+) or emulator with Bluetooth support.

---

## 17. Build and Execution

- **Debug Build**: `./gradlew assembleDebug`
- **Release Build**: `./gradlew assembleRelease`
- **Tests**: `./gradlew test` (Unit tests), `./gradlew connectedAndroidTest` (Instrumented tests).

---

## 18. Testing

- **Unit Tests**: `ExampleUnitTest.kt`
- **Instrumented Tests**: `ExampleInstrumentedTest.kt`
- **Manual Testing Procedures**: Verify database initialization with SQLCipher, test questionnaire creation, verify journal and health issue logging, run AI Insights evaluation, and test BLE advertising and connection with a secondary device or doctor app.

---

## 19. Error Handling and Troubleshooting

- **Database Initialization Failure**: Handled with retry mechanism and fallback dialogs if SQLCipher library loading encounters issues.
- **BLE Permission Denials**: Handled gracefully with explicit UI states (`BleConnectionState.PermissionRequired`, `BluetoothDisabled`).
- **Advertising Failures**: Detailed error mapping (`ADVERTISE_FAILED_DATA_TOO_LARGE`, `ADVERTISE_FAILED_FEATURE_UNSUPPORTED`).

---

## 20. Current Development Status

| Module | Functionality | Status | Remaining Work |
|---|---|---|---|
| **Database & Security** | SQLCipher encryption & Android Keystore | Completed | Production key rotation testing |
| **Questionnaires & Profile** | Clinic & Independent intake | Completed | Additional custom questionnaire branching |
| **Daily Journal** | CRUD operations, mood, intensity | Completed | Cloud backup sync (optional) |
| **Health Records** | Document management & AI filter | Completed | PDF document viewer integration |
| **Health Issues** | Symptom tracking & factors | Completed | Advanced statistical charting |
| **AI Insights** | Hybrid inference & pattern engine | Completed | Integration with actual LiteRT-LM binary weights |
| **Doctor Sharing (BLE)** | Peripheral, GATT server, AES, chunking | Completed | End-to-end testing with Doctor app |

---

## 21. Known Limitations

- BLE data transfer speed is limited by standard BLE GATT MTU sizes and chunking intervals.
- On-device AI currently uses a sophisticated rule-based temporal correlation engine simulating LiteRT-LM outputs; full on-device LLM weight file embedding is planned for future releases.
- Background BLE advertising duration depends on OEM battery management policies.

---

## 22. Future Roadmap

- Integration of native LiteRT-LM model binary weights for fully offline generative medical summaries.
- Encrypted export/import of patient vaults for offline backup.
- Biometric authentication (BiometricPrompt) lock for app access.
- Multi-device BLE central scanning mode for bidirectional clinic sync.

---

## 23. Developer Guidelines

- Follow MVVM and Unidirectional Data Flow.
- All database operations must execute on `Dispatchers.IO`.
- Never store raw PHI in logs or unencrypted SharedPreferences.
- Maintain strict separation between UI screens, ViewModels, and Repositories.

---

## 24. Important Files Reference

| File Path | Responsibility |
|---|---|
| `app/src/main/java/com/example/unveilpatient/MainActivity.kt` | Root activity, AppScreen router & main dashboard container |
| `app/src/main/java/com/example/unveilpatient/data/local/UnveilDatabase.kt` | Room database definition with SQLCipher encryption & migrations |
| `app/src/main/java/com/example/unveilpatient/data/security/DatabaseKeyManager.kt` | Android Keystore wrapper for database passphrase encryption |
| `app/src/main/java/com/example/unveilpatient/doctor/ble/UnveilBleRepository.kt` | BLE GATT server peripheral, advertising, and connection handler |
| `app/src/main/java/com/example/unveilpatient/doctor/protocol/DoctorSharingManager.kt` | Consultation payload generation, AES encryption, and chunking |
| `app/src/main/java/com/example/unveilpatient/ai/analysis/PatientAnalysisEngine.kt` | AI pattern extraction, temporal trends, and doctor question generator |
| `app/src/main/java/com/example/unveilpatient/ai/provider/PatientAIProvider.kt` | On-device and cloud AI provider implementations |

---

## 25. Glossary

- **BLE**: Bluetooth Low Energy.
- **GATT**: Generic Attribute Profile used in BLE communications.
- **SQLCipher**: Open-source extension providing transparent 256-bit AES encryption for SQLite databases.
- **LiteRT-LM**: Lightweight runtime for on-device language models.
- **PHI**: Protected Health Information.
- **UDF**: Unidirectional Data Flow architectural pattern.
