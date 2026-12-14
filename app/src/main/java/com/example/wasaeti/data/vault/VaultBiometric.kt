package com.example.wasaeti.data.vault

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricManager
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The fingerprint route into the vault. It never replaces the PIN: it keeps a second copy
 * of the same vault key, wrapped by a key that lives in the Android Keystore and refuses to
 * work until the phone has recognised a fingerprint. The PIN, the pattern and the security
 * answer keep working exactly as before, and turning the fingerprint off only deletes this
 * second copy.
 */
object VaultBiometric {

    private const val KEY_NAME = "wasaeti_vault_biometric_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_BITS = 128

    /** True only when the phone has a strong biometric and the person has enrolled one. */
    fun isAvailable(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    /** Wraps the vault key for the fingerprint and returns the blob to store. */
    fun wrap(vaultKey: ByteArray): String? = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val body = cipher.doFinal(vaultKey)
        val blob = cipher.iv + body
        android.util.Base64.encodeToString(blob, android.util.Base64.NO_WRAP)
    }.getOrNull()

    /**
     * Builds the decrypt cipher for a stored blob. The cipher is what BiometricPrompt is
     * handed, so the key is only usable once the fingerprint has been accepted.
     */
    fun unlockCipher(blob: String): Cipher? = runCatching {
        val bytes = android.util.Base64.decode(blob, android.util.Base64.NO_WRAP)
        if (bytes.size <= 12) return null
        val iv = bytes.copyOfRange(0, 12)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, iv))
        cipher
    }.getOrNull()

    /** The part of the blob that is still encrypted, after the iv. */
    fun bodyOf(blob: String): ByteArray? = runCatching {
        val bytes = android.util.Base64.decode(blob, android.util.Base64.NO_WRAP)
        if (bytes.size <= 12) null else bytes.copyOfRange(12, bytes.size)
    }.getOrNull()

    /** Opens the wrapped vault key once the fingerprint has been accepted. */
    fun open(cipher: Cipher, body: ByteArray): ByteArray? = runCatching {
        cipher.doFinal(body)
    }.getOrNull()

    /** Forgets the fingerprint copy. The PIN is untouched. */
    fun forget() {
        runCatching {
            val store = keyStore()
            if (store.containsAlias(KEY_NAME)) store.deleteEntry(KEY_NAME)
        }
    }

    private fun key(): SecretKey {
        val store = keyStore()
        (store.getEntry(KEY_NAME, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val builder = KeyGenParameterSpec.Builder(
            KEY_NAME,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(
                0,
                KeyProperties.AUTH_BIOMETRIC_STRONG,
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setUserAuthenticationValidityDurationSeconds(-1)
        }
        generator.init(builder.build())
        return generator.generateKey()
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
}
