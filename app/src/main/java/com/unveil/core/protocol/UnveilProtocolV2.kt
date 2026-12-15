package com.unveil.core.protocol

import kotlinx.serialization.Serializable
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

/**
 * Unveil Patient-Owned Push Protocol V2.
 * Shared identically across Unveil_Patient and Unveil_Doctor.
 *
 * Architectural guarantee: NO Doctor-pull or category-browsing opcodes exist.
 * The Doctor app is purely a passive Clinic QR + BLE V2 receiver.
 */
object UnveilProtocolV2 {
    val SERVICE_UUID_V2: UUID = UUID.fromString("9E1B4000-4F2A-4D8B-9C10-55A3E7010002")
    val CHAR_CONTROL_NOTIFY_UUID: UUID = UUID.fromString("9E1B4001-4F2A-4D8B-9C10-55A3E7010002")
    val CHAR_DATA_STREAM_UUID: UUID = UUID.fromString("9E1B4002-4F2A-4D8B-9C10-55A3E7010002")
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    const val PROTOCOL_MAGIC = "UNV2"
    const val PROTOCOL_VERSION_BYTE: Byte = 0x02
    const val FRAME_HEADER_BYTES = 20
    const val DEFAULT_CHUNK_PAYLOAD_BYTES = 220
    const val WINDOW_SIZE = 4

    // Opcodes (100% Patient-Owned Push Architecture)
    const val OP_CLIENT_HELLO: Byte = 0x01
    const val OP_SESSION_READY: Byte = 0x02
    const val OP_PATIENT_BRIEF_PUSH: Byte = 0x03
    const val OP_WINDOW_ACK: Byte = 0x04
    const val OP_DOCTOR_CARE_PLAN_PUSH: Byte = 0x05
    const val OP_EPHEMERAL_WIPED: Byte = 0x06
    const val OP_ERROR: Byte = 0x7F

    // Frame flags
    const val FLAG_COMPRESSED_GZIP: Int = 0x01
    const val FLAG_ENCRYPTED_GCM: Int = 0x02
    const val FLAG_FINAL_CHUNK: Int = 0x04

    const val QR_TTL_MILLIS = 60_000L
    const val DEFAULT_EPHEMERAL_TTL_MINUTES = 15
    const val BLE_DISCONNECT_GRACE_MILLIS = 30_000L
}

@Serializable
enum class MaskingShieldLevel(
    val level: Int,
    val shortTitle: String,
    val description: String
) {
    LEVEL_1_CONTEXTUAL_CLINICAL(
        level = 1,
        shortTitle = "Level 1 · Contextual Clinical",
        description = "Relevant root context, medical timing & emotional stress patterns with names and places scrubbed."
    ),
    LEVEL_2_SYMPTOM_CHRONOLOGY(
        level = 2,
        shortTitle = "Level 2 · Symptom & Timeline",
        description = "Biological timeline, medications & physiological triggers only; personal narrative abstracted."
    ),
    LEVEL_3_ESSENTIAL_EMERGENCY(
        level = 3,
        shortTitle = "Level 3 · Essential Immediate",
        description = "Presenting complaint & critical trauma-care caution flags only."
    )
}

@Serializable
enum class InferenceSource {
    LOCAL_LITERT_QNN_NPU,
    LOCAL_MEDIAPIPE_KALMAN,
    LOCAL_RULE_VALIDATOR,
    SIMULATED_BENCHMARK
}

@Serializable
enum class AffectiveChannelHealth {
    NOMINAL,
    PARTIAL_OCCLUSION,
    BLIND_CAMERA_OFF
}

@Serializable
data class MaskedBriefingV2(
    val sessionId: String,
    val generatedAtMillis: Long,
    val patientDisplayAlias: String,
    val presentingComplaint: String,
    val maskedClinicalContext: String,
    val traumaSensitiveFlags: List<String>,
    val suspectedBiologicalLinks: List<String>,
    val affectiveMaskingNote: String? = null,
    val affectiveChannelHealth: AffectiveChannelHealth = AffectiveChannelHealth.BLIND_CAMERA_OFF,
    val maskingLevel: MaskingShieldLevel,
    val clinicianGuidancePrompts: List<String>,
    val trustMatchCode: String,
    val sourceRecordIds: List<String>,
    val inferenceSource: InferenceSource,
    val safetyConfidence: Double,
    val ephemeralTtlMinutes: Int = UnveilProtocolV2.DEFAULT_EPHEMERAL_TTL_MINUTES
)

