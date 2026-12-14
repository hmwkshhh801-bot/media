package com.reda.media.data.vault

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
