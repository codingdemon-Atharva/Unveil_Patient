package com.example.unveilpatient.doctor.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.unveilpatient.ai.analysis.LongitudinalCorrelator
import com.example.unveilpatient.ai.safety.ClinicalSafetyFirewall
import com.example.unveilpatient.data.local.HealthIssueEntity
import com.example.unveilpatient.data.local.HealthRecordEntity
import com.example.unveilpatient.data.local.JournalEntryEntity
import com.example.unveilpatient.data.local.PatientEntity
import com.example.unveilpatient.data.repository.HealthIssueRepository
import com.example.unveilpatient.data.repository.HealthRecordRepository
import com.example.unveilpatient.data.repository.JournalRepository
import com.example.unveilpatient.data.repository.PatientRepository
import com.unveil.core.protocol.AffectiveChannelHealth
import com.unveil.core.protocol.InferenceSource
import com.unveil.core.protocol.MaskedBriefingV2
import com.unveil.core.protocol.MaskingShieldLevel
import com.unveil.core.theme.SanctuaryCard
import com.unveil.core.theme.SanctuaryColors
import com.unveil.core.theme.SanctuaryDivider
import com.unveil.core.theme.SanctuaryOutlinedButton
import com.unveil.core.theme.SanctuaryPillBadge
import com.unveil.core.theme.SanctuaryPrimaryButton
import com.unveil.core.theme.SanctuarySectionHeader
import com.unveil.core.theme.SanctuaryTonalCard
import com.unveil.core.theme.sanctuaryFilterChipColors
import com.unveil.core.theme.sanctuarySwitchColors
import kotlinx.coroutines.flow.firstOrNull
import java.util.UUID

