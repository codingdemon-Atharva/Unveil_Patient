package com.example.unveilpatient.data.local

import com.unveil.core.crypto.UnveilCryptoV2
import com.unveil.core.protocol.Crc16Ccitt

/**
 * Hash-chain builder & verifier for Patient Consent Black-Box audit records.
 */
object ConsentBlackBoxLedger {
    const val GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

    const val EVENT_BRIEF_PUSHED = "BRIEF_PUSHED"
    const val EVENT_WIPE_RECEIPT_VERIFIED = "WIPE_RECEIPT_VERIFIED"
    const val EVENT_BACKUP_EXPORTED = "BACKUP_EXPORTED"
    const val EVENT_DURESS_TRIGGERED = "DURESS_TRIGGERED"

    fun createNextEntry(
        previousEntryHash: String?,
        timestampMillis: Long,
        sessionId: String,
        doctorIdentifier: String,
        maskingLevel: Int,
        recordCount: Int,
        trustMatchCode: String,
        eventType: String
    ): ConsentBlackBoxEntity {
        val prevHash = previousEntryHash?.takeIf { it.length == 64 } ?: GENESIS_HASH
        val docHash = UnveilCryptoV2.sha256Hex("UNVEIL_DOC:$doctorIdentifier").take(32)
        val canonical = canonicalPayload(
            prevChainHash = prevHash,
            timestampMillis = timestampMillis,
            sessionId = sessionId,
            doctorIdHash = docHash,
            maskingLevel = maskingLevel,
            recordCount = recordCount,
            trustMatchCode = trustMatchCode,
            eventType = eventType
        )
        val entryHash = UnveilCryptoV2.sha256Hex(canonical)
        val crc16 = Crc16Ccitt.compute(canonical.toByteArray(Charsets.UTF_8))

        return ConsentBlackBoxEntity(
            timestampMillis = timestampMillis,
            sessionId = sessionId,
            doctorIdHash = docHash,
            maskingLevel = maskingLevel,
            recordCount = recordCount,
            trustMatchCode = trustMatchCode,
            eventType = eventType,
            prevChainHash = prevHash,
            entryHash = entryHash,
            crc16 = crc16
        )
    }

    fun verifyChainIntegrity(ascendingEntries: List<ConsentBlackBoxEntity>): Boolean {
        var expectedPrev = GENESIS_HASH
        for (entry in ascendingEntries) {
            if (entry.prevChainHash != expectedPrev) return false
            val canonical = canonicalPayload(
                prevChainHash = entry.prevChainHash,
                timestampMillis = entry.timestampMillis,
                sessionId = entry.sessionId,
                doctorIdHash = entry.doctorIdHash,
                maskingLevel = entry.maskingLevel,
                recordCount = entry.recordCount,
                trustMatchCode = entry.trustMatchCode,
                eventType = entry.eventType
            )
            val recomputedHash = UnveilCryptoV2.sha256Hex(canonical)
            val recomputedCrc = Crc16Ccitt.compute(canonical.toByteArray(Charsets.UTF_8))
            if (recomputedHash != entry.entryHash || recomputedCrc != entry.crc16) {
                return false
            }
            expectedPrev = entry.entryHash
        }
        return true
    }

    private fun canonicalPayload(
        prevChainHash: String,
        timestampMillis: Long,
        sessionId: String,
        doctorIdHash: String,
        maskingLevel: Int,
        recordCount: Int,
        trustMatchCode: String,
        eventType: String
    ): String = "$prevChainHash|$timestampMillis|$sessionId|$doctorIdHash|$maskingLevel|$recordCount|$trustMatchCode|$eventType"
}

class ConsentBlackBoxRepository(private val dao: ConsentBlackBoxDao) {
    fun observeLedger() = dao.observeAllDescending()

    suspend fun appendEvent(
        sessionId: String,
        doctorIdentifier: String,
        maskingLevel: Int,
        recordCount: Int,
        trustMatchCode: String,
        eventType: String
    ): ConsentBlackBoxEntity {
        val latest = dao.getLatestRecord()
        val next = ConsentBlackBoxLedger.createNextEntry(
            previousEntryHash = latest?.entryHash,
            timestampMillis = System.currentTimeMillis(),
            sessionId = sessionId,
            doctorIdentifier = doctorIdentifier,
            maskingLevel = maskingLevel,
            recordCount = recordCount,
            trustMatchCode = trustMatchCode,
            eventType = eventType
        )
        val id = dao.appendRecord(next)
        return next.copy(id = id)
    }

    suspend fun verifyLedger(): Boolean =
        ConsentBlackBoxLedger.verifyChainIntegrity(dao.getChainAscending())
}
