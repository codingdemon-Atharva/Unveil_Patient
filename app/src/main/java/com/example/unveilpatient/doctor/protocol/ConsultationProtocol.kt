package com.example.unveilpatient.doctor.protocol

data class DoctorNode(
    val id: String,
    val name: String,
    val specialty: String,
    val clinicName: String,
    val securityFingerprint: String,
    val signalStrength: String
)

data class ConsultationPackage(
    val sessionId: String,
    val sessionToken: String,
    val nonce: String,
    val createdAt: Long,
    val expiresAt: Long,
    val includeProfile: Boolean,
    val profileDetails: Map<String, String>,
    val includeAiSummary: Boolean,
    val aiSummaryText: String,
    val selectedJournalEntries: List<Map<String, Any>>,
    val selectedHealthRecords: List<Map<String, Any>>
)

enum class SharingSessionState {
    DISCONNECTED,
    SCANNING,
    AUTHENTICATING,
    PREVIEW_SELECTION,
    TRANSMITTING,
    ACTIVE_SESSION,
    TERMINATED
}

data class DoctorConsultationFeedback(
    val doctorName: String,
    val consultationNotes: String,
    val reviewedObservations: List<String>,
    val requiresFollowUp: Boolean,
    val followUpNotes: String,
    val timestamp: Long
)
