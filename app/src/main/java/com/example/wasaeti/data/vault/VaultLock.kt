package com.example.wasaeti.data.vault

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

    /**
     * The one slow step of an unlock. Its bytes both prove the secret and become the key
     * that opens the vault, so an unlock pays for a single derivation instead of two.
     */
    fun deriveBytes(secret: String, salt: String, iterations: Int = ITERATIONS): ByteArray {
        // PBKDF2 refuses an empty password and throws, which closed the app when a field
        // reached it empty. An empty secret now yields no bytes at all, and every caller
        // treats that as "wrong secret" instead of crashing.
        if (secret.isEmpty()) return ByteArray(0)
        val spec = PBEKeySpec(
            secret.toCharArray(),
            salt.chunked(2).map { it.toInt(16).toByte() }.toByteArray(),
            iterations,
            KEY_LENGTH_BITS,
        )
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    /** The stored form for a lock that uses one derivation, tagged with its cost. */
    fun hashFor(derived: ByteArray, iterations: Int = ITERATIONS): String =
        "v3:" + iterations + ":" + derived.joinToString("") { "%02x".format(it) }

    /** The iteration count carried by a single-derivation hash, or -1 for an older one. */
    fun iterationsOf(stored: String): Int {
        if (!stored.startsWith("v3:")) return -1
        return stored.removePrefix("v3:").substringBefore(':').toIntOrNull() ?: ITERATIONS
    }

    /** Compares the derived bytes with the stored hash in constant time. */
    fun verifyDerived(derived: ByteArray, stored: String): Boolean {
        if (!stored.startsWith("v3:")) return false
        val expected = stored.removePrefix("v3:").substringAfter(':')
        val actual = derived.joinToString("") { "%02x".format(it) }
        return MessageDigest.isEqual(actual.toByteArray(), expected.toByteArray())
    }

    private fun hashWith(pin: String, salt: String, iterations: Int): String {
        // An empty secret can never produce a hash that matches anything.
        if (pin.isEmpty()) return "v0:empty"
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
        // A single-derivation hash must be checked the way it was written. Reading it as
        // an older hash would take "3" for the iteration count and reject a correct PIN.
        if (expectedHash.startsWith("v3:")) {
            val derived = deriveBytes(pin, salt, iterationsOf(expectedHash))
            return verifyDerived(derived, expectedHash)
        }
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
