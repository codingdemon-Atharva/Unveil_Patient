package com.example.unveilpatient.ai.pipeline

import android.content.Context
import com.example.unveilpatient.ai.analysis.LongitudinalCorrelator
import com.example.unveilpatient.ai.model.AiAnalysisResult
import com.example.unveilpatient.ai.preprocessing.PatientDataPreprocessor
import com.example.unveilpatient.ai.provider.OnDeviceAiProvider
import com.example.unveilpatient.ai.provider.PatientAIProvider
import com.example.unveilpatient.ai.safety.ClinicalSafetyFirewall
import com.example.unveilpatient.data.local.HealthRecordEntity
import com.example.unveilpatient.data.local.JournalEntryEntity
import com.example.unveilpatient.data.local.PatientEntity

class AiPipeline(context: Context) {

    private val aiProvider: PatientAIProvider = OnDeviceAiProvider(context)

    /**
     * Executes the hardened on-device AI ensemble:
     * 1. Explicit consent gate (`includeInAiAnalysis == true` only)
     * 2. Preprocessing & longitudinal correlation (Model B)
     * 3. On-device NPU/CPU inference initialization (Model C)
     * 4. Clinical safety, PII firewall & crisis helpline check (Model D1)
     */
    suspend fun executeAnalysis(
        patient: PatientEntity,
        allJournalEntries: List<JournalEntryEntity>,
        allHealthRecords: List<HealthRecordEntity>
    ): AiAnalysisResult {
        val approvedEntries = allJournalEntries.filter { it.includeInAiAnalysis }
        val approvedRecords = allHealthRecords.filter { it.includeInAiAnalysis }

        val preparedData = PatientDataPreprocessor.prepare(
            patient = patient,
            approvedEntries = approvedEntries,
            approvedHealthRecords = approvedRecords
        )

        aiProvider.initialize { _ -> }

        val rawResult = aiProvider.analyzePatientData(
            preparedData = preparedData,
            totalJournalCount = allJournalEntries.size,
            totalRecordsCount = allHealthRecords.size
        )

        val correlationReport = LongitudinalCorrelator.correlate(
            patient = patient,
            healthIssues = emptyList(),
            approvedJournals = approvedEntries,
            approvedRecords = approvedRecords
        )

        val mergedAssociations = (correlationReport.biologicalLinks + rawResult.possibleAssociations)
            .distinct()
            .map { ClinicalSafetyFirewall.redactPii(it, patient.name, patient.location).first }

        val validatedObservations = validateObservations(rawResult.observations).map {
            ClinicalSafetyFirewall.redactPii(it, patient.name, patient.location).first
        }

        val validatedPatterns = validatePatterns(rawResult.recurringPatterns + correlationReport.traumaFlags)
            .distinct()
            .map { ClinicalSafetyFirewall.redactPii(it, patient.name, patient.location).first }

        val crisisHit = ClinicalSafetyFirewall.detectCrisisLanguage(
            listOf(patient.mainConcern) +
                approvedEntries.map { "${it.title} ${it.description}" } +
                approvedRecords.map { "${it.title} ${it.notes}" }
        )

        val uncertaintiesWithCrisis = buildList {
            if (crisisHit) {
                add(
                    "SUPPORT RESOURCE: You are not alone. Free confidential help is available immediately — Tele-MANAS (India): 14416 / 1800-891-4416, Kirana: 1800-599-0019, or emergency 112."
                )
            }
            addAll(rawResult.uncertainties)
        }

        return rawResult.copy(
            observations = validatedObservations,
            recurringPatterns = validatedPatterns,
            possibleAssociations = mergedAssociations,
            uncertainties = uncertaintiesWithCrisis,
            confidenceIndicator = calculateConfidence(approvedEntries.size, approvedRecords.size)
        )
    }

    private fun validateObservations(observations: List<String>): List<String> {
        return observations.map { obs ->
            obs.replace("Diagnosis:", "Observed finding:", ignoreCase = true)
                .replace("Prescription:", "Reported medication:", ignoreCase = true)
        }
    }

    private fun validatePatterns(patterns: List<String>): List<String> {
        return patterns.map { pattern ->
            pattern.replace("Causation:", "Observed temporal correlation:", ignoreCase = true)
        }
    }

    private fun calculateConfidence(approvedEntriesCount: Int, approvedRecordsCount: Int): String {
        val totalEvidence = approvedEntriesCount + approvedRecordsCount
        return when {
            totalEvidence >= 10 -> "High Evidence Confidence ($totalEvidence items)"
            totalEvidence >= 4 -> "Moderate Evidence Confidence ($totalEvidence items)"
            totalEvidence >= 1 -> "Low Evidence Confidence ($totalEvidence items - more entries recommended)"
            else -> "Insufficient Evidence for Pattern Recognition"
        }
    }
}
