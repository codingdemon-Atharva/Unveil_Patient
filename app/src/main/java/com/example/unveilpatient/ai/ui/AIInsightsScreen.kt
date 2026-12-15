package com.example.unveilpatient.ai.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.unveilpatient.ai.analysis.LongitudinalCorrelator
import com.example.unveilpatient.ai.model.*
import com.example.unveilpatient.ai.safety.ClinicalSafetyFirewall
import com.example.unveilpatient.data.local.HealthIssueEntity
import com.example.unveilpatient.data.local.HealthRecordEntity
import com.example.unveilpatient.data.local.JournalEntryEntity
import com.example.unveilpatient.data.local.PatientEntity
import com.example.unveilpatient.ui.components.SomaticTimelineChartCard
import com.unveil.core.protocol.MaskingShieldLevel
import com.unveil.core.theme.SanctuaryColors
import com.unveil.core.theme.SanctuaryPillBadge
import com.unveil.core.theme.sanctuaryFilterChipColors
import com.unveil.core.theme.sanctuaryTextFieldColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val UnveilNavy = SanctuaryColors.SecondaryFoam
private val UnveilDarkNavy = SanctuaryColors.WarmCupCream
private val UnveilCyan = SanctuaryColors.SirenForestGreen
private val UnveilGreen = SanctuaryColors.MatchaSage
private val UnveilLight = SanctuaryColors.MochaMuted
private val UnveilCard = SanctuaryColors.OatMilkWhite
private val UnveilInk = SanctuaryColors.EspressoInk
private val UnveilBorder = SanctuaryColors.ParchmentBorder
private val UnveilAmber = SanctuaryColors.CaramelWarmth
private val UnveilRed = SanctuaryColors.TerracottaAlert

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIInsightsScreen(
    patientName: String,
    mainConcern: String,
    result: AiAnalysisResult,
    onBack: () -> Unit,
    approvedJournalEntries: List<JournalEntryEntity> = emptyList(),
    approvedHealthRecords: List<HealthRecordEntity> = emptyList(),
    healthIssues: List<HealthIssueEntity> = emptyList(),
    patientEntity: PatientEntity? = null
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val clipboardManager = LocalClipboardManager.current
    var copiedToClipboard by remember { mutableStateOf(false) }

    // Management state
    var isSaved by remember { mutableStateOf(result.isSaved) }
    var isDismissed by remember { mutableStateOf(result.isDismissed) }
    var showPreviousSummaryDialog by remember { mutableStateOf(false) }
    var showRemoveConfirmDialog by remember { mutableStateOf(false) }

    // Parsed structured data via AiInsightParser
    val structuredObservations = remember(result.observations) { AiInsightParser.parseObservations(result.observations) }
    val structuredPatterns = remember(result.recurringPatterns) { AiInsightParser.parseRecurringPatterns(result.recurringPatterns) }
    val structuredTrends = remember(result.changesOverTime) { AiInsightParser.parseTrends(result.changesOverTime) }
    val structuredAssociations = remember(result.possibleAssociations) { AiInsightParser.parseAssociations(result.possibleAssociations) }
    val structuredMissingInfo = remember(result.uncertainties) { AiInsightParser.parseMissingInfo(result.uncertainties) }

    // Patient editable doctor questions
    val doctorQuestions = remember(result.doctorQuestions) {
        mutableStateListOf<String>().apply { addAll(result.doctorQuestions) }
    }
    var newQuestionText by remember { mutableStateOf("") }
    var editingQuestionIndex by remember { mutableIntStateOf(-1) }
    var editingQuestionText by remember { mutableStateOf("") }
    var patientNotes by remember { mutableStateOf("") }

    // AI Feedback State
    val feedbackList = remember { mutableStateListOf<AiFeedback>() }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var selectedInsightForFeedback by remember { mutableStateOf("") }
    var selectedRating by remember { mutableStateOf(FeedbackRating.HELPFUL) }
    var feedbackNote by remember { mutableStateOf("") }

    // Doctor Sharing Approval & Masking Shield Level
    var isApprovedForDoctorSharing by remember { mutableStateOf(false) }
    var showApprovalDialog by remember { mutableStateOf(false) }
    var selectedShieldLevel by remember { mutableStateOf(MaskingShieldLevel.LEVEL_1_CONTEXTUAL_CLINICAL) }

    val sandboxAudit = remember(
        selectedShieldLevel,
        approvedJournalEntries,
        approvedHealthRecords,
        healthIssues,
        patientEntity,
        mainConcern
    ) {
        val rawTexts = listOf(mainConcern) + approvedJournalEntries.map { "${it.title} ${it.description}" }
        val candidate = LongitudinalCorrelator.synthesizeMaskedBriefing(
            patient = patientEntity,
            healthIssues = healthIssues,
            approvedJournals = approvedJournalEntries,
            approvedRecords = approvedHealthRecords,
            shieldLevel = selectedShieldLevel
        )
        val validIds = (
            healthIssues.map { "issue:${it.id}" } +
                approvedJournalEntries.map { "journal:${it.id}" } +
                approvedHealthRecords.map { "record:${it.id}" }
            ).toSet()
        ClinicalSafetyFirewall.inspectAndSanitizeBriefing(
            candidate = candidate,
            validVaultRecordIds = validIds,
            protectedFullName = patientEntity?.name ?: patientName,
            protectedLocation = patientEntity?.location.orEmpty(),
            rawTextsForCrisisCheck = rawTexts
        )
    }

    if (isDismissed) {
        Box(
            modifier = Modifier.fillMaxSize().background(UnveilDarkNavy).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.VisibilityOff, null, tint = UnveilLight, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("AI Insights have been dismissed.", color = UnveilInk, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Your original patient records remain fully preserved.", color = UnveilLight, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { isDismissed = false },
                    colors = ButtonDefaults.buttonColors(containerColor = UnveilCyan, contentColor = Color.White)
                ) {
                    Text("Restore Insights")
                }
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(onClick = onBack) {
                    Text("Go Back", color = UnveilCyan)
                }
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "AI Health Insights & Shield",
                            fontWeight = FontWeight.Bold,
                            color = UnveilInk
                        )
                        Text(
                            text = "Evidence strength: ${result.evidenceStrengthLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = UnveilGreen
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Go back",
                            tint = UnveilInk
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { isSaved = !isSaved }) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Save Analysis",
                            tint = if (isSaved) UnveilGreen else UnveilInk
                        )
                    }
                    IconButton(onClick = { showPreviousSummaryDialog = true }) {
                        Icon(Icons.Default.History, contentDescription = "Review Previous Analysis", tint = UnveilInk)
                    }
                    IconButton(onClick = { showRemoveConfirmDialog = true }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Remove Generated Analysis", tint = UnveilRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = UnveilDarkNavy)
            )
        },
        containerColor = UnveilDarkNavy
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Navigation Tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = UnveilDarkNavy,
                contentColor = UnveilCyan,
                divider = { HorizontalDivider(color = UnveilBorder) }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            "Insights & Evidence",
                            color = if (selectedTab == 0) UnveilCyan else UnveilLight,
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 14.sp
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            "Redaction Sandbox & Push",
                            color = if (selectedTab == 1) UnveilCyan else UnveilLight,
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 14.sp
                        )
                    }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (sandboxAudit.crisisDetected && sandboxAudit.crisisSupportBanner != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SanctuaryColors.TerracottaWash),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, SanctuaryColors.TerracottaAlert.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "You Are Not Alone — 24/7 Confidential Support",
                                color = SanctuaryColors.TerracottaAlert,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                sandboxAudit.crisisSupportBanner,
                                color = UnveilInk,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }

                // A. Health Overview & Timeline Intelligence Summary Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = UnveilCard),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, UnveilBorder)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = SanctuaryColors.MintWash,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Timeline,
                                        contentDescription = null,
                                        tint = UnveilCyan,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Timeline Intelligence",
                                        color = UnveilInk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "Evidence Strength: ${result.evidenceStrengthLabel}",
                                        color = UnveilGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = UnveilBorder)
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("FIRST REPORTED", color = UnveilLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(result.firstReportedDate, color = UnveilInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("MOST RECENT", color = UnveilLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(result.mostRecentReportedDate, color = UnveilInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OverviewMetricBadge("Observations", "${structuredObservations.size}", UnveilCyan)
                            OverviewMetricBadge("Patterns", "${structuredPatterns.size}", UnveilGreen)
                            OverviewMetricBadge("Evidence Items", "${result.approvedEntriesCount + result.approvedHealthRecordsCount}", UnveilAmber)
                        }
                    }
                }

                if (selectedTab == 0) {

                    // B. Patient Observations Section
                    SectionHeader("Patient Observations & Evidence", "Expandable evidence cards with supporting records", Icons.Default.Info, UnveilCyan)
                    if (structuredObservations.isEmpty()) {
                        EmptySectionCard("No approved observations found. Approve journal entries or health records to populate evidence.")
                    } else {
                        val groupedObservations = structuredObservations.groupBy { it.category }
                        groupedObservations.forEach { (category, items) ->
                            GroupedObservationCard(category = category, items = items) { insightText ->
                                selectedInsightForFeedback = insightText
                                showFeedbackDialog = true
                            }
                        }
                    }

                    // C. Recurring Patterns Section
                    SectionHeader("Recurring Patterns", "Repeated observations supported by multiple entries", Icons.Default.Psychology, UnveilGreen)
                    if (structuredPatterns.isEmpty()) {
                        EmptySectionCard("No recurring patterns detected. A single entry is never presented as a recurring pattern.")
                    } else {
                        structuredPatterns.forEach { pattern ->
                            RecurringPatternCard(pattern) { insightText ->
                                selectedInsightForFeedback = insightText
                                showFeedbackDialog = true
                            }
                        }
                    }

                    // D. Changes Over Time Section
                    SectionHeader("Changes Over Time", "Chronological trends & intensity trajectories", Icons.Default.Timeline, UnveilCyan)
                    if (approvedJournalEntries.isNotEmpty()) {
                        SomaticTimelineChartCard(approvedEntries = approvedJournalEntries)
                    }
                    if (structuredTrends.isEmpty()) {
                        EmptySectionCard("Insufficient chronological entries for time-series trend analysis.")
                    } else {
                        structuredTrends.forEach { trend ->
                            TrendCard(trend)
                        }
                    }

                    // E. Possible Associations Section
                    SectionHeader("Possible Associations", "Non-causal co-occurrence timing requiring professional review", Icons.Default.Lightbulb, UnveilAmber)
                    if (structuredAssociations.isEmpty()) {
                        EmptySectionCard("No timing coincidences or domain overlaps detected.")
                    } else {
                        structuredAssociations.forEach { assoc ->
                            AssociationCard(assoc)
                        }
                    }

                    // F. Missing Information Section
                    SectionHeader("Missing Information & Checklist", "Areas requiring additional details or tracking", Icons.Default.Checklist, UnveilRed)
                    if (structuredMissingInfo.isEmpty()) {
                        EmptySectionCard("No missing information alerts.")
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = UnveilCard),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, UnveilBorder)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                structuredMissingInfo.forEach { missing ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = UnveilRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = missing.item,
                                            color = UnveilInk,
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (feedbackList.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = UnveilCard),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, UnveilBorder)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Your Patient Feedback Log (${feedbackList.size})",
                                    color = UnveilInk,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                feedbackList.forEach { feedback ->
                                    Text(
                                        text = "• [${feedback.rating}] ${feedback.insightId} ${if (feedback.correctionNote.isNotBlank()) "— Note: ${feedback.correctionNote}" else ""}",
                                        color = UnveilLight,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                } else {
                    // G. Redaction Sandbox & Doctor Summary Tab
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = UnveilCard),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, UnveilCyan.copy(alpha = 0.28f))
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Redaction Sandbox Preview",
                                        color = UnveilInk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp
                                    )
                                    Text(
                                        "Choose how strongly your narrative is masked before pushing to Clinic QR.",
                                        color = UnveilLight,
                                        fontSize = 12.sp
                                    )
                                }
                                SanctuaryPillBadge(
                                    text = "Level ${selectedShieldLevel.level}",
                                    containerColor = SanctuaryColors.MintWash,
                                    contentColor = UnveilCyan
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MaskingShieldLevel.entries.forEach { level ->
                                    FilterChip(
                                        selected = selectedShieldLevel == level,
                                        onClick = { selectedShieldLevel = level },
                                        label = { Text("L${level.level}", fontWeight = FontWeight.SemiBold) },
                                        colors = sanctuaryFilterChipColors(UnveilCyan)
                                    )
                                }
                            }

                            Text(
                                selectedShieldLevel.description,
                                color = UnveilLight,
                                fontSize = 12.sp
                            )

                            Surface(
                                color = SanctuaryColors.SecondaryFoam,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, UnveilBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "MASKED CLINIC BRIEF PREVIEW",
                                            color = UnveilCyan,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp
                                        )
                                        Text(
                                            "${sandboxAudit.redactedTokenCount} PII tokens scrubbed",
                                            color = UnveilGreen,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        sandboxAudit.sanitizedBriefing.maskedClinicalContext,
                                        color = UnveilInk,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp
                                    )
                                    if (sandboxAudit.sanitizedBriefing.suspectedBiologicalLinks.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        sandboxAudit.sanitizedBriefing.suspectedBiologicalLinks.take(3).forEach { link ->
                                            Text(
                                                "• $link",
                                                color = UnveilLight,
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = UnveilCard),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, UnveilBorder)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Consultation Summary",
                                        color = UnveilInk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    )
                                    Text(
                                        text = if (isApprovedForDoctorSharing) "Approved for Clinic BLE Push" else "Pending patient review & approval",
                                        color = if (isApprovedForDoctorSharing) UnveilGreen else UnveilCyan,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Button(
                                    onClick = { showApprovalDialog = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isApprovedForDoctorSharing) UnveilGreen else UnveilCyan,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = if (isApprovedForDoctorSharing) "Approved" else "Approve",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = UnveilBorder)
                            Spacer(modifier = Modifier.height(14.dp))

                            SummarySectionTitle("1. Primary Concern & Observations")
                            Text("• Primary Concern: \"$mainConcern\"", color = UnveilInk, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp))
                            structuredObservations.take(4).forEach { obs ->
                                Text("• ${obs.title}: ${obs.description}", color = UnveilInk, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp))
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            SummarySectionTitle("2. Recurring Patterns")
                            if (structuredPatterns.isEmpty()) {
                                Text("• No recurring patterns noted.", color = UnveilLight, fontSize = 13.sp)
                            } else {
                                structuredPatterns.forEach { pattern ->
                                    Text("• ${pattern.title}: ${pattern.description}", color = UnveilInk, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            SummarySectionTitle("3. Changes Over Time & Timeline")
                            Text("• Timeline span: ${result.firstReportedDate} to ${result.mostRecentReportedDate}", color = UnveilInk, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp))
                            structuredTrends.forEach { trend ->
                                Text("• ${trend.title}: ${trend.description}", color = UnveilInk, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp))
                            }
                        }
                    }

                    // Questions for Doctor Section Cards
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = UnveilCard),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, UnveilBorder)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Questions for Your Doctor",
                                    color = UnveilInk,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "${doctorQuestions.size} questions",
                                    color = UnveilLight,
                                    fontSize = 12.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            doctorQuestions.forEachIndexed { index, question ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    color = UnveilNavy,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        if (editingQuestionIndex == index) {
                                            OutlinedTextField(
                                                value = editingQuestionText,
                                                onValueChange = { editingQuestionText = it },
                                                modifier = Modifier.weight(1f),
                                                colors = sanctuaryTextFieldColors(containerColor = UnveilCard)
                                            )
                                            IconButton(onClick = {
                                                if (editingQuestionText.isNotBlank()) {
                                                    doctorQuestions[index] = editingQuestionText
                                                }
                                                editingQuestionIndex = -1
                                            }) {
                                                Icon(Icons.Default.Check, contentDescription = "Save", tint = UnveilGreen)
                                            }
                                        } else {
                                            Text(
                                                text = "${index + 1}. $question",
                                                color = UnveilInk,
                                                fontSize = 13.sp,
                                                modifier = Modifier.weight(1f),
                                                lineHeight = 18.sp
                                            )
                                            Row {
                                                IconButton(onClick = {
                                                    editingQuestionIndex = index
                                                    editingQuestionText = question
                                                }, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = UnveilCyan, modifier = Modifier.size(16.dp))
                                                }
                                                IconButton(onClick = {
                                                    doctorQuestions.removeAt(index)
                                                }, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = UnveilRed, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newQuestionText,
                                    onValueChange = { newQuestionText = it },
                                    placeholder = { Text("Add custom question for doctor...", color = UnveilLight.copy(alpha = 0.7f)) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = sanctuaryTextFieldColors(containerColor = UnveilNavy)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        if (newQuestionText.isNotBlank()) {
                                            doctorQuestions.add(newQuestionText.trim())
                                            newQuestionText = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = UnveilCyan, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White)
                                }
                            }
                        }
                    }

                    // Patient Notes Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = UnveilCard),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, UnveilBorder)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Patient Notes & Context",
                                color = UnveilInk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Add personal reminders for your consultation:",
                                color = UnveilLight,
                                fontSize = 12.sp
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = patientNotes,
                                onValueChange = { patientNotes = it },
                                placeholder = { Text("e.g. Bring lab report printout...", color = UnveilLight.copy(alpha = 0.7f)) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                shape = RoundedCornerShape(12.dp),
                                colors = sanctuaryTextFieldColors(containerColor = UnveilNavy)
                            )
                        }
                    }

                    // Copy Summary Action
                    Button(
                        onClick = {
                            val summaryText = buildConsultationSummaryText(patientName, mainConcern, result, doctorQuestions, patientNotes)
                            clipboardManager.setText(AnnotatedString(summaryText))
                            copiedToClipboard = true
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = UnveilCyan, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (copiedToClipboard) "Summary Copied Successfully!" else "Copy Consultation Summary",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Safety Notice
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SanctuaryColors.MintWash),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, UnveilGreen.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = UnveilGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Health Notice & Evidence Guarantee",
                                color = UnveilCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Every insight in Unveil is grounded in patient-approved records with verifiable evidence counts and observation dates. Unveil does NOT provide medical diagnoses or prescriptions.",
                                color = UnveilInk,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showFeedbackDialog) {
        AlertDialog(
            onDismissRequest = { showFeedbackDialog = false },
            containerColor = UnveilCard,
            title = { Text(text = "Patient Feedback & Correction", color = UnveilInk, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(text = "Selected Insight:\n\"$selectedInsightForFeedback\"", color = UnveilLight, fontSize = 13.sp)
                    Text(text = "Select feedback category:", color = UnveilInk, fontSize = 13.sp, fontWeight = FontWeight.Medium)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FeedbackRating.entries.forEach { rating ->
                            FilterChip(
                                selected = selectedRating == rating,
                                onClick = { selectedRating = rating },
                                label = { Text(rating.name.replace("_", " "), fontSize = 10.sp) },
                                colors = sanctuaryFilterChipColors(UnveilCyan)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = feedbackNote,
                        onValueChange = { feedbackNote = it },
                        placeholder = { Text("Optional correction or note (journal entries are never modified)...", color = UnveilLight.copy(alpha = 0.7f)) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = sanctuaryTextFieldColors(containerColor = UnveilNavy)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        feedbackList.add(AiFeedback(selectedInsightForFeedback, selectedRating, feedbackNote))
                        showFeedbackDialog = false
                        feedbackNote = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UnveilGreen, contentColor = Color.White)
                ) {
                    Text("Submit Feedback", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFeedbackDialog = false }) { Text("Cancel", color = UnveilLight) }
            }
        )
    }

    if (showApprovalDialog) {
        AlertDialog(
            onDismissRequest = { showApprovalDialog = false },
            containerColor = UnveilCard,
            title = { Text(text = "Approve Masked Brief", color = UnveilInk, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "By approving at ${selectedShieldLevel.shortTitle}, you authorize preparing this redacted packet for your manual Clinic QR push. Original personal diary entries remain strictly locked.",
                    color = UnveilLight,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isApprovedForDoctorSharing = true
                        showApprovalDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UnveilGreen, contentColor = Color.White)
                ) {
                    Text("Confirm & Approve", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showApprovalDialog = false }) { Text("Cancel", color = UnveilLight) }
            }
        )
    }

    if (showPreviousSummaryDialog) {
        AlertDialog(
            onDismissRequest = { showPreviousSummaryDialog = false },
            containerColor = UnveilCard,
            title = { Text(text = "Review Analysis History", color = UnveilInk, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Current Analysis Generated At:\n${SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(result.generatedAt))}", color = UnveilLight, fontSize = 13.sp)
                    HorizontalDivider(color = UnveilBorder)
                    Text(text = "Evidence Strength: ${result.evidenceStrengthLabel}", color = UnveilGreen, fontSize = 13.sp)
                    Text(text = "Previous saved analysis comparisons stay encrypted strictly on-device.", color = UnveilLight, fontSize = 12.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPreviousSummaryDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = UnveilCyan, contentColor = Color.White)
                ) {
                    Text("Close")
                }
            }
        )
    }

    if (showRemoveConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirmDialog = false },
            containerColor = UnveilCard,
            title = { Text(text = "Remove Generated Analysis?", color = UnveilInk, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "This will remove the current AI analysis results. Your original patient records, profile, and journal entries will be fully preserved.",
                    color = UnveilLight,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRemoveConfirmDialog = false
                        isDismissed = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UnveilRed, contentColor = Color.White)
                ) {
                    Text("Remove Analysis", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirmDialog = false }) { Text("Cancel", color = UnveilLight) }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
        Surface(color = accent.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.padding(6.dp).size(20.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(text = title, color = UnveilInk, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(text = subtitle, color = UnveilLight, fontSize = 11.sp)
        }
    }
}

