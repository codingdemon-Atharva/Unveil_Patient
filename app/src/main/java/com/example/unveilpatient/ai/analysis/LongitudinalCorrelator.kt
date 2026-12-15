package com.example.unveilpatient.ai.analysis

import com.example.unveilpatient.data.local.HealthIssueEntity
import com.example.unveilpatient.data.local.HealthRecordEntity
import com.example.unveilpatient.data.local.JournalEntryEntity
import com.example.unveilpatient.data.local.PatientEntity
import com.unveil.core.protocol.AffectiveChannelHealth
import com.unveil.core.protocol.InferenceSource
import com.unveil.core.protocol.MaskedBriefingV2
import com.unveil.core.protocol.MaskingShieldLevel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Model B: Longitudinal Clinical & Somatic Pattern Correlator (multi-month to multi-year window).
 *
 * Surfaces non-diagnostic, trauma-informed temporal hypotheses — for example connecting past
 * relationship stress, bullying/trauma, or emergency hormonal medication (e.g., 1+ year ago)
 * with current cycle irregularity, somatic pain flares, or sleep/appetite disruptions —
 * while keeping strict attribution to approved vault record IDs.
 */
object LongitudinalCorrelator {

    data class CorrelationReport(
        val biologicalLinks: List<String>,
        val traumaFlags: List<String>,
        val clinicianPrompts: List<String>,
        val sourceRecordIds: List<String>,
        val maskedNarrativeL1: String
    )

    private val STRESS_OR_TRAUMA_TERMS = listOf(
        "bully", "bullying", "trauma", "abuse", "assault", "racism", "harass",
        "toxic", "grudge", "shame", "embarrass", "betray", "validation", "panic",
        "afraid", "fear", "scared", "judge", "judgment", "lonely", "heartbreak"
    )

    private val HORMONAL_OR_REPRO_TERMS = listOf(
        "abortion", "pill", "pills", "contracept", "pregnan", "miscarriage",
        "period", "menstru", "cycle", "irregular", "cramp", "pcos", "hormon", "bleed"
    )

    private val SOMATIC_DISRUPTION_TERMS = listOf(
        "insomnia", "sleep", "appetite", "fatigue", "ache", "headache", "migraine",
        "nausea", "palpitation", "tightness", "stomach", "chest", "exhaust"
    )

