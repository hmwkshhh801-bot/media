package com.reda.media.data.vault

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * The vault PIN. Only a salted PBKDF2 hash is stored: the PIN itself is never written
 * anywhere, there is no recovery path, and losing it means the vault cannot be opened.
 */
object VaultLock {

    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256

    fun newSalt(): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        return salt.joinToString("") { "%02x".format(it) }
    }

    fun hash(pin: String, salt: String): String {
        val spec = PBEKeySpec(
            pin.toCharArray(),
            salt.chunked(2).map { it.toInt(16).toByte() }.toByteArray(),
            ITERATIONS,
            KEY_LENGTH_BITS,
        )
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hashed = factory.generateSecret(spec).encoded
        return hashed.joinToString("") { "%02x".format(it) }
    }

    /** Constant time comparison, so a wrong PIN cannot be narrowed down by timing. */
    fun matches(pin: String, salt: String, expectedHash: String): Boolean {
        val actual = hash(pin, salt)
        return MessageDigest.isEqual(actual.toByteArray(), expectedHash.toByteArray())
    }
}
