package com.example.unveilpatient.ai.analysis

import com.example.unveilpatient.ai.model.AiAnalysisResult
import com.example.unveilpatient.ai.preprocessing.PreparedPatientData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PatientAnalysisEngine {

    fun analyse(
        data: PreparedPatientData,
        totalJournalEntriesCount: Int = data.approvedJournalEntries.size,
        totalHealthRecordsCount: Int = data.approvedHealthRecords.size
    ): AiAnalysisResult {

        val observations = mutableListOf<String>()
        val recurringPatterns = mutableListOf<String>()
        val possibleAssociations = mutableListOf<String>()
        val uncertainties = mutableListOf<String>()
        val changesOverTime = mutableListOf<String>()
        val doctorQuestions = mutableListOf<String>()

        val approvedEntries = data.approvedJournalEntries.sortedBy { it.entryDate }
        val approvedRecords = data.approvedHealthRecords.sortedBy { it.recordDate }
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

        // 1. OBSERVED INFORMATION (Facts directly from questionnaire, approved journal entries, and approved health records)
        if (data.mainConcern.isNotBlank()) {
            observations.add("Primary reported concern: \"${data.mainConcern}\"")
        }

        if (data.bodySystems.isNotEmpty()) {
            observations.add("Reported body systems: ${data.bodySystems.joinToString(", ")}")
        }

        data.questionnaire.forEach { (key, value) ->
            if (value.isNotBlank() && value != "null") {
                val formattedKey = key
                    .replace(".", " - ")
                    .replace("_", " ")
                    .split(" ")
                    .joinToString(" ") { word ->
                        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                    }
                observations.add("$formattedKey: $value")
            }
        }

        if (approvedEntries.isNotEmpty()) {
            val firstDate = dateFormat.format(Date(approvedEntries.first().entryDate))
            val lastDate = dateFormat.format(Date(approvedEntries.last().entryDate))
            observations.add("Approved journal data: ${approvedEntries.size} entries analysed (spanning $firstDate to $lastDate)")

            val domainCounts = approvedEntries.groupBy { it.category }
                .mapValues { it.value.size }
            val domainSummary = domainCounts.entries.joinToString(", ") { "${it.key}: ${it.value}" }
            observations.add("Approved journal breakdown by category: $domainSummary")
        } else {
            observations.add("Journal analysis status: 0 journal entries approved for AI processing.")
        }

        if (approvedRecords.isNotEmpty()) {
            val recordCategories = approvedRecords.groupBy { it.category }
                .mapValues { it.value.size }
            val recordSummary = recordCategories.entries.joinToString(", ") { "${it.key}: ${it.value}" }
            observations.add("Approved health records included: ${approvedRecords.size} medical documents ($recordSummary)")
            
            approvedRecords.forEach { record ->
                observations.add("Health Record [${record.category}]: \"${record.title}\" (${dateFormat.format(Date(record.recordDate))})")
            }
        } else {
            observations.add("Health records analysis status: 0 health records explicitly approved for AI processing.")
        }

        // 2. RECURRING PATTERNS (Physical, Emotional, Behavioural, Sleep, Appetite, General, Health Record Categories)
        if (approvedEntries.isNotEmpty()) {
            val moodCounts = approvedEntries.mapNotNull { it.mood }
                .filter { it.isNotBlank() }
                .groupingBy { it }
                .eachCount()

            moodCounts.forEach { (mood, count) ->
                if (count >= 2) {
                    recurringPatterns.add("Frequent mood recorded: \"$mood\" appeared in $count approved entries.")
                }
            }

            val highIntensityEntries = approvedEntries.filter { (it.intensity ?: 0) >= 7 }
            if (highIntensityEntries.isNotEmpty()) {
                val categoriesWithHighIntensity = highIntensityEntries.map { it.category }.distinct()
                recurringPatterns.add("High intensity (≥7/10) reported in ${highIntensityEntries.size} entries across categories: ${categoriesWithHighIntensity.joinToString(", ")}.")
            }

            val categoryGroups = approvedEntries.groupBy { it.category }
            categoryGroups.forEach { (category, entries) ->
                if (entries.size >= 2) {
                    val avgIntensity = entries.mapNotNull { it.intensity }.average()
                    if (!avgIntensity.isNaN()) {
                        recurringPatterns.add("$category category: ${entries.size} entries recorded with average intensity of ${String.format(Locale.US, "%.1f", avgIntensity)}/10.")
                    }
                }
            }
        } else {
            recurringPatterns.add("No recurring journal patterns can be calculated without patient-approved journal entries.")
        }

        if (approvedRecords.isNotEmpty()) {
            val labReports = approvedRecords.filter { it.category.contains("Lab", ignoreCase = true) || it.category.contains("Blood", ignoreCase = true) }
            if (labReports.isNotEmpty()) {
                recurringPatterns.add("Medical documentation: ${labReports.size} lab or blood test reports have been explicitly approved for reference.")
            }
        }

        // 3. CHANGES OVER TIME (Detecting trends chronologically)
        if (approvedEntries.size >= 2) {
            val midIndex = approvedEntries.size / 2
            val earlyPeriod = approvedEntries.subList(0, midIndex)
            val recentPeriod = approvedEntries.subList(midIndex, approvedEntries.size)

            val earlyAvgIntensity = earlyPeriod.mapNotNull { it.intensity }.average()
            val recentAvgIntensity = recentPeriod.mapNotNull { it.intensity }.average()

            if (!earlyAvgIntensity.isNaN() && !recentAvgIntensity.isNaN()) {
                val diff = recentAvgIntensity - earlyAvgIntensity
                when {
                    diff > 1.0 -> {
                        changesOverTime.add("Intensity trend: Average reported intensity increased from ${String.format(Locale.US, "%.1f", earlyAvgIntensity)}/10 in earlier entries to ${String.format(Locale.US, "%.1f", recentAvgIntensity)}/10 in recent entries.")
                    }
                    diff < -1.0 -> {
                        changesOverTime.add("Intensity trend: Average reported intensity decreased from ${String.format(Locale.US, "%.1f", earlyAvgIntensity)}/10 in earlier entries to ${String.format(Locale.US, "%.1f", recentAvgIntensity)}/10 in recent entries.")
                    }
                    else -> {
                        changesOverTime.add("Intensity trend: Reported intensity remained relatively stable over time (Early avg: ${String.format(Locale.US, "%.1f", earlyAvgIntensity)}/10 vs Recent avg: ${String.format(Locale.US, "%.1f", recentAvgIntensity)}/10).")
                    }
                }
            }
        } else if (approvedEntries.size == 1) {
            changesOverTime.add("Single journal entry recorded on ${dateFormat.format(Date(approvedEntries.first().entryDate))}. More chronological entries are required to evaluate trends over time.")
        } else {
            changesOverTime.add("No chronological journal entries available for time-series trend analysis.")
        }

        // 4. POSSIBLE ASSOCIATIONS (Strictly non-causal co-occurrence)
        if (approvedEntries.isNotEmpty() || approvedRecords.isNotEmpty()) {
            val sleepEntries = approvedEntries.filter { it.category.equals("Sleep", ignoreCase = true) }
            val emotionalEntries = approvedEntries.filter { it.category.equals("Emotional", ignoreCase = true) }
            val physicalEntries = approvedEntries.filter { it.category.equals("Physical", ignoreCase = true) }

            if (sleepEntries.isNotEmpty() && emotionalEntries.isNotEmpty()) {
                possibleAssociations.add("Observed concurrent timing: Journal entries contain both Sleep observations and Emotional notes. Note: Concurrent timing reflects co-occurrence, not direct causation.")
            }

            if (physicalEntries.isNotEmpty() && emotionalEntries.isNotEmpty()) {
                possibleAssociations.add("Observed concurrent timing: Both Physical symptoms and Emotional feelings were recorded in approved entries. Note: This observation notes timing, not cause-and-effect.")
            }

            if (approvedRecords.isNotEmpty() && approvedEntries.isNotEmpty()) {
                possibleAssociations.add("Cross-reference note: ${approvedRecords.size} approved health record(s) and ${approvedEntries.size} approved journal entry(s) are available together for consultation review. Note: Correlation does not imply causation.")
            }

            if (possibleAssociations.isEmpty()) {
                possibleAssociations.add("No significant timing coincidences or domain overlaps were detected among approved entries.")
            }
        } else {
            possibleAssociations.add("Possible associations cannot be evaluated without patient-approved data sources.")
        }

        // 5. UNCERTAINTIES & LIMITATIONS
        uncertainties.add("Information source: Analysis is strictly derived from submitted questionnaire answers, patient-approved journal entries, and patient-approved health records.")
        
        val unapprovedJournalCount = totalJournalEntriesCount - approvedEntries.size
        if (unapprovedJournalCount > 0) {
            uncertainties.add("Privacy filter: $unapprovedJournalCount journal entries are marked as private and were excluded from analysis.")
        }

        val unapprovedRecordsCount = totalHealthRecordsCount - approvedRecords.size
        if (unapprovedRecordsCount > 0) {
            uncertainties.add("Privacy filter: $unapprovedRecordsCount health records remain private and were excluded from AI analysis per patient preference.")
        }

        if (approvedEntries.size < 3) {
            uncertainties.add("Sample size limitation: Limited approved entries logged so far. Continued tracking will improve pattern clarity.")
        }

        // 6. NEUTRAL DOCTOR QUESTIONS (Non-diagnostic, framed for discussion)
        if (data.mainConcern.isNotBlank()) {
            doctorQuestions.add("Regarding my primary concern of \"${data.mainConcern}\", what key symptoms should I pay closest attention to?")
        }

        if (approvedEntries.isNotEmpty()) {
            val maxIntensityEntry = approvedEntries.maxByOrNull { it.intensity ?: 0 }
            if (maxIntensityEntry != null && (maxIntensityEntry.intensity ?: 0) >= 6) {
                doctorQuestions.add("I noticed intensity peaked at ${maxIntensityEntry.intensity}/10 for ${maxIntensityEntry.category} on ${dateFormat.format(Date(maxIntensityEntry.entryDate))} — what factors might explain this spike?")
            }
        }

        if (approvedRecords.isNotEmpty()) {
            doctorQuestions.add("I have brought ${approvedRecords.size} approved health record(s) for review — how do these findings relate to my current symptoms?")
        }

        doctorQuestions.add("Are there lifestyle, dietary, or daily routine adjustments that are recommended for my reported concerns?")
        doctorQuestions.add("What warning signs should prompt me to seek immediate medical attention rather than routine follow-up?")

        val firstReported = if (approvedEntries.isNotEmpty()) dateFormat.format(Date(approvedEntries.first().entryDate)) else "Not available"
        val mostRecent = if (approvedEntries.isNotEmpty()) dateFormat.format(Date(approvedEntries.last().entryDate)) else "Not available"
        val totalEvidence = approvedEntries.size + approvedRecords.size
        val evidenceStrength = when {
            totalEvidence >= 8 -> "Repeated observations"
            totalEvidence >= 3 -> "Some supporting evidence"
            else -> "Limited evidence"
        }

        return AiAnalysisResult(
            observations = observations,
            recurringPatterns = recurringPatterns,
            possibleAssociations = possibleAssociations,
            uncertainties = uncertainties,
            changesOverTime = changesOverTime,
            doctorQuestions = doctorQuestions,
            approvedEntriesCount = approvedEntries.size,
            totalJournalEntriesCount = totalJournalEntriesCount,
            approvedHealthRecordsCount = approvedRecords.size,
            totalHealthRecordsCount = totalHealthRecordsCount,
            analysisType = "On-Device Rule-Based Pattern Analysis",
            confidenceIndicator = evidenceStrength,
            firstReportedDate = firstReported,
            mostRecentReportedDate = mostRecent,
            evidenceStrengthLabel = evidenceStrength,
            generatedAt = System.currentTimeMillis()
        )
    }

    private fun String.capitalizeWords(): String {
        return split(" ").joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        }
    }
}