@Composable
private fun EmptySectionCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = UnveilCard),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, UnveilBorder)
    ) {
        Text(text = message, color = UnveilLight, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun OverviewMetricBadge(label: String, value: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = value, color = color, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(text = label, color = UnveilLight, fontSize = 11.sp)
        }
    }
}

@Composable
private fun GroupedObservationCard(category: String, items: List<StructuredObservation>, onRate: (String) -> Unit) {
    var expanded by remember { mutableStateOf(true) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = UnveilCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, UnveilBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = SanctuaryColors.MintWash, shape = RoundedCornerShape(6.dp)) {
                        Text(text = category, color = UnveilCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "${items.size} evidence item(s)", color = UnveilLight, fontSize = 12.sp)
                }
                TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(0.dp)) {
                    Text(text = if (expanded) "Collapse" else "Expand", color = UnveilCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    items.forEachIndexed { index, obs ->
                        if (index > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = UnveilBorder)
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = obs.title, color = UnveilInk, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(text = obs.description, color = UnveilLight, fontSize = 13.sp, lineHeight = 18.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(color = SanctuaryColors.MintWash, shape = RoundedCornerShape(4.dp)) {
                                            Text(text = "Evidence: ${obs.evidenceCount} record(s)", color = UnveilGreen, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                        Text(text = "Source: ${obs.source}", color = UnveilLight, fontSize = 10.sp)
                                    }
                                }
                                TextButton(
                                    onClick = { onRate("${obs.title}: ${obs.description}") },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.height(24.dp)
                                ) {
                                    Text(text = "Rate", color = UnveilCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecurringPatternCard(pattern: StructuredRecurringPattern, onRate: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = UnveilCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, UnveilBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = SanctuaryColors.MintWash, shape = RoundedCornerShape(6.dp)) {
                    Text(text = pattern.evidenceStrength, color = UnveilGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Text(text = "${pattern.supportingObservationsCount} supporting entries", color = UnveilLight, fontSize = 11.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(text = pattern.title, color = UnveilInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = pattern.description, color = UnveilLight, fontSize = 13.sp, lineHeight = 18.sp)

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { onRate("${pattern.title}: ${pattern.description}") }, contentPadding = PaddingValues(0.dp)) {
                    Text(text = "Rate", color = UnveilCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun TrendCard(trend: StructuredTrend) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = UnveilCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, UnveilBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val icon = when (trend.trendType) {
                    TrendType.INCREASING -> Icons.AutoMirrored.Filled.TrendingUp
                    TrendType.DECREASING -> Icons.AutoMirrored.Filled.TrendingDown
                    TrendType.STABLE -> Icons.AutoMirrored.Filled.TrendingFlat
                    TrendType.UNKNOWN -> Icons.Default.Timeline
                }
                val tint = when (trend.trendType) {
                    TrendType.INCREASING -> UnveilAmber
                    TrendType.DECREASING -> UnveilGreen
                    TrendType.STABLE -> UnveilCyan
                    TrendType.UNKNOWN -> UnveilLight
                }
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = trend.title, color = UnveilInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(text = trend.description, color = UnveilLight, fontSize = 13.sp, lineHeight = 18.sp)

            if (trend.intensityValue != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(text = "Intensity Indicator: ${trend.intensityValue}/10", color = UnveilInk, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.width(12.dp))
                    LinearProgressIndicator(
                        progress = { (trend.intensityValue / 10f).coerceIn(0f, 1f) },
                        modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = UnveilCyan,
                        trackColor = UnveilNavy
                    )
                }
            }
        }
    }
}

@Composable
private fun AssociationCard(assoc: StructuredAssociation) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = UnveilCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, UnveilAmber.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = UnveilAmber, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = assoc.title, color = UnveilInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = assoc.description, color = UnveilLight, fontSize = 13.sp, lineHeight = 18.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Surface(color = SanctuaryColors.CaramelWash, shape = RoundedCornerShape(8.dp)) {
                Text(text = assoc.cautionNote, color = UnveilAmber, fontSize = 11.sp, lineHeight = 15.sp, modifier = Modifier.padding(10.dp))
            }
        }
    }
}

@Composable
private fun SummarySectionTitle(title: String) {
    Text(text = title, color = UnveilCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 4.dp))
}

private fun buildConsultationSummaryText(
    patientName: String,
    mainConcern: String,
    result: AiAnalysisResult,
    questions: List<String>,
    notes: String
): String {
    val builder = StringBuilder()
    builder.appendLine("==============================================")
    builder.appendLine("  PATIENT CONSULTATION PREPARATION SUMMARY")
    builder.appendLine("==============================================")
    builder.appendLine("Patient Name: ${patientName.ifBlank { "Unveil Patient" }}")
    builder.appendLine("Date: ${SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())}")
    builder.appendLine("Primary Concern: ${mainConcern.ifBlank { "Not specified" }}")
    builder.appendLine("Evidence Strength: ${result.evidenceStrengthLabel}")
    builder.appendLine("Timeline Span: ${result.firstReportedDate} to ${result.mostRecentReportedDate}")
    builder.appendLine("Approved Entries Analysed: ${result.approvedEntriesCount}")
    builder.appendLine()

    builder.appendLine("--- OBSERVATIONS & EVIDENCE ---")
    result.observations.forEach { builder.appendLine("• $it") }
    result.recurringPatterns.forEach { builder.appendLine("• $it") }
    builder.appendLine()

    if (questions.isNotEmpty()) {
        builder.appendLine("--- QUESTIONS FOR DOCTOR ---")
        questions.forEachIndexed { i, q -> builder.appendLine("${i + 1}. $q") }
        builder.appendLine()
    }

    if (notes.isNotBlank()) {
        builder.appendLine("--- PATIENT PERSONAL NOTES ---")
        builder.appendLine(notes)
        builder.appendLine()
    }

    builder.appendLine("----------------------------------------------")
    builder.appendLine("DISCLAIMER: Prepared via Unveil Patient app for reflection.")
    builder.appendLine("Not a medical diagnosis or prescription.")
    builder.appendLine("==============================================")

    return builder.toString()
}
