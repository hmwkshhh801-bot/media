package com.example.wasaeti.data.vault

import java.io.File
import javax.crypto.SecretKey
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The parts of the vault cryptography that decide whether a file can be read again:
 * the vault key round trip, the chunked file format, and the seek offset.
 */
class VaultCryptoTest {

    private fun withVaultKey(block: (SecretKey) -> Unit) {
        val key = VaultCrypto.newVaultKey()
        VaultCrypto.setVaultKey(key)
        try {
            block(key)
        } finally {
            VaultCrypto.setVaultKey(null)
        }
    }

    @Test
    fun `the vault key survives wrapping and unwrapping`() = withVaultKey { key ->
        val salt = VaultCrypto.newWrappingSalt()
        val wrapping = VaultCrypto.deriveWrappingKey("0-4-8-6-2", salt)
        val blob = VaultCrypto.wrap(key, wrapping)
        val restored = VaultCrypto.unwrap(blob, VaultCrypto.deriveWrappingKey("0-4-8-6-2", salt))
        assertNotNull(restored)
        assertArrayEquals(key.encoded, restored!!.encoded)
    }

    @Test
    fun `a wrong secret cannot unwrap the vault key`() = withVaultKey { key ->
        val salt = VaultCrypto.newWrappingSalt()
        val blob = VaultCrypto.wrap(key, VaultCrypto.deriveWrappingKey("1234", salt))
        val wrong = VaultCrypto.unwrap(blob, VaultCrypto.deriveWrappingKey("4321", salt))
        assertNull(wrong)
    }

    @Test
    fun `a file encrypted with the vault key decrypts back to the same bytes`() = withVaultKey { _ ->
        val plain = ByteArray(2 * VaultCrypto.CHUNK_SIZE + 12_345) { (it % 251).toByte() }
        val file = File.createTempFile("vault-test", ".vlt")
        try {
            val written = plain.inputStream().use { VaultCrypto.encrypt(it, file) }
            assertEquals(VaultCrypto.VERSION_VAULT, written.version)
            assertEquals(plain.size.toLong(), written.plainSize)
            assertEquals(3, written.chunks)
            val read = VaultCrypto.decryptAll(file, 64L * 1024 * 1024)
            assertNotNull(read)
            assertArrayEquals(plain, read)
        } finally {
            file.delete()
        }
    }

    @Test
    fun `a chunk decrypts to the same bytes at its own offset`() = withVaultKey { _ ->
        val plain = ByteArray(VaultCrypto.CHUNK_SIZE + 4_096) { (it % 97).toByte() }
        val file = File.createTempFile("vault-test", ".vlt")
        try {
            plain.inputStream().use { VaultCrypto.encrypt(it, file) }
            val second = VaultCrypto.decryptChunk(file, 1)
            val expected = plain.copyOfRange(VaultCrypto.CHUNK_SIZE, plain.size)
            assertArrayEquals(expected, second)
        } finally {
            file.delete()
        }
    }

    @Test
    fun `the header records the key version so old files still open`() = withVaultKey { _ ->
        val file = File.createTempFile("vault-test", ".vlt")
        try {
            "hello".toByteArray().inputStream().use { VaultCrypto.encrypt(it, file) }
            assertEquals(VaultCrypto.VERSION_VAULT, VaultCrypto.headerOf(file).version)
            assertTrue(VaultCrypto.hasVaultKey())
        } finally {
            file.delete()
        }
    }

    /**
     * Encryption at rest, for any file the vault holds - a video included, because the
     * cipher does not care what the bytes mean. The plaintext must not appear anywhere in
     * the file that is actually written to the phone.
     */
    @Test
    fun `the encrypted file on disk holds no plaintext`() = withVaultKey { _ ->
        val plain = ByteArray(300_000) { ((it * 31) % 251).toByte() }
        val file = File.createTempFile("vault-test", ".vlt")
        try {
            plain.inputStream().use { stream -> VaultCrypto.encrypt(stream, file) }
            val onDisk = file.readBytes()
            val needle = plain.copyOfRange(50_000, 50_064)
            assertFalse(
                "the plaintext must not be readable in the encrypted file",
                contains(onDisk, needle),
            )
        } finally {
            file.delete()
        }
    }

    private fun contains(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty() || haystack.size < needle.size) return false
        for (start in 0..haystack.size - needle.size) {
            var matched = true
            for (offset in needle.indices) {
                if (haystack[start + offset] != needle[offset]) {
                    matched = false
                    break
                }
            }
            if (matched) return true
        }
        return false
    }
}
