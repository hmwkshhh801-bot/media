package com.example.wasaeti.data.vault

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The lock hash: the right secret opens, the wrong one does not, old hashes still work. */
class VaultLockTest {

    @Test
    fun `the same secret verifies and a different one does not`() {
        val salt = VaultLock.newSalt()
        val hash = VaultLock.hash("0-4-8-6-2", salt)
        assertTrue(VaultLock.matches("0-4-8-6-2", salt, hash))
        assertFalse(VaultLock.matches("0-4-8-6", salt, hash))
        assertFalse(VaultLock.matches("1234", salt, hash))
    }

    @Test
    fun `two salts give two different hashes for the same secret`() {
        val first = VaultLock.hash("1234", VaultLock.newSalt())
        val second = VaultLock.hash("1234", VaultLock.newSalt())
        assertFalse(first == second)
    }

    @Test
    fun `a hash made by the older, cheaper settings still verifies`() {
        // The previous version used 120000 iterations. Nobody may be locked out.
        val salt = VaultLock.newSalt()
        val legacy = legacyHash("2580", salt, 120_000)
        assertTrue(VaultLock.matches("2580", salt, legacy))
        assertFalse(VaultLock.matches("2581", salt, legacy))
    }

    @Test
    fun `one derivation both proves the secret and can become the vault key`() {
        val salt = VaultLock.newSalt()
        val derived = VaultLock.deriveBytes("1478", salt)
        val stored = VaultLock.hashFor(derived)
        assertTrue(VaultLock.verifyDerived(derived, stored))
        assertEquals(VaultLock.iterationsOf(stored), 300_000)
        val again = VaultLock.deriveBytes("1478", salt)
        assertTrue(VaultLock.verifyDerived(again, stored))
        val wrong = VaultLock.deriveBytes("1479", salt)
        assertFalse(VaultLock.verifyDerived(wrong, stored))
    }

    @Test
    fun `an older hash is not read as a single derivation hash`() {
        val salt = VaultLock.newSalt()
        val legacy = legacyHash("2580", salt, 120_000)
        assertEquals(-1, VaultLock.iterationsOf(legacy))
        assertFalse(VaultLock.verifyDerived(VaultLock.deriveBytes("2580", salt), legacy))
        assertTrue(VaultLock.matches("2580", salt, legacy))
    }

    @Test
    fun `a single derivation hash still verifies through the older check`() {
        // A v3 hash read by the old parser would take "3" as the iteration count.
        val salt = VaultLock.newSalt()
        val derived = VaultLock.deriveBytes("1478", salt)
        val stored = VaultLock.hashFor(derived)
        assertTrue(VaultLock.matches("1478", salt, stored))
        assertFalse(VaultLock.matches("1479", salt, stored))
    }

    private fun legacyHash(secret: String, salt: String, iterations: Int): String {
        val spec = javax.crypto.spec.PBEKeySpec(
            secret.toCharArray(),
            salt.chunked(2).map { it.toInt(16).toByte() }.toByteArray(),
            iterations,
            256,
        )
        val factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded.joinToString("") { "%02x".format(it) }
    }
}
