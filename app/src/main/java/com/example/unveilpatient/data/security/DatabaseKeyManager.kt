package com.example.unveilpatient.data.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Protects the random SQLCipher 256-bit passphrase with a non-exportable Android Keystore key.
 * Requests StrongBox HSM backing on Android 9+ flagships (e.g., iQOO 15/16) and gracefully
 * falls back to standard TEE hardware Keystore if StrongBox is unavailable.
 */
object DatabaseKeyManager {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "unveil_database_wrapping_key"
    private const val PREFS = "unveil_secure_database_settings"
    private const val PREF_IV = "database_key_iv"
    private const val PREF_CIPHERTEXT = "database_key_ciphertext"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    @Synchronized
    fun getOrCreatePassphrase(context: Context): ByteArray {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val encodedIv = prefs.getString(PREF_IV, null)
        val encodedCiphertext = prefs.getString(PREF_CIPHERTEXT, null)

        if (encodedIv != null && encodedCiphertext != null) {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateWrappingKey(),
                GCMParameterSpec(128, Base64.decode(encodedIv, Base64.NO_WRAP))
            )
            return cipher.doFinal(Base64.decode(encodedCiphertext, Base64.NO_WRAP))
        }

        val passphrase = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateWrappingKey())
        val encrypted = cipher.doFinal(passphrase)

        val saved = prefs.edit()
            .putString(PREF_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(PREF_CIPHERTEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .commit()

        check(saved) { "Could not persist the encrypted database key." }
        return passphrase
    }

    private fun getOrCreateWrappingKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                return generateKey(useStrongBox = true)
            } catch (_: Exception) {
                // Device lacks StrongBox HSM; fall back to standard TEE AndroidKeyStore
            }
        }
        return generateKey(useStrongBox = false)
    }

    private fun generateKey(useStrongBox: Boolean): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        val builder = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)

        if (useStrongBox && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            builder.setIsStrongBoxBacked(true)
        }

        generator.init(builder.build())
        return generator.generateKey()
    }
}
