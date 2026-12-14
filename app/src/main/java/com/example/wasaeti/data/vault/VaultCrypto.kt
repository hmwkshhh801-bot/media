package com.example.wasaeti.data.vault

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * The vault's cryptography.
 *
 * Two keys exist. The vault key is a random AES-256 key that actually encrypts the files.
 * It is never stored in the clear: it is wrapped (encrypted) with a key derived from the
 * user's pattern or number password, and a second copy is wrapped with a key derived from
 * the security answer, so the vault can be recovered without the pattern. Neither derived
 * key is stored either; both are rebuilt from what the user types.
 *
 * Files written before this scheme (version 1) were encrypted with a key held in the
 * Android Keystore, which the app could use without the user. They still open, and the
 * repository re-encrypts each one with the vault key when it is next unlocked.
 *
 * Files are encrypted in 1 MiB chunks, each with its own nonce and its own GCM tag, so a
 * player can seek to the middle of a film and decrypt only the chunk it needs.
 *
 * File layout: magic "MVLT" | version | chunk size | plain size | base nonce | chunks.
 * Every chunk is chunkSize + 16 bytes (the tag), which is what makes offsets computable.
 */
object VaultCrypto {

    private const val KEY_ALIAS = "media_vault_key"
    private const val KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_BITS = 128
    private const val WRAP_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val WRAP_IV_BYTES = 12
    private const val WRAP_TAG_BYTES = 16

    const val CHUNK_SIZE = 1 shl 20
    const val HEADER_SIZE = 4 + 1 + 4 + 8 + 12
    private const val TAG_BYTES = 16

    /** Version 1 files use the Keystore key, version 2 files use the vault key. */
    const val VERSION_KEYSTORE: Byte = 1
    const val VERSION_VAULT: Byte = 2

    private val MAGIC = byteArrayOf('M'.code.toByte(), 'V'.code.toByte(), 'L'.code.toByte(), 'T'.code.toByte())

    /** The unwrapped vault key, in memory only while the vault is unlocked. */
    @Volatile
    private var sessionKey: SecretKey? = null

    fun setVaultKey(key: SecretKey?) {
        sessionKey = key
    }

    fun hasVaultKey(): Boolean = sessionKey != null

    fun currentVaultKey(): SecretKey? = sessionKey

    // ---------------------------------------------------------------- vault key

    /** A fresh random vault key. */
    fun newVaultKey(): SecretKey {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return SecretKeySpec(bytes, "AES")
    }

    /** Derives the key that wraps the vault key from what the user typed. */
    fun deriveWrappingKey(secret: String, saltBase64: String): SecretKey {
        val salt = java.util.Base64.getDecoder().decode(saltBase64)
        // This was the last derivation that handed PBKDF2 whatever it was given. An empty
        // secret made it throw "password empty" and closed the app. The guard is a string
        // that cannot be typed into any field (it carries a NUL), so an empty secret can
        // only ever derive a key that fails to unwrap a real vault: it is refused, never
        // accepted, and PBKDF2 itself is never given an empty password.
        val material = if (secret.isEmpty()) EMPTY_SECRET_GUARD else secret
        val spec = PBEKeySpec(material.toCharArray(), salt, WRAP_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    /** Not typeable: a NUL character, so no user secret can ever equal it. */
    private const val EMPTY_SECRET_GUARD = "\u0000empty"

    /** The key that wraps the vault key, taken straight from the unlock's derivation. */
    fun wrappingKeyFrom(derived: ByteArray): SecretKey =
        SecretKeySpec(derived.copyOf(32), "AES")

    fun newWrappingSalt(): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        return java.util.Base64.getEncoder().encodeToString(salt)
    }

    /** Encrypts the vault key with a wrapping key. The result is safe to store. */
    fun wrap(vaultKey: SecretKey, wrappingKey: SecretKey): String {
        val iv = ByteArray(WRAP_IV_BYTES)
        SecureRandom().nextBytes(iv)
        val cipher = Cipher.getInstance(WRAP_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, wrappingKey, GCMParameterSpec(TAG_BITS, iv))
        val wrapped = cipher.doFinal(vaultKey.encoded)
        return java.util.Base64.getEncoder().encodeToString(iv + wrapped)
    }

    /** Rebuilds the vault key. Returns null when the secret does not match. */
    fun unwrap(blob: String, wrappingKey: SecretKey): SecretKey? = runCatching {
        val bytes = java.util.Base64.getDecoder().decode(blob)
        if (bytes.size <= WRAP_IV_BYTES + WRAP_TAG_BYTES) return null
        val iv = bytes.copyOfRange(0, WRAP_IV_BYTES)
        val body = bytes.copyOfRange(WRAP_IV_BYTES, bytes.size)
        val cipher = Cipher.getInstance(WRAP_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, wrappingKey, GCMParameterSpec(TAG_BITS, iv))
        SecretKeySpec(cipher.doFinal(body), "AES")
    }.getOrNull()

    private const val WRAP_ITERATIONS = 210_000

    // ---------------------------------------------------------------- legacy key

    @Volatile
    private var legacyKeyCache: SecretKey? = null

    /** The old Keystore key. Only used to read version 1 files and to migrate them. */
    fun legacyKey(): SecretKey {
        legacyKeyCache?.let { return it }
        return loadLegacyKey().also { legacyKeyCache = it }
    }

    private fun loadLegacyKey(): SecretKey {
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
                .setRandomizedEncryptionRequired(false)
                .build(),
        )
        return generator.generateKey()
    }

    // ---------------------------------------------------------------- files

    /** Result of writing one encrypted file. */
    data class EncryptedFile(
        val sizeBytes: Long,
        val plainSize: Long,
        val sha256: String,
        val chunks: Int,
        val version: Byte,
    )

