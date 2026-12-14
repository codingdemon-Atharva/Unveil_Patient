package com.example.unveilpatient.ai.pipeline

import android.content.Context
import com.example.unveilpatient.ai.model.AiAnalysisResult
import com.example.unveilpatient.ai.preprocessing.PatientDataPreprocessor
import com.example.unveilpatient.ai.provider.OnDeviceAiProvider
import com.example.unveilpatient.ai.provider.PatientAIProvider
import com.example.unveilpatient.data.local.HealthRecordEntity
import com.example.unveilpatient.data.local.JournalEntryEntity
import com.example.unveilpatient.data.local.PatientEntity

class AiPipeline(context: Context) {

    private val aiProvider: PatientAIProvider = OnDeviceAiProvider(context)

    /**
     * Executes the modular AI analysis pipeline:
     * 1. Data permission filtering (explicitly approved entries & records via includeInAiAnalysis)
     * 2. Preprocessing
     * 3. Provider availability & initialization (LiteRT-LM with fallback)
     * 4. Model inference & feature extraction
     * 5. Result validation & safety checks
     */
    suspend fun executeAnalysis(
        patient: PatientEntity,
        allJournalEntries: List<JournalEntryEntity>,
        allHealthRecords: List<HealthRecordEntity>
    ): AiAnalysisResult {
        // 1. Data Permission Management: Filter only explicitly approved records
        val approvedEntries = allJournalEntries.filter { it.includeInAiAnalysis }
        val approvedRecords = allHealthRecords.filter { it.includeInAiAnalysis }

        // 2. Data Preprocessing
        val preparedData = PatientDataPreprocessor.prepare(
            patient = patient,
            approvedEntries = approvedEntries,
            approvedHealthRecords = approvedRecords
        )

        // 3. Initialize AI Provider
        aiProvider.initialize { _ -> }

        // 4. Execute Analysis via AI Provider
        val rawResult = aiProvider.analyzePatientData(
            preparedData = preparedData,
            totalJournalCount = allJournalEntries.size,
            totalRecordsCount = allHealthRecords.size
        )

        // 5. Result Validation & Safety Rules
        val validatedObservations = validateObservations(rawResult.observations)
        val validatedPatterns = validatePatterns(rawResult.recurringPatterns)

        return rawResult.copy(
            observations = validatedObservations,
            recurringPatterns = validatedPatterns,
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
