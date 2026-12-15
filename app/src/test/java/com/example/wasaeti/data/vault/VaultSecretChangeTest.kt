package com.example.wasaeti.data.vault

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * His test 8 and 9 from the programme: changing the code or the pattern, and opening the
 * vault again afterwards. A code and a pattern are the same kind of secret here - a string -
 * so the checks below run both through the one verification path.
 */
class VaultSecretChangeTest {

    @Test
    fun `a pattern is verified the same way a code is`() {
        val salt = VaultLock.newSalt()
        val pattern = "0-4-8-6-2"
        val hash = VaultLock.hash(pattern, salt)
        assertTrue(VaultLock.matches(pattern, salt, hash))
        // The same dots in a different order must not open it.
        assertFalse(VaultLock.matches("0-4-6-8-2", salt, hash))
        // A shorter pattern that starts the same way must not open it either.
        assertFalse(VaultLock.matches("0-4-8-6", salt, hash))
    }

    @Test
    fun `changing from a code to a pattern leaves the new secret working and the old one dead`() {
        val salt = VaultLock.newSalt()
        val oldCode = "1478"
        val newPattern = "3-2-7-5-9-1"
        // Changing the lock writes a fresh hash under a fresh salt, as the vault does.
        val newSalt = VaultLock.newSalt()
        val newHash = VaultLock.hash(newPattern, newSalt)
        assertTrue(VaultLock.matches(newPattern, newSalt, newHash))
        assertFalse("the old code must not open the new lock", VaultLock.matches(oldCode, newSalt, newHash))
        assertFalse("the old salt must not verify the new secret", VaultLock.matches(newPattern, salt, newHash))
    }

    @Test
    fun `the same secret always derives the same key, which is what keeps his files readable`() {
        val salt = VaultLock.newSalt()
        val first = VaultLock.deriveBytes("8-1-2-4-0", salt)
        val second = VaultLock.deriveBytes("8-1-2-4-0", salt)
        assertTrue(first.contentEquals(second))
        val other = VaultLock.deriveBytes("8-1-2-4-1", salt)
        assertFalse(first.contentEquals(other))
    }
}