    /**
     * Encrypts [input] into [output], streaming and never holding the file in memory.
     * Uses the vault key when the vault is unlocked, and the old Keystore key otherwise
     * so an interrupted session can still finish writing.
     */
    fun encrypt(input: InputStream, output: File, onProgress: (Long) -> Unit = {}): EncryptedFile {
        val vaultKey = sessionKey
        val key = vaultKey ?: legacyKey()
        val version = if (vaultKey != null) VERSION_VAULT else VERSION_KEYSTORE
        val randomPrefix = if (version == VERSION_VAULT) 6 else 4

        val baseNonce = ByteArray(12)
        val prefix = ByteArray(randomPrefix)
        SecureRandom().nextBytes(prefix)
        prefix.copyInto(baseNonce, 0)
        for (index in randomPrefix until 12) baseNonce[index] = 0

        val digest = MessageDigest.getInstance("SHA-256")
        var plainSize = 0L
        var chunks = 0
        val buffer = ByteArray(CHUNK_SIZE)

        FileOutputStream(output).use { out ->
            val header = buildHeader(version, baseNonce, plainSizePlaceholder = 0L)
            out.write(header)
            digest.update(header)

            var read = input.read(buffer)
            while (read > 0) {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(
                    Cipher.ENCRYPT_MODE,
                    key,
                    GCMParameterSpec(TAG_BITS, nonceFor(baseNonce, chunks.toLong(), randomPrefix)),
                )
                cipher.updateAAD(chunkAad(version, baseNonce, chunks.toLong()))
                val encrypted = cipher.doFinal(buffer, 0, read)
                out.write(encrypted)
                digest.update(encrypted)
                plainSize += read
                onProgress(plainSize)
                chunks++
                read = input.read(buffer)
            }
        }

        java.io.RandomAccessFile(output, "rw").use { file ->
            file.seek(0)
            file.write(buildHeader(version, baseNonce, plainSize))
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
            version = version,
        )
    }

    /** Decrypts one chunk of a file that was written by [encrypt]. */
    fun decryptChunk(file: File, chunkIndex: Int): ByteArray =
        decryptChunkUsing(readHeader(file), file, chunkIndex)

    /** Decrypts one chunk with a header the caller already read. */
    fun decryptChunkUsing(header: VaultHeader, file: File, chunkIndex: Int): ByteArray {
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
            keyFor(header.version),
            GCMParameterSpec(TAG_BITS, nonceFor(header.baseNonce, chunkIndex.toLong(), header.randomPrefixBytes)),
        )
        cipher.updateAAD(chunkAad(header.version, header.baseNonce, chunkIndex.toLong()))
        return cipher.doFinal(encrypted)
    }

    /** Decrypts a whole (small) file, refusing anything above [maxBytes]. */
    fun decryptAll(file: File, maxBytes: Long): ByteArray? {
        val header = readHeader(file)
        if (header.plainSize > maxBytes) return null
        val out = java.io.ByteArrayOutputStream(header.plainSize.toInt())
        var index = 0
        while (index < header.chunks) {
            out.write(decryptChunkUsing(header, file, index))
            index++
        }
        return out.toByteArray()
    }

    fun headerOf(file: File): VaultHeader = readHeader(file)

    /** Encrypts a small byte array (the index and the thumbnails) as a one chunk file. */
    fun encryptBytes(bytes: ByteArray, output: File) {
        bytes.inputStream().use { encrypt(it, output) }
    }

    private fun keyFor(version: Byte): SecretKey = when (version) {
        VERSION_VAULT -> sessionKey
            ?: throw IllegalStateException("The vault is locked")

        else -> legacyKey()
    }

    private fun buildHeader(version: Byte, baseNonce: ByteArray, plainSizePlaceholder: Long): ByteArray {
        val header = java.nio.ByteBuffer.allocate(HEADER_SIZE)
        header.put(MAGIC)
        header.put(version)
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
        val version = buffer.get()
        val chunkSize = buffer.int
        val plainSize = buffer.long
        val baseNonce = ByteArray(12).also { buffer.get(it) }
        val chunks = ((plainSize + chunkSize - 1) / chunkSize).toInt()
        val randomPrefixBytes = if (version >= VERSION_VAULT) 6 else 4
        return VaultHeader(chunkSize, plainSize, baseNonce, chunks, version, randomPrefixBytes)
    }

    private fun nonceFor(base: ByteArray, index: Long, randomPrefixBytes: Int): ByteArray {
        val nonce = base.copyOf()
        val counterBytes = 12 - randomPrefixBytes
        for (byte in 0 until counterBytes) {
            nonce[11 - byte] = ((index ushr (8 * byte)) and 0xFF).toByte()
        }
        return nonce
    }

    /**
     * Version 2 files authenticate the header too, so a tampered size or nonce is caught
     * as a failure rather than silently truncating. Version 1 files keep their old AAD so
     * they still open.
     */
    private fun chunkAad(version: Byte, baseNonce: ByteArray, index: Long): ByteArray {
        if (version < VERSION_VAULT) {
            return java.nio.ByteBuffer.allocate(8).putLong(index).array()
        }
        val buffer = java.nio.ByteBuffer.allocate(4 + 1 + 4 + 12 + 8)
        buffer.put(MAGIC)
        buffer.put(version)
        buffer.putInt(CHUNK_SIZE)
        buffer.put(baseNonce)
        buffer.putLong(index)
        return buffer.array()
    }
}

data class VaultHeader(
    val chunkSize: Int,
    val plainSize: Long,
    val baseNonce: ByteArray,
    val chunks: Int,
    val version: Byte = VaultCrypto.VERSION_KEYSTORE,
    val randomPrefixBytes: Int = 4,
)
