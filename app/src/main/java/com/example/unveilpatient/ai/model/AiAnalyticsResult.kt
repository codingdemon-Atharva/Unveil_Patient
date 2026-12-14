package com.example.unveilpatient.ai.model

data class AiAnalysisResult(
    val observations: List<String>,
    val recurringPatterns: List<String>,
    val possibleAssociations: List<String>,
    val uncertainties: List<String>,
    val changesOverTime: List<String>,
    val doctorQuestions: List<String>,
    val approvedEntriesCount: Int = 0,
    val totalJournalEntriesCount: Int = 0,
    val approvedHealthRecordsCount: Int = 0,
    val totalHealthRecordsCount: Int = 0,
    val analysisType: String = "On-Device Evidence-Aware Pattern Analysis",
    val confidenceIndicator: String = "Some supporting evidence",
    val validationStatus: String = "Validated: Strictly observational. No diagnoses or prescriptions.",
    val feedbackList: List<AiFeedback> = emptyList(),
    val firstReportedDate: String = "Not available",
    val mostRecentReportedDate: String = "Not available",
    val evidenceStrengthLabel: String = "Some supporting evidence",
    val previousSummaryText: String? = null,
    val isSaved: Boolean = false,
    val isDismissed: Boolean = false,
    val generatedAt: Long = System.currentTimeMillis()
)
