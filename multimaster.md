# UNVEIL — Master Project Blueprint (`multimaster.md`)

> **Single Source of Truth**: Everything about **Unveil** — the human problem, Shanaya's clinical story, a zero-knowledge technology guide, a forensic audit of the existing `Unveil_Patient` and `Unveil_Doctor` repositories, flagship **iQOO 15 / iQOO 16** NPU + Camera architecture, deep multi-model AI + deterministic safety consensus, byte-level BLE 5.x cryptography, tamper-evident black-box audit trails, the **Starbucks Cup Warm Off-White** design system, practical add-ons, and the two-repo `spandan` Git workflow — in one self-contained blueprint.
>
> **Verification Tagging Discipline** *(adapted from `D:\Winner_SIH` engineering standards)*:
> - **`[VERIFIED IN CODE]`** = Directly observed in `Unveil_Patient` or `Unveil_Doctor` source files.
> - **`[DESIGN TARGET]`** = Target production specification to be implemented and benchmarked on physical iQOO 15 / iQOO 16 hardware.

---

## Table of Contents

1. [The Human Problem & Vision (Plain English)](#1-the-human-problem--vision-plain-english)
2. [The Core User Story: Shanaya's Journey](#2-the-core-user-story-shanayas-journey)
3. [Zero-Knowledge Technology Guide (Explained Simply)](#3-zero-knowledge-technology-guide-explained-simply)
4. [Forensic Audit of Current Workspace (`Unveil_Patient` & `Unveil_Doctor`)](#4-forensic-audit-of-current-workspace-unveil_patient--unveil_doctor)
5. [Why the Current Code Feels Slow & Obvious (And the Language Stack Truth)](#5-why-the-current-code-feels-slow--obvious-and-the-language-stack-truth)
6. [5-Stage Master System Architecture & Taxonomy](#6-5-stage-master-system-architecture--taxonomy)
7. [Target Hardware & Thermal/Compute Governor: iQOO 15 & iQOO 16](#7-target-hardware--thermalcompute-governor-iqoo-15--iqoo-16)
8. [Deep Multi-Model On-Device AI & Privacy-Masking Architecture](#8-deep-multi-model-on-device-ai--privacy-masking-architecture)
9. [Camera Facial-Feature Conditioning, Kalman Filtering & Zero-Imputation Engine](#9-camera-facial-feature-conditioning-kalman-filtering--zero-imputation-engine)
10. [Zero-Trust Ephemeral BLE V2, Binary Wire Framing & Transport Failover](#10-zero-trust-ephemeral-ble-v2-binary-wire-framing--transport-failover)
11. [Ephemeral Doctor Sandbox, Auto-Wipe Engine & Hash-Chained Audit Black Box](#11-ephemeral-doctor-sandbox-auto-wipe-engine--hash-chained-audit-black-box)
12. [Protocol Parity Contract, Golden Vectors & Red-Team Verification Plan](#12-protocol-parity-contract-golden-vectors--red-team-verification-plan)
13. [Visual Design System: "Starbucks Cup Off-White" Sanctuary Theme](#13-visual-design-system-starbucks-cup-off-white-sanctuary-theme)
14. [Complete Feature Universe (Core + Practical Value-Add Modules)](#14-complete-feature-universe-core--practical-value-add-modules)
15. [Step-by-Step Build Roadmap (From Zero to Flagship Release)](#15-step-by-step-build-roadmap-from-zero-to-flagship-release)
16. [Two-Repo Git Collaboration & `spandan` Branch Strategy](#16-two-repo-git-collaboration--spandan-branch-strategy)

---

## 1. The Human Problem & Vision (Plain English)

### Why Patients Withhold Life-Saving Context
Inside a clinic room, patients frequently hide the true timeline or trigger behind their physical illness. Not because they want to mislead the doctor, but because:
- **Shame, stigma, and fear of judgment:** Topics like childhood bullying, emotional abuse, toxic relationships, premarital pregnancy, abortion pills, sexual trauma, or panic carry intense social stigma.
- **Clinical emotional freeze:** Sitting across a desk under fluorescent lights makes saying painful secrets out loud feel humiliating or unsafe.
- **Fragmented memory:** Patients forget exact medication timing from 10–14 months ago or fail to see how prolonged emotional stress disrupted their physical body.

When doctors only receive surface symptoms, they treat only the surface—prescribing symptomatic medication that fails while the real root cause escalates into chronic or life-threatening illness.

### What Unveil Solves
**Unveil** is a **two-app, zero-cloud, ephemeral medical translation bridge**:
1. **`Unveil Patient` (Patient's Personal Phone):** A calm, private vault where the patient logs daily life, body cycles, emotions, medications, and sensitive incidents **100% locally**. Raw entries never leave the phone.
2. **`Unveil Doctor` (Doctor's Clinic Device):** A distraction-free clinical screen used **only during the consultation**.

When the patient arrives at the clinic:
- An **on-device AI pipeline running locally on the phone's NPU** combines longitudinal entries + optional facial-feature distress cues, removes all humiliating diary prose, names, and PII, and builds a **Masked Clinical Briefing**.
- The masked packet crosses the desk through a **temporary, QR-verified, AES-256-GCM encrypted Bluetooth Low Energy (BLE) tunnel**.
- Once the consultation ends, the shared briefing **cryptographically wipes itself from the Doctor's device**—zero cloud, zero leftover file, zero lingering exposure.

---

## 2. The Core User Story: Shanaya's Journey

### Without Unveil (Clinical Failure)
- **Hidden Context:** Shanaya (24, Female) grew up facing childhood bullying and racism. Searching for validation, she entered a toxic relationship, became pregnant before marriage, and ended the pregnancy ~1 year ago using oral abortion pills. She still carries heavy grief, stress, and emotional grudge from the ordeal.
- **The Clinic Visit:** Shanaya visits a doctor for **menstrual cycle irregularities**. When asked if anything significant happened in her past or health history, fear of shame and moral judgment causes her to stay silent.
- **Result:** The doctor prescribes generic cycle-regulating pills without knowing about her prior abortifacient hormone disruption or chronic trauma stress. Treatment fails repeatedly.

### With Unveil (Safe Diagnosis & Healing)
1. **Private Daily Vault:** Over months, Shanaya writes candidly in `Unveil Patient` (protected by biometrics + SQLCipher AES-256 + optional decoy vault). During emotional reflections, optional front-camera facial sensing captures micro-tension and emotional suppression (**discarding the video frame in RAM within milliseconds**, keeping only numerical stress tags).
2. **Pre-Visit NPU Masking:** Before stepping into the doctor's office, Shanaya opens the **Masking Studio**. Her iQOO flagship's **Hexagon NPU** connects her current symptom (*cycle irregularities*) with her 1-year-old entry (*abortion pills*) and longitudinal trauma notes, then rewrites everything into clean, dignified clinical bullets. Shanaya inspects and approves every line.
3. **One-Tap QR + BLE Handoff:** Shanaya scans the Doctor's rotating clinic QR code -> mutual encrypted BLE session connects in under a second -> Doctor receives ONLY the masked card:
   ```text
   Patient Profile / Alias : Shanaya · F · 24
   Primary Problem         : Facing irregularities in the menstrual cycle
   Masked Personal Context : History of childhood trauma and bullying; took
                             abortion pills ~12 months ago; carries ongoing
                             unresolved emotional stress / grudge.
   Affective Care Cue      : High emotional load when recalling history;
                             calm, non-judgmental inquiry recommended.
   Session Policy          : Ephemeral RAM Only — Auto-deletes after visit
   ```
4. **Compassionate Healing:** The doctor sees the link immediately without interrogating Shanaya, validates that post-hormonal cycle disruption and stress reactions are medically treatable and normal, adjusts clinical care accordingly, and gently suggests trauma counseling. Relieved that her burden is finally understood safely, Shanaya starts healing.
5. **Cryptographic Auto-Delete:** When the visit concludes, `Unveil Doctor` zeroes out the ephemeral dossier from memory and sends a signed deletion receipt back to Shanaya's phone.

---

## 3. Zero-Knowledge Technology Guide (Explained Simply)

Use this plain-English decoder whenever presenting Unveil to non-technical stakeholders, clinicians, judges, or new developers:

| Technical Component | Simple Everyday Analogy | Why Unveil Needs It |
|---|---|---|
| **Kotlin + Jetpack Compose** | Modern, fast native Android building blocks (the phone's native language). | Makes screens glide at 120–165Hz with direct access to Bluetooth, Camera, and security chips. |
| **C++ / JNI Engine** | High-speed racing engine tucked under the Kotlin hood. | Runs AI models, math filters, and encryption at maximum hardware speed without draining battery. |
| **NPU (Hexagon Tensor Processor)** | A dedicated brain chip inside Snapdragon processors built *only* for AI math. | Understands Shanaya's months of notes locally in seconds without sending a single word to Google/OpenAI servers. |
| **1D Kalman Filter** | Noise-canceling headphones for sensor & camera measurements. | Smooths out shaky hands, lighting flicker, or camera jitter so normal blinking isn't misread as panic. |
| **Zero-Imputation Health Gate** | A rule that says *"If a sensor is blind, say BLIND — never guess ZERO."* | Prevents a covered camera or dark room from falsely reporting *"Patient is 100% calm."* |
| **Multi-Model Consensus (Model D1)** | A strict human safety inspector double-checking the AI writer before anyone sees the output. | Blocks AI hallucinations, double-scrubs leaked names/places, and ensures clinical facts match real diary IDs. |
| **BLE 5.x + Binary Framing + QR OOB** | A private two-person walkie-talkie tuned via QR code so nobody else in the waiting room can tune in. | Guarantees Shanaya sends data *only* to her doctor's phone—never the wrong device—and finishes in `< 250 ms`. |
| **Ephemeral RAM Vault + Auto-Wipe** | Disappearing ink written on a whiteboard that erases itself when the meeting ends. | Keeps the Doctor's phone clean after every patient visit. |
| **Hash-Chained Black Box Ledger** | A tamper-proof flight recorder inside the *patient's* phone. | Proves exactly what was shared and confirms when the doctor's phone wiped it—without leaking raw diary text. |

---

## 4. Forensic Audit of Current Workspace (`Unveil_Patient` & `Unveil_Doctor`)

All items below are **`[VERIFIED IN CODE]`** from direct inspection of `d:\Unveil\Unveil_Patient` and `d:\Unveil\Unveil_Doctor`.

### Exact Verified Mismatches Preventing Real Operation

| Subsystem | Current `Unveil_Patient` Code | Current `Unveil_Doctor` Code | Practical Failure Mode |
|---|---|---|---|
| **1. BLE Chunk DTO Schema** | `ConsultationProtocol.kt` defines `TransferChunkDto` (`transferId`, `sessionId`, `totalChunks`, `chunkIndex`, `payloadLength`, `checksum`, `encryptedPayloadBase64`). | `UnveilProtocol.kt` defines `PatientDataChunkDto` (`sessionRef`, `transferId`, `protocolVersion`, `category`, `chunkIndex`, `totalChunks`, `payloadLength`, `encryptedPayload`, `iv`, `checksum`, `authTag`). | JSON deserialization crashes immediately (`sessionRef`, `iv`, `encryptedPayload`, `authTag` missing). |
| **2. Payload Length Mismatch** | `DoctorSharingManager.kt:254` assigns `payloadLength = encryptedBytes.size` (binary byte count). | `BluetoothRepositoryImpl.kt:502` rejects packet if `chunk.payloadLength != chunk.encryptedPayload.length` (Base64 string length). | Every chunk fails validation with `"NACK: Payload length mismatch"`. |
| **3. Broken Self-ECDH & Salt Drift** | `BleViewModel.kt:126-132` derives key from **its own** `keyPair.public.encoded` using salt `"UNVEIL_SALT_V1"` & info `"UNVEIL_INFO_V1"`. | `SecurityManager.kt:136-143` expects Doctor+Patient ECDH using `"UnveilSecureSessionSalt"` & `"UnveilSessionKeyInfo"` (missing HKDF `0x01` byte). | Devices never share a session key; decryption fails 100% of the time. |
| **4. Silent Encryption Bypass** | `UnveilCryptoManager.kt:80-90` prepends `[4B ivLen][12B iv]` inside ciphertext. | `BluetoothRepositoryImpl.kt:580-590` expects separate `iv` string; on failure, `catch` block silently treats raw ciphertext as plaintext JSON! | Silent failure followed by JSON parse exception. |
| **5. Missing `NOTIFY` + Single-Chunk Bug** | `UnveilBleRepository.kt:419-425` creates `DATA_CHARACTERISTIC_UUID` without `PROPERTY_NOTIFY` or CCCD `0x2902`. `sendDataResponse()` (`lines 282-299`) **only sends `chunks.first()`** and never sends `ConsentResponseMessage`. | `BluetoothRepositoryImpl.kt:263-268` attempts descriptor subscription on `DATA_CHAR_UUID` and waits indefinitely for `ConsentResponseMessage` on `CONTROL_CHAR_UUID`. | Transfer stalls forever or drops all chunks after chunk 1. |
| **6. Category ID Chaos** | `BlePeripheralScreen.kt`: `"PROFILE"`, `"HEALTH_ISSUES"`, `"HEALTH_RECORDS"`, `"JOURNAL_ENTRIES"`, `"AI_SUMMARY"`. | `ConsentCategory.kt`: `"basic_info"`, `"conditions"`, `"medical_history"`, `"medications"`, `"allergies"`, `"health_records"`, `"journal_entries"`, `"previous_consultations"`. `PatientTransferScreen.kt:31`: `"profile"`, `"journal"`, etc. | Requested vs approved categories never align. |
| **7. Fake Fallbacks & Mock Personas** | `DoctorSharingScreen.kt` defaults to `sharingMode = 0` with hardcoded `Dr. Sarah Jenkins` & `Dr. Marcus Vance`. | `BluetoothRepositoryImpl.kt:635-679` silently injects `"Jane Doe"` (Type 2 Diabetes) when BLE fails; `PatientConsentScreen.kt:84` hardcodes `"Dr. House"` / `"SECURE-SESS-84920"`. | Masks broken BLE transfers with fake patient medical profiles. |
| **8. Stubbed AI & Zero Masking** | `OnDeviceAiProvider.kt` & `OnDeviceInferenceManager.kt` run `delay(150..300)` + heap check (`>= 192MB`). `PatientAnalysisEngine.kt` concatenates strings with `if/else`—echoing raw `mainConcern` and `questionnaire`. | `PatientTransferScreen.kt` just renders raw lists (`approvedJournalEntries`, `patientProfile`). | Zero NPU neural inference, zero PII/shame-prose masking, zero camera sensing. |
| **9. Non-Ephemeral & Unencrypted Doctor Layer** | N/A | `DoctorDatabase.kt` uses plain unencrypted Room. `PatientsScreen.kt:17` and `ConsultationScreen.kt:18-19` create separate local `remember { RepositoryImpl() }` instances bypassing Hilt. Zero TTL or wipe engine exists. | Violates the core rule: data is neither persisted securely nor wiped automatically after visits. |
| **10. Hardcoded Dark-Cyber Theme** | `MainActivity.kt`, `JournalScreen.kt`, `AIInsightsScreen.kt` copy-paste dark navy `#030B20` / `#061535` & neon cyan `#19C8E8`, ignoring `ui/theme/Theme.kt` (`Purple80`/`Purple40`). | `Color.kt` & `Theme.kt` lock UI to `UnveilNavyBackground` / `UnveilCyan`. | Cold dark-terminal look instead of calm **Starbucks Cup Off-White**. |
| **11. Inverted "Doctor-Pull" Consent Flow** | `BlePeripheralScreen.kt:99-197` passively waits for an `Incoming Data Request` from the Doctor before letting the patient approve/reject categories. | `PatientConsentScreen.kt:30-34` + `ConsentCategory.kt` let the Doctor pick from 8 patient vault categories and pull them via `PatientDataRequestMessage`. | **Impractical & Coercive:** Gives the doctor a menu of private categories to demand (e.g., *"Journal Entries"*). Refusing feels like hiding guilt. Patient must hold 100% access, curation, and push authority. |

---

## 5. Why the Current Code Feels Slow & Obvious (And the Language Stack Truth)

1. **Kotlin is NOT "too low" or slow:** Both apps already run **Kotlin 2.2.10 + Jetpack Compose (AGP 9.3.3, SDK 37)** `[VERIFIED IN CODE]`. Kotlin compiles to native ARM64 machine code via ART and is the gold standard for Android BLE, CameraX, Biometrics, and UI. Switching to cross-platform frameworks (Flutter/React Native) would add bridge latency to camera frames, NPU buffers, and GATT callbacks.
2. **Why the current prototypes feel sluggish and naive:**
   - **Fake `delay(...)` everywhere:** `OnDeviceAiProvider`, `OnDeviceInferenceManager`, and `BluetoothRepositoryImpl` deliberately sleep 300–1,500 ms to imitate work.
   - **Verbose JSON-in-Base64-in-JSON BLE chunking:** Splitting 180 Base64 characters wrapped inside JSON objects wastes ~65% of radio airtime and multiplies GATT write round-trips.
   - **Zero C++ / NPU acceleration:** Real LLM tokenization, tensor math, facial landmarks, and SQLCipher encryption must run inside **native C++ / JNI libraries** (`LiteRT-LM + libQnnHtp.so`, `MediaPipe Tasks Vision`, `SQLCipher`) orchestrated cleanly from Kotlin.
   - **No formal data/protocol contracts:** Without parity contracts and golden vectors, both apps drifted out of sync.

### Production Runtime Stack
- **UI, Navigation, Permissions, Orchestration:** Kotlin + Jetpack Compose (Material 3) + Hilt DI + Coroutines/StateFlow.
- **Shared Core Contract Package (`unveil.core`):** Bit-identical protocol framing, crypto, schemas, and Starbucks theme tokens verified across both repos via parity test vectors.
- **AI Inference Runtime:** C++/JNI **LiteRT-LM** + **Qualcomm QNN Hexagon HTP Delegate** (INT4 `.litertlm` weights) with automatic Adreno GPU -> CPU XNNPACK fallback.
- **Vision & Affective Pipeline:** **CameraX** (`YUV_420_888`) -> **MediaPipe Face Landmarker** (C++ GPU delegate) -> **1D Kalman Filter** -> RAM-only disposal.
- **Storage & Hardware Security:** **Room + SQLCipher (C/C++)** + **Android StrongBox Keystore** + **Class-3 BiometricPrompt** + `FLAG_SECURE`.

---

## 6. 5-Stage Master System Architecture & Taxonomy

Adapting the proven multi-tier defense-in-depth blueprint from `D:\Winner_SIH\TerraNova` (`MULTI_MASTER_ARCHITECTURE_PLAN.md`) to **offline medical privacy**:

```text
┌────────────────────────────────────────────────────────────────────────────────────────────────────────┐
│                      UNVEIL: COMPLETE 5-STAGE FLAGSHIP SYSTEM ARCHITECTURE (V2)                        │
├────────────────────────────────────────────────────────────────────────────────────────────────────────┤
│                                                                                                        │
│  [ STAGE 1: MULTI-MODAL ENCRYPTED CAPTURE & CHANNEL HEALTH GATE ]                                      │
│  • 1A. Private Vault Inputs: Freeform Journal, Somatic Body Map, Cycle/Meds, Sensitive Trauma Drawer   │
│  • 1B. Optional Affective Camera (32MP Front): CameraX YUV -> MediaPipe 52 Blendshapes (RAM-Only)      │
│  • 1C. Optional Offline Voice Reflection: Local Whisper-Tiny -> Text + Vocal Stress Jitter (No Audio)  │
│  • 1D. Channel Health State Machine: Explicit VALID / LOW_LIGHT / OCCLUDED / TIMEOUT (Zero Imputation) │
│        └── All raw records sealed in SQLCipher + StrongBox AES-256 (0 bytes unencrypted on disk) ──┐   │
│                                                                                                    │   │
│  [ STAGE 2: EDGE SIGNAL CONDITIONING, 4-MODEL ENSEMBLE & SAFETY CONSENSUS (iQOO NPU/GPU) ]         ▼   │
│  • 2A. Denoising: 1D Discrete Kalman Filters on Blendshape & Intensity Streams (Eliminates Jitter)     │
│  • 2B. Model A (Affective Micro-Encoder): Tension, Suppressed Distress, MaskingMismatch Index          │
│  • 2C. Model B (Longitudinal Correlator): Local Embeddings + Lag Analysis (12m Pills <-> Cycle Issues) │
│  • 2D. Model C (NPU Masking Synthesizer): LiteRT-LM INT4 on Hexagon HTP NPU -> Shame-Free Clinical Draft│
│  • 2E. Model D1 (Deterministic Safety & Grounding Gate): Zero-Hallucination Citation Check,            │
│        Regex+NER PII Firewall, Softmax/Evidence Confidence Gate, Offline Crisis Safety Override        │
│        └── Patient Preview & Redaction Sandbox (Mandatory Human Sign-Off Before Radio Opens) ──────┐   │
│                                                                                                    │   │
│  [ STAGE 3: "THEN AND THEN ONLY" SELECTIVE GATE & ZERO-TRUST BLE V2 TRANSPORT ]                    ▼   │
│  • 3A. QR OOB Pairing: Doctor QR (PubKeyHash + Nonce) -> Patient Scan -> 4-Digit Trust Code (🍵 4829)  │
│  • 3B. Mutual Ephemeral ECDH (secp256r1) + HKDF-SHA256 + Deterministic Anti-Replay 96-bit Nonce        │
│  • 3C. Binary Wire Frame: GZIP + AES-256-GCM + 20B Header + CRC-16-CCITT + Sliding-Window ARQ (2M PHY) │
│  • 3D. Dual-Mode Failover: BLE 5.x (Primary) | Ephemeral Wi-Fi Direct (Large PDFs) | Offline QR Card   │
│        └── Transmitted < 250ms only after explicit Patient Sandbox Lock ──────────────────────────┐   │
│                                                                                                    │   │
│  [ STAGE 4: EPHEMERAL DOCTOR SANDBOX, EMPATHY BRIEF & CRYPTOGRAPHIC AUTO-WIPE ]                    ▼   │
│  • 4A. Volatile RAM Vault: FLAG_SECURE (No Screenshots/Recents), Never Persisted to Doctor SQLite      │
│  • 4B. Masked Clinical Dossier: Patient Alias, Primary Problem, Masked Context, Trauma-Informed Cues   │
│  • 4C. Two-Way Counseling Bridge: Doctor sends Take-Home Plan & Counseling Referral over BLE           │
│  • 4D. Auto-Purge Engine: Countdown TTL / Disconnect Grace / "End Visit" -> Zeroes RAM + Signed Receipt│
│        └── Emits Signed OP_EPHEMERAL_WIPED Receipt back to Patient Phone ──────────────────────────┐   │
│                                                                                                    │   │
│  [ STAGE 5: TAMPER-EVIDENT CONSENT BLACK BOX & GOLDEN PARITY VERIFICATION ]                        ▼   │
│  • 5A. Patient-Only Consent Black Box: 48B Hash-Chained Audit Blocks (Share + Wipe Proofs, Zero PHI)   │
│  • 5B. Build-Time Parity Suite: Golden Test Vectors verify bit-identical crypto & framing across repos │
│                                                                                                        │
└────────────────────────────────────────────────────────────────────────────────────────────────────────┘
```

---

## 7. Target Hardware & Thermal/Compute Governor: iQOO 15 & iQOO 16

### Flagship Hardware Profile `[DESIGN TARGET]`

| Hardware Resource | iQOO 15 (Late 2025) | iQOO 16 (2026) | Unveil Workload Assignment |
|---|---|---|---|
| **SoC / Node** | Qualcomm **Snapdragon 8 Elite Gen 5** (3nm) | Qualcomm **Snapdragon 8 Elite Extreme Gen 6** (2nm) | Sustained multi-engine execution without thermal crashes. |
| **CPU Cores** | Octa-core Oryon (2x Prime up to 4.61 GHz + 6x Perf 3.63 GHz) | Octa-core Oryon (2x Prime up to 5.01 GHz + 6x Perf) | CBOR/GZIP, AES-256-GCM, SQLCipher, Regex PII Firewall, deterministic Model D1 rules. |
| **NPU (AI Core)** | **Qualcomm Hexagon NPU** (QNN HTP backend) | Next-gen **Qualcomm Hexagon NPU** (QNN HTP backend) | Runs INT4 quantized LLM (`1B–4B` `.litertlm`) + local embedding model completely offline. |
| **GPU** | Adreno 840 | Adreno 850 | Runs MediaPipe 478-pt Face Landmarker (52 blendshapes) + 144/165Hz Compose UI. |
| **Memory & Flash** | 12 / 16 GB LPDDR5X Ultra Pro · UFS 4.1 | 12 / 16 GB LPDDR5X Ultra Pro · UFS 4.1 | Rapid memory-mapped model loading (`mmap`) from UFS 4.1 without OS OOM kills. |
| **Cameras & Radio** | 32 MP Front · 50 MP Triple Rear · BLE 5.x 2M PHY | 32 MP Front · 50 MP Triple Rear · BLE 5.x 2M PHY | Sub-second QR OOB scan + zero-disk affective check-in + fast 2 Mbps BLE burst. |
| **OS & Security** | OriginOS 6 / Android 16 (StrongBox + Class-3 Biometrics) | OriginOS 7 / Android 17 (StrongBox + Class-3 Biometrics) | Hardware-backed encryption keys that never leave silicon. |

### Practical Compute, Memory & Thermal Governor
Running Camera + MediaPipe + a 2 GB LLM simultaneously in a warm pocket would waste battery and throttle clocks. Unveil manages hardware resources with a strict **Compute & Thermal Governor**:
1. **Mutual-Exclusion Time-Slicing:**
   - During *Check-In / Journaling*, **Adreno GPU** runs MediaPipe at a capped **15 FPS** (every 66 ms — plenty for micro-expressions while halving GPU heat). **Hexagon NPU stays unloaded (`0 MB` LLM RAM)**.
   - When the user taps **"Prepare Masked Visit Brief"**, CameraX & MediaPipe release cleanly -> **Hexagon NPU** loads the quantized `.litertlm` model into RAM with full thermal headroom.
2. **NPU Idle Auto-Unload Timer:** If the Masking Studio is backgrounded or idle for **90 seconds**, the `.litertlm` runtime releases memory immediately so background OS processes stay snappy.
3. **Runtime Delegate Fallback Ladder:**
   $$\text{QNN HTP NPU (`libQnnHtp.so`)} \;\longrightarrow\; \text{Adreno GPU (OpenCL/Vulkan)} \;\longrightarrow\; \text{CPU XNNPACK (INT4)} \;\longrightarrow\; \text{Model D1 Deterministic Template}$$
4. **Android `PowerManager.OnThermalStatusChangedListener`:**
   - `THERMAL_STATUS_MODERATE`: Caps camera capture at 10 FPS; trims LLM max context window (`4096 -> 2048` tokens).
   - `THERMAL_STATUS_SEVERE` or low RAM `< 2.5 GB` available: Pauses generative LLM and routes seamlessly to Model D1 deterministic clinical synthesis with an explicit UI status badge.

---

## 8. Deep Multi-Model On-Device AI & Privacy-Masking Architecture

Instead of trusting a single prompt to summarize trauma and preserve privacy, Unveil adopts the **4-Model Ensemble + Deterministic Safety Consensus Pattern** (inspired by `TerraNova`'s Model A/B/C + Model D1):

```mermaid
flowchart TD
    V["Encrypted SQLCipher Vault<br/>(Journal + Cycle + Intake + Meds)"] --> B["Model B: Longitudinal Vector Correlator<br/>(Local INT8 Embeddings + Temporal Lag Engine)"]
    CAM["CameraX 52 Blendshapes + Voice Prosody<br/>(1D Kalman Filtered)"] --> A["Model A: Affective & Distress Micro-Encoder<br/>(Tension, Suppression, MaskingMismatch)"]
    B --> C["Model C: Hexagon NPU Masking Synthesizer<br/>(LiteRT-LM INT4 + QNN HTP)"]
    A --> C
    C --> D1["Model D1: Deterministic Clinical Safety & Privacy Firewall<br/>1. Grounding Citation Check (sourceIds)<br/>2. Regex + NER PII Scrubber<br/>3. Evidence Confidence Gate (tau >= 0.70)<br/>4. Offline Crisis Safety Override"]
    V -.->|"Direct ID Verification"| D1
    D1 --> SB["Patient Redaction Sandbox<br/>(Mandatory Human Review & Edit)"]
```

### Detailed Specification of Models A, B, C, and D1

#### Model A — Affective & Suppression Micro-Encoder
- **Inputs:** Kalman-filtered facial blendshape streams (Section 9) + optional local voice jitter/energy + patient's self-reported intensity slider ($0\text{--}10$).
- **Key Computed Metric — `MaskingMismatch`:**
  $$M_{\text{mask}} = \text{clamp}\left(A_{\text{facial\_distress}} - \frac{I_{\text{text\_reported}}}{10.0},\; 0.0,\; 1.0\right)$$
  - When Shanaya logs *"Mild discomfort (3/10)"* while facial jaw tension, brow furrow, and blink suppression indicate $A_{\text{facial\_distress}} = 0.85$, $M_{\text{mask}} = 0.55$ flags **emotional suppression / high internal load**.
- **Output:** Neutral clinical cue string only (never raw facial scores or images).

#### Model B — Longitudinal Memory & Somatic-Temporal Correlator
- **Why Naive Last-7-Days Windows Fail:** Shanaya's abortion pill incident happened **~12 months ago**; childhood trauma happened **years earlier**. A short sliding window misses the root cause!
- **How Model B Solves It:**
  - Every encrypted vault entry & intake answer generates a lightweight local semantic vector (`384-D` INT8 quantized embedding stored inside SQLCipher).
  - Given Shanaya's active visit complaint (*"irregular period cycle"*), Model B performs **Hybrid Retrieval**:
    1. **Top-$K$ Semantic Similarity:** Finds entries mentioning *hormonal pills, pregnancy, abortion, bleeding, pelvic cramps, toxic relationship, trauma, stress*.
    2. **Temporal Lag & Volatility Scoring:** Computes rolling intensity slope $\frac{\Delta I}{\Delta t}$ and cycle interval variance $\sigma^2_{\text{cycle}}$ before vs after logged medication events.
    3. **Explicit Relevance Grouping:** Passes only verified, cited candidate snippets `[Record #14, #88, #102]` to Model C.

#### Model C — Hexagon NPU Masking Synthesizer (`LiteRT-LM` + `QNN HTP`)
- **Model Format:** INT4 quantized 1B–4B clinical/instruction LLM (e.g., Gemma 3n / Gemma 3 `.litertlm`).
- **Dual Objective Structured Output (JSON schema enforced via constrained decoding):**
  1. **Clinical Correlation:** Links symptom + physiological/medication history + psychosocial trauma concisely.
  2. **Shame-Shield Abstraction:** Rewrites graphic, self-blaming, or identifiable stories into respectful, objective third-person clinical language.
- **3 Patient-Selectable Masking Presets:**
  - **Level 3 — Strict Clinical Abstract (Max Privacy):** *"Primary: Cycle irregularity. Factors: Prior abortifacient hormonal medication (~12m ago); chronic psychosocial stress indicator."*
  - **Level 2 — Balanced Empathy Brief (Default — Shanaya Standard):** *"Problem: Menstrual cycle irregularities. Personal Context: Faced childhood trauma and bullying; took abortion pills ~1 year ago; carries unresolved emotional distress."*
  - **Level 1 — Guided Timeline Milestones:** Chronological anonymized bullets selected line-by-line by the patient.

#### Model D1 — Deterministic Clinical Safety, Grounding & Privacy Firewall (`Final Authority`)
Never trust an LLM blindly with patient privacy or medical accuracy! Model D1 runs in deterministic Kotlin/C++ **after** Model C and enforces 4 hard gates:
1. **Zero-Hallucination Citation Check:** Model C must attach `sourceRecordIds` to every clinical bullet. Model D1 verifies each ID exists in the retrieved SQLCipher set and cross-checks drug/timeframe tokens (e.g., rejects invented diagnoses, prescriptions, or unverified dates).
2. **Deterministic PII Second-Pass Scrubber:** Runs regex + local entity blocklists (person names from contacts/profile, phone numbers, emails, street addresses, school/company names, profanity/self-blame adjectives) and replaces any leakage with `[redacted]` or neutral clinical phrases.
3. **Confidence & Evidence Gate ($\tau = 0.70$):** Computes evidence strength from retrieved record count and model log-prob/consistency. Low-evidence summaries explicitly display `"Preliminary Note — Limited Historical Entries"` rather than sounding falsely authoritative.
4. **Life-Safety Offline Crisis Override:** Just like TerraNova's optical-flame override immediately triggers critical warning without waiting for neural probability, if vault entries contain persistent acute self-harm, severe domestic violence, or acute obstetric hemorrhage red flags across consecutive checks, Model D1 immediately displays a calm, private, offline **Urgent Care & Confidential Helpline Card** on the patient's own screen (and never transmits data without explicit patient confirmation).

---

## 9. Camera Facial-Feature Conditioning, Kalman Filtering & Zero-Imputation Engine

Adapting the signal-processing rigor from `D:\Winner_SIH\TerraNova\ai\configs\models\esp32s3_tinyml_sensor_health_failsafe_contract.md` to mobile camera affective sensing:

### Zero-Disk Memory Pipeline
```text
iQOO 32MP Front Camera (CameraX YUV_420_888)
   │
   ▼ [Lives < 33ms in volatile ByteBuffer — NEVER saved to disk]
Channel Health & Quality Gate
   ├── Face Bounding Box Present? (Else -> NO_FACE_TIMEOUT)
   ├── Ambient Luminance Sufficient? (Else -> LOW_LIGHT_DEGRADED)
   ├── Eye/Landmark Confidence >= 0.65? (Else -> OCCLUDED)
   └── Thermal Status < SEVERE? (Else -> THERMAL_THROTTLED)
   │
   ▼ [Only when state == CHANNEL_VALID]
MediaPipe Face Landmarker (Adreno GPU Delegate: 478 Landmarks + 52 Blendshapes)
   │
   ▼
1D Discrete Kalman Filter Bank (Per Feature Channel: Brow, Squint, LipPress, Gaze, Jaw)
   │
   ▼
Affective Instance Builder -> Encrypted Numeric Tag in SQLCipher ("Elevated tension @ 12 Nov")
   │
   ▼
Explicit `imageProxy.close()` + Buffer Zeroing (0 bytes media stored)
```

### 1. Mathematical Signal Conditioning: 1D Discrete Kalman Filter
Raw MediaPipe blendshapes jitter due to hand micro-shake, screen brightness changes, and eye blinks. For each raw blendshape reading $z_k \in [0, 1]$ at step $k$:
$$\hat{x}_k^- = \hat{x}_{k-1}, \qquad P_k^- = P_{k-1} + Q$$
$$K_k = \frac{P_k^-}{P_k^- + R}, \qquad \hat{x}_k = \hat{x}_k^- + K_k\,(z_k - \hat{x}_k^-), \qquad P_k = (1 - K_k)\,P_k^-$$
- **Tuned Noise Covariance:** $Q = 0.015$, $R = 0.25$ for sustained tension signals (`browDown`, `mouthPress`, `jawForward`); fast blink bursts are filtered separately as blink-rate frequency (blinks/min).

### 2. Standardized Channel Health Enum & Zero-Imputation Rule
```kotlin
enum class AffectiveChannelHealth {
    VALID,              // Face centered, crisp landmarks, well-lit
    LOW_LIGHT,          // Luma below reliable threshold -> camera cues bypassed
    OCCLUDED,           // Hand/mask/glasses glare blocking landmarks
    TIMEOUT,            // No face detected for > 2.0 seconds
    THERMAL_THROTTLED,  // Device thermal governor paused GPU pipeline
    DISABLED_BY_USER    // Opted out by patient
}
```
- **Absolute Zero-Imputation Rule:** If camera state is `LOW_LIGHT`, `OCCLUDED`, or `TIMEOUT`, Unveil **NEVER** inserts `0.0` into the Affective Vector (which would falsely tell Model A *"patient is completely relaxed"*). Instead, Model A blocks facial contribution and operates transparently on text + somatic history only (`affectiveSource = TEXT_AND_HISTORY_ONLY`).

---

## 10. Zero-Trust Ephemeral BLE V2, Binary Wire Framing & Transport Failover

Eliminating every protocol bug found in Section 4 with a deterministic, high-throughput transport stack modeled on `TerraNova`'s packed binary framing + CRC-16 + anti-replay nonces.

### 1. Shared GATT Profile (Unified Across Both Apps)
- **Service UUID:** `8f7a1000-7d6b-4c3a-9e21-6b8f2a1c0001`
- **`CONTROL_CHAR_UUID` (`8f7a1001-...`):** `PROPERTY_READ | PROPERTY_WRITE | PROPERTY_NOTIFY` + CCCD `0x2902`
- **`DATA_CHAR_UUID` (`8f7a1002-...`):** `PROPERTY_READ | PROPERTY_NOTIFY` + CCCD `0x2902` *(Fixes missing notify/CCCD bug in current `UnveilBleRepository.kt`!)*
- **Physical Link Optimization:** Negotiates **MTU = 512 bytes** and requests **`BluetoothDevice.PHY_LE_2M`** (2 Mbps BLE 5.x physical layer supported natively on iQOO 15/16).

### 2. Architectural Inversion: 100% Patient-Owned Push (Doctor-Pull Removed)
In the legacy prototype, `Unveil Doctor` (`PatientConsentScreen.kt`) displayed a checklist of the patient's internal data categories and sent pull requests (`PatientDataRequestMessage`). **We completely remove that Doctor-Pull flow** from the V2 architecture because:
- Letting the doctor see what private drawers exist and ask for *"Journal Entries"* puts the patient under clinical pressure (if Shanaya rejects a specific requested category, the doctor immediately suspects she is hiding something).
- In real clinical care, **the Patient alone owns, accesses, authorizes, and pushes** their own health context.

**How V2 Authorization Works (`Patient-Initiated Push`):**
1. **Zero Vault Visibility for Doctor:** `Unveil Doctor` has **no** category checklist screen (`PatientConsentScreen` removed) and **no** pull-request protocol (`ConsentRequestMessage` / `PatientDataRequestMessage` removed). Doctor stays in a simple **Passive Clinic Receiver ("Ready for Patient Brief")** state displaying a rotating Clinic QR Code.
2. **100% Patient-Side Access, Masking & Authorization:** Inside `Unveil Patient`, Shanaya alone decides which records feed Model B/C/D1, adjusts her Shield Level (1/2/3), edits the masked preview card, and unlocks transfer with **Biometrics / Vault PIN**.
3. **Patient-Initiated Push (`OP_PATIENT_BRIEF_PUSH`):** Only when Shanaya scans the Clinic QR and taps **"Authorize & Share Masked Brief"** does `Unveil Patient` open BLE transmission. If extra documents (e.g., a lab PDF) are helpful later during conversation, the doctor simply asks verbally and **Shanaya triggers an optional second patient-side push** on her own terms.

### 3. "THEN AND THEN ONLY" Transmission Gate + QR OOB Pairing
1. **Clinic QR Out-of-Band Handshake:**
   - `Unveil Doctor` generates an ephemeral `secp256r1` keypair + 128-bit `sessionNonce` and renders a rotating Clinic QR code (never broadcasts permanent identity in clear BLE packets).
   - `Unveil Patient` scans QR -> verifies doctor signature/fingerprint -> starts targeted BLE advertising with matching rotating session tag.
   - Prevents rogue clinic spoofing or accidentally pairing with another patient sitting in the waiting room!
2. **Mutual Ephemeral ECDH + Unified HKDF-SHA256:**
   - Both devices compute `sharedSecret = ECDH(myPriv, peerPub)`.
   - Both run **identical HKDF-SHA256** (`salt = SHA256(Nonce_D || Nonce_P)`, `info = "UNVEIL_SESSION_V2"` + `0x01` counter byte) -> derives 256-bit `K_enc` + **4-Digit Short Authenticated String (`🍵 4829`)** shown on both screens.
3. **"THEN AND THEN ONLY" Radio Gate:** Zero health bytes can be queued for `DATA_CHAR_UUID` until **all 3** hold true: `(PatientBiometricAuth == true) && (SandboxApproved == true) && (TrustCodeConfirmed == true && ModelD1Firewall == PASS)`.

### 4. Compact 20-Byte Binary Chunk Frame + Anti-Replay Protection
Instead of wrapping 180-char Base64 strings inside JSON envelopes, the GZIP-compressed masked dossier is encrypted with **AES-256-GCM** using a deterministic anti-replay 96-bit nonce:
$$\text{IV}_{96} = \text{SenderRole}_{8\text{b}} \parallel \text{SessionTag}_{24\text{b}} \parallel \text{MonotonicPacketSeq}_{64\text{b}}$$
Then sliced into binary BLE frames (`<= 490 B` total frame within 512 MTU):

| Offset | Field | Type | Description |
|---|---|---|---|
| `0..1` | `magic` | `uint16` | Fixed sync header `0x5556` (`"UV"`) |
| `2` | `version` | `uint8` | Protocol version `0x02` |
| `3` | `flags` | `uint8` | Bit0=GZIP, Bit1=PatientToDoctor, Bit2=TakeHomePlan, Bit3=FinalChunk |
| `4..7` | `transferId` | `uint32` | Unique transfer identifier |
| `8..9` | `chunkIndex` | `uint16` | `1 .. totalChunks` (1-indexed) |
| `10..11` | `totalChunks` | `uint16` | Total binary chunks in envelope |
| `12..13` | `payloadLen` | `uint16` | Exact byte count of `chunkBytes` (fixes binary-vs-Base64 bug!) |
| `14..15` | `crc16` | `uint16` | Pre-decryption **CRC-16-CCITT (`0x1021`)** over bytes `0..13` + `chunkBytes` |
| `16..19` | `sessionSeq` | `uint32` | Strictly monotonic sequence number (blocks replay attacks) |
| `20..(20+N-1)` | `chunkBytes` | `byte[N]` | Raw slice of `[IV_12B || AES_GCM_Ciphertext || GCM_Tag_16B]` |

- **Pre-Decryption Rejection:** Corrupt packets fail CRC-16 in microseconds before touching memory or AES-GCM decryption.
- **Sliding-Window ARQ:** Patient streams windows of 4 chunks (`DATA_CHAR_UUID`), Doctor returns compact selective ACK/NACK bitmasks (`CONTROL_CHAR_UUID`), retransmitting only lost chunks. Typical masked dossier transfers in **< 250 ms**.

### 5. Dual-Mode Transport Failover (`[DESIGN TARGET]`)
Borrowing `TerraNova`'s resilience philosophy (no single wireless failure strands the patient):
1. **Tier 1 (Default):** BLE 5.x 2M PHY (zero internet, zero Wi-Fi needed).
2. **Tier 2 (Optional Large Attachment Burst):** If the patient explicitly approves heavy lab PDFs/imaging (> 50 KB), BLE negotiates an **ephemeral Wi-Fi Direct / Local P2P socket** encrypted with a subkey derived from the same BLE ECDH secret.
3. **Tier 3 (Zero-Radio Failsafe):** If Bluetooth hardware malfunctions in a rural clinic, `Unveil Patient` offers **Wordless Masked Screen Mode** (or compressed animated QR chunks scanned by the Doctor's camera) with zero radio dependency.

---

## 11. Ephemeral Doctor Sandbox, Auto-Wipe Engine & Hash-Chained Audit Black Box

### A. Doctor Side: Ephemeral Volatile Sandbox & Cryptographic Zeroization
`Unveil Doctor` must **never** keep Shanaya's sensitive briefing after the visit ends:
1. **Volatile Memory Only:** `PatientTransferPayloadV2` lives solely in an in-memory encrypted heap wrapper (`EphemeralSessionVault`), **never written to `DoctorDatabase` SQLite**. (Doctor's own credentials & clinic settings reside in a separate **SQLCipher + StrongBox** database.)
2. **Anti-Leak Window Guards:** `WindowManager.LayoutParams.FLAG_SECURE` blocks Android screenshots, screen recording, and Recent Apps thumbnail snapshots while an active patient brief is displayed.
3. **3-Trigger Auto-Wipe Watchdog:**
   - **Trigger 1 (Manual):** Doctor or Patient taps **"End Appointment & Wipe"**.
   - **Trigger 2 (TTL Countdown):** Live green timer bar (`"Ephemeral Brief · Auto-wipes in 29:45"`); expires cleanly at `00:00`.
   - **Trigger 3 (Proximity Disconnect):** If BLE disconnects and isn't resumed within a short grace window (e.g., 5 minutes after appointment close), automatic purge runs.
4. **Cryptographic Zeroization:** Overwrites decrypted byte arrays and character buffers with `0x00`, drops session `SecretKey` references, clears Compose navigation backstack state, and transmits a signed **`OP_EPHEMERAL_WIPED`** receipt back to `Unveil Patient` before closing GATT.

### B. Patient Side: Tamper-Evident Consent & Wipe "Black Box" Ledger
Adapted from `TerraNova`'s 48-byte SHA-256 chained `BlackBoxRecorder` (`black_box_service.py`):
- Inside `Unveil Patient`'s SQLCipher database, a dedicated **`consent_black_box`** table logs every external sharing lifecycle event (NEVER raw diary text — only `sessionHash`, `approvedCategoryBitmask`, `maskShieldLevel`, `doctorFingerprintShort`, `wipeConfirmedFlag`, `timestampEpoch`, `crc16`, and **`prevBlockSha256[0..5]`**).
- Gives Shanaya an **immutable cryptographic proof trail**:
  - `Block #14`: *Masked Brief (Level 2) shared with Dr. M. Patel (Fingerprint 7F:A3) · 11:32 AM*
  - `Block #15`: *Doctor Device Signed Wipe Confirmed (`OP_EPHEMERAL_WIPED`) · 11:54 AM · Chain Verified ✓*

---

## 12. Protocol Parity Contract, Golden Vectors & Red-Team Verification Plan

Directly inspired by `TerraNova`'s `parity_test.py` and `ROUND2_PREPROCESSING_CONTRACTS` so `Unveil_Patient` and `Unveil_Doctor` can **never** silently drift out of sync again:

1. **Machine-Readable Parity Contract (`unveil_protocol_parity_contract.json`):**
   - Stored identically in both `Unveil_Patient` and `Unveil_Doctor` (`spandan` branches) and checked by CI/Gradle unit tests.
   - Locks: Service/Char UUIDs, HKDF salt/info formula, `IV_96` layout, 20B binary header offsets, CRC-16-CCITT polynomial (`0x1021`, init `0xFFFF`), category bitmasks, and Kalman filter constants ($Q, R$).
2. **Golden Test Vectors (`UnveilProtocolParityTest.kt`):**
   - Fixed test ECDH keypairs + fixed nonces + Shanaya sample masked payload -> asserts **byte-for-byte identical** HKDF `K_enc`, GZIP+AES-GCM ciphertext, 20B chunk headers, CRC-16 checksums, and Doctor reassembly output in both repositories.
3. **AI Masking & Red-Team Benchmark Matrix `[DESIGN TARGET — REQUIRES BENCHMARK]`:**

| Metric | Acceptance Target | How Tested |
|---|---|---|
| **PII / Name Leakage Rate** | **0.0%** | 100+ synthetic adversarial trauma stories injected with names, phone numbers, addresses, and clinic cities; verify Model C + Model D1 PII Firewall strips 100%. |
| **Zero-Hallucination Grounding** | **100% ID-Cited** | Verify Model D1 rejects any generated drug/timeframe/symptom lacking a matching encrypted SQLCipher `sourceRecordId`. |
| **BLE V2 End-to-End Transfer** | **< 250 ms** (typical masked brief) | Two physical Android phones (iQOO 15/16) over BLE 5.x 2M PHY MTU 512 with simulated packet drops to verify sliding-window ARQ recovery. |
| **Doctor Wipe Completeness** | **0 lingering bytes** | Heap/storage inspection after `End Visit` and TTL expiration confirms zero decrypted patient fields remain in RAM or disk. |

---

## 13. Visual Design System: "Starbucks Cup Off-White" Sanctuary Theme

Both apps drop the cold dark-navy/neon-cyan aesthetic (`#030B20` / `#19C8E8`) and adopt a unified, tactile, warm **Starbucks paper-cup sanctuary palette** shared identically via `StarbucksCupTheme`:

| Token Name | Hex Code | Visual Inspiration | Role Across Both Apps |
|---|---|---|---|
| **`CupCreamCanvas`** | `#F7F4EF` | Unbleached paper cup body | Primary warm off-white screen background |
| **`OatMilkSurface`** | `#FFFFFF` | Steamed oat milk foam | Elevated cards, Masked Brief card, Sandbox editor |
| **`WarmFoamSecondary`** | `#EFECE6` | Textured kraft sleeve cream | Input fields, filter chips, subtle nested trays |
| **`ParchmentBorder`** | `#E2DCD2` | Soft paper seam | `1.dp` calm hairline outlines replacing harsh shadows |
| **`SirenForestGreen`** | `#006241` | Classic Starbucks Siren Green | Primary CTAs, active locks, verified QR/BLE states |
| **`MatchaSage`** | `#3E7C59` | Soft matcha botanical green | Positive trends, healing badges, `"Masked & Safe"` pills |
| **`MintFoamWash`** | `#E6F0EC` | Pale eucalyptus wash | Privacy-reassurance callouts & wipe-confirmed banners |
| **`CaramelWarmth`** | `#B87D4B` | Warm roasted caramel | Trauma-informed doctor cues, sensitive drawer highlights |
| **`EspressoInk`** | `#1E1B18` | Dark espresso roast | Primary headings & body copy (warm contrast, never `#000000`) |
| **`MochaMuted`** | `#635B52` | Warm mocha grey-brown | Secondary labels, timestamps, field hints |
| **`TerracottaAlert`** | `#B83A3A` | Warm terracotta clay | Wipe/disconnect actions, urgent warnings (never neon red) |
| **`DoctorPineHeader`** | `#1E4D3B` | Deep clinical pine | Distinguishes `Unveil Doctor` top bars while keeping family harmony |

- **Shape & Motion:** `22.dp` organic cup-curve cards, pill chips, generous `1.45x` readable line spacing, calm 120–165Hz Compose spring transitions, and zero alarming dark-cyber visuals.

---

## 14. Complete Feature Universe (Core + Practical Value-Add Modules)

### A. `Unveil Patient` — Core & Practical Add-Ons
1. **Express vs Sanctuary Intake:** Fast waiting-room intake (5 min) vs deep self-paced reflection, with explicit opt-in drawers for reproductive health, prior medications, and trauma history.
2. **Encrypted Multi-Modal Vault (SQLCipher + StrongBox):** Daily journal, cycle/medication logger, active health issues, and encrypted medical record/PDF attachment locker.
3. **2-Pass NPU AI Masking Studio + Redaction Sandbox:** Connects symptoms to long-term hidden causes (Model B -> Model C -> Model D1) and presents a **Side-by-Side Diff ("Your Raw Diary" vs "Exact Card Doctor Sees")** with one-tap line editing.
4. **Zero-Disk Affective Camera Check-In:** Optional 32MP front-camera micro-expression capture (MediaPipe + Kalman filter) detecting hidden distress (`MaskingMismatch`) with instant RAM-only frame disposal.
5. **Duress / Decoy Vault PIN (Real-World Safety):** If forced by a partner or family member to unlock the app, a secondary PIN opens a benign *"Daily Hydration & Sleep Tracker"* decoy space while hiding the true sensitive vault.
6. **"Wordless Visit" Flashcard & QR Stream Failsafe:** If Bluetooth fails or the patient cannot speak, one tap shows a calm, clean Masked Brief Card (behind biometric return lock) or encrypted QR stream.
7. **Somatic Cycle-Trauma Correlation Graph:** Visualizes menstrual cycles, hormonal/abortifacient medication dates, emotional intensity slopes ($\Delta I/\Delta t$), and sleep on one clean warm chart.
8. **Offline Grounding Breath Pacer & Crisis Shield:** When acute panic or crisis red flags trigger Model D1's offline safety override, a gentle Starbucks-cream **4-7-8 breathing orb** and local helpline resources appear smoothly.
9. **Hash-Chained Consent & Wipe Black-Box Ledger:** Cryptographic local proof of every doctor share and confirmed wipe.
10. **Argon2id Encrypted Offline Vault Backup (`.unveilvault`):** Zero-cloud single-file encrypted export/restore when switching phones.

### B. `Unveil Doctor` — Core & Practical Add-Ons
11. **StrongBox + Biometric Clinician Gate:** Secures doctor account profiles (replacing current unencrypted Room setup).
12. **Rotating Clinic QR + BLE V2 Receiver:** Eliminates waiting-room mis-pairing; confirms matching 4-digit Trust Code (`🍵 4829`) and streams binary chunks in `< 250 ms`.
13. **Masked Clinical Dossier Viewer:** Clean, structured brief (`Alias/Age/Gender`, `Primary Concern`, `Masked Personal & Medication Context`, `Affective Care Cues`) — zero diary clutter.
14. **Trauma-Informed Clinician Conversation Prompts:** Non-judgmental communication tips tailored to the masked context so the doctor immediately builds psychological safety (like Shanaya's doctor gently linking past hormonal pills to her cycle).
15. **Two-Way "Take-Home Care & Counseling Bridge":** Before closing the session, the doctor can push a structured explanation + follow-up plan + confidential counseling referral over the active BLE session directly into Shanaya's private vault.
16. **Ephemeral TTL Countdown & Cryptographic Auto-Wipe:** Live countdown banner, `FLAG_SECURE` anti-screenshot protection, RAM-only storage, zeroization on visit end, and signed `OP_EPHEMERAL_WIPED` receipt.

---

## 15. Step-by-Step Build Roadmap (From Zero to Flagship Release)

- **Phase 1 — Unified Core, Starbucks Off-White Theme & Vault Hardening**
  - Mirror identical `unveil.core` protocol, crypto, parity contract, and `StarbucksCupTheme` packages into both `Unveil_Patient` and `Unveil_Doctor` (verified via CI parity test so both GitHub repos stay 100% standalone-buildable).
  - Replace all hardcoded dark-navy/cyan screens (`MainActivity.kt`, `JournalScreen.kt`, `AIInsightsScreen.kt`, `Color.kt`) with warm `#F7F4EF` / `#006241` / `#1E1B18` tokens.
  - Wire Hilt DI cleanly across both apps, upgrade `DoctorDatabase` to SQLCipher + StrongBox + BiometricPrompt, add `FLAG_SECURE`, and remove all silent `"Jane Doe"` / `"Dr. House"` fake fallbacks from release paths.
- **Phase 2 — Zero-Trust BLE V2 + Patient-Owned Push + Ephemeral Wipe + Black-Box Ledger**
  - Remove legacy Doctor-pull category-selection flow (`PatientConsentScreen`, `ConsentRequestMessage`, `PatientDataRequestMessage`) and switch strictly to **Patient-Initiated Push (`OP_PATIENT_BRIEF_PUSH`)** unlocked by patient biometric/PIN authorization.
  - Implement QR OOB pairing, mutual ECDH `secp256r1` + HKDF-SHA256, 20-byte binary chunking with CRC-16-CCITT, BLE 5.x 2M PHY + MTU 512, sliding-window ARQ, `EphemeralSessionVault` auto-wipe + `OP_EPHEMERAL_WIPED` receipt, and Patient-side hash-chained `consent_black_box` ledger.
  - Pass full `UnveilProtocolParityTest` golden-vector verification across both repos.
- **Phase 3 — iQOO NPU AI Ensemble (`Model B -> C -> D1`) & Redaction Sandbox**
  - Integrate **LiteRT-LM + Qualcomm QNN HTP (`libQnnHtp.so`)** with GPU/CPU fallback and Thermal/Memory Governor.
  - Build local embedding vector retriever (Model B), INT4 shame-shield masker (Model C), deterministic grounding + PII firewall + crisis override (Model D1), and mandatory Patient Redaction Sandbox.
- **Phase 4 — CameraX + MediaPipe Affective Kalman Engine (`Model A`)**
  - Integrate CameraX `ImageAnalysis` + MediaPipe 52-Blendshape Face Landmarker with `AffectiveChannelHealth` zero-imputation gates, 1D Kalman filters, `MaskingMismatch` scoring, and verified zero-disk frame disposal.
- **Phase 5 — Value-Add Modules & iQOO 15 / 16 Two-Device Benchmark Verification**
  - Build Duress/Decoy Vault PIN, Somatic Cycle-Trauma Graph, Wordless Flashcard, Grounding Breath Pacer, Trauma-Informed Doctor Prompts, Two-Way Take-Home Bridge, and physical two-device benchmarking (recording actual NPU tokens/sec, BLE transfer latency, thermal stability, and 0% PII leakage).

---

## 16. Two-Repo Git Collaboration & `spandan` Branch Strategy

Because `Unveil_Patient` and `Unveil_Doctor` live in **two separate GitHub repositories** (`codingdemon-Atharva/Unveil_Patient.git` and `codingdemon-Atharva/Unveil_Doctor.git`), every commit stays isolated on your dedicated **`spandan`** branch while keeping `main` completely untouched.

### Active Repository State `[VERIFIED IN GIT]`
- **`Unveil_Patient`** (`https://github.com/codingdemon-Atharva/Unveil_Patient.git`)
  - Active branch: `* spandan` (`1e04575`, tracking `origin/spandan`)
  - Untouched baseline: `main` (`1e04575`, tracking `origin/main`)
- **`Unveil_Doctor`** (`https://github.com/codingdemon-Atharva/Unveil_Doctor.git`)
  - Active branch: `* spandan` (`59ebb84`, tracking `origin/spandan`)
  - Untouched baseline: `main` (`59ebb84`, tracking `origin/main`)

### Collaboration & Parity Rules
1. **Self-Contained Dual-Repo Rule:** Never import source files via relative `../` paths outside a repo folder, because collaborators cloning only `Unveil_Patient` or `Unveil_Doctor` from GitHub must be able to build cleanly. Shared contract files (`unveil.core`) and `unveil_protocol_parity_contract.json` live inside **both** repos and are verified byte-identical before pushing.
2. **Commit & Push Only to `spandan`:**
   ```powershell
   # In D:\Unveil\Unveil_Patient
   git add .
   git commit -m "Phase X: <clear change summary>"
   git push origin spandan

   # In D:\Unveil\Unveil_Doctor
   git add .
   git commit -m "Phase X: <clear change summary>"
   git push origin spandan
   ```
3. **Pull Teammate Updates Safely:** `git fetch origin; git merge origin/main` inside `spandan`.
4. **Pull Requests:** When verified on hardware, open PRs from `spandan -> main` in both GitHub repositories.