    fun correlate(
        patient: PatientEntity?,
        healthIssues: List<HealthIssueEntity>,
        approvedJournals: List<JournalEntryEntity>,
        approvedRecords: List<HealthRecordEntity>
    ): CorrelationReport {
        val now = System.currentTimeMillis()
        val dateFormat = SimpleDateFormat("MMM yyyy", Locale.getDefault())

        val sourceIds = mutableListOf<String>()
        val bioLinks = mutableListOf<String>()
        val traumaFlags = mutableListOf<String>()
        val prompts = mutableListOf<String>()

        val corpusEntries = approvedJournals.sortedBy { it.entryDate }
        corpusEntries.forEach { sourceIds.add("journal:${it.id}") }
        healthIssues.forEach { sourceIds.add("issue:${it.id}") }
        approvedRecords.forEach { sourceIds.add("record:${it.id}") }

        val joinedJournalText = corpusEntries.joinToString("\n") {
            "${it.title} ${it.description} ${it.mood.orEmpty()}"
        }
        val joinedIssueText = healthIssues.joinToString("\n") {
            "${it.title} ${it.description} ${it.bodySystem} ${it.notes}"
        }
        val joinedRecordText = approvedRecords.joinToString("\n") {
            "${it.title} ${it.category} ${it.notes}"
        }
        val fullApprovedText = listOf(
            patient?.mainConcern.orEmpty(),
            patient?.questionnaireJson.orEmpty(),
            joinedJournalText,
            joinedIssueText,
            joinedRecordText
        ).joinToString("\n").lowercase()

        val hasStressOrTrauma = STRESS_OR_TRAUMA_TERMS.any { fullApprovedText.contains(it) } ||
            corpusEntries.any { it.mood in listOf("Sad", "Anxious", "Angry", "Stressed") && (it.intensity ?: 0) >= 6 }

        val hasHormonalOrCycleSignals = HORMONAL_OR_REPRO_TERMS.any { fullApprovedText.contains(it) } ||
            healthIssues.any { it.bodySystem.contains("Reproduct", ignoreCase = true) || it.bodySystem.contains("Endocrine", ignoreCase = true) }

        val hasSomaticSignals = SOMATIC_DISRUPTION_TERMS.any { fullApprovedText.contains(it) } ||
            corpusEntries.any { it.category in listOf("Sleep", "Appetite", "Physical") }

        val oldestTimestamp = listOfNotNull(
            corpusEntries.firstOrNull()?.entryDate,
            healthIssues.minOfOrNull { it.startDate },
            approvedRecords.minOfOrNull { it.recordDate }
        ).minOrNull()

        val spanMonths = if (oldestTimestamp != null) {
            TimeUnit.MILLISECONDS.toDays(maxOf(0L, now - oldestTimestamp)) / 30L
        } else {
            0L
        }

        if (hasHormonalOrCycleSignals) {
            val pillMentioned = fullApprovedText.contains("pill") ||
                fullApprovedText.contains("abortion") ||
                fullApprovedText.contains("pregnan") ||
                fullApprovedText.contains("hormon")
            if (pillMentioned) {
                val timeHint = if (spanMonths >= 10) "~${spanMonths} months ago" else "in prior medical history"
                bioLinks.add(
                    "Prior hormonal/pregnancy-termination medication exposure ($timeHint) may overlap temporally with ongoing menstrual cycle irregularity."
                )
            } else {
                bioLinks.add(
                    "Ongoing reproductive/cycle irregularity symptoms logged (${healthIssues.size} tracked issue(s))."
                )
            }
        }

        if (hasStressOrTrauma) {
            traumaFlags.add(
                "Significant lingering emotional distress (prior interpersonal mistreatment, shame barrier, or unresolved resentment) noted in patient-approved reflections."
            )
            if (hasHormonalOrCycleSignals || hasSomaticSignals) {
                bioLinks.add(
                    "Sustained HPA-axis stress activation may exacerbate hormonal regulation, sleep architecture, and somatic symptom severity."
                )
            }
        }

        if (hasSomaticSignals && bioLinks.isEmpty()) {
            bioLinks.add(
                "Autonomic/somatic symptoms (sleep/appetite/pain peaks) recur alongside emotional load across approved entries."
            )
        }

        if (healthIssues.any { it.intensity >= 7 }) {
            val peak = healthIssues.maxBy { it.intensity }
            bioLinks.add(
                "Peak discomfort rated ${peak.intensity}/10 in ${peak.bodySystem} (${peak.title}, started ${dateFormat.format(Date(peak.startDate))})."
            )
        }

        // Trauma-informed clinician prompts matching clinical needs
        prompts.add("Begin by explaining physiological connections calmly so the patient feels zero blame or stigma.")
        if (hasStressOrTrauma) {
            prompts.add("Acknowledge emotional resilience; invite counseling follow-up gently rather than probing graphic personal events.")
        }
        if (hasHormonalOrCycleSignals) {
            prompts.add("Assess endocrine & cycle regularity context collaboratively with reassuring education.")
        }

        val narrativeParts = mutableListOf<String>()
        val concern = patient?.mainConcern?.takeIf { it.isNotBlank() } ?: "ongoing somatic concerns"
        narrativeParts.add("Presenting with $concern.")
        if (hasHormonalOrCycleSignals && fullApprovedText.contains("pill")) {
            narrativeParts.add(
                "Relevant background: patient privately documented prior pregnancy/hormonal pill intervention and sustained emotional strain (names & places masked) without feeling comfortable disclosing verbally."
            )
        } else if (hasStressOrTrauma) {
            narrativeParts.add(
                "Relevant background: patient privately logged chronic bullying/interpersonal stress and carried emotional burden over time (identifying personal events masked)."
            )
        }
        if (bioLinks.isNotEmpty()) {
            narrativeParts.add("Key longitudinal links: ${bioLinks.joinToString(" ")}")
        }

        return CorrelationReport(
            biologicalLinks = bioLinks.distinct(),
            traumaFlags = traumaFlags.distinct(),
            clinicianPrompts = prompts.distinct(),
            sourceRecordIds = sourceIds.distinct(),
            maskedNarrativeL1 = narrativeParts.joinToString(" ")
        )
    }

    fun synthesizeMaskedBriefing(
        patient: PatientEntity?,
        healthIssues: List<HealthIssueEntity>,
        approvedJournals: List<JournalEntryEntity>,
        approvedRecords: List<HealthRecordEntity>,
        shieldLevel: MaskingShieldLevel,
        affectiveNote: String? = null,
        channelHealth: AffectiveChannelHealth = AffectiveChannelHealth.BLIND_CAMERA_OFF,
        trustMatchCode: String = "0000"
    ): MaskedBriefingV2 {
        val report = correlate(patient, healthIssues, approvedJournals, approvedRecords)
        val firstName = patient?.name?.trim()?.substringBefore(" ")?.ifBlank { "Patient" } ?: "Patient"
        val genderChar = patient?.gender?.trim()?.firstOrNull()?.uppercaseChar()?.toString() ?: ""
        val agePart = patient?.age?.takeIf { it > 0 }?.toString() ?: ""
        val alias = if (genderChar.isNotBlank() && agePart.isNotBlank()) "$firstName $genderChar$agePart" else firstName

        val complaint = patient?.mainConcern?.takeIf { it.isNotBlank() }
            ?: healthIssues.firstOrNull()?.title
            ?: "General consultation"

        return MaskedBriefingV2(
            sessionId = "UNV-" + UUID.randomUUID().toString().take(8).uppercase(),
            generatedAtMillis = System.currentTimeMillis(),
            patientDisplayAlias = alias,
            presentingComplaint = complaint,
            maskedClinicalContext = report.maskedNarrativeL1,
            traumaSensitiveFlags = report.traumaFlags,
            suspectedBiologicalLinks = report.biologicalLinks,
            affectiveMaskingNote = affectiveNote,
            affectiveChannelHealth = channelHealth,
            maskingLevel = shieldLevel,
            clinicianGuidancePrompts = report.clinicianPrompts,
            trustMatchCode = trustMatchCode,
            sourceRecordIds = report.sourceRecordIds,
            inferenceSource = InferenceSource.LOCAL_RULE_VALIDATOR,
            safetyConfidence = if (report.sourceRecordIds.isNotEmpty()) 0.88 else 0.72
        )
    }
}
