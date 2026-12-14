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

// Versioned DTOs for complete Room database record serialization & secure transfer
data class ConsultationPayloadDto(
    val protocolVersion: String = "UNVEIL_TRANSFER_V1",
    val sessionId: String,
    val transferId: String,
    val createdAt: Long,
    val expiresAt: Long,
    val consentStatus: String, // APPROVED, PARTIAL, REJECTED
    val approvedCategories: List<String>,
    val rejectedCategories: List<String>,
    val consentTimestamp: Long,
    val profile: PatientProfileDto?,
    val healthIssues: List<HealthIssueDto>,
    val healthRecords: List<HealthRecordDto>,
    val journalEntries: List<JournalEntryDto>,
    val aiSummary: String?
)

data class PatientProfileDto(
    val name: String,
    val age: Int,
    val gender: String,
    val occupation: String,
    val location: String,
    val maritalStatus: String,
    val registrationType: String,
    val mainConcern: String,
    val bodySystems: List<String>,
    val questionnaireJson: String
)

data class HealthIssueDto(
    val id: Long,
    val title: String,
    val description: String,
    val bodySystem: String,
    val discomfortType: String,
    val bodyLocation: String,
    val startDate: Long,
    val frequency: String,
    val intensity: Int,
    val status: String,
    val improvingFactors: String,
    val worseningFactors: String,
    val notes: String
)

data class HealthRecordDto(
    val id: Long,
    val title: String,
    val category: String,
    val recordDate: Long,
    val notes: String,
    val documentName: String?
)

data class JournalEntryDto(
    val id: Long,
    val title: String,
    val description: String,
    val category: String,
    val mood: String?,
    val intensity: Int?,
    val entryDate: Long
)

data class ConsentResponseDto(
    val requestId: String,
    val sessionId: String,
    val consentStatus: String, // APPROVED, PARTIAL, REJECTED
    val approvedCategories: List<String>,
    val rejectedCategories: List<String>,
    val consentTimestamp: Long,
    val transferId: String?
)

data class TransferChunkDto(
    val transferId: String,
    val sessionId: String,
    val totalChunks: Int,
    val chunkIndex: Int,
    val payloadLength: Int,
    val checksum: String,
    val encryptedPayloadBase64: String
)

data class DoctorDataRequest(
    val requestId: String,
    val sessionId: String,
    val requestedCategories: List<String>,
    val timestamp: Long,
    val protocolVersion: String,
    val doctorIdentity: String?
)
