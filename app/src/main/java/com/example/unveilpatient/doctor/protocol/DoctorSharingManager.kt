package com.example.unveilpatient.doctor.protocol

import java.security.SecureRandom
import java.util.UUID

object DoctorSharingManager {

    private val secureRandom = SecureRandom()

    fun getNearbyDoctorNodes(): List<DoctorNode> {
        return listOf(
            DoctorNode(
                id = "doc_001",
                name = "Dr. Sarah Jenkins, MD",
                specialty = "General Internal Medicine",
                clinicName = "Central Metropolitan Clinic",
                securityFingerprint = "SHA-256: 7F:A3:C9:4E:88:1B:2D:9A:05",
                signalStrength = "Strong (-54 dBm)"
            ),
            DoctorNode(
                id = "doc_002",
                name = "Dr. Marcus Vance, PhD",
                specialty = "Neurology & Pain Management",
                clinicName = "Advanced Neurological Care",
                securityFingerprint = "SHA-256: 3B:92:E1:8C:44:7F:6E:20:12",
                signalStrength = "Moderate (-68 dBm)"
            )
        )
    }

    fun generateSessionCredentials(): Pair<String, String> {
        val sessionId = "SESSION-${UUID.randomUUID().toString().take(8).uppercase()}"
        val nonceBytes = bytearrayOf(16)
        secureRandom.nextBytes(nonceBytes)
        val nonceHex = nonceBytes.joinToString("") { "%02x".format(it) }
        return Pair(sessionId, nonceHex)
    }

    private fun bytearrayOf(size: Int): ByteArray {
        val bytes = ByteArray(size)
        secureRandom.nextBytes(bytes)
        return bytes
    }

    fun buildEncryptedPackage(
        sessionId: String,
        nonce: String,
        includeProfile: Boolean,
        profileDetails: Map<String, String>,
        includeAiSummary: Boolean,
        aiSummaryText: String,
        selectedJournals: List<Map<String, Any>>,
        selectedRecords: List<Map<String, Any>>
    ): ConsultationPackage {
        val currentTime = System.currentTimeMillis()
        val sessionToken = "TOK-" + UUID.randomUUID().toString().uppercase()
        val expirationTime = currentTime + (15 * 60 * 1000) // 15 minutes session expiration

        return ConsultationPackage(
            sessionId = sessionId,
            sessionToken = sessionToken,
            nonce = nonce,
            createdAt = currentTime,
            expiresAt = expirationTime,
            includeProfile = includeProfile,
            profileDetails = profileDetails,
            includeAiSummary = includeAiSummary,
            aiSummaryText = aiSummaryText,
            selectedJournalEntries = selectedJournals,
            selectedHealthRecords = selectedRecords
        )
    }

    fun simulateDoctorFeedback(doctorName: String): DoctorConsultationFeedback {
        return DoctorConsultationFeedback(
            doctorName = doctorName,
            consultationNotes = "Patient presented with structured consultation summary and approved health records. Discussed reported symptom frequency and intensity trends. Recommended ongoing daily logging.",
            reviewedObservations = listOf(
                "Reviewed primary reported concern and body system distribution.",
                "Evaluated selected journal entries and intensity peaks.",
                "Confirmed adherence to privacy-first data sharing boundaries."
            ),
            requiresFollowUp = true,
            followUpNotes = "Schedule follow-up consultation in 4 weeks with continued daily journal tracking.",
            timestamp = System.currentTimeMillis()
        )
    }
}
