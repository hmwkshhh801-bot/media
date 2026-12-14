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

    private const val ITERATIONS = 300_000

    /** Hashes made by earlier versions still verify, so nobody is locked out. */
    private const val LEGACY_ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256

    fun newSalt(): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        return salt.joinToString("") { "%02x".format(it) }
    }

    /**
     * The hash carries the iteration count it was made with, so a check derives exactly
     * once: at the current cost for a new hash, at the old cost for an old one. Without
     * this an existing lock paid for both, which is a full extra derivation per unlock.
     */
    fun hash(pin: String, salt: String): String =
        "v$ITERATIONS:" + hashWith(pin, salt, ITERATIONS)

    private fun hashWith(pin: String, salt: String, iterations: Int): String {
        val spec = PBEKeySpec(
            pin.toCharArray(),
            salt.chunked(2).map { it.toInt(16).toByte() }.toByteArray(),
            iterations,
            KEY_LENGTH_BITS,
        )
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hashed = factory.generateSecret(spec).encoded
        return hashed.joinToString("") { "%02x".format(it) }
    }

    /** Constant time comparison, so a wrong PIN cannot be narrowed down by timing. */
    fun matches(pin: String, salt: String, expectedHash: String): Boolean {
        val separator = expectedHash.indexOf(':')
        val iterations = if (expectedHash.startsWith("v") && separator > 0) {
            expectedHash.substring(1, separator).toIntOrNull() ?: LEGACY_ITERATIONS
        } else {
            LEGACY_ITERATIONS
        }
        val stored = if (separator > 0) expectedHash.substring(separator + 1) else expectedHash
        val actual = hashWith(pin, salt, iterations)
        return MessageDigest.isEqual(actual.toByteArray(), stored.toByteArray())
    }
}
