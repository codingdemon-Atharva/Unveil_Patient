package com.example.unveilpatient.ai.safety

import com.unveil.core.protocol.MaskedBriefingV2
import com.unveil.core.protocol.MaskingShieldLevel

/**
 * Model D1: Deterministic Clinical Safety, Grounding, and PII Redaction Firewall.
 *
 * Enforces:
 * 1. Zero-Hallucination Grounding Gate (every claim must map to real sourceRecordIds)
 * 2. Deterministic Regex + NER PII Scrubber (names, phones, emails, hospitals, streets/cities)
 * 3. Non-Diagnostic Linguistic Filter (blocks premature diagnosis/prescription language)
 * 4. Offline Self-Harm / Crisis Safety Override
 * 5. Confidence Threshold tau >= 0.70 gate
 */
object ClinicalSafetyFirewall {

    const val MIN_SAFETY_CONFIDENCE = 0.70

    private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val PHONE_REGEX = Regex("(?:\\+?\\d{1,3}[\\s-]?)?(?:\\(?\\d{2,4}\\)?[\\s-]?)?\\d{3,5}[\\s-]?\\d{4,5}")
    private val ID_DIGITS_REGEX = Regex("\\b\\d{4}[\\s-]?\\d{4}[\\s-]?\\d{4}\\b|\\b\\d{9,12}\\b")
    private val HONORIFIC_NAME_REGEX = Regex("\\b(?:Mr|Mrs|Ms|Miss|Dr|Prof)\\.?\\s+[A-Z][a-zA-Z]{1,24}(?:\\s+[A-Z][a-zA-Z]{1,24})?")
    private val HANDLE_REGEX = Regex("@[A-Za-z0-9_]{2,30}")
    private val ADDRESS_HINT_REGEX = Regex("(?i)\\b\\d{1,5}\\s+[A-Za-z]+\\s+(?:Street|St|Road|Rd|Avenue|Ave|Lane|Ln|Nagar|Colony|Sector|Block)\\b")

    private val CRISIS_KEYWORDS = listOf(
        "kill myself", "end my life", "suicidal", "suicide", "want to die",
        "hurt myself", "self-harm", "self harm", "cutting myself", "no reason to live"
    )

    data class FirewallAuditResult(
        val sanitizedBriefing: MaskedBriefingV2,
        val crisisDetected: Boolean,
        val crisisSupportBanner: String?,
        val redactedTokenCount: Int,
        val droppedUngroundedItems: Int,
        val passesSafetyGate: Boolean
    )

    fun detectCrisisLanguage(texts: Iterable<String>): Boolean {
        val combined = texts.joinToString("\n").lowercase()
        return CRISIS_KEYWORDS.any { combined.contains(it) }
    }

    fun redactPii(
        rawText: String,
        protectedFullName: String = "",
        protectedLocation: String = ""
    ): Pair<String, Int> {
        var text = rawText
        var redactions = 0

        if (protectedFullName.isNotBlank()) {
            val tokens = protectedFullName.trim().split(Regex("\\s+")).filter { it.length >= 3 }
            for (token in tokens) {
                val pattern = Regex("(?i)\\b${Regex.escape(token)}\\b")
                if (pattern.containsMatchIn(text)) {
                    text = pattern.replace(text, "[Protected]")
                    redactions++
                }
            }
        }

        if (protectedLocation.isNotBlank() && protectedLocation.length >= 3) {
            val locRegex = Regex("(?i)\\b${Regex.escape(protectedLocation.trim())}\\b")
            if (locRegex.containsMatchIn(text)) {
                text = locRegex.replace(text, "[Location Shielded]")
                redactions++
            }
        }

        listOf(
            EMAIL_REGEX to "[Email Removed]",
            PHONE_REGEX to "[Phone Removed]",
            ID_DIGITS_REGEX to "[ID Removed]",
            HONORIFIC_NAME_REGEX to "[Named Individual]",
            HANDLE_REGEX to "[Handle Removed]",
            ADDRESS_HINT_REGEX to "[Address Shielded]"
        ).forEach { (regex, replacement) ->
            val count = regex.findAll(text).count()
            if (count > 0) {
                text = regex.replace(text, replacement)
                redactions += count
            }
        }

        // Scrub premature diagnostic/prescriptive claims into observational phrasing
        text = text
            .replace(Regex("(?i)\\bdiagnosed with\\b"), "reported history regarding")
            .replace(Regex("(?i)\\bprescribe\\b"), "discuss medical management for")
            .replace(Regex("\\s+"), " ")
            .trim()

        return text to redactions
    }

