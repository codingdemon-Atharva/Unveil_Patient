package com.example.unveilpatient.ai.summary

data class ConsultationSummary(
    val title: String = "Patient Consultation Preparation Summary",
    val versionNumber: Int = 1,
    val patientName: String,
    val mainConcern: String,
    val patientReportedConcerns: List<String> = emptyList(),
    val mainHealthIssues: List<String> = emptyList(),
    val recurringPhysicalObservations: List<String> = emptyList(),
    val emotionalAndBehaviouralObservations: List<String> = emptyList(),
    val changesOverTime: List<String> = emptyList(),
    val relevantApprovedHealthRecords: List<String> = emptyList(),
    val missingInformation: List<String> = emptyList(),
    val doctorQuestions: List<String> = emptyList(),
    val patientNotes: String = "",
    val approvedEntriesCount: Int,
    val isApprovedForDoctorSharing: Boolean = false,
    val generatedAt: Long = System.currentTimeMillis()
)
