package com.unveil.core.crypto

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Unveil Cryptographic Primitives V2.
 * Shared identically across Unveil_Patient and Unveil_Doctor.
 *
 * Implements:
 * - Ephemeral secp256r1 (P-256) ECDH key generation & agreement
 * - HKDF-SHA256 bound to sessionNonce + both public keys
 * - Symmetric 4-digit Trust Match Code (MITM short authentication string)
 * - Deterministic 96-bit Anti-Replay Nonce + AES-256-GCM AEAD
 * - Bounded GZIP compression / decompression
 */
object UnveilCryptoV2 {
    private const val EC_CURVE = "secp256r1"
    private const val AES_GCM_ALGO = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val COUNTER_BYTES = 8
    private const val MAX_DECOMPRESSED_BYTES = 2 * 1024 * 1024

    val DIRECTION_PATIENT_TO_DOCTOR: ByteArray = "PTOD".toByteArray(Charsets.US_ASCII)
    val DIRECTION_DOCTOR_TO_PATIENT: ByteArray = "DTOP".toByteArray(Charsets.US_ASCII)

    private val secureRandom = SecureRandom()

    fun generateSessionNonceHex(numBytes: Int = 16): String {
        val bytes = ByteArray(numBytes)
        secureRandom.nextBytes(bytes)
        return bytes.toLowerHex()
    }

