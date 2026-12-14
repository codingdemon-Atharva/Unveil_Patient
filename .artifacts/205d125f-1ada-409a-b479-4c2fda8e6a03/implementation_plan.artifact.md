# Unveil Patient AI & UI Enhancement Plan

Detailed technical implementation plan for upgrading the Unveil Patient Android application across AI robustness, UI/UX polish, performance & reliability, and comprehensive testing.

## User Review Required

- **AI Architecture Separation**: Separating data collection, permissions, preprocessing, feature extraction, temporal pattern analysis, inference, result validation, and consultation summaries into distinct clean modules.
- **On-Device AI Preparation**: Adding structured LiteRT-LM / on-device inference readiness interface with robust rule-based fallback and privacy safeguards.
- **UI/UX Modernization**: Consistent Material 3 theme implementation using Unveil palette (Navy `#061535`, Dark Navy `#030B20`, Cyan `#19C8E8`, Green `#50E6B0`, Light Text `#B8C9DD`).
- **Consultation Summary Editing & Doctor Sharing**: Enhanced interactive consultation summary review, editing, approval, and version history with feedback mechanism.

## Proposed Changes

### AI & Analysis Architecture (`com.example.unveilpatient.ai`)
- [NEW] `AiPipeline.kt`: Modular orchestrator for data collection, permission checking, preprocessing, feature extraction, temporal analysis, and inference.
- [MODIFY] `PatientAnalysisEngine.kt`: Enhanced evidence count, supporting dates, confidence indicators, temporal trend detection with minimum evidence thresholds, and structured result validation.
- [NEW] `OnDeviceInferenceManager.kt`: LiteRT-LM / on-device model integration preparation with background processing, cancellation, and graceful fallback.
- [MODIFY] `ConsultationSummary.kt`: Structured model for patient concerns, health issues, recurring physical/emotional observations, changes over time, health records, missing info, and doctor questions with versioning and approval state.

### Data & Security (`com.example.unveilpatient.data`)
- [MODIFY] Room Database entities and DAOs for supporting versioned consultation summaries, user feedback on insights, and encrypted local storage verification.

### UI & UX Components (`com.example.unveilpatient...ui`)
- [MODIFY] Design system tokens and reusable components (buttons, cards, text fields, dialogs, status badges, empty/loading states).
- [MODIFY] `AIInsightsScreen.kt` & `AIInsightsRoute.kt`: Polished UI for insights, recurring patterns, timelines, physical/emotional observations, possible associations, unknowns, feedback mechanism, and editable doctor questions.
- [MODIFY] Dashboard, Journal, Health Records, Health Issues, Doctor Sharing, Questionnaire screens for accessibility, edge-to-edge support, keyboard handling, and smooth navigation.

### Performance & Reliability (`com.example.unveilpatient`)
- [MODIFY] Ensure all DB operations are off main thread using Coroutines (`Dispatchers.IO`), optimize StateFlow usage, avoid unnecessary recompositions, and verify memory management.

### Testing & Polish (`com.example.unveilpatient.test` & verification)
- [MODIFY/NEW] Unit tests for AI analysis engine, temporal pattern recognition, and repository data flow.

## Verification Plan

### Automated Tests
- Gradle unit tests (`app:testDebugUnitTest`) for AI analysis, temporal pattern recognition, and data preprocessing.

### Manual Verification
- Deploy to connected device/emulator via `deploy(ANDROID_APP, app, DEFAULT_ACTIVITY, RUN)`.
- Walk through the full patient journey (registration, questionnaire, journal entries, health issues, records, AI insights, summary editing, doctor sharing).
