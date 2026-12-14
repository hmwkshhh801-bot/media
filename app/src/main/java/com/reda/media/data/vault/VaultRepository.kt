package com.reda.media.data.vault

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Size
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * The vault itself. Files are encrypted into the app's private storage, the index is
 * encrypted too, and the original is only ever handed to Android for deletion after the
 * encrypted copy has been read back and its checksum matched.
 */
@Singleton
class VaultRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dataStore: DataStore<Preferences>,
) {

    private val vaultDir: File = File(context.filesDir, "vault").apply { mkdirs() }
    private val indexFile: File = File(vaultDir, "index.vlt")
    private val mutex = Mutex()

    private val preferences = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    private val itemsState = MutableStateFlow<List<VaultItem>>(emptyList())
    val items: StateFlow<List<VaultItem>> = itemsState.asStateFlow()

    val pinSalt: Flow<String?> = preferences.map { it[VaultKeys.PIN_SALT] }
    val pinHash: Flow<String?> = preferences.map { it[VaultKeys.PIN_HASH] }
    val lockMode: Flow<String?> = preferences.map { it[VaultKeys.LOCK_MODE] }
    val securityQuestion: Flow<String?> = preferences.map { it[VaultKeys.QUESTION] }

    fun fileFor(id: String): File = File(vaultDir, "$id.vlt")

    fun thumbFor(id: String): File = File(vaultDir, "t_$id.vlt")

    suspend fun load() = withContext(Dispatchers.IO) {
        mutex.withLock { itemsState.value = readIndex() }
    }

    suspend fun setPin(secret: String, mode: String) {
        val salt = VaultLock.newSalt()
        val hash = VaultLock.hash(secret, salt)
        dataStore.edit { preferences ->
            preferences[VaultKeys.PIN_SALT] = salt
            preferences[VaultKeys.PIN_HASH] = hash
            preferences[VaultKeys.LOCK_MODE] = mode
        }
    }

    /** Stores the question and a salted hash of the normalised answer. */
    suspend fun setSecurityQuestion(questionId: String, answer: String) {
        val salt = VaultLock.newSalt()
        val hash = VaultLock.hash(VaultRecovery.normalize(answer), salt)
        dataStore.edit { preferences ->
            preferences[VaultKeys.QUESTION] = questionId
            preferences[VaultKeys.ANSWER_SALT] = salt
            preferences[VaultKeys.ANSWER_HASH] = hash
            preferences[VaultKeys.RECOVERY_FAILS] = 0
            preferences[VaultKeys.RECOVERY_BLOCK] = 0L
        }
    }

    suspend fun hasSecurityQuestion(): Boolean = securityQuestion.first() != null

    suspend fun checkAnswer(answer: String): Boolean {
        val salt = preferences.first()[VaultKeys.ANSWER_SALT] ?: return false
        val hash = preferences.first()[VaultKeys.ANSWER_HASH] ?: return false
        val normalised = VaultRecovery.normalize(answer)
        if (normalised.isEmpty()) return false
        return withContext(Dispatchers.Default) {
            VaultLock.matches(normalised, salt, hash)
        }
    }

    suspend fun recoveryStatus(): RecoveryStatus {
        val stored = preferences.first()
        return RecoveryStatus(
            failures = stored[VaultKeys.RECOVERY_FAILS] ?: 0,
            blockUntilMs = stored[VaultKeys.RECOVERY_BLOCK] ?: 0L,
        )
    }

    suspend fun recordRecoveryFailure(): RecoveryStatus {
        val stored = preferences.first()
        val failures = (stored[VaultKeys.RECOVERY_FAILS] ?: 0) + 1
        val blockUntil = System.currentTimeMillis() + VaultRecovery.cooldownMsFor(failures)
        dataStore.edit { preferences ->
            preferences[VaultKeys.RECOVERY_FAILS] = failures
            preferences[VaultKeys.RECOVERY_BLOCK] = blockUntil
        }
        return RecoveryStatus(failures = failures, blockUntilMs = blockUntil)
    }

    suspend fun clearRecoveryFailures() {
        dataStore.edit { preferences ->
            preferences[VaultKeys.RECOVERY_FAILS] = 0
            preferences[VaultKeys.RECOVERY_BLOCK] = 0L
        }
    }

    suspend fun checkPin(pin: String): Boolean {
        val salt = pinSalt.first() ?: return false
        val hash = pinHash.first() ?: return false
        return withContext(Dispatchers.Default) { VaultLock.matches(pin, salt, hash) }
    }

    /**
     * Copies every picked file into the vault. Each one moves through its states in
     * order, and the original is left alone until the copy is verified.
     */
    suspend fun import(uris: List<Uri>): List<VaultItem> = withContext(Dispatchers.IO) {
        val awaitingConsent = mutableListOf<VaultItem>()
        for (uri in uris) {
            val item = importOne(uri)
            if (item != null && item.state == VaultState.WAITING_CONSENT) awaitingConsent.add(item)
        }
        awaitingConsent
    }

    private suspend fun importOne(uri: Uri): VaultItem? {
        val metadata = readMetadata(uri) ?: return null
        val id = UUID.randomUUID().toString()
        val kind = kindOf(metadata.mimeType)
        val temp = File(vaultDir, "$id.tmp")
        val target = fileFor(id)

        var item = VaultItem(
            id = id,
            displayName = metadata.name,
            mimeType = metadata.mimeType,
            kind = kind,
            plainSizeBytes = metadata.size,
            addedAtMs = System.currentTimeMillis(),
            sha256 = "",
            state = VaultState.PENDING,
            originalUri = uri.toString(),
        )
        update(item)

        item = item.copy(state = VaultState.COPYING)
        update(item)

        val thumbnail = createThumbnail(uri)

        val encrypted = try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Cannot open the source file")
            input.use { VaultCrypto.encrypt(it, temp) }
        } catch (error: Exception) {
            temp.delete()
            update(item.copy(state = VaultState.FAILED))
            return item.copy(state = VaultState.FAILED)
        }

        item = item.copy(state = VaultState.ENCRYPTING)
        update(item)

        // Verify by reading the file back: same size the writer reported, and a checksum
        // of the file on disk that matches the checksum of what was written.
        val expectedSize = VaultCrypto.HEADER_SIZE.toLong() +
            encrypted.plainSize + encrypted.chunks.toLong() * 16L
        val verified = temp.length() == expectedSize &&
            encrypted.sizeBytes == expectedSize &&
            readBackChecksum(temp) == encrypted.sha256

        if (!verified) {
            temp.delete()
            update(item.copy(state = VaultState.FAILED))
            return item.copy(state = VaultState.FAILED)
        }

        if (!temp.renameTo(target)) {
            temp.delete()
            update(item.copy(state = VaultState.FAILED))
            return item.copy(state = VaultState.FAILED)
        }

        if (thumbnail != null) {
            runCatching { VaultCrypto.encryptBytes(thumbnail, thumbFor(id)) }
        }

        item = item.copy(
            sha256 = encrypted.sha256,
            plainSizeBytes = encrypted.plainSize,
            hasThumbnail = thumbFor(id).exists(),
            state = VaultState.WAITING_CONSENT,
        )
        update(item)
        return item
    }

    /** Called once the user answers the Android delete consent. */
    suspend fun resolveConsent(items: List<VaultItem>, granted: Boolean) = withContext(Dispatchers.IO) {
        items.forEach { item ->
            val state = if (granted) VaultState.DONE else VaultState.ORIGINAL_KEPT
            update(item.copy(state = state, originalUri = if (granted) null else item.originalUri))
        }
    }

    /** Android 10 has no consent screen: try the delete and record what happened. */
    suspend fun deleteOriginalsDirectly(items: List<VaultItem>) = withContext(Dispatchers.IO) {
        items.forEach { item ->
            val uri = item.originalUri?.let { Uri.parse(it) } ?: return@forEach
            val deleted = deleteOriginal(uri)
            update(
                item.copy(
                    state = if (deleted) VaultState.DONE else VaultState.ORIGINAL_KEPT,
                    originalUri = if (deleted) null else item.originalUri,
                ),
            )
        }
    }

    /** Streams the file back out to a location the user picked, chunk by chunk. */
    suspend fun restore(id: String, target: Uri): Boolean = withContext(Dispatchers.IO) {
        val source = fileFor(id)
        if (!source.exists()) return@withContext false
        runCatching {
            val header = VaultCrypto.headerOf(source)
            val stream = context.contentResolver.openOutputStream(target)
                ?: return@withContext false
            stream.use { out ->
                for (index in 0 until header.chunks) {
                    out.write(VaultCrypto.decryptChunk(source, index))
                }
            }
            true
        }.getOrDefault(false)
    }

    suspend fun deleteFromVault(id: String) = withContext(Dispatchers.IO) {
        fileFor(id).delete()
        thumbFor(id).delete()
        mutex.withLock {
            val remaining = itemsState.value.filterNot { it.id == id }
            itemsState.value = remaining
            writeIndex(remaining)
        }
    }

    suspend fun thumbnail(id: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = thumbFor(id)
        if (!file.exists()) return@withContext null
        val bytes = VaultCrypto.decryptAll(file, MAX_THUMB_BYTES) ?: return@withContext null
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    /** Decrypts a whole photo for the viewer, refusing anything unreasonably large. */
    suspend fun photoBytes(id: String): ByteArray? = withContext(Dispatchers.IO) {
        val file = fileFor(id)
        if (!file.exists()) return@withContext null
        VaultCrypto.decryptAll(file, MAX_PHOTO_BYTES)
    }

    fun itemById(id: String): VaultItem? = itemsState.value.firstOrNull { it.id == id }

    private suspend fun update(item: VaultItem) {
        mutex.withLock {
            val current = itemsState.value.filterNot { it.id == item.id } + item
            val sorted = current.sortedByDescending { it.addedAtMs }
            itemsState.value = sorted
            writeIndex(sorted)
        }
    }

    /**
     * Removes the original when Android allows it. A MediaStore row is deleted through
     * the resolver; a document URI from the system picker is deleted through
     * DocumentsContract, which is the only way to remove a document the app does not own.
     * Whatever fails here leaves the item at "safe copy, original kept".
     */
    private fun deleteOriginal(uri: Uri): Boolean = runCatching {
        if (DocumentsContract.isDocumentUri(context, uri)) {
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        } else {
            context.contentResolver.delete(uri, null, null) > 0
        }
    }.getOrDefault(false)

    private fun readMetadata(uri: Uri): SourceMetadata? {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: return null
        var name = "file"
        var size = 0L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIndex >= 0) cursor.getString(nameIndex)?.let { name = it }
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
                }
            }
        return SourceMetadata(name = name, mimeType = mime, size = size)
    }

    private fun createThumbnail(uri: Uri): ByteArray? = runCatching {
        val bitmap = context.contentResolver.loadThumbnail(uri, Size(256, 256), null)
        java.io.ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            out.toByteArray()
        }
    }.getOrNull()

    private fun readBackChecksum(file: File): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        file.inputStream().use { stream ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = stream.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun kindOf(mimeType: String): VaultKind = when {
        mimeType.startsWith("video/") -> VaultKind.VIDEO
        mimeType.startsWith("audio/") -> VaultKind.AUDIO
        else -> VaultKind.PHOTO
    }

    private fun readIndex(): List<VaultItem> {
        if (!indexFile.exists()) return emptyList()
        val bytes = VaultCrypto.decryptAll(indexFile, MAX_INDEX_BYTES) ?: return emptyList()
        val json = runCatching { JSONObject(String(bytes)) }.getOrNull() ?: return emptyList()
        val array = json.optJSONArray("items") ?: return emptyList()
        val items = mutableListOf<VaultItem>()
        for (index in 0 until array.length()) {
            val entry = array.optJSONObject(index) ?: continue
            items.add(
                VaultItem(
                    id = entry.getString("id"),
                    displayName = entry.getString("name"),
                    mimeType = entry.getString("mime"),
                    kind = runCatching { VaultKind.valueOf(entry.getString("kind")) }
                        .getOrDefault(VaultKind.PHOTO),
                    plainSizeBytes = entry.optLong("size"),
                    addedAtMs = entry.optLong("added"),
                    sha256 = entry.optString("sha"),
                    state = runCatching { VaultState.valueOf(entry.getString("state")) }
                        .getOrDefault(VaultState.FAILED),
                    originalUri = entry.optString("original").takeIf { it.isNotEmpty() },
                    hasThumbnail = entry.optBoolean("thumb"),
                ),
            )
        }
        return items.sortedByDescending { it.addedAtMs }
    }

    private fun writeIndex(items: List<VaultItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.displayName)
                    put("mime", item.mimeType)
                    put("kind", item.kind.name)
                    put("size", item.plainSizeBytes)
                    put("added", item.addedAtMs)
                    put("sha", item.sha256)
                    put("state", item.state.name)
                    put("original", item.originalUri.orEmpty())
                    put("thumb", item.hasThumbnail)
                },
            )
        }
        val payload = JSONObject().put("version", 1).put("items", array).toString().toByteArray()
        VaultCrypto.encryptBytes(payload, indexFile)
    }

    private data class SourceMetadata(val name: String, val mimeType: String, val size: Long)

    private companion object {
        const val MAX_PHOTO_BYTES = 48L * 1024 * 1024
        const val MAX_THUMB_BYTES = 2L * 1024 * 1024
        const val MAX_INDEX_BYTES = 8L * 1024 * 1024
    }
}

private object VaultKeys {
    val PIN_SALT = androidx.datastore.preferences.core.stringPreferencesKey("vault_pin_salt")
    val PIN_HASH = androidx.datastore.preferences.core.stringPreferencesKey("vault_pin_hash")
    val LOCK_MODE = androidx.datastore.preferences.core.stringPreferencesKey("vault_lock_mode")
    val QUESTION = androidx.datastore.preferences.core.stringPreferencesKey("vault_question")
    val ANSWER_SALT = androidx.datastore.preferences.core.stringPreferencesKey("vault_answer_salt")
    val ANSWER_HASH = androidx.datastore.preferences.core.stringPreferencesKey("vault_answer_hash")
    val RECOVERY_FAILS = androidx.datastore.preferences.core.intPreferencesKey("vault_recovery_fails")
    val RECOVERY_BLOCK = androidx.datastore.preferences.core.longPreferencesKey("vault_recovery_block")
}