    fun generateEphemeralKeyPair(): KeyPair {
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec(EC_CURVE), secureRandom)
        return kpg.generateKeyPair()
    }

    private const val BASE64_URL_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    fun encodePublicKeyBase64(publicKey: PublicKey): String =
        encodeBase64Url(publicKey.encoded)

    fun decodePublicKeyBase64(encoded: String): PublicKey {
        val bytes = decodeBase64Url(encoded)
        return KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(bytes))
    }

    internal fun encodeBase64Url(data: ByteArray): String {
        val sb = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val remaining = data.size - i
            val b0 = data[i].toInt() and 0xFF
            val b1 = if (remaining > 1) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (remaining > 2) data[i + 2].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2
            sb.append(BASE64_URL_ALPHABET[(triple ushr 18) and 0x3F])
            sb.append(BASE64_URL_ALPHABET[(triple ushr 12) and 0x3F])
            sb.append(if (remaining > 1) BASE64_URL_ALPHABET[(triple ushr 6) and 0x3F] else '=')
            sb.append(if (remaining > 2) BASE64_URL_ALPHABET[triple and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }

    internal fun decodeBase64Url(encoded: String): ByteArray {
        val cleaned = encoded.filterNot { it == '\r' || it == '\n' || it == ' ' || it == '=' }
        require(cleaned.length % 4 != 1) { "Invalid Base64URL string length" }
        val out = ByteArrayOutputStream((cleaned.length * 3) / 4)
        var buffer = 0
        var bitsCollected = 0
        for (ch in cleaned) {
            val idx = when (ch) {
                in 'A'..'Z' -> ch - 'A'
                in 'a'..'z' -> (ch - 'a') + 26
                in '0'..'9' -> (ch - '0') + 52
                '-', '+' -> 62
                '_', '/' -> 63
                else -> throw IllegalArgumentException("Unexpected Base64 character: $ch")
            }
            buffer = (buffer shl 6) or idx
            bitsCollected += 6
            if (bitsCollected >= 8) {
                bitsCollected -= 8
                out.write((buffer ushr bitsCollected) and 0xFF)
            }
        }
        return out.toByteArray()
    }

    data class DerivedSessionMaterial(
        val aesKeyBytes: ByteArray,
        val trustMatchCode: String
    ) {
        fun asSecretKey(): SecretKey = SecretKeySpec(aesKeyBytes, "AES")

        fun zeroize() {
            aesKeyBytes.fill(0)
        }

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is DerivedSessionMaterial) return false
            return trustMatchCode == other.trustMatchCode && aesKeyBytes.contentEquals(other.aesKeyBytes)
        }

        override fun hashCode(): Int {
            return 31 * aesKeyBytes.contentHashCode() + trustMatchCode.hashCode()
        }
    }

    /**
     * Derives identical AES-256 session key + 4-digit Trust Match Code on both devices.
     * Binding both public keys + sessionNonce into HKDF salt ensures any MITM key substitution
     * mutates both the session key and the visual 4-digit Trust Match Code.
     */
    fun deriveSessionMaterial(
        localPrivateKey: PrivateKey,
        peerPublicKey: PublicKey,
        doctorPublicKeyBytes: ByteArray,
        patientPublicKeyBytes: ByteArray,
        sessionNonceHex: String
    ): DerivedSessionMaterial {
        val agreement = KeyAgreement.getInstance("ECDH")
        agreement.init(localPrivateKey)
        agreement.doPhase(peerPublicKey, true)
        val sharedSecret = agreement.generateSecret()

        val saltDigest = MessageDigest.getInstance("SHA-256").apply {
            update(sessionNonceHex.toByteArray(Charsets.UTF_8))
            update(doctorPublicKeyBytes)
            update(patientPublicKeyBytes)
        }.digest()

        return try {
            val aesKey = hkdfSha256(
                ikm = sharedSecret,
                salt = saltDigest,
                info = "UNVEIL-V2-AES256GCM-KEY".toByteArray(Charsets.US_ASCII),
                outputLength = 32
            )
            val sasBytes = hkdfSha256(
                ikm = sharedSecret,
                salt = saltDigest,
                info = "UNVEIL-V2-TRUST-SAS".toByteArray(Charsets.US_ASCII),
                outputLength = 4
            )
            val rawInt = ByteBuffer.wrap(sasBytes).order(ByteOrder.BIG_ENDIAN).int and 0x7FFFFFFF
            val code = String.format("%04d", rawInt % 10_000)
            DerivedSessionMaterial(aesKeyBytes = aesKey, trustMatchCode = code)
        } finally {
            sharedSecret.fill(0)
        }
    }

    /**
     * HKDF-SHA256 (RFC 5869) extract + expand.
     */
    fun hkdfSha256(
        ikm: ByteArray,
        salt: ByteArray,
        info: ByteArray,
        outputLength: Int
    ): ByteArray {
        require(outputLength in 1..255 * 32) { "Invalid HKDF length: $outputLength" }
        val prk = hmacSha256(key = if (salt.isNotEmpty()) salt else ByteArray(32), data = ikm)
        return try {
            val okm = ByteArray(outputLength)
            var t = ByteArray(0)
            var offset = 0
            var counter = 1
            while (offset < outputLength) {
                val input = ByteArray(t.size + info.size + 1)
                System.arraycopy(t, 0, input, 0, t.size)
                System.arraycopy(info, 0, input, t.size, info.size)
                input[input.size - 1] = counter.toByte()
                t = hmacSha256(key = prk, data = input)
                val toCopy = minOf(t.size, outputLength - offset)
                System.arraycopy(t, 0, okm, offset, toCopy)
                offset += toCopy
                counter++
            }
            okm
        } finally {
            prk.fill(0)
        }
    }

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    /**
     * Wire envelope format:
     * [8B Big-Endian Counter][AES-256-GCM Ciphertext + 16B Auth Tag]
     * 96-bit GCM IV = [4B directionPrefix ("PTOD" or "DTOP")] + [8B Counter]
     */
    fun encryptEnvelope(
        aesKey: SecretKey,
        directionPrefix: ByteArray,
        counter: Long,
        sessionId: String,
        opcode: Byte,
        plaintext: ByteArray
    ): ByteArray {
        require(directionPrefix.size == 4) { "Direction prefix must be 4 bytes" }
        require(counter >= 0L) { "Counter must be non-negative" }

        val iv = buildIv96(directionPrefix, counter)
        val aad = "UNVEIL-V2:$sessionId:${opcode.toInt() and 0xFF}:$counter".toByteArray(Charsets.UTF_8)

        val cipher = Cipher.getInstance(AES_GCM_ALGO)
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad)
        val cipherBytes = cipher.doFinal(plaintext)

        val envelope = ByteArray(COUNTER_BYTES + cipherBytes.size)
        ByteBuffer.wrap(envelope).order(ByteOrder.BIG_ENDIAN).putLong(counter)
        System.arraycopy(cipherBytes, 0, envelope, COUNTER_BYTES, cipherBytes.size)
        return envelope
    }

    fun decryptEnvelope(
        aesKey: SecretKey,
        directionPrefix: ByteArray,
        lastAcceptedCounter: Long,
        sessionId: String,
        opcode: Byte,
        envelope: ByteArray
    ): Pair<Long, ByteArray> {
        require(directionPrefix.size == 4) { "Direction prefix must be 4 bytes" }
        require(envelope.size > COUNTER_BYTES + 16) { "Encrypted envelope truncated" }

        val counter = ByteBuffer.wrap(envelope, 0, COUNTER_BYTES).order(ByteOrder.BIG_ENDIAN).long
        if (counter <= lastAcceptedCounter) {
            throw SecurityException("Replay detected: counter=$counter <= lastAccepted=$lastAcceptedCounter")
        }

        val iv = buildIv96(directionPrefix, counter)
        val aad = "UNVEIL-V2:$sessionId:${opcode.toInt() and 0xFF}:$counter".toByteArray(Charsets.UTF_8)

        val cipher = Cipher.getInstance(AES_GCM_ALGO)
        cipher.init(Cipher.DECRYPT_MODE, aesKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad)
        val plaintext = cipher.doFinal(envelope, COUNTER_BYTES, envelope.size - COUNTER_BYTES)
        return counter to plaintext
    }

    private fun buildIv96(directionPrefix: ByteArray, counter: Long): ByteArray {
        val iv = ByteArray(12)
        System.arraycopy(directionPrefix, 0, iv, 0, 4)
        ByteBuffer.wrap(iv, 4, 8).order(ByteOrder.BIG_ENDIAN).putLong(counter)
        return iv
    }

    fun gzipCompress(raw: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(raw) }
        return out.toByteArray()
    }

    fun gzipDecompress(compressed: ByteArray, maxBytes: Int = MAX_DECOMPRESSED_BYTES): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPInputStream(ByteArrayInputStream(compressed)).use { gzip ->
            val buf = ByteArray(4096)
            var total = 0
            while (true) {
                val read = gzip.read(buf)
                if (read < 0) break
                total += read
                if (total > maxBytes) {
                    throw SecurityException("Compressed briefing exceeded $maxBytes byte safety cap")
                }
                out.write(buf, 0, read)
            }
        }
        return out.toByteArray()
    }

    fun sha256Hex(input: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(input).toLowerHex()

    fun sha256Hex(input: String): String =
        sha256Hex(input.toByteArray(Charsets.UTF_8))

    fun ByteArray.toLowerHex(): String = joinToString("") { "%02x".format(it) }
}