@Serializable
data class ClinicQrPayloadV2(
    val version: Int = 2,
    val sessionNonceHex: String,
    val doctorId: String,
    val doctorDisplayName: String,
    val clinicName: String,
    val clinicSpecialty: String,
    val doctorEphemeralPubKeyBase64: String,
    val bleDeviceHint: String,
    val issuedAtMillis: Long,
    val expiresAtMillis: Long
)

@Serializable
data class PatientEcdhHandshakeV2(
    val sessionId: String,
    val sessionNonceHex: String,
    val patientEphemeralPubKeyBase64: String,
    val trustMatchCodePreview: String,
    val maskingLevel: MaskingShieldLevel
)

@Serializable
data class SessionReadyV2(
    val sessionId: String,
    val trustMatchCode: String,
    val trustMatchVerified: Boolean,
    val doctorDisplayName: String,
    val clinicName: String
)

@Serializable
data class DoctorTakeHomePlanV2(
    val sessionId: String,
    val doctorDisplayName: String,
    val clinicName: String,
    val biologicalExplanation: String,
    val recommendedFollowUp: String,
    val counselingReferralNote: String,
    val reassuranceNote: String,
    val issuedAtMillis: Long
)

@Serializable
data class WipeReceiptV2(
    val sessionId: String,
    val wipedAtMillis: Long,
    val triggerReason: String,
    val proofDigestHex: String
)

@Serializable
data class WindowAckV2(
    val messageId: Int,
    val highestInOrderSeq: Int,
    val receivedCount: Int,
    val totalChunks: Int,
    val missingSeqs: List<Int>,
    val complete: Boolean
)

@Serializable
data class ProtocolErrorV2(
    val code: String,
    val message: String
)

/**
 * Standard CRC-16-CCITT (polynomial 0x1021, init 0xFFFF).
 * Vector check: "123456789".toByteArray() == 0x29B1.
 */
object Crc16Ccitt {
    fun compute(
        headerPrefix: ByteArray,
        prefixLength: Int,
        payload: ByteArray,
        payloadOffset: Int = 0,
        payloadLength: Int = payload.size
    ): Int {
        var crc = 0xFFFF
        for (i in 0 until prefixLength) {
            crc = updateByte(crc, headerPrefix[i].toInt() and 0xFF)
        }
        for (i in payloadOffset until (payloadOffset + payloadLength)) {
            crc = updateByte(crc, payload[i].toInt() and 0xFF)
        }
        return crc and 0xFFFF
    }

    fun compute(data: ByteArray, offset: Int = 0, length: Int = data.size): Int {
        var crc = 0xFFFF
        for (i in offset until (offset + length)) {
            crc = updateByte(crc, data[i].toInt() and 0xFF)
        }
        return crc and 0xFFFF
    }

    private fun updateByte(currentCrc: Int, value: Int): Int {
        var crc = currentCrc xor (value shl 8)
        for (bit in 0 until 8) {
            crc = if ((crc and 0x8000) != 0) {
                ((crc shl 1) xor 0x1021) and 0xFFFF
            } else {
                (crc shl 1) and 0xFFFF
            }
        }
        return crc
    }
}

data class BinaryFrameV2(
    val version: Byte,
    val opcode: Byte,
    val flags: Int,
    val messageId: Int,
    val chunkSeq: Int,
    val totalChunks: Int,
    val payload: ByteArray,
    val crc16: Int
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BinaryFrameV2) return false
        return version == other.version &&
            opcode == other.opcode &&
            flags == other.flags &&
            messageId == other.messageId &&
            chunkSeq == other.chunkSeq &&
            totalChunks == other.totalChunks &&
            crc16 == other.crc16 &&
            payload.contentEquals(other.payload)
    }

    override fun hashCode(): Int {
        var result = version.toInt()
        result = 31 * result + opcode
        result = 31 * result + flags
        result = 31 * result + messageId
        result = 31 * result + chunkSeq
        result = 31 * result + totalChunks
        result = 31 * result + crc16
        result = 31 * result + payload.contentHashCode()
        return result
    }
}

