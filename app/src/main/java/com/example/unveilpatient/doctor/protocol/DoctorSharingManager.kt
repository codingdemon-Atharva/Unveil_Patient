package com.example.unveilpatient.doctor.protocol

import android.util.Base64
import com.example.unveilpatient.data.local.HealthIssueEntity
import com.example.unveilpatient.data.local.HealthRecordEntity
import com.example.unveilpatient.data.local.JournalEntryEntity
import com.example.unveilpatient.data.local.PatientEntity
import com.example.unveilpatient.doctor.security.UnveilCryptoManager
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKey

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
        val nonceBytes = ByteArray(16)
        secureRandom.nextBytes(nonceBytes)
        val nonceHex = nonceBytes.joinToString("") { "%02x".format(it) }
        return Pair(sessionId, nonceHex)
    }

    fun buildRealConsultationPayload(
        sessionId: String,
        patient: PatientEntity?,
        healthIssues: List<HealthIssueEntity>,
        healthRecords: List<HealthRecordEntity>,
        journalEntries: List<JournalEntryEntity>,
        aiSummaryText: String?,
        includeProfile: Boolean,
        includeHealthIssues: Boolean,
        includeHealthRecords: Boolean,
        includeJournalEntries: Boolean,
        includeAiSummary: Boolean
    ): ConsultationPayloadDto {
        val currentTime = System.currentTimeMillis()
        val expirationTime = currentTime + (15 * 60 * 1000)

        val approvedCategories = mutableListOf<String>()
        val rejectedCategories = mutableListOf<String>()

        if (includeProfile && patient != null) approvedCategories.add("PROFILE") else rejectedCategories.add("PROFILE")
        if (includeHealthIssues && healthIssues.isNotEmpty()) approvedCategories.add("HEALTH_ISSUES") else if (includeHealthIssues) approvedCategories.add("HEALTH_ISSUES_EMPTY") else rejectedCategories.add("HEALTH_ISSUES")
        if (includeHealthRecords && healthRecords.isNotEmpty()) approvedCategories.add("HEALTH_RECORDS") else if (includeHealthRecords) approvedCategories.add("HEALTH_RECORDS_EMPTY") else rejectedCategories.add("HEALTH_RECORDS")
        if (includeJournalEntries && journalEntries.isNotEmpty()) approvedCategories.add("JOURNAL_ENTRIES") else if (includeJournalEntries) approvedCategories.add("JOURNAL_ENTRIES_EMPTY") else rejectedCategories.add("JOURNAL_ENTRIES")
        if (includeAiSummary && !aiSummaryText.isNullOrBlank()) approvedCategories.add("AI_SUMMARY") else rejectedCategories.add("AI_SUMMARY")

        val consentStatus = when {
            rejectedCategories.isEmpty() -> "APPROVED"
            approvedCategories.isNotEmpty() -> "PARTIAL"
            else -> "REJECTED"
        }

        val profileDto = if (includeProfile && patient != null) {
            val bodySystems = try {
                val array = JSONArray(patient.bodySystemsJson)
                List(array.length()) { i -> array.optString(i) }
            } catch (e: Exception) {
                emptyList()
            }
            PatientProfileDto(
                name = patient.name,
                age = patient.age,
                gender = patient.gender,
                occupation = patient.occupation,
                location = patient.location,
                maritalStatus = patient.maritalStatus,
                registrationType = patient.registrationType,
                mainConcern = patient.mainConcern,
                bodySystems = bodySystems,
                questionnaireJson = patient.questionnaireJson
            )
        } else null

        val issueDtos = if (includeHealthIssues) {
            healthIssues.map {
                HealthIssueDto(
                    id = it.id,
                    title = it.title,
                    description = it.description,
                    bodySystem = it.bodySystem,
                    discomfortType = it.discomfortType,
                    bodyLocation = it.bodyLocation,
                    startDate = it.startDate,
                    frequency = it.frequency,
                    intensity = it.intensity,
                    status = it.status,
                    improvingFactors = it.improvingFactors,
                    worseningFactors = it.worseningFactors,
                    notes = it.notes
                )
            }
        } else emptyList()

        val recordDtos = if (includeHealthRecords) {
            healthRecords.map {
                HealthRecordDto(
                    id = it.id,
                    title = it.title,
                    category = it.category,
                    recordDate = it.recordDate,
                    notes = it.notes,
                    documentName = it.documentName
                )
            }
        } else emptyList()

        val journalDtos = if (includeJournalEntries) {
            journalEntries.map {
                JournalEntryDto(
                    id = it.id,
                    title = it.title,
                    description = it.description,
                    category = it.category,
                    mood = it.mood,
                    intensity = it.intensity,
                    entryDate = it.entryDate
                )
            }
        } else emptyList()

        val summary = if (includeAiSummary && !aiSummaryText.isNullOrBlank()) aiSummaryText else null
        val transferId = "TRX-" + UUID.randomUUID().toString().take(8).uppercase()

        return ConsultationPayloadDto(
            protocolVersion = "UNVEIL_TRANSFER_V1",
            sessionId = sessionId,
            transferId = transferId,
            createdAt = currentTime,
            expiresAt = expirationTime,
            consentStatus = consentStatus,
            approvedCategories = approvedCategories,
            rejectedCategories = rejectedCategories,
            consentTimestamp = currentTime,
            profile = profileDto,
            healthIssues = issueDtos,
            healthRecords = recordDtos,
            journalEntries = journalDtos,
            aiSummary = summary
        )
    }

    fun chunkPayload(payload: ConsultationPayloadDto, sessionId: String, sessionKey: SecretKey, maxChunkSize: Int = 180): List<TransferChunkDto> {
        val jsonString = JSONObject().apply {
            put("protocolVersion", payload.protocolVersion)
            put("sessionId", payload.sessionId)
            put("transferId", payload.transferId)
            put("createdAt", payload.createdAt)
            put("expiresAt", payload.expiresAt)
            put("consentStatus", payload.consentStatus)
            put("approvedCategories", JSONArray(payload.approvedCategories))
            put("rejectedCategories", JSONArray(payload.rejectedCategories))
            put("consentTimestamp", payload.consentTimestamp)

            payload.profile?.let { p ->
                put("profile", JSONObject().apply {
                    put("name", p.name)
                    put("age", p.age)
                    put("gender", p.gender)
                    put("occupation", p.occupation)
                    put("location", p.location)
                    put("maritalStatus", p.maritalStatus)
                    put("registrationType", p.registrationType)
                    put("mainConcern", p.mainConcern)
                    put("bodySystems", JSONArray(p.bodySystems))
                    put("questionnaireJson", p.questionnaireJson)
                })
            }

            put("healthIssues", JSONArray().apply {
                payload.healthIssues.forEach { issue ->
                    put(JSONObject().apply {
                        put("id", issue.id)
                        put("title", issue.title)
                        put("description", issue.description)
                        put("bodySystem", issue.bodySystem)
                        put("discomfortType", issue.discomfortType)
                        put("bodyLocation", issue.bodyLocation)
                        put("startDate", issue.startDate)
                        put("frequency", issue.frequency)
                        put("intensity", issue.intensity)
                        put("status", issue.status)
                        put("improvingFactors", issue.improvingFactors)
                        put("worseningFactors", issue.worseningFactors)
                        put("notes", issue.notes)
                    })
                }
            })

            put("healthRecords", JSONArray().apply {
                payload.healthRecords.forEach { rec ->
                    put(JSONObject().apply {
                        put("id", rec.id)
                        put("title", rec.title)
                        put("category", rec.category)
                        put("recordDate", rec.recordDate)
                        put("notes", rec.notes)
                        put("documentName", rec.documentName ?: "")
                    })
                }
            })

            put("journalEntries", JSONArray().apply {
                payload.journalEntries.forEach { j ->
                    put(JSONObject().apply {
                        put("id", j.id)
                        put("title", j.title)
                        put("description", j.description)
                        put("category", j.category)
                        put("mood", j.mood ?: "")
                        put("intensity", j.intensity ?: 0)
                        put("entryDate", j.entryDate)
                    })
                }
            })

            payload.aiSummary?.let { put("aiSummary", it) }
        }.toString()

        val plaintextBytes = jsonString.toByteArray(Charsets.UTF_8)
        val encryptedBytes = UnveilCryptoManager.encrypt(sessionKey, plaintextBytes)

        val digest = MessageDigest.getInstance("SHA-256")
        val checksumBytes = digest.digest(encryptedBytes)
        val checksumHex = checksumBytes.joinToString("") { "%02x".format(it) }

        val fullBase64 = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
        val payloadLength = encryptedBytes.size

        val rawChunks = mutableListOf<String>()
        val totalLength = fullBase64.length
        var startIndex = 0
        while (startIndex < totalLength) {
            val endIndex = minOf(startIndex + maxChunkSize, totalLength)
            rawChunks.add(fullBase64.substring(startIndex, endIndex))
            startIndex = endIndex
        }

        val totalChunks = rawChunks.size
        return rawChunks.mapIndexed { index, segment ->
            TransferChunkDto(
                transferId = payload.transferId,
                sessionId = sessionId,
                totalChunks = totalChunks,
                chunkIndex = index + 1,
                payloadLength = payloadLength,
                checksum = checksumHex,
                encryptedPayloadBase64 = segment
            )
        }
    }

    fun simulateDoctorFeedback(doctorName: String): DoctorConsultationFeedback {
        return DoctorConsultationFeedback(
            doctorName = doctorName,
            consultationNotes = "Patient presented with fully populated Room database records (profile, health issues, health records, and approved journal entries). Decrypted and verified successfully.",
            reviewedObservations = listOf(
                "Validated complete cryptographic transfer integrity via SHA-256 checksum.",
                "Reviewed active health issues, dosages/notes, and medical records.",
                "Confirmed explicit patient consent status and partial/full approval mapping."
            ),
            requiresFollowUp = true,
            followUpNotes = "Schedule follow-up consultation in 4 weeks with continued daily tracking.",
            timestamp = System.currentTimeMillis()
        )
    }
}
