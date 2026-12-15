package com.example.unveilpatient.data.security

import android.content.Context
import com.example.unveilpatient.data.local.ConsentBlackBoxEntity
import com.example.unveilpatient.data.local.HealthIssueEntity
import com.example.unveilpatient.data.local.HealthRecordEntity
import com.example.unveilpatient.data.local.JournalEntryEntity
import com.example.unveilpatient.data.local.PatientEntity
import com.example.unveilpatient.data.local.UnveilDatabase
import com.unveil.core.crypto.UnveilCryptoV2
import kotlinx.coroutines.flow.firstOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Single-file password-encrypted offline backup archive (.unveilvault).
 * Format:
 * [10B MAGIC "UNVBACKUP2"][16B SALT][12B GCM IV][AES-256-GCM(GZIP(UTF8_JSON)) + 16B TAG]
 */
object VaultBackupManager {
    private val MAGIC = "UNVBACKUP2".toByteArray(Charsets.US_ASCII)
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val PBKDF2_ITERATIONS = 200_000

    suspend fun exportEncryptedArchiveToAppStorage(
        context: Context,
        passphrase: String
    ): File {
        require(passphrase.length >= 8) { "Backup passphrase must be at least 8 characters." }
        val db = UnveilDatabase.getInstance(context)
        val patient = db.patientDao().getPatient()
        val journals = db.journalEntryDao().getAllEntries().firstOrNull() ?: emptyList()
        val records = db.healthRecordDao().getAllRecords().firstOrNull() ?: emptyList()
        val issues = db.healthIssueDao().getAllIssues().firstOrNull() ?: emptyList()
        val ledger = db.consentBlackBoxDao().getChainAscending()

        val json = serializeVaultSnapshot(patient, journals, records, issues, ledger)
        val bytes = encryptArchive(json.toByteArray(Charsets.UTF_8), passphrase)

        val backupDir = File(context.filesDir, "backups").apply { mkdirs() }
        val outFile = File(backupDir, "unveil_backup_${System.currentTimeMillis()}.unveilvault")
        outFile.writeBytes(bytes)
        return outFile
    }

    fun encryptArchive(plaintextJson: ByteArray, passphrase: String): ByteArray {
        require(passphrase.length >= 8) { "Passphrase must be at least 8 characters." }
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
        val keyBytes = deriveBackupKey(passphrase, salt)

        return try {
            val compressed = UnveilCryptoV2.gzipCompress(plaintextJson)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
            cipher.updateAAD(MAGIC)
            val cipherText = cipher.doFinal(compressed)

            ByteBuffer.allocate(MAGIC.size + SALT_BYTES + IV_BYTES + cipherText.size)
                .order(ByteOrder.BIG_ENDIAN)
                .put(MAGIC)
                .put(salt)
                .put(iv)
                .put(cipherText)
                .array()
        } finally {
            keyBytes.fill(0)
        }
    }

    fun decryptArchive(archiveBytes: ByteArray, passphrase: String): ByteArray {
        val minSize = MAGIC.size + SALT_BYTES + IV_BYTES + 17
        require(archiveBytes.size >= minSize) { "Backup archive truncated or invalid." }

        val buffer = ByteBuffer.wrap(archiveBytes)
        val magic = ByteArray(MAGIC.size).also { buffer.get(it) }
        require(magic.contentEquals(MAGIC)) { "Unsupported backup file format." }

        val salt = ByteArray(SALT_BYTES).also { buffer.get(it) }
        val iv = ByteArray(IV_BYTES).also { buffer.get(it) }
        val cipherText = ByteArray(buffer.remaining()).also { buffer.get(it) }

        val keyBytes = deriveBackupKey(passphrase, salt)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
            cipher.updateAAD(MAGIC)
            val compressed = cipher.doFinal(cipherText)
            UnveilCryptoV2.gzipDecompress(compressed)
        } finally {
            keyBytes.fill(0)
        }
    }

    private fun deriveBackupKey(passphrase: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun serializeVaultSnapshot(
        patient: PatientEntity?,
        journals: List<JournalEntryEntity>,
        records: List<HealthRecordEntity>,
        issues: List<HealthIssueEntity>,
        ledger: List<ConsentBlackBoxEntity>
    ): String {
        val root = JSONObject()
        root.put("formatVersion", 2)
        root.put("exportedAtMillis", System.currentTimeMillis())

        if (patient != null) {
            root.put(
                "patient",
                JSONObject().apply {
                    put("name", patient.name)
                    put("age", patient.age)
                    put("gender", patient.gender)
                    put("occupation", patient.occupation)
                    put("location", patient.location)
                    put("maritalStatus", patient.maritalStatus)
                    put("registrationType", patient.registrationType)
                    put("mainConcern", patient.mainConcern)
                    put("questionnaireJson", patient.questionnaireJson)
                }
            )
        }

        root.put(
            "journals",
            JSONArray().apply {
                journals.forEach { j ->
                    put(
                        JSONObject().apply {
                            put("id", j.id)
                            put("title", j.title)
                            put("description", j.description)
                            put("category", j.category)
                            put("mood", j.mood)
                            put("intensity", j.intensity)
                            put("entryDate", j.entryDate)
                            put("includeInAiAnalysis", j.includeInAiAnalysis)
                        }
                    )
                }
            }
        )

        root.put(
            "healthRecords",
            JSONArray().apply {
                records.forEach { r ->
                    put(
                        JSONObject().apply {
                            put("id", r.id)
                            put("title", r.title)
                            put("category", r.category)
                            put("recordDate", r.recordDate)
                            put("notes", r.notes)
                            put("includeInAiAnalysis", r.includeInAiAnalysis)
                        }
                    )
                }
            }
        )

        root.put(
            "healthIssues",
            JSONArray().apply {
                issues.forEach { issue ->
                    put(
                        JSONObject().apply {
                            put("id", issue.id)
                            put("title", issue.title)
                            put("description", issue.description)
                            put("bodySystem", issue.bodySystem)
                            put("intensity", issue.intensity)
                            put("status", issue.status)
                        }
                    )
                }
            }
        )

        root.put(
            "consentBlackBoxCount",
            ledger.size
        )
        return root.toString(2)
    }
}
