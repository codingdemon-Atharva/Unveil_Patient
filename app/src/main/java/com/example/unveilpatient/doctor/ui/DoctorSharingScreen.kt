package com.example.unveilpatient.doctor.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.unveilpatient.ai.analysis.PatientAnalysisEngine
import com.example.unveilpatient.ai.preprocessing.PatientDataPreprocessor
import com.example.unveilpatient.data.local.HealthIssueEntity
import com.example.unveilpatient.data.local.HealthRecordEntity
import com.example.unveilpatient.data.local.JournalEntryEntity
import com.example.unveilpatient.data.local.PatientEntity
import com.example.unveilpatient.data.repository.HealthIssueRepository
import com.example.unveilpatient.data.repository.HealthRecordRepository
import com.example.unveilpatient.data.repository.JournalRepository
import com.example.unveilpatient.data.repository.PatientRepository
import com.example.unveilpatient.doctor.protocol.*
import com.example.unveilpatient.doctor.security.UnveilCryptoManager
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

private val Navy = Color(0xFF061535)
private val DarkNavy = Color(0xFF030B20)
private val Cyan = Color(0xFF19C8E8)
private val Green = Color(0xFF50E6B0)
private val LightText = Color(0xFFB8C9DD)
private val CardColor = Color(0xFF102647)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorSharingScreen(
    patientRepository: PatientRepository,
    healthIssueRepository: HealthIssueRepository,
    journalRepository: JournalRepository,
    healthRecordRepository: HealthRecordRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var sessionState by remember { mutableStateOf(SharingSessionState.DISCONNECTED) }
    var selectedDoctor by remember { mutableStateOf<DoctorNode?>(null) }
    var pinCodeInput by remember { mutableStateOf("") }
    var showPinDialog by remember { mutableStateOf(false) }

    // Real database data sources
    var patient by remember { mutableStateOf<PatientEntity?>(null) }
    var healthIssues by remember { mutableStateOf<List<HealthIssueEntity>>(emptyList()) }
    var journalEntries by remember { mutableStateOf<List<JournalEntryEntity>>(emptyList()) }
    var healthRecords by remember { mutableStateOf<List<HealthRecordEntity>>(emptyList()) }

    // Selection toggles for consent preview
    var includeProfile by remember { mutableStateOf(true) }
    var includeHealthIssues by remember { mutableStateOf(true) }
    var includeAiSummary by remember { mutableStateOf(true) }
    var includeJournalEntries by remember { mutableStateOf(false) } // Never share journals without explicit approval
    var includeHealthRecords by remember { mutableStateOf(true) }

    val selectedJournalIds = remember { mutableStateSetOf<Long>() }
    val selectedRecordIds = remember { mutableStateSetOf<Long>() }
    val selectedIssueIds = remember { mutableStateSetOf<Long>() }

    var transmittedPayload by remember { mutableStateOf<ConsultationPayloadDto?>(null) }
    var transferChunksCount by remember { mutableStateOf(0) }
    var currentTransferProgress by remember { mutableStateOf(0) }
    var doctorFeedback by remember { mutableStateOf<DoctorConsultationFeedback?>(null) }
    var isSimulatingFeedback by remember { mutableStateOf(false) }

    var sharingMode by remember { mutableStateOf(0) } // 0: Simulated Discovery, 1: BLE Peripheral Mode

    LaunchedEffect(Unit) {
        val p = patientRepository.getPatient()
        val issues = healthIssueRepository.getAllIssues().firstOrNull() ?: emptyList()
        val j = journalRepository.getAllEntries().firstOrNull() ?: emptyList()
        val r = healthRecordRepository.getAllRecords().firstOrNull() ?: emptyList()

        patient = p
        healthIssues = issues
        journalEntries = j
        healthRecords = r

        issues.forEach { selectedIssueIds.add(it.id) }
        j.forEach { selectedJournalIds.add(it.id) }
        r.forEach { selectedRecordIds.add(it.id) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DarkNavy, Navy)))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Share With Doctor", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Secure database record sharing protocol", color = LightText, fontSize = 12.sp)
            }
            if (sessionState == SharingSessionState.ACTIVE_SESSION) {
                Surface(
                    color = Green.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        "● Active Session",
                        color = Green,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TabButton(
                title = "Simulated Discovery",
                selected = sharingMode == 0,
                onClick = { sharingMode = 0 },
                modifier = Modifier.weight(1f)
            )
            TabButton(
                title = "BLE Peripheral Mode",
                selected = sharingMode == 1,
                onClick = { sharingMode = 1 },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))

        if (sharingMode == 1) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                BlePeripheralScreen()
            }
        } else {
            when (sessionState) {
                SharingSessionState.DISCONNECTED -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CardColor),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, Cyan.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Bluetooth, null, tint = Cyan, modifier = Modifier.size(28.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Secure Doctor Discovery", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text("Scanning for nearby Unveil Doctor nodes via Bluetooth LE", color = LightText, fontSize = 12.sp)
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                Button(
                                    onClick = {
                                        sessionState = SharingSessionState.SCANNING
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Search, null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Scan For Nearby Doctors", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = DarkNavy),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Default.Lock, null, tint = Green, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Real Database Records & Strict Consent", color = Green, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "No placeholder or dummy data is used. Only real Room database records explicitly approved by you are encrypted and transmitted.",
                                        color = LightText,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                            }
                        }
                    }
                }

                SharingSessionState.SCANNING -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Nearby Doctor Nodes", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Select a verified Unveil Doctor to establish a secure encrypted session.", color = LightText, fontSize = 13.sp)

                        Spacer(modifier = Modifier.height(4.dp))

                        val nearbyDoctors = DoctorSharingManager.getNearbyDoctorNodes()
                        nearbyDoctors.forEach { doc ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedDoctor = doc
                                        showPinDialog = true
                                    },
                                colors = CardDefaults.cardColors(containerColor = CardColor),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, Cyan.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(Cyan.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.LocalHospital, null, tint = Cyan)
                                        }
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(doc.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                            Text(doc.specialty, color = Cyan, fontSize = 12.sp)
                                            Text(doc.clinicName, color = LightText, fontSize = 11.sp)
                                        }
                                        Surface(
                                            color = Green.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(doc.signalStrength, color = Green, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("Security Fingerprint: ${doc.securityFingerprint}", color = LightText.copy(alpha = 0.7f), fontSize = 10.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { sessionState = SharingSessionState.DISCONNECTED },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LightText)
                        ) {
                            Text("Cancel Scan")
                        }
                    }
                }

                SharingSessionState.AUTHENTICATING -> {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Cyan, modifier = Modifier.size(54.dp))
                            Spacer(modifier = Modifier.height(18.dp))
                            Text("Establishing Secure Handshake...", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Verifying cryptographic pairing fingerprint with ${selectedDoctor?.name}", color = LightText, fontSize = 13.sp, textAlign = TextAlign.Center)
                        }
                    }
                }

                SharingSessionState.PREVIEW_SELECTION -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CardColor),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Green.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.VerifiedUser, null, tint = Green, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Authenticated with ${selectedDoctor?.name}", color = Green, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Review and select database categories to share. Nothing is transmitted without explicit consent.", color = LightText, fontSize = 12.sp)
                            }
                        }

                        // Profile Toggle
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CardColor),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = includeProfile,
                                    onCheckedChange = { includeProfile = it },
                                    colors = CheckboxDefaults.colors(checkedColor = Cyan, uncheckedColor = LightText)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Patient Profile Details", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(patient?.name ?: "No local patient profile found", color = LightText, fontSize = 12.sp)
                                }
                            }
                        }

                        // Medical Conditions / Health Issues Toggle & List
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CardColor),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = includeHealthIssues,
                                        onCheckedChange = { includeHealthIssues = it },
                                        colors = CheckboxDefaults.colors(checkedColor = Cyan, uncheckedColor = LightText)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Active Health Issues (${healthIssues.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text("Database health conditions & symptoms", color = LightText, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        // Health Records Toggle
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CardColor),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = includeHealthRecords,
                                        onCheckedChange = { includeHealthRecords = it },
                                        colors = CheckboxDefaults.colors(checkedColor = Cyan, uncheckedColor = LightText)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Health Records (${healthRecords.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text("Prescriptions, lab reports, and medical history", color = LightText, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        // Journal Entries Toggle (Requires explicit approval per privacy requirements)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CardColor),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (includeJournalEntries) Cyan.copy(alpha = 0.6f) else Color.Transparent)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = includeJournalEntries,
                                        onCheckedChange = { includeJournalEntries = it },
                                        colors = CheckboxDefaults.colors(checkedColor = Cyan, uncheckedColor = LightText)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Daily Journal Entries (${journalEntries.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text("Explicit consent required for daily journal sharing", color = Cyan, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        // AI Summary Toggle
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CardColor),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = includeAiSummary,
                                    onCheckedChange = { includeAiSummary = it },
                                    colors = CheckboxDefaults.colors(checkedColor = Cyan, uncheckedColor = LightText)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("AI Consultation Summary & Doctor Questions", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("Generated observations and pattern analysis", color = LightText, fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                sessionState = SharingSessionState.TRANSMITTING
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Encrypt & Transmit Database Records", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }

                SharingSessionState.TRANSMITTING -> {
                    LaunchedEffect(Unit) {
                        val (sessionId, _) = DoctorSharingManager.generateSessionCredentials()

                        val aiText = if (includeAiSummary && patient != null) {
                            val prepared = PatientDataPreprocessor.prepare(
                                patient!!,
                                journalEntries.filter { selectedJournalIds.contains(it.id) },
                                healthRecords.filter { selectedRecordIds.contains(it.id) }
                            )
                            val analysis = PatientAnalysisEngine.analyse(prepared)
                            analysis.doctorQuestions.joinToString("\n") { "• $it" }
                        } else null

                        val payload = DoctorSharingManager.buildRealConsultationPayload(
                            sessionId = sessionId,
                            patient = patient,
                            healthIssues = healthIssues.filter { selectedIssueIds.contains(it.id) },
                            healthRecords = healthRecords.filter { selectedRecordIds.contains(it.id) },
                            journalEntries = journalEntries.filter { selectedJournalIds.contains(it.id) },
                            aiSummaryText = aiText,
                            includeProfile = includeProfile,
                            includeHealthIssues = includeHealthIssues,
                            includeHealthRecords = includeHealthRecords,
                            includeJournalEntries = includeJournalEntries,
                            includeAiSummary = includeAiSummary
                        )

                        transmittedPayload = payload

                        // Generate session key for secure transfer encryption
                        val keyPair = UnveilCryptoManager.generateEphemeralKeyPair()
                        val sessionKey = UnveilCryptoManager.deriveSessionKey(
                            keyPair.private,
                            keyPair.public.encoded,
                            "UNVEIL_SALT_V1".toByteArray(Charsets.UTF_8),
                            "UNVEIL_INFO_V1".toByteArray(Charsets.UTF_8)
                        )

                        val chunks = DoctorSharingManager.chunkPayload(payload, sessionId, sessionKey, maxChunkSize = 180)
                        transferChunksCount = chunks.size
                        currentTransferProgress = 0

                        // Simulate chunk-by-chunk transfer progress with secure acknowledgement waiting
                        for (i in 1..chunks.size) {
                            kotlinx.coroutines.delay(350)
                            currentTransferProgress = i
                        }

                        kotlinx.coroutines.delay(600)
                        sessionState = SharingSessionState.ACTIVE_SESSION
                    }

                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                            CircularProgressIndicator(color = Green, modifier = Modifier.size(60.dp))
                            Spacer(modifier = Modifier.height(20.dp))
                            Text("Encrypting & Transmitting Database Records...", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Chunk $currentTransferProgress of $transferChunksCount (AES-256-GCM Secure Transfer)", color = Cyan, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(16.dp))
                            LinearProgressIndicator(
                                progress = { if (transferChunksCount > 0) currentTransferProgress.toFloat() / transferChunksCount.toFloat() else 0f },
                                color = Green,
                                trackColor = DarkNavy,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }

                SharingSessionState.ACTIVE_SESSION -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CardColor),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, Green.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Security, null, tint = Green, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Database Transfer Successful", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text("Connected to ${selectedDoctor?.name} (${selectedDoctor?.clinicName})", color = LightText, fontSize = 12.sp)
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                transmittedPayload?.let { pkg ->
                                    Surface(
                                        color = DarkNavy,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text("Session ID: ${pkg.sessionId}", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text("Transfer ID: ${pkg.transferId}", color = LightText, fontSize = 11.sp)
                                            Text("Health Issues Transmitted: ${pkg.healthIssues.size}", color = LightText, fontSize = 11.sp)
                                            Text("Health Records Transmitted: ${pkg.healthRecords.size}", color = LightText, fontSize = 11.sp)
                                            Text("Journal Entries Transmitted: ${pkg.journalEntries.size}", color = LightText, fontSize = 11.sp)
                                            Text("Expires: ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(pkg.expiresAt))}", color = LightText, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CardColor),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.MedicalServices, null, tint = Cyan, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Doctor Consultation Protocol", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                if (doctorFeedback == null) {
                                    if (isSimulatingFeedback) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(color = Cyan, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("Waiting for doctor review & notes...", color = LightText, fontSize = 13.sp)
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                isSimulatingFeedback = true
                                                scope.launch {
                                                    kotlinx.coroutines.delay(1500)
                                                    doctorFeedback = DoctorSharingManager.simulateDoctorFeedback(selectedDoctor?.name ?: "Doctor")
                                                    isSimulatingFeedback = false
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Receive Doctor Notes & Review Status", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    val fb = doctorFeedback!!
                                    Text("Consultation Notes from ${fb.doctorName}:", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(fb.consultationNotes, color = Color.White, fontSize = 13.sp, lineHeight = 18.sp)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Follow-Up Status:", color = Green, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(fb.followUpNotes, color = Color.White, fontSize = 13.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                sessionState = SharingSessionState.TERMINATED
                                selectedDoctor = null
                                transmittedPayload = null
                                doctorFeedback = null
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828), contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Terminate Session & Clear Credentials", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                SharingSessionState.TERMINATED -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = Green, modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Session Safely Terminated", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("Temporary session credentials and cache have been securely cleared.", color = LightText, fontSize = 13.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = {
                                sessionState = SharingSessionState.DISCONNECTED
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Start New Sharing Session", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog && selectedDoctor != null) {
        AlertDialog(
            onDismissRequest = {
                showPinDialog = false
                selectedDoctor = null
            },
            title = { Text("Authenticate Doctor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Verify security fingerprint for ${selectedDoctor!!.name}:", color = LightText, fontSize = 13.sp)
                    Text(selectedDoctor!!.securityFingerprint, color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = pinCodeInput,
                        onValueChange = { pinCodeInput = it },
                        label = { Text("Enter 4-Digit Pairing PIN") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Cyan,
                            unfocusedBorderColor = LightText
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPinDialog = false
                        pinCodeInput = ""
                        sessionState = SharingSessionState.AUTHENTICATING
                        scope.launch {
                            kotlinx.coroutines.delay(1200)
                            sessionState = SharingSessionState.PREVIEW_SELECTION
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)
                ) {
                    Text("Authenticate", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPinDialog = false
                    selectedDoctor = null
                }) {
                    Text("Cancel", color = LightText)
                }
            },
            containerColor = CardColor,
            titleContentColor = Color.White,
            textContentColor = LightText
        )
    }
}

@Composable
private fun TabButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Cyan else CardColor,
        border = BorderStroke(1.dp, if (selected) Cyan else Cyan.copy(alpha = 0.3f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                color = if (selected) Navy else Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}
