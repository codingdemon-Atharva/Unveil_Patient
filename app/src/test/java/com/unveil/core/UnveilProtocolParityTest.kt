package com.unveil.core

import com.unveil.core.crypto.UnveilCryptoV2
import com.unveil.core.protocol.BinaryChunkCodec
import com.unveil.core.protocol.ChunkReassembler
import com.unveil.core.protocol.ClinicQrPayloadV2
import com.unveil.core.protocol.Crc16Ccitt
import com.unveil.core.protocol.DoctorTakeHomePlanV2
import com.unveil.core.protocol.InferenceSource
import com.unveil.core.protocol.MaskedBriefingV2
import com.unveil.core.protocol.MaskingShieldLevel
import com.unveil.core.protocol.PatientEcdhHandshakeV2
import com.unveil.core.protocol.UnveilProtocolV2
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Shared protocol + cryptography parity test suite.
 * Identical across Unveil_Patient and Unveil_Doctor to guarantee zero wire/crypto drift.
 */
class UnveilProtocolParityTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun crc16Ccitt_standardVector123456789_returns0x29B1() {
        val vector = "123456789".toByteArray(Charsets.US_ASCII)
        val crc = Crc16Ccitt.compute(vector)
        assertEquals(0x29B1, crc)
    }

    @Test
    fun binaryFrame_multiChunkEncodeDecodeAndReassembly_matchesOriginalPayload() {
        val payload = ByteArray(615) { idx -> ((idx * 31 + 7) and 0xFF).toByte() }
        val messageId = 42077
        val baseFlags = UnveilProtocolV2.FLAG_COMPRESSED_GZIP or UnveilProtocolV2.FLAG_ENCRYPTED_GCM

        val frames = BinaryChunkCodec.encodeMessage(
            opcode = UnveilProtocolV2.OP_PATIENT_BRIEF_PUSH,
            messageId = messageId,
            payload = payload,
            baseFlags = baseFlags,
            maxChunkPayloadBytes = UnveilProtocolV2.DEFAULT_CHUNK_PAYLOAD_BYTES
        )

        assertEquals(3, frames.size)
        assertTrue(frames.all { it.size >= UnveilProtocolV2.FRAME_HEADER_BYTES })

        val reassembler = ChunkReassembler()
        var reassembledBytes: ByteArray? = null
        frames.forEachIndexed { index, rawFrame ->
            val decoded = BinaryChunkCodec.decodeFrame(rawFrame)
            assertEquals(UnveilProtocolV2.OP_PATIENT_BRIEF_PUSH, decoded.opcode)
            assertEquals(messageId, decoded.messageId)
            assertEquals(index, decoded.chunkSeq)
            assertEquals(3, decoded.totalChunks)

            val isFinal = (decoded.flags and UnveilProtocolV2.FLAG_FINAL_CHUNK) != 0
            assertEquals(index == frames.lastIndex, isFinal)

            val (ack, completeMsg) = reassembler.onFrame(decoded)
            assertEquals(index == frames.lastIndex, ack.complete)
            if (completeMsg != null) {
                reassembledBytes = completeMsg.payload
            }
        }

        assertArrayEquals(payload, reassembledBytes)
    }

    @Test
    fun binaryFrame_singleBitTamper_throwsSecurityException() {
        val frames = BinaryChunkCodec.encodeMessage(
            opcode = UnveilProtocolV2.OP_PATIENT_BRIEF_PUSH,
            messageId = 99,
            payload = "sensitive clinical brief".toByteArray(Charsets.UTF_8),
            baseFlags = UnveilProtocolV2.FLAG_ENCRYPTED_GCM
        )
        val corrupted = frames.first().copyOf()
        corrupted[corrupted.lastIndex] = (corrupted.last().toInt() xor 0x01).toByte()

        assertThrows(SecurityException::class.java) {
            BinaryChunkCodec.decodeFrame(corrupted)
        }
    }

    @Test
    fun chunkReassembler_outOfOrderChunks_tracksMissingSeqsUntilComplete() {
        val payload = ByteArray(500) { it.toByte() }
        val rawFrames = BinaryChunkCodec.encodeMessage(
            opcode = UnveilProtocolV2.OP_PATIENT_BRIEF_PUSH,
            messageId = 515,
            payload = payload,
            baseFlags = UnveilProtocolV2.FLAG_ENCRYPTED_GCM,
            maxChunkPayloadBytes = 200
        )
        assertEquals(3, rawFrames.size)

        val f0 = BinaryChunkCodec.decodeFrame(rawFrames[0])
        val f1 = BinaryChunkCodec.decodeFrame(rawFrames[1])
        val f2 = BinaryChunkCodec.decodeFrame(rawFrames[2])

        val reassembler = ChunkReassembler()
        val (ackAfter2, msgAfter2) = reassembler.onFrame(f2)
        assertNull(msgAfter2)
        assertEquals(listOf(0, 1), ackAfter2.missingSeqs)
        assertEquals(-1, ackAfter2.highestInOrderSeq)

        val (ackAfter0, msgAfter0) = reassembler.onFrame(f0)
        assertNull(msgAfter0)
        assertEquals(listOf(1), ackAfter0.missingSeqs)
        assertEquals(0, ackAfter0.highestInOrderSeq)

        val (ackFinal, msgFinal) = reassembler.onFrame(f1)
        assertTrue(ackFinal.complete)
        assertNotNull(msgFinal)
        assertArrayEquals(payload, msgFinal!!.payload)
    }

    @Test
    fun base64Url_ecPublicKeyRoundtrip_preservesKeyAndBytes() {
        val kp = UnveilCryptoV2.generateEphemeralKeyPair()
        val encoded = UnveilCryptoV2.encodePublicKeyBase64(kp.public)
        val decoded = UnveilCryptoV2.decodePublicKeyBase64(encoded)
        assertArrayEquals(kp.public.encoded, decoded.encoded)
    }

    @Test
    fun ecdhHandshake_patientAndDoctorDeriveIdenticalAesKeyAndTrustMatchCode() {
        val doctorKp = UnveilCryptoV2.generateEphemeralKeyPair()
        val patientKp = UnveilCryptoV2.generateEphemeralKeyPair()
        val sessionNonce = UnveilCryptoV2.generateSessionNonceHex(16)

        val doctorPubDecoded = UnveilCryptoV2.decodePublicKeyBase64(
            UnveilCryptoV2.encodePublicKeyBase64(doctorKp.public)
        )
        val patientPubDecoded = UnveilCryptoV2.decodePublicKeyBase64(
            UnveilCryptoV2.encodePublicKeyBase64(patientKp.public)
        )

        val patientMaterial = UnveilCryptoV2.deriveSessionMaterial(
            localPrivateKey = patientKp.private,
            peerPublicKey = doctorPubDecoded,
            doctorPublicKeyBytes = doctorPubDecoded.encoded,
            patientPublicKeyBytes = patientKp.public.encoded,
            sessionNonceHex = sessionNonce
        )
        val doctorMaterial = UnveilCryptoV2.deriveSessionMaterial(
            localPrivateKey = doctorKp.private,
            peerPublicKey = patientPubDecoded,
            doctorPublicKeyBytes = doctorKp.public.encoded,
            patientPublicKeyBytes = patientPubDecoded.encoded,
            sessionNonceHex = sessionNonce
        )

        assertEquals(doctorMaterial.trustMatchCode, patientMaterial.trustMatchCode)
        assertEquals(4, patientMaterial.trustMatchCode.length)
        assertTrue(patientMaterial.trustMatchCode.all { it.isDigit() })
        assertArrayEquals(doctorMaterial.aesKeyBytes, patientMaterial.aesKeyBytes)

        // Ensure MITM key substitution produces different SAS + key
        val attackerKp = UnveilCryptoV2.generateEphemeralKeyPair()
        val mitmMaterial = UnveilCryptoV2.deriveSessionMaterial(
            localPrivateKey = patientKp.private,
            peerPublicKey = attackerKp.public,
            doctorPublicKeyBytes = attackerKp.public.encoded,
            patientPublicKeyBytes = patientKp.public.encoded,
            sessionNonceHex = sessionNonce
        )
        assertNotEquals(
            patientMaterial.aesKeyBytes.toList(),
            mitmMaterial.aesKeyBytes.toList()
        )
    }

    @Test
    fun aesGcmEnvelope_ptodAndDtopEncryptionDecryption_blocksReplayAndAadTamper() {
        val kpA = UnveilCryptoV2.generateEphemeralKeyPair()
        val kpB = UnveilCryptoV2.generateEphemeralKeyPair()
        val nonce = "00112233445566778899aabbccddeeff"
        val materialA = UnveilCryptoV2.deriveSessionMaterial(
            kpA.private, kpB.public, kpB.public.encoded, kpA.public.encoded, nonce
        )
        val materialB = UnveilCryptoV2.deriveSessionMaterial(
            kpB.private, kpA.public, kpB.public.encoded, kpA.public.encoded, nonce
        )

        val sessionId = "UNV-TEST1234"
        val brief = MaskedBriefingV2(
            sessionId = sessionId,
            generatedAtMillis = 1_760_000_000_000L,
            patientDisplayAlias = "Shanaya F24",
            presentingComplaint = "Menstrual cycle irregularity",
            maskedClinicalContext = "Relevant history anonymized without personal identifiers.",
            traumaSensitiveFlags = listOf("High emotional load"),
            suspectedBiologicalLinks = listOf("Prior hormonal pill use overlapping stress"),
            maskingLevel = MaskingShieldLevel.LEVEL_1_CONTEXTUAL_CLINICAL,
            clinicianGuidancePrompts = listOf("Validate biological link calmly."),
            trustMatchCode = materialA.trustMatchCode,
            sourceRecordIds = listOf("journal:1", "issue:2"),
            inferenceSource = InferenceSource.LOCAL_RULE_VALIDATOR,
            safetyConfidence = 0.91
        )

        val compressedPlain = UnveilCryptoV2.gzipCompress(json.encodeToString(brief).toByteArray(Charsets.UTF_8))
        val envelope = UnveilCryptoV2.encryptEnvelope(
            aesKey = materialA.asSecretKey(),
            directionPrefix = UnveilCryptoV2.DIRECTION_PATIENT_TO_DOCTOR,
            counter = 1L,
            sessionId = sessionId,
            opcode = UnveilProtocolV2.OP_PATIENT_BRIEF_PUSH,
            plaintext = compressedPlain
        )

        val (ctr, decryptedPlain) = UnveilCryptoV2.decryptEnvelope(
            aesKey = materialB.asSecretKey(),
            directionPrefix = UnveilCryptoV2.DIRECTION_PATIENT_TO_DOCTOR,
            lastAcceptedCounter = 0L,
            sessionId = sessionId,
            opcode = UnveilProtocolV2.OP_PATIENT_BRIEF_PUSH,
            envelope = envelope
        )
        assertEquals(1L, ctr)
        val decodedBrief = json.decodeFromString<MaskedBriefingV2>(
            UnveilCryptoV2.gzipDecompress(decryptedPlain).toString(Charsets.UTF_8)
        )
        assertEquals(brief, decodedBrief)

        // Replay must fail when counter <= lastAcceptedCounter
        assertThrows(SecurityException::class.java) {
            UnveilCryptoV2.decryptEnvelope(
                aesKey = materialB.asSecretKey(),
                directionPrefix = UnveilCryptoV2.DIRECTION_PATIENT_TO_DOCTOR,
                lastAcceptedCounter = 1L,
                sessionId = sessionId,
                opcode = UnveilProtocolV2.OP_PATIENT_BRIEF_PUSH,
                envelope = envelope
            )
        }

        // Cross-direction DTOP vs PTOD reuse must fail AEAD verification
        assertThrows(Exception::class.java) {
            UnveilCryptoV2.decryptEnvelope(
                aesKey = materialB.asSecretKey(),
                directionPrefix = UnveilCryptoV2.DIRECTION_DOCTOR_TO_PATIENT,
                lastAcceptedCounter = 0L,
                sessionId = sessionId,
                opcode = UnveilProtocolV2.OP_PATIENT_BRIEF_PUSH,
                envelope = envelope
            )
        }

        // Verify DTOP Take-Home Plan encryption works cleanly in reverse direction
        val plan = DoctorTakeHomePlanV2(
            sessionId = sessionId,
            doctorDisplayName = "Dr. Meera Rao",
            clinicName = "Sanctuary Women's Health",
            biologicalExplanation = "HPA stress and prior hormonal shifts often alter cycle intervals.",
            recommendedFollowUp = "Thyroid + prolactin panel in 2 weeks",
            counselingReferralNote = "Optional trauma-informed counseling card included.",
            reassuranceNote = "None of this is your fault.",
            issuedAtMillis = 1_760_000_050_000L
        )
        val dtopEnv = UnveilCryptoV2.encryptEnvelope(
            aesKey = materialB.asSecretKey(),
            directionPrefix = UnveilCryptoV2.DIRECTION_DOCTOR_TO_PATIENT,
            counter = 1L,
            sessionId = sessionId,
            opcode = UnveilProtocolV2.OP_DOCTOR_CARE_PLAN_PUSH,
            plaintext = json.encodeToString(plan).toByteArray(Charsets.UTF_8)
        )
        val (dtopCtr, dtopPlain) = UnveilCryptoV2.decryptEnvelope(
            aesKey = materialA.asSecretKey(),
            directionPrefix = UnveilCryptoV2.DIRECTION_DOCTOR_TO_PATIENT,
            lastAcceptedCounter = 0L,
            sessionId = sessionId,
            opcode = UnveilProtocolV2.OP_DOCTOR_CARE_PLAN_PUSH,
            envelope = dtopEnv
        )
        assertEquals(1L, dtopCtr)
        assertEquals(plan, json.decodeFromString<DoctorTakeHomePlanV2>(dtopPlain.toString(Charsets.UTF_8)))
    }

    @Test
    fun qrAndHandshakePayloads_serializeCleanlyWithoutPullFields() {
        val qr = ClinicQrPayloadV2(
            sessionNonceHex = "abcdef0123456789abcdef0123456789",
            doctorId = "doc-42",
            doctorDisplayName = "Dr. Kavita Sen",
            clinicName = "Lotus Clinic",
            clinicSpecialty = "Gynecology",
            doctorEphemeralPubKeyBase64 = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE",
            bleDeviceHint = "UNVEIL_CLINIC_DOC",
            issuedAtMillis = 1000L,
            expiresAtMillis = 61000L
        )
        val qrRoundtrip = json.decodeFromString<ClinicQrPayloadV2>(json.encodeToString(qr))
        assertEquals(qr, qrRoundtrip)

        val hello = PatientEcdhHandshakeV2(
            sessionId = "UNV-AA11",
            sessionNonceHex = qr.sessionNonceHex,
            patientEphemeralPubKeyBase64 = "TESTPUB",
            trustMatchCodePreview = "4821",
            maskingLevel = MaskingShieldLevel.LEVEL_2_SYMPTOM_CHRONOLOGY
        )
        assertEquals(hello, json.decodeFromString<PatientEcdhHandshakeV2>(json.encodeToString(hello)))
    }
}
