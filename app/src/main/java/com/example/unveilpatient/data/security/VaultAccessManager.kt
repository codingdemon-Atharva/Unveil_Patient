package com.example.unveilpatient.data.security

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Manages Primary Vault PIN vs Duress / Decoy Vault PIN using salted PBKDF2-HMAC-SHA256
 * (120,000 iterations) and constant-time digest comparison.
 *
 * When the Duress PIN is entered under coercion, the app presents a clean, plausible
 * non-trauma decoy view without modifying or revealing any underlying encrypted entries.
 */
object VaultAccessManager {
    private const val PREFS = "unveil_vault_access_prefs"
    private const val KEY_PRIMARY_HASH = "primary_pin_hash"
    private const val KEY_PRIMARY_SALT = "primary_pin_salt"
    private const val KEY_DURESS_HASH = "duress_pin_hash"
    private const val KEY_DURESS_SALT = "duress_pin_salt"
    private const val ITERATIONS = 120_000
    private const val KEY_LEN_BITS = 256

    enum class UnlockResult {
        NO_PIN_CONFIGURED,
        PRIMARY_UNLOCK,
        DURESS_DECOY_UNLOCK,
        INVALID_PIN
    }

    fun isPinConfigured(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.contains(KEY_PRIMARY_HASH)
    }

    fun isDuressPinConfigured(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.contains(KEY_DURESS_HASH)
    }

    fun configurePins(context: Context, primaryPin: String, duressPin: String?) {
        require(primaryPin.length >= 4) { "Primary PIN must be at least 4 characters." }
        if (!duressPin.isNullOrBlank()) {
            require(duressPin != primaryPin) { "Duress PIN must differ from Primary PIN." }
            require(duressPin.length >= 4) { "Duress PIN must be at least 4 characters." }
        }

        val pSalt = randomSalt()
        val pHash = deriveHash(primaryPin, pSalt)
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PRIMARY_SALT, Base64.encodeToString(pSalt, Base64.NO_WRAP))
            .putString(KEY_PRIMARY_HASH, Base64.encodeToString(pHash, Base64.NO_WRAP))

        if (!duressPin.isNullOrBlank()) {
            val dSalt = randomSalt()
            val dHash = deriveHash(duressPin, dSalt)
            editor.putString(KEY_DURESS_SALT, Base64.encodeToString(dSalt, Base64.NO_WRAP))
                .putString(KEY_DURESS_HASH, Base64.encodeToString(dHash, Base64.NO_WRAP))
        } else {
            editor.remove(KEY_DURESS_SALT).remove(KEY_DURESS_HASH)
        }
        editor.apply()
    }

    fun verifyPin(context: Context, inputPin: String): UnlockResult {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val pHashB64 = prefs.getString(KEY_PRIMARY_HASH, null)
            ?: return UnlockResult.NO_PIN_CONFIGURED
        val pSaltB64 = prefs.getString(KEY_PRIMARY_SALT, null)
            ?: return UnlockResult.NO_PIN_CONFIGURED

        val candidatePrimary = deriveHash(inputPin, Base64.decode(pSaltB64, Base64.NO_WRAP))
        if (MessageDigest.isEqual(candidatePrimary, Base64.decode(pHashB64, Base64.NO_WRAP))) {
            return UnlockResult.PRIMARY_UNLOCK
        }

        val dHashB64 = prefs.getString(KEY_DURESS_HASH, null)
        val dSaltB64 = prefs.getString(KEY_DURESS_SALT, null)
        if (dHashB64 != null && dSaltB64 != null) {
            val candidateDuress = deriveHash(inputPin, Base64.decode(dSaltB64, Base64.NO_WRAP))
            if (MessageDigest.isEqual(candidateDuress, Base64.decode(dHashB64, Base64.NO_WRAP))) {
                return UnlockResult.DURESS_DECOY_UNLOCK
            }
        }
        return UnlockResult.INVALID_PIN
    }

    private fun randomSalt(): ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }

    internal fun deriveHash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LEN_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