@Composable
fun DoctorSharingScreen(
    patientRepository: PatientRepository,
    healthIssueRepository: HealthIssueRepository,
    journalRepository: JournalRepository,
    healthRecordRepository: HealthRecordRepository,
    onBack: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0: Prepare & Mask Brief, 1: Clinic QR & BLE V2 Push
    var showWordlessFlashcard by remember { mutableStateOf(false) }

    var patient by remember { mutableStateOf<PatientEntity?>(null) }
    var healthIssues by remember { mutableStateOf<List<HealthIssueEntity>>(emptyList()) }
    var journalEntries by remember { mutableStateOf<List<JournalEntryEntity>>(emptyList()) }
    var healthRecords by remember { mutableStateOf<List<HealthRecordEntity>>(emptyList()) }

    var selectedShieldLevel by remember { mutableStateOf(MaskingShieldLevel.LEVEL_1_CONTEXTUAL_CLINICAL) }
    var includeProfileAlias by remember { mutableStateOf(true) }
    var includeHealthIssues by remember { mutableStateOf(true) }
    var includeApprovedJournals by remember { mutableStateOf(false) }
    var includeApprovedRecords by remember { mutableStateOf(true) }

    var stagedBrief by remember { mutableStateOf<MaskedBriefingV2?>(null) }

    LaunchedEffect(Unit) {
        patient = patientRepository.getPatient()
        healthIssues = healthIssueRepository.getAllIssues().firstOrNull() ?: emptyList()
        journalEntries = journalRepository.getAllEntries().firstOrNull() ?: emptyList()
        healthRecords = healthRecordRepository.getAllRecords().firstOrNull() ?: emptyList()
    }

    val approvedJournals = remember(journalEntries) {
        journalEntries.filter { it.includeInAiAnalysis }
    }
    val approvedRecords = remember(healthRecords) {
        healthRecords.filter { it.includeInAiAnalysis }
    }

    val aliasLabel = remember(patient, includeProfileAlias) {
        val p = patient
        if (!includeProfileAlias || p == null) {
            "Anonymous Patient"
        } else {
            val firstName = p.name.trim().substringBefore(" ").ifBlank { "Patient" }
            val genderChar = p.gender.trim().firstOrNull()?.uppercaseChar()?.toString() ?: ""
            val agePart = if (p.age > 0) "${p.age}" else ""
            if (genderChar.isNotBlank() && agePart.isNotBlank()) "$firstName $genderChar$agePart" else firstName
        }
    }

    val presentingComplaint = remember(patient, healthIssues) {
        patient?.mainConcern?.takeIf { it.isNotBlank() }
            ?: healthIssues.firstOrNull()?.title
            ?: "General consultation"
    }

    val scopedAudit = remember(
        selectedShieldLevel,
        patient,
        healthIssues,
        approvedJournals,
        approvedRecords,
        includeProfileAlias,
        includeHealthIssues,
        includeApprovedJournals,
        includeApprovedRecords
    ) {
        val selectedIssues = if (includeHealthIssues) healthIssues else emptyList()
        val selectedJournals = if (includeApprovedJournals) approvedJournals else emptyList()
        val selectedRecords = if (includeApprovedRecords) approvedRecords else emptyList()
        val candidate = LongitudinalCorrelator.synthesizeMaskedBriefing(
            patient = patient,
            healthIssues = selectedIssues,
            approvedJournals = selectedJournals,
            approvedRecords = selectedRecords,
            shieldLevel = selectedShieldLevel
        ).copy(
            patientDisplayAlias = aliasLabel,
            presentingComplaint = presentingComplaint
        )
        val validIds = (
            selectedIssues.map { "issue:${it.id}" } +
                selectedJournals.map { "journal:${it.id}" } +
                selectedRecords.map { "record:${it.id}" }
            ).toSet()
        ClinicalSafetyFirewall.inspectAndSanitizeBriefing(
            candidate = candidate,
            validVaultRecordIds = validIds,
            protectedFullName = patient?.name.orEmpty(),
            protectedLocation = patient?.location.orEmpty(),
            rawTextsForCrisisCheck = listOf(presentingComplaint) + selectedJournals.map { "${it.title} ${it.description}" }
        )
    }

    val maskedContextPreview = scopedAudit.sanitizedBriefing.maskedClinicalContext

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SanctuaryColors.WarmCupCream)
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = SanctuaryColors.EspressoInk)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "Share with Doctor",
                    style = MaterialTheme.typography.titleLarge,
                    color = SanctuaryColors.EspressoInk
                )
                Text(
                    "Patient-owned ephemeral push · No clinic pull",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SanctuaryColors.MochaMuted
                )
            }
            Surface(
                onClick = { showWordlessFlashcard = true },
                shape = RoundedCornerShape(50),
                color = SanctuaryColors.CaramelWash,
                border = BorderStroke(1.dp, SanctuaryColors.CaramelWarmth.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Badge,
                        contentDescription = "Wordless Visit Card",
                        tint = SanctuaryColors.CaramelWarmth,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "Visit Card",
                        color = SanctuaryColors.CaramelWarmth,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        TabRow(
            selectedTabIndex = activeTab,
            containerColor = SanctuaryColors.WarmCupCream,
            contentColor = SanctuaryColors.SirenForestGreen,
            divider = { SanctuaryDivider() }
        ) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = {
                    Text(
                        "1. Prepare & Mask",
                        color = if (activeTab == 0) SanctuaryColors.SirenForestGreen else SanctuaryColors.MochaMuted,
                        fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Normal
                    )
                }
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = {
                    Text(
                        "2. Clinic QR & Push",
                        color = if (activeTab == 1) SanctuaryColors.SirenForestGreen else SanctuaryColors.MochaMuted,
                        fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Normal
                    )
                }
            )
        }

        Spacer(Modifier.height(12.dp))

        if (activeTab == 1) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                BlePeripheralScreen(stagedBrief = stagedBrief)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Shield Selector Card
                SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                    SanctuarySectionHeader(
                        title = "Masking Shield Level",
                        subtitle = "Choose how much context the on-device engine discloses",
                        trailing = {
                            SanctuaryPillBadge(
                                text = "Level ${selectedShieldLevel.level}",
                                containerColor = SanctuaryColors.MintWash,
                                contentColor = SanctuaryColors.SirenForestGreen
                            )
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MaskingShieldLevel.entries.forEach { level ->
                            FilterChip(
                                selected = selectedShieldLevel == level,
                                onClick = { selectedShieldLevel = level },
                                label = { Text("Level ${level.level}", fontWeight = FontWeight.SemiBold) },
                                colors = sanctuaryFilterChipColors()
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        selectedShieldLevel.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.MochaMuted
                    )
                }

                // Consent Scopes Card
                SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                    SanctuarySectionHeader(
                        title = "Approved Push Scope",
                        subtitle = "Only checked scopes are compiled into the ephemeral packet"
                    )
                    Spacer(Modifier.height(10.dp))

                    ScopeToggleRow(
                        title = "Protected Profile Alias",
                        subtitle = aliasLabel,
                        checked = includeProfileAlias,
                        onCheckedChange = { includeProfileAlias = it }
                    )
                    SanctuaryDivider()
                    ScopeToggleRow(
                        title = "Health Issues Timeline",
                        subtitle = "${healthIssues.size} active/historical items",
                        checked = includeHealthIssues,
                        onCheckedChange = { includeHealthIssues = it }
                    )
                    SanctuaryDivider()
                    ScopeToggleRow(
                        title = "AI-Approved Journal Patterns",
                        subtitle = "${approvedJournals.size} of ${journalEntries.size} entries marked AI-approved (OFF by default)",
                        checked = includeApprovedJournals,
                        onCheckedChange = { includeApprovedJournals = it }
                    )
                    SanctuaryDivider()
                    ScopeToggleRow(
                        title = "Clinical Documents & History",
                        subtitle = "${approvedRecords.size} approved records",
                        checked = includeApprovedRecords,
                        onCheckedChange = { includeApprovedRecords = it }
                    )
                }

                // Live Redacted Packet Preview
                SanctuaryCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = SanctuaryColors.SirenForestGreen.copy(alpha = 0.3f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, null, tint = SanctuaryColors.SirenForestGreen)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Live Masked Clinic Brief Preview",
                            style = MaterialTheme.typography.titleMedium,
                            color = SanctuaryColors.EspressoInk
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    SanctuaryTonalCard(containerColor = SanctuaryColors.SecondaryFoam, contentPadding = 14.dp) {
                        Text(
                            "Patient: $aliasLabel",
                            style = MaterialTheme.typography.labelLarge,
                            color = SanctuaryColors.SirenForestGreen
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Problem: $presentingComplaint",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = SanctuaryColors.EspressoInk
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            maskedContextPreview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SanctuaryColors.MochaMuted
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, null, tint = SanctuaryColors.MatchaSage, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Automatically deleted from doctor's screen after the 15-min consultation.",
                            style = MaterialTheme.typography.labelMedium,
                            color = SanctuaryColors.MatchaSage
                        )
                    }
                }

                SanctuaryPrimaryButton(
                    text = "Stage Masked Brief & Pair with Clinic",
                    onClick = {
                        stagedBrief = scopedAudit.sanitizedBriefing.copy(
                            trustMatchCode = String.format("%04d", (1000..9999).random())
                        )
                        activeTab = 1
                    },
                    icon = Icons.AutoMirrored.Filled.Send,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showWordlessFlashcard) {
        AlertDialog(
            onDismissRequest = { showWordlessFlashcard = false },
            containerColor = SanctuaryColors.OatMilkWhite,
            icon = {
                Icon(
                    Icons.Default.SelfImprovement,
                    contentDescription = null,
                    tint = SanctuaryColors.SirenForestGreen,
                    modifier = Modifier.size(34.dp)
                )
            },
            title = {
                Text(
                    "For Your Consultation",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SanctuaryColors.EspressoInk,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SanctuaryTonalCard(containerColor = SanctuaryColors.MintWash, contentPadding = 16.dp) {
                        Text(
                            "\"I've prepared a short confidential summary on my phone to make sharing easier today. Whenever you're ready, I can push it directly to your screen.\"",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = SanctuaryColors.EspressoInk,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        "Show this card at the start of your visit if speaking feels overwhelming.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.MochaMuted,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                SanctuaryPrimaryButton(
                    text = "Done",
                    onClick = { showWordlessFlashcard = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }
}

@Composable
private fun ScopeToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = SanctuaryColors.EspressoInk)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = SanctuaryColors.MochaMuted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = sanctuarySwitchColors()
        )
    }
}