data class ReassembledMessageV2(
    val opcode: Byte,
    val flags: Int,
    val messageId: Int,
    val payload: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ReassembledMessageV2) return false
        return opcode == other.opcode &&
            flags == other.flags &&
            messageId == other.messageId &&
            payload.contentEquals(other.payload)
    }

    override fun hashCode(): Int {
        var result = opcode.toInt()
        result = 31 * result + flags
        result = 31 * result + messageId
        result = 31 * result + payload.contentHashCode()
        return result
    }
}

object BinaryChunkCodec {
    private val MAGIC_BYTES = UnveilProtocolV2.PROTOCOL_MAGIC.toByteArray(Charsets.US_ASCII)

    fun encodeMessage(
        opcode: Byte,
        messageId: Int,
        payload: ByteArray,
        baseFlags: Int = 0,
        maxChunkPayloadBytes: Int = UnveilProtocolV2.DEFAULT_CHUNK_PAYLOAD_BYTES
    ): List<ByteArray> {
        require(maxChunkPayloadBytes in 16..65535) { "Chunk payload size out of uint16 range: $maxChunkPayloadBytes" }
        val totalChunks = if (payload.isEmpty()) 1 else (payload.size + maxChunkPayloadBytes - 1) / maxChunkPayloadBytes
        require(totalChunks <= 65535) { "Payload too large for UNV2 chunk framing: $totalChunks chunks" }

        val frames = ArrayList<ByteArray>(totalChunks)
        for (seq in 0 until totalChunks) {
            val start = seq * maxChunkPayloadBytes
            val end = minOf(payload.size, start + maxChunkPayloadBytes)
            val sliceLen = end - start
            val chunkFlags = if (seq == totalChunks - 1) {
                baseFlags or UnveilProtocolV2.FLAG_FINAL_CHUNK
            } else {
                baseFlags
            }

            val frame = ByteArray(UnveilProtocolV2.FRAME_HEADER_BYTES + sliceLen)
            val buffer = ByteBuffer.wrap(frame).order(ByteOrder.BIG_ENDIAN)
            buffer.put(MAGIC_BYTES)
            buffer.put(UnveilProtocolV2.PROTOCOL_VERSION_BYTE)
            buffer.put(opcode)
            buffer.put((chunkFlags and 0xFF).toByte())
            buffer.put(0.toByte()) // reserved
            buffer.putInt(messageId)
            buffer.putShort((seq and 0xFFFF).toShort())
            buffer.putShort((totalChunks and 0xFFFF).toShort())
            buffer.putShort((sliceLen and 0xFFFF).toShort())
            buffer.putShort(0.toShort()) // CRC placeholder

            if (sliceLen > 0) {
                System.arraycopy(payload, start, frame, UnveilProtocolV2.FRAME_HEADER_BYTES, sliceLen)
            }

            val crc16 = Crc16Ccitt.compute(
                headerPrefix = frame,
                prefixLength = UnveilProtocolV2.FRAME_HEADER_BYTES - 2,
                payload = frame,
                payloadOffset = UnveilProtocolV2.FRAME_HEADER_BYTES,
                payloadLength = sliceLen
            )
            frame[18] = ((crc16 ushr 8) and 0xFF).toByte()
            frame[19] = (crc16 and 0xFF).toByte()
            frames.add(frame)
        }
        return frames
    }