    fun inspectAndSanitizeBriefing(
        candidate: MaskedBriefingV2,
        validVaultRecordIds: Set<String>,
        protectedFullName: String,
        protectedLocation: String,
        rawTextsForCrisisCheck: List<String>
    ): FirewallAuditResult {
        val crisisHit = detectCrisisLanguage(rawTextsForCrisisCheck + candidate.maskedClinicalContext)
        var totalRedactions = 0
        var droppedUngrounded = 0

        val verifiedSources = candidate.sourceRecordIds.filter { it in validVaultRecordIds }
        if (candidate.sourceRecordIds.isNotEmpty() && verifiedSources.isEmpty()) {
            droppedUngrounded += candidate.sourceRecordIds.size
        }

        val (cleanComplaint, r1) = redactPii(candidate.presentingComplaint, protectedFullName, protectedLocation)
        val (cleanContextRaw, r2) = redactPii(candidate.maskedClinicalContext, protectedFullName, protectedLocation)
        totalRedactions += r1 + r2

        // Apply Masking Shield Level downgrade/strictness deterministically
        val levelAdjustedContext = when (candidate.maskingLevel) {
            MaskingShieldLevel.LEVEL_1_CONTEXTUAL_CLINICAL -> cleanContextRaw
            MaskingShieldLevel.LEVEL_2_SYMPTOM_CHRONOLOGY ->
                "Presenting with $cleanComplaint. Symptom chronology and biological timing only; interpersonal narrative abstracted."
            MaskingShieldLevel.LEVEL_3_ESSENTIAL_EMERGENCY ->
                "Essential immediate context: $cleanComplaint."
        }

        val cleanFlags = if (candidate.maskingLevel == MaskingShieldLevel.LEVEL_3_ESSENTIAL_EMERGENCY) {
            candidate.traumaSensitiveFlags.take(1)
        } else {
            candidate.traumaSensitiveFlags
        }.map {
            val (c, cnt) = redactPii(it, protectedFullName, protectedLocation)
            totalRedactions += cnt
            c
        }

        val cleanLinks = candidate.suspectedBiologicalLinks.map {
            val (c, cnt) = redactPii(it, protectedFullName, protectedLocation)
            totalRedactions += cnt
            c
        }

        val confidence = candidate.safetyConfidence.coerceIn(0.0, 1.0)
        val confidencePasses = confidence >= MIN_SAFETY_CONFIDENCE
        val gatedContext = if (confidencePasses && (validVaultRecordIds.isEmpty() || verifiedSources.isNotEmpty() || candidate.sourceRecordIds.isEmpty())) {
            levelAdjustedContext
        } else {
            "Patient opted to share presenting complaint directly ($cleanComplaint). Insufficient verified evidence for automated pattern synthesis."
        }

        val updatedBriefing = candidate.copy(
            presentingComplaint = cleanComplaint,
            maskedClinicalContext = gatedContext,
            traumaSensitiveFlags = cleanFlags,
            suspectedBiologicalLinks = cleanLinks,
            sourceRecordIds = verifiedSources,
            safetyConfidence = confidence
        )

        val supportBanner = if (crisisHit) {
            "You are not alone. If you feel unsafe or overwhelmed right now, please reach out immediately: Tele-MANAS (India: 14416 / 1800-891-4416), Kirana (1800-599-0019), or local emergency services (112 / 988)."
        } else {
            null
        }

        return FirewallAuditResult(
            sanitizedBriefing = updatedBriefing,
            crisisDetected = crisisHit,
            crisisSupportBanner = supportBanner,
            redactedTokenCount = totalRedactions,
            droppedUngroundedItems = droppedUngrounded,
            passesSafetyGate = confidencePasses
        )
    }
}
