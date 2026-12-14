package com.reda.media.data.vault

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The vault's cryptography. One AES-256-GCM key lives in the Android Keystore and never
 * leaves it: the app can ask the Keystore to encrypt and decrypt, but can never read the
 * key itself, and there is no plain text copy anywhere.
 *
 * Files are encrypted in 1 MiB chunks, each with its own nonce and its own GCM tag, so a
 * player can seek to the middle of a film and decrypt only the chunk it needs instead of
 * the whole file.
 *
 * File layout: magic "MVLT" | version | chunk size | plain size | base nonce | chunks.
 * Every chunk is chunkSize + 16 bytes (the tag), which is what makes offsets computable.
 */
object VaultCrypto {

    private const val KEY_ALIAS = "media_vault_key"
    private const val KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_BITS = 128

    const val CHUNK_SIZE = 1 shl 20
    const val HEADER_SIZE = 4 + 1 + 4 + 8 + 12
    private const val TAG_BYTES = 16
    private val MAGIC = byteArrayOf('M'.code.toByte(), 'V'.code.toByte(), 'L'.code.toByte(), 'T'.code.toByte())
    private const val VERSION: Byte = 1

    /** The Keystore key, created on first use and reused afterwards. */
    fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                // The nonce is generated here, per chunk, so the Keystore must accept it.
                .setRandomizedEncryptionRequired(false)
                .build(),
        )
        return generator.generateKey()
    }

    /** Result of writing one encrypted file. */
    data class EncryptedFile(
        val sizeBytes: Long,
        val plainSize: Long,
        val sha256: String,
        val chunks: Int,
    )

    /**
     * Encrypts [input] into [output], streaming and never holding the file in memory.
     * Returns the checksum of the bytes actually written, which the caller re-checks by
     * reading the file back.
     */
    fun encrypt(input: InputStream, output: File): EncryptedFile {
        val key = key()
        // Four random bytes, then eight bytes of zero that nonceFor stamps with the
        // chunk counter, so every chunk of every file gets a different nonce.
        val baseNonce = ByteArray(12)
        java.security.SecureRandom().nextBytes(baseNonce)
        for (index in 4 until 12) baseNonce[index] = 0

        val digest = MessageDigest.getInstance("SHA-256")
        var plainSize = 0L
        var chunks = 0
        val buffer = ByteArray(CHUNK_SIZE)

        FileOutputStream(output).use { out ->
            val header = buildHeader(baseNonce, plainSizePlaceholder = 0L)
            // The plain size is not known yet: reserve the field and rewrite it at the end.
            out.write(header)
            digest.update(header)

            var read = input.read(buffer)
            while (read > 0) {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(
                    Cipher.ENCRYPT_MODE,
                    key,
                    GCMParameterSpec(TAG_BITS, nonceFor(baseNonce, chunks.toLong())),
                )
                cipher.updateAAD(chunkAad(chunks.toLong()))
                val encrypted = cipher.doFinal(buffer, 0, read)
                out.write(encrypted)
                digest.update(encrypted)
                plainSize += read
                chunks++
                read = input.read(buffer)
            }
        }

        // Rewrite the header now that the plain size is known.
        java.io.RandomAccessFile(output, "rw").use { file ->
            file.seek(0)
            val header = buildHeader(baseNonce, plainSize)
            file.write(header)
        }

        val checksum = MessageDigest.getInstance("SHA-256")
        FileInputStream(output).use { stream ->
            val scratch = ByteArray(64 * 1024)
            while (true) {
                val count = stream.read(scratch)
                if (count <= 0) break
                checksum.update(scratch, 0, count)
            }
        }

        return EncryptedFile(
            sizeBytes = output.length(),
            plainSize = plainSize,
            sha256 = checksum.digest().joinToString("") { "%02x".format(it) },
            chunks = chunks,
        )
    }

    /** Decrypts one chunk into memory. Used by both the player and the viewer. */
    fun decryptChunk(file: File, chunkIndex: Int): ByteArray {
        val header = readHeader(file)
        val start = HEADER_SIZE.toLong() + chunkIndex.toLong() * (header.chunkSize + TAG_BYTES)
        val plainRemaining = header.plainSize - chunkIndex.toLong() * header.chunkSize
        if (plainRemaining <= 0) return ByteArray(0)
        val plainLength = minOf(header.chunkSize.toLong(), plainRemaining).toInt()
        val encrypted = ByteArray(plainLength + TAG_BYTES)

        java.io.RandomAccessFile(file, "r").use { random ->
            random.seek(start)
            random.readFully(encrypted)
        }

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            key(),
            GCMParameterSpec(TAG_BITS, nonceFor(header.baseNonce, chunkIndex.toLong())),
        )
        cipher.updateAAD(chunkAad(chunkIndex.toLong()))
        return cipher.doFinal(encrypted)
    }

    /** Decrypts a whole (small) file, refusing anything above [maxBytes]. */
    fun decryptAll(file: File, maxBytes: Long): ByteArray? {
        val header = readHeader(file)
        if (header.plainSize > maxBytes) return null
        val out = java.io.ByteArrayOutputStream(header.plainSize.toInt())
        var index = 0
        while (index < header.chunks) {
            out.write(decryptChunk(file, index))
            index++
        }
        return out.toByteArray()
    }

    fun headerOf(file: File): VaultHeader = readHeader(file)

    /** Encrypts a small byte array (the index and the thumbnails) as a one chunk file. */
    fun encryptBytes(bytes: ByteArray, output: File) {
        bytes.inputStream().use { encrypt(it, output) }
    }

    private fun buildHeader(baseNonce: ByteArray, plainSizePlaceholder: Long): ByteArray {
        val header = java.nio.ByteBuffer.allocate(HEADER_SIZE)
        header.put(MAGIC)
        header.put(VERSION)
        header.putInt(CHUNK_SIZE)
        header.putLong(plainSizePlaceholder)
        header.put(baseNonce)
        return header.array()
    }

    private fun readHeader(file: File): VaultHeader {
        val header = ByteArray(HEADER_SIZE)
        java.io.RandomAccessFile(file, "r").use { random ->
            random.readFully(header)
        }
        val buffer = java.nio.ByteBuffer.wrap(header)
        val magic = ByteArray(4).also { buffer.get(it) }
        require(magic.contentEquals(MAGIC)) { "Not a vault file" }
        buffer.get() // version
        val chunkSize = buffer.int
        val plainSize = buffer.long
        val baseNonce = ByteArray(12).also { buffer.get(it) }
        val chunks = ((plainSize + chunkSize - 1) / chunkSize).toInt()
        return VaultHeader(chunkSize, plainSize, baseNonce, chunks)
    }

    private fun nonceFor(base: ByteArray, index: Long): ByteArray {
        val nonce = base.copyOf()
        for (byte in 0 until 8) {
            nonce[11 - byte] = ((index ushr (8 * byte)) and 0xFF).toByte()
        }
        return nonce
    }

    private fun chunkAad(index: Long): ByteArray = java.nio.ByteBuffer.allocate(8).putLong(index).array()
}

data class VaultHeader(
    val chunkSize: Int,
    val plainSize: Long,
    val baseNonce: ByteArray,
    val chunks: Int,
)