    fun decodeFrame(rawFrame: ByteArray): BinaryFrameV2 {
        require(rawFrame.size >= UnveilProtocolV2.FRAME_HEADER_BYTES) {
            "Frame truncated: ${rawFrame.size} bytes < ${UnveilProtocolV2.FRAME_HEADER_BYTES}"
        }
        val buffer = ByteBuffer.wrap(rawFrame).order(ByteOrder.BIG_ENDIAN)
        val magic = ByteArray(4)
        buffer.get(magic)
        require(magic.contentEquals(MAGIC_BYTES)) { "Invalid UNV2 magic header" }

        val version = buffer.get()
        require(version == UnveilProtocolV2.PROTOCOL_VERSION_BYTE) {
            "Unsupported protocol version: $version"
        }

        val opcode = buffer.get()
        val flags = buffer.get().toInt() and 0xFF
        buffer.get() // reserved byte
        val messageId = buffer.getInt()
        val chunkSeq = buffer.getShort().toInt() and 0xFFFF
        val totalChunks = buffer.getShort().toInt() and 0xFFFF
        val payloadLen = buffer.getShort().toInt() and 0xFFFF
        val expectedCrc = buffer.getShort().toInt() and 0xFFFF

        require(totalChunks >= 1 && chunkSeq < totalChunks) {
            "Invalid chunk coordinates: seq=$chunkSeq total=$totalChunks"
        }
        require(rawFrame.size == UnveilProtocolV2.FRAME_HEADER_BYTES + payloadLen) {
            "Frame length mismatch: header declares $payloadLen payload bytes, got ${rawFrame.size - UnveilProtocolV2.FRAME_HEADER_BYTES}"
        }

        val actualCrc = Crc16Ccitt.compute(
            headerPrefix = rawFrame,
            prefixLength = UnveilProtocolV2.FRAME_HEADER_BYTES - 2,
            payload = rawFrame,
            payloadOffset = UnveilProtocolV2.FRAME_HEADER_BYTES,
            payloadLength = payloadLen
        )
        if (actualCrc != expectedCrc) {
            throw SecurityException(
                "UNV2 CRC-16 mismatch on msg=$messageId seq=$chunkSeq: expected=0x${expectedCrc.toString(16)}, actual=0x${actualCrc.toString(16)}"
            )
        }

        val payload = rawFrame.copyOfRange(UnveilProtocolV2.FRAME_HEADER_BYTES, rawFrame.size)
        return BinaryFrameV2(
            version = version,
            opcode = opcode,
            flags = flags,
            messageId = messageId,
            chunkSeq = chunkSeq,
            totalChunks = totalChunks,
            payload = payload,
            crc16 = actualCrc
        )
    }
}

class ChunkReassembler {
    private data class Bucket(
        val opcode: Byte,
        val baseFlags: Int,
        val totalChunks: Int,
        val chunks: Array<ByteArray?>,
        var receivedCount: Int = 0
    )

    private val buckets = mutableMapOf<Int, Bucket>()

    @Synchronized
    fun onFrame(frame: BinaryFrameV2): Pair<WindowAckV2, ReassembledMessageV2?> {
        val bucket = buckets.getOrPut(frame.messageId) {
            Bucket(
                opcode = frame.opcode,
                baseFlags = frame.flags and UnveilProtocolV2.FLAG_FINAL_CHUNK.inv(),
                totalChunks = frame.totalChunks,
                chunks = arrayOfNulls(frame.totalChunks)
            )
        }

        require(bucket.totalChunks == frame.totalChunks && bucket.opcode == frame.opcode) {
            "Conflicting metadata for messageId=${frame.messageId}"
        }

        if (bucket.chunks[frame.chunkSeq] == null) {
            bucket.chunks[frame.chunkSeq] = frame.payload
            bucket.receivedCount += 1
        }

        var highestInOrder = -1
        val missing = mutableListOf<Int>()
        for (i in 0 until bucket.totalChunks) {
            if (bucket.chunks[i] != null && missing.isEmpty()) {
                highestInOrder = i
            } else if (bucket.chunks[i] == null) {
                missing.add(i)
            }
        }

        val complete = bucket.receivedCount == bucket.totalChunks
        val ack = WindowAckV2(
            messageId = frame.messageId,
            highestInOrderSeq = highestInOrder,
            receivedCount = bucket.receivedCount,
            totalChunks = bucket.totalChunks,
            missingSeqs = missing.take(16),
            complete = complete
        )

        if (!complete) return ack to null

        val totalBytes = bucket.chunks.sumOf { it?.size ?: 0 }
        val assembled = ByteArray(totalBytes)
        var cursor = 0
        for (chunk in bucket.chunks) {
            val bytes = chunk ?: ByteArray(0)
            System.arraycopy(bytes, 0, assembled, cursor, bytes.size)
            cursor += bytes.size
        }
        buckets.remove(frame.messageId)
        return ack to ReassembledMessageV2(
            opcode = bucket.opcode,
            flags = bucket.baseFlags,
            messageId = frame.messageId,
            payload = assembled
        )
    }

    @Synchronized
    fun clear() {
        buckets.clear()
    }
}
