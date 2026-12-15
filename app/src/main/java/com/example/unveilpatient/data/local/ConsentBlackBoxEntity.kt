package com.example.unveilpatient.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Immutable consent & push audit record stored in Room (SQLCipher-encrypted).
 * Forms a SHA-256 hash chain + CRC-16-CCITT tamper check so the patient always holds
 * verifiable cryptographic proof of what left their phone and when clinics wiped it.
 */
@Entity(tableName = "consent_black_box")
data class ConsentBlackBoxEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestampMillis: Long,
    val sessionId: String,
    val doctorIdHash: String,
    val maskingLevel: Int,
    val recordCount: Int,
    val trustMatchCode: String,
    val eventType: String,
    val prevChainHash: String,
    val entryHash: String,
    val crc16: Int
)
