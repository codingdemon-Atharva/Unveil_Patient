package com.example.unveilpatient.doctor.security

import android.util.Base64
import android.util.Log
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object UnveilCryptoManager {
    private const val TAG = "UnveilCryptoManager"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_LENGTH_BITS = 128
    private const val NONCE_BYTE_SIZE = 32 // 256-bit nonce

    private val secureRandom = SecureRandom()

    /**
     * Generates a fresh 256-bit cryptographically secure random nonce.
     * Never uses timestamps or predictable random generators.
     */
    fun generateSecureNonce(): ByteArray {
        val nonce = ByteArray(NONCE_BYTE_SIZE)
        secureRandom.nextBytes(nonce)
        return nonce
    }

    fun generateNonceHex(): String {
        return generateSecureNonce().joinToString("") { "%02x".format(it) }
    }

    /**
     * Generates an ephemeral ECDH key pair for session key agreement (secp256r1 / prime256v1).
     */
    fun generateEphemeralKeyPair(): KeyPair {
        val keyGen = KeyPairGenerator.getInstance("EC")
        keyGen.initialize(ECGenParameterSpec("secp256r1"), secureRandom)
        return keyGen.generateKeyPair()
    }

    /**
     * Computes shared secret using ECDH and derives a 256-bit AES session key using HKDF-SHA256.
     */
    fun deriveSessionKey(privateKey: PrivateKey, publicKeyBytes: ByteArray, salt: ByteArray, info: ByteArray): SecretKey {
        val keyFactory = KeyFactory.getInstance("EC")
        val pubKeySpec = X509EncodedKeySpec(publicKeyBytes)
        val remotePublicKey = keyFactory.generatePublic(pubKeySpec)

        val keyAgreement = KeyAgreement.getInstance("ECDH")
        keyAgreement.init(privateKey)
        keyAgreement.doPhase(remotePublicKey, true)
        val sharedSecret = keyAgreement.generateSecret()

        // HKDF-SHA256 Extract & Expand
        val mac = javax.crypto.Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(salt, "HmacSHA256"))
        val prk = mac.doFinal(sharedSecret)

        mac.init(SecretKeySpec(prk, "HmacSHA256"))
        mac.update(info)
        val okm = mac.doFinal(byteArrayOf(0x01))

        val aesKeyBytes = okm.copyOf(32) // 256-bit AES key
        return SecretKeySpec(aesKeyBytes, "AES")
    }

    /**
     * Encrypts plaintext using AES-256-GCM. Returns formatted combined bytes.
     */
    fun encrypt(secretKey: SecretKey, plaintext: ByteArray): ByteArray {
        val iv = ByteArray(12)
        secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)
        val combined = ByteArray(4 + iv.size + ciphertext.size)
        System.arraycopy(ByteBuffer.allocate(4).putInt(iv.size).array(), 0, combined, 0, 4)
        System.arraycopy(iv, 0, combined, 4, iv.size)
        System.arraycopy(ciphertext, 0, combined, 4 + iv.size, ciphertext.size)
        return combined
    }

    /**
     * Decrypts ciphertext using AES-256-GCM.
     */
    fun decrypt(secretKey: SecretKey, combined: ByteArray): ByteArray {
        val ivLength = ByteBuffer.wrap(combined, 0, 4).int
        val iv = ByteArray(ivLength)
        System.arraycopy(combined, 4, iv, 0, ivLength)
        val ciphertext = ByteArray(combined.size - 4 - ivLength)
        System.arraycopy(combined, 4 + ivLength, ciphertext, 0, ciphertext.size)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    /**
     * Computes SHA-256 transcript hash for handshake verification.
     */
    fun computeTranscriptHash(vararg messages: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        for (msg in messages) {
            digest.update(msg)
        }
        return digest.digest()
    }
}
