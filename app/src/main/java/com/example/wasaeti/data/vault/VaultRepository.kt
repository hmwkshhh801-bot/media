package com.example.wasaeti.data.vault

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

    private val transferStateInternal = MutableStateFlow<TransferProgress?>(null)

    /** The file being moved into the vault right now, with how far it has got. */
    val transfer: StateFlow<TransferProgress?> = transferStateInternal.asStateFlow()

    /** True when the index exists but neither the index nor its backup could be read. */
    private val indexDamagedState = MutableStateFlow(false)
    val indexDamaged: StateFlow<Boolean> = indexDamagedState.asStateFlow()

    /** True when the index was rebuilt from its backup on the last open. */
    private val indexRecoveredState = MutableStateFlow(false)
    val indexRecovered: StateFlow<Boolean> = indexRecoveredState.asStateFlow()

    fun clearRecoveredNotice() {
        indexRecoveredState.value = false
    }

    /** How many files still use the old Keystore key, and how many of them are migrated. */
    private val migrationState = MutableStateFlow(MigrationProgress())
    val migration: StateFlow<MigrationProgress> = migrationState.asStateFlow()

    val pinSalt: Flow<String?> = preferences.map { it[VaultKeys.PIN_SALT] }
    val pinHash: Flow<String?> = preferences.map { it[VaultKeys.PIN_HASH] }
    val lockMode: Flow<String?> = preferences.map { it[VaultKeys.LOCK_MODE] }
    val securityQuestion: Flow<String?> = preferences.map { it[VaultKeys.QUESTION] }

    fun fileFor(id: String): File = File(vaultDir, "$id.vlt")

    fun thumbFor(id: String): File = File(vaultDir, "t_$id.vlt")

    suspend fun load() = withContext(Dispatchers.IO) {
        mutex.withLock {
            // Nothing in the vault can be decrypted without the key. That is "locked", not
            // "damaged": reading the index here used to fail, and the screen then said the
            // index was broken over an empty vault while every file was still on disk.
            if (VaultCrypto.currentVaultKey() == null) {
                indexDamagedState.value = false
                return@withLock
            }
            // The index is decrypted once and reused, instead of being decrypted again
            // for the repair pass on every unlock.
            val stored = decodeIndex(indexFile)
            if (stored == null) {
                val backup = decodeIndex(backupFile())
                if (backup == null) {
                    indexDamagedState.value = indexFile.exists()
                    itemsState.value = emptyList()
                    return@withLock
                }
                // The backup is sound, so the vault is repaired from it: the index is
                // written again from the backup, and the screen is told the repair
                // succeeded instead of being left with a red banner.
                val repairedFromBackup = repairInterruptedItems(backup)
                itemsState.value = repairedFromBackup
                val rewritten = runCatching { writeIndex(repairedFromBackup) }.isSuccess
                indexDamagedState.value = !rewritten
                indexRecoveredState.value = rewritten
                return@withLock
            }
            indexDamagedState.value = false
            itemsState.value = repairInterruptedItems(stored)
        }
    }

    /** Clears temporary files left behind by a transfer that was cut off. */
    private fun cleanUpInterruptedWork() {
        vaultDir.listFiles { file -> file.name.endsWith(".tmp") || file.name.endsWith(".mig") }
            ?.forEach { it.delete() }
    }

    /** An item stuck in a working state is either finished on disk or failed. */
    private suspend fun repairInterruptedItems(stored: List<VaultItem>): List<VaultItem> {
        cleanUpInterruptedWork()
        val repaired = stored.map { item ->
            var result = item
            // Files saved before the kind was worked out from the name as well as the type
            // are put right here, so a video already in the vault becomes a video.
            val fixedKind = kindOf(result.mimeType, result.displayName)
            if (fixedKind != result.kind) result = result.copy(kind = fixedKind)
            if (result.state.isBusy) {
                result = if (fileFor(result.id).exists()) {
                    result.copy(state = VaultState.DONE)
                } else {
                    result.copy(state = VaultState.FAILED)
                }
            }
            result
        }
        if (repaired != stored) writeIndex(repaired)
        return repaired
    }

    // ------------------------------------------------------------- vault key

    /**
     * Rebuilds the vault key from the secret the user just typed. On the first run after
     * this version, or on a fresh vault, it creates the key and wraps it with that secret.
     * Files that were encrypted with the old Keystore key keep opening; they are migrated
     * in the background by [migrateLegacyFiles].
     */
    suspend fun unlockVaultKey(secret: String): Boolean {
        val stored = preferences.first()
        val blob = stored[VaultKeys.WRAP_BLOB]
        if (blob == null) {
            val key = VaultCrypto.newVaultKey()
            val salt = VaultCrypto.newWrappingSalt()
            val wrapped = withContext(Dispatchers.Default) {
                VaultCrypto.wrap(key, VaultCrypto.deriveWrappingKey(secret, salt))
            }
            dataStore.edit { preferences ->
                preferences[VaultKeys.WRAP_SALT] = salt
                preferences[VaultKeys.WRAP_BLOB] = wrapped
            }
            VaultCrypto.setVaultKey(key)
            return true
        }
        val salt = stored[VaultKeys.WRAP_SALT] ?: return false
        // The derivation is the slow part and never runs on the caller's thread.
        val key = withContext(Dispatchers.Default) {
            VaultCrypto.unwrap(blob, VaultCrypto.deriveWrappingKey(secret, salt))
        } ?: return false
        VaultCrypto.setVaultKey(key)
        return true
    }

    /** Rebuilds the vault key from the security answer, for a forgotten lock. */
    suspend fun unlockVaultKeyWithAnswer(answer: String): Boolean {
        val stored = preferences.first()
        val blob = stored[VaultKeys.ANSWER_WRAP_BLOB] ?: return false
        val salt = stored[VaultKeys.ANSWER_WRAP_SALT] ?: return false
        val normalised = VaultRecovery.normalize(answer)
        if (normalised.isEmpty()) return false
        val key = withContext(Dispatchers.Default) {
            VaultCrypto.unwrap(blob, VaultCrypto.deriveWrappingKey(normalised, salt))
        } ?: return false
        VaultCrypto.setVaultKey(key)
        return true
    }

    /** Adds the copy of the vault key that the security answer opens. */
    suspend fun wrapUnderAnswer(answer: String): Boolean {
        val key = VaultCrypto.currentVaultKey() ?: return false
        val normalised = VaultRecovery.normalize(answer)
        if (normalised.isEmpty()) return false
        val salt = VaultCrypto.newWrappingSalt()
        val wrapped = withContext(Dispatchers.Default) {
            VaultCrypto.wrap(key, VaultCrypto.deriveWrappingKey(normalised, salt))
        }
        dataStore.edit { preferences ->
            preferences[VaultKeys.ANSWER_WRAP_SALT] = salt
            preferences[VaultKeys.ANSWER_WRAP_BLOB] = wrapped
        }
        return true
    }

    /**
     * Changes the lock in one derivation: the same bytes become the stored hash and the key
     * that wraps the vault key. Doing it the old way derived four times in a row, which is
     * why changing the lock looked frozen for many seconds on a slow phone.
     */
    suspend fun changeLockTo(secret: String, mode: String): Boolean = withContext(Dispatchers.Default) {
        val key = VaultCrypto.currentVaultKey() ?: return@withContext false
        if (secret.isEmpty()) return@withContext false
        val salt = VaultLock.newSalt()
        val derived = VaultLock.deriveBytes(secret, salt)
        if (derived.isEmpty()) return@withContext false
        val wrapped = VaultCrypto.wrap(key, VaultCrypto.wrappingKeyFrom(derived))
        dataStore.edit { preferences ->
            preferences[VaultKeys.PIN_SALT] = salt
            preferences[VaultKeys.PIN_HASH] = VaultLock.hashFor(derived)
            preferences[VaultKeys.LOCK_MODE] = mode
            preferences[VaultKeys.WRAP_SALT] = salt
            preferences[VaultKeys.WRAP_BLOB] = wrapped
        }
        true
    }

    /**
     * Wraps the in-memory vault key under a new lock secret, using the same salt and the
     * same single derivation the lock check uses, so an unlock never derives twice.
     */
    suspend fun wrapUnderSecret(secret: String): Boolean {
        val key = VaultCrypto.currentVaultKey() ?: return false
        val salt = pinSalt.first() ?: VaultLock.newSalt()
        if (secret.isEmpty()) return false
        val derived = withContext(Dispatchers.Default) { VaultLock.deriveBytes(secret, salt) }
        if (derived.isEmpty()) return false
        val wrapped = withContext(Dispatchers.Default) {
            VaultCrypto.wrap(key, VaultCrypto.wrappingKeyFrom(derived))
        }
        dataStore.edit { preferences ->
            preferences[VaultKeys.WRAP_SALT] = salt
            preferences[VaultKeys.WRAP_BLOB] = wrapped
            preferences[VaultKeys.PIN_HASH] = VaultLock.hashFor(derived)
        }
        return true
    }

    /**
     * Opens the vault with a single derivation: the same bytes prove the secret and unwrap
     * the vault key. A vault made by an older version is checked the old way and moved onto
     * this scheme on the spot, so the next unlock is one derivation too.
     */
    suspend fun unlockWithSecret(secret: String): Boolean = withContext(Dispatchers.Default) {
        val startedAt = android.os.SystemClock.elapsedRealtime()
        val stored = preferences.first()
        val hash = stored[VaultKeys.PIN_HASH] ?: return@withContext false
        val salt = stored[VaultKeys.PIN_SALT] ?: return@withContext false
        val blob = stored[VaultKeys.WRAP_BLOB]
        val wrapSalt = stored[VaultKeys.WRAP_SALT]

        if (hash.startsWith("v3:") && blob != null && wrapSalt == salt) {
            val derived = VaultLock.deriveBytes(secret, salt, VaultLock.iterationsOf(hash))
            if (derived.isEmpty()) return@withContext false
            if (!VaultLock.verifyDerived(derived, hash)) return@withContext false
            val key = VaultCrypto.unwrap(blob, VaultCrypto.wrappingKeyFrom(derived))
                ?: return@withContext false
            VaultCrypto.setVaultKey(key)
            recordUnlockDuration(startedAt)
            return@withContext true
        }

        // An older lock: verify it the way it was written.
        if (!VaultLock.matches(secret, salt, hash)) return@withContext false
        val existing = if (blob != null && wrapSalt != null) {
            VaultCrypto.unwrap(blob, VaultCrypto.deriveWrappingKey(secret, wrapSalt))
        } else {
            null
        }
        // A blob that will not open must never be replaced: that would strand every file
        // already in the vault under a key nobody has. Only a vault with no key at all
        // gets a fresh one.
        if (existing == null && blob != null) return@withContext false
        val key = existing ?: VaultCrypto.newVaultKey()
        val derived = VaultLock.deriveBytes(secret, salt)
        if (derived.isEmpty()) return@withContext false
        val rewrapped = VaultCrypto.wrap(key, VaultCrypto.wrappingKeyFrom(derived))
        dataStore.edit { preferences ->
            preferences[VaultKeys.WRAP_SALT] = salt
            preferences[VaultKeys.WRAP_BLOB] = rewrapped
            preferences[VaultKeys.PIN_HASH] = VaultLock.hashFor(derived)
        }
        VaultCrypto.setVaultKey(key)
        true
    }

    fun lockVaultKey() {
        VaultCrypto.setVaultKey(null)
        itemsState.value = emptyList()
    }

    /**
     * Re-encrypts every file that still uses the old Keystore key with the vault key.
     * Each file is written to a temporary file, verified, and only then renamed over the
     * original, so an interruption leaves the old file untouched and readable.
     */
    suspend fun migrateLegacyFiles(): Int = withContext(Dispatchers.IO) {
        if (!VaultCrypto.hasVaultKey()) return@withContext 0
        // The vault opens and draws first; this pass never competes with entry.
        kotlinx.coroutines.delay(2_000)
        val candidates = itemsState.value.filter { it.state == VaultState.DONE || it.state == VaultState.ORIGINAL_KEPT }
        var migrated = 0
        migrationState.value = MigrationProgress(total = candidates.size, done = 0)
        for (item in candidates) {
            val source = fileFor(item.id)
            if (!source.exists()) continue
            val header = runCatching { VaultCrypto.headerOf(source) }.getOrNull() ?: continue
            if (header.version >= VaultCrypto.VERSION_VAULT) {
                migrated++
                migrationState.value = MigrationProgress(total = candidates.size, done = migrated)
                continue
            }
            val temp = File(vaultDir, "${item.id}.mig")
            val result = runCatching {
                DecryptingInputStream(header, source).use { plain ->
                    VaultCrypto.encrypt(plain, temp)
                }
            }.getOrNull()
            val ok = result != null &&
                readBackChecksum(temp) == result.sha256 &&
                temp.length() == result.sizeBytes
            if (!ok) {
                temp.delete()
                continue
            }
            if (!temp.renameTo(source)) {
                runCatching { temp.copyTo(source, overwrite = true) }
                temp.delete()
            }
            update(item.copy(sha256 = result.sha256, plainSizeBytes = result.plainSize))
            migrated++
            kotlinx.coroutines.delay(120)
            migrationState.value = MigrationProgress(total = candidates.size, done = migrated)
        }
        migrationState.value = MigrationProgress(total = candidates.size, done = migrated, finished = true)
        migrated
    }

    suspend fun setPin(secret: String, mode: String) = withContext(Dispatchers.Default) {
        val salt = VaultLock.newSalt()
        val hash = VaultLock.hash(secret, salt)
        dataStore.edit { preferences ->
            preferences[VaultKeys.PIN_SALT] = salt
            preferences[VaultKeys.PIN_HASH] = hash
            preferences[VaultKeys.LOCK_MODE] = mode
        }
    }

    /**
     * Stores the question and a salted hash of the normalised answer. The hashing is
     * deliberately expensive, so it runs off the main thread: doing it there froze the
     * app long enough for Android to close it while he was pressing save.
     */
    suspend fun setSecurityQuestion(questionId: String, answer: String): Boolean =
        withContext(Dispatchers.Default) {
            runCatching {
                val normalised = VaultRecovery.normalize(answer)
                if (normalised.isEmpty()) return@runCatching false
                val salt = VaultLock.newSalt()
                val hash = VaultLock.hash(normalised, salt)
                dataStore.edit { preferences ->
                    preferences[VaultKeys.QUESTION] = questionId
                    preferences[VaultKeys.ANSWER_SALT] = salt
                    preferences[VaultKeys.ANSWER_HASH] = hash
                    preferences[VaultKeys.RECOVERY_FAILS] = 0
                    preferences[VaultKeys.RECOVERY_BLOCK] = 0L
                }
                true
            }.getOrDefault(false)
        }

    /**
     * Saves the question, the answer hash and the key copy under that answer in one write.
     *
     * The old way wrote the hash first and the key copy second, so a failure in between
     * left a question that looked set while the vault it was meant to recover was not
     * wrapped at all - and the screen then said the two answers differed, which was not
     * the reason. The vault key only lives in memory while the vault is open, so this
     * reports false instead of half-saving when it is closed.
     */
    suspend fun saveSecurityQuestionWithWrap(questionId: String, answer: String): Boolean =
        withContext(Dispatchers.Default) {
            val normalised = VaultRecovery.normalize(answer)
            if (normalised.isEmpty()) return@withContext false
            val key = VaultCrypto.currentVaultKey() ?: return@withContext false
            runCatching {
                val salt = VaultLock.newSalt()
                val hash = VaultLock.hash(normalised, salt)
                val wrapSalt = VaultCrypto.newWrappingSalt()
                val wrapped = VaultCrypto.wrap(key, VaultCrypto.deriveWrappingKey(normalised, wrapSalt))
                dataStore.edit { preferences ->
                    preferences[VaultKeys.QUESTION] = questionId
                    preferences[VaultKeys.ANSWER_SALT] = salt
                    preferences[VaultKeys.ANSWER_HASH] = hash
                    preferences[VaultKeys.ANSWER_WRAP_SALT] = wrapSalt
                    preferences[VaultKeys.ANSWER_WRAP_BLOB] = wrapped
                    preferences[VaultKeys.RECOVERY_FAILS] = 0
                    preferences[VaultKeys.RECOVERY_BLOCK] = 0L
                }
                true
            }.getOrDefault(false)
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

    /** Same policy as the security answer: five tries, then a growing wait. */
    suspend fun lockAttemptStatus(): RecoveryStatus {
        val stored = preferences.first()
        return RecoveryStatus(
            failures = stored[VaultKeys.LOCK_FAILS] ?: 0,
            blockUntilMs = stored[VaultKeys.LOCK_BLOCK] ?: 0L,
        )
    }

    suspend fun recordLockFailure(): RecoveryStatus {
        val stored = preferences.first()
        val failures = (stored[VaultKeys.LOCK_FAILS] ?: 0) + 1
        val blockUntil = System.currentTimeMillis() + VaultRecovery.cooldownMsFor(failures)
        dataStore.edit { preferences ->
            preferences[VaultKeys.LOCK_FAILS] = failures
            preferences[VaultKeys.LOCK_BLOCK] = blockUntil
        }
        return RecoveryStatus(failures = failures, blockUntilMs = blockUntil)
    }

    suspend fun clearLockFailures() {
        dataStore.edit { preferences ->
            preferences[VaultKeys.LOCK_FAILS] = 0
            preferences[VaultKeys.LOCK_BLOCK] = 0L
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
        // Nothing new is added while the index is unreadable: the repair comes first.
        if (indexDamagedState.value) return@withContext emptyList()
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
        val kind = kindOf(metadata.mimeType, metadata.name)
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

        item = item.copy(state = VaultState.ENCRYPTING)
        update(item)

        transferStateInternal.value = TransferProgress(
            name = item.displayName,
            doneBytes = 0L,
            totalBytes = metadata.size,
        )

        val encrypted = try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Cannot open the source file")
            input.use { stream ->
                VaultCrypto.encrypt(stream, temp) { done ->
                    transferStateInternal.value = TransferProgress(
                        name = item.displayName,
                        doneBytes = done,
                        totalBytes = metadata.size,
                    )
                }
            }
        } catch (error: Exception) {
            transferStateInternal.value = null
            temp.delete()
            update(item.copy(state = VaultState.FAILED))
            return item.copy(state = VaultState.FAILED)
        }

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

        // The same file is not stored twice: the checksum is the identity.
        val existing = itemsState.value.firstOrNull {
            it.sha256 == encrypted.sha256 && it.id != item.id && it.state != VaultState.FAILED
        }
        if (existing != null) {
            temp.delete()
            mutex.withLock {
                val remaining = itemsState.value.filterNot { it.id == item.id }
                itemsState.value = remaining
                writeIndex(remaining)
            }
            return existing
        }

        transferStateInternal.value = null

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
        val expected = itemsState.value.firstOrNull { it.id == id }?.sha256.orEmpty()
        val written = runCatching {
            val header = VaultCrypto.headerOf(source)
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            val stream = context.contentResolver.openOutputStream(target)
                ?: return@withContext false
            stream.use { out ->
                for (index in 0 until header.chunks) {
                    val chunk = VaultCrypto.decryptChunkUsing(header, source, index)
                    digest.update(chunk)
                    out.write(chunk)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull() ?: return@withContext false
        // The restored file must match the checksum recorded when it was encrypted.
        expected.isEmpty() || written == expected
    }

    /**
     * Writes one backup file holding everything needed to bring the vault back on a new
     * install: the wrapped vault key with the salts it needs, and every encrypted file as
     * it already sits on the phone. Nothing is decrypted and nothing is rewritten, so a
     * backup can never damage the vault it came from.
     */
    suspend fun exportBackup(target: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val stored = preferences.first()
            val manifest = org.json.JSONObject()
            stored.asMap().forEach { (key, value) ->
                if (key.name.startsWith("vault_")) manifest.put(key.name, value.toString())
            }
            val items = org.json.JSONArray()
            itemsState.value.forEach { item ->
                items.put(
                    org.json.JSONObject().apply {
                        put("id", item.id)
                        put("name", item.displayName)
                        put("mime", item.mimeType)
                        put("kind", item.kind.name)
                        put("size", item.plainSizeBytes)
                        put("added", item.addedAtMs)
                        put("sha", item.sha256)
                        put("state", item.state.name)
                    },
                )
            }
            manifest.put("items", items)

            val out = context.contentResolver.openOutputStream(target)?.buffered()
                ?: return@withContext false
            java.io.DataOutputStream(out).use { stream ->
                stream.writeUTF("MEDIAVAULT1")
                stream.writeUTF(manifest.toString())
                val files = itemsState.value.mapNotNull { item ->
                    val file = fileFor(item.id)
                    if (file.exists()) item.id to file else null
                }
                stream.writeInt(files.size)
                files.forEach { (id, file) ->
                    stream.writeUTF(id)
                    stream.writeLong(file.length())
                    file.inputStream().use { input -> input.copyTo(stream) }
                }
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Reads a backup back. The files are written beside the current ones and the index is
     * merged, so a restore adds what is missing instead of replacing what is there.
     */
    suspend fun importBackup(source: Uri): Int = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(source)?.buffered()
                ?: return@withContext -1
            java.io.DataInputStream(input).use { stream ->
                if (stream.readUTF() != "MEDIAVAULT1") return@withContext -1
                val manifest = org.json.JSONObject(stream.readUTF())
                val restored = mutableListOf<VaultItem>()
                val count = stream.readInt()
                repeat(count) {
                    val id = stream.readUTF()
                    val length = stream.readLong()
                    val target = fileFor(id)
                    java.io.FileOutputStream(target).use { out ->
                        var remaining = length
                        val buffer = ByteArray(64 * 1024)
                        while (remaining > 0) {
                            val read = stream.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                            remaining -= read
                        }
                    }
                }
                val items = manifest.optJSONArray("items") ?: org.json.JSONArray()
                for (index in 0 until items.length()) {
                    val item = items.optJSONObject(index) ?: continue
                    val id = item.optString("id")
                    if (id.isEmpty() || !fileFor(id).exists()) continue
                    if (itemsState.value.any { it.id == id }) continue
                    restored.add(
                        VaultItem(
                            id = id,
                            displayName = item.optString("name"),
                            mimeType = item.optString("mime"),
                            kind = runCatching { VaultKind.valueOf(item.optString("kind")) }
                                .getOrDefault(VaultKind.PHOTO),
                            plainSizeBytes = item.optLong("size"),
                            addedAtMs = item.optLong("added"),
                            sha256 = item.optString("sha"),
                            state = runCatching { VaultState.valueOf(item.optString("state")) }
                                .getOrDefault(VaultState.DONE),
                        ),
                    )
                }
                if (restored.isNotEmpty()) {
                    mutex.withLock {
                        val merged = (itemsState.value + restored).sortedByDescending { it.addedAtMs }
                        itemsState.value = merged
                        writeIndex(merged)
                    }
                }
                // The lock settings only come back when this install has none of its own.
                if (pinHash.first() == null) {
                    dataStore.edit { preferences ->
                        manifest.keys().forEach { key ->
                            val name = key
                            val value = manifest.optString(name)
                            if (name == VaultKeys.PIN_SALT.name) preferences[VaultKeys.PIN_SALT] = value
                            if (name == VaultKeys.PIN_HASH.name) preferences[VaultKeys.PIN_HASH] = value
                            if (name == VaultKeys.LOCK_MODE.name) preferences[VaultKeys.LOCK_MODE] = value
                            if (name == VaultKeys.WRAP_SALT.name) preferences[VaultKeys.WRAP_SALT] = value
                            if (name == VaultKeys.WRAP_BLOB.name) preferences[VaultKeys.WRAP_BLOB] = value
                            if (name == VaultKeys.QUESTION.name) preferences[VaultKeys.QUESTION] = value
                            if (name == VaultKeys.ANSWER_SALT.name) preferences[VaultKeys.ANSWER_SALT] = value
                            if (name == VaultKeys.ANSWER_HASH.name) preferences[VaultKeys.ANSWER_HASH] = value
                            if (name == VaultKeys.ANSWER_WRAP_SALT.name) {
                                preferences[VaultKeys.ANSWER_WRAP_SALT] = value
                            }
                            if (name == VaultKeys.ANSWER_WRAP_BLOB.name) {
                                preferences[VaultKeys.ANSWER_WRAP_BLOB] = value
                            }
                        }
                    }
                }
                restored.size
            }
        }.getOrDefault(-1)
    }

    /**
     * The unlock is deliberately expensive (300,000 PBKDF2 rounds), so the time it takes
     * is worth knowing on a slow phone rather than guessed at.
     */
    private suspend fun recordUnlockDuration(startedAt: Long) {
        val elapsed = android.os.SystemClock.elapsedRealtime() - startedAt
        runCatching {
            dataStore.edit { preferences ->
                preferences[VaultKeys.LAST_UNLOCK_MS] = elapsed
            }
        }
    }

    /** What the locked card shows: the counts and three ids, no names. */
    val lockedSummary: Flow<VaultCounts> = preferences.map { stored ->
        VaultCounts(
            photos = stored[VaultKeys.PHOTO_COUNT] ?: 0,
            videos = stored[VaultKeys.VIDEO_COUNT] ?: 0,
            recentIds = stored[VaultKeys.RECENT_IDS].orEmpty().toList(),
        )
    }

    /** True when a fingerprint copy of the vault key exists. */
    val biometricEnabled: Flow<Boolean> = preferences.map { it[VaultKeys.BIOMETRIC_BLOB] != null }

    /** The stored fingerprint blob, for the screen that runs the biometric prompt. */
    suspend fun biometricBlob(): String? = preferences.first()[VaultKeys.BIOMETRIC_BLOB]

    /**
     * Adds the fingerprint copy of the vault key. Only possible while the vault is open,
     * because the key has to be in hand to be wrapped; the PIN is never touched.
     */
    suspend fun enableBiometricUnlock(): Boolean = withContext(Dispatchers.Default) {
        val key = VaultCrypto.currentVaultKey() ?: return@withContext false
        val blob = VaultBiometric.wrap(key.encoded) ?: return@withContext false
        dataStore.edit { preferences -> preferences[VaultKeys.BIOMETRIC_BLOB] = blob }
        true
    }

    /** Removes the fingerprint copy and the Keystore key behind it. The PIN still works. */
    suspend fun disableBiometricUnlock() = withContext(Dispatchers.IO) {
        VaultBiometric.forget()
        dataStore.edit { preferences -> preferences.remove(VaultKeys.BIOMETRIC_BLOB) }
    }

    /** Opens the vault with the key the fingerprint just unwrapped. */
    suspend fun finishBiometricUnlock(keyBytes: ByteArray): Boolean = withContext(Dispatchers.Default) {
        val startedAt = android.os.SystemClock.elapsedRealtime()
        runCatching {
            val key = javax.crypto.spec.SecretKeySpec(keyBytes, "AES")
            VaultCrypto.setVaultKey(key)
            recordUnlockDuration(startedAt)
            true
        }.getOrDefault(false)
    }

    /** How long the last unlock took, for the settings screen. Null until the first unlock. */
    val lastUnlockMs: Flow<Long?> = preferences.map { it[VaultKeys.LAST_UNLOCK_MS] }

    suspend fun deleteFromVault(id: String) = withContext(Dispatchers.IO) {
        // While the index is unreadable nothing is deleted: a delete on top of damage
        // could take a file the index can no longer account for.
        if (indexDamagedState.value) return@withContext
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
    /**
     * Writes the decrypted bytes to a private file the player can open. The encrypted copy
     * is only read; nothing in the vault is changed, moved or rewritten.
     */
    suspend fun exportToFile(id: String, target: java.io.File): Boolean = withContext(Dispatchers.IO) {
        val source = fileFor(id)
        if (!source.exists()) return@withContext false
        val expected = itemsState.value.firstOrNull { it.id == id }?.sha256.orEmpty()
        runCatching {
            val header = VaultCrypto.headerOf(source)
            target.parentFile?.mkdirs()
            // The checksum is taken while the bytes are decrypted, so checking the copy
            // costs no second read of the file.
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            java.io.FileOutputStream(target).use { out ->
                for (index in 0 until header.chunks) {
                    val chunk = VaultCrypto.decryptChunkUsing(header, source, index)
                    digest.update(chunk)
                    out.write(chunk)
                }
            }
            val written = digest.digest().joinToString("") { "%02x".format(it) }
            // A short or damaged working copy used to be handed straight to the player,
            // which then said the format was unsupported: the wrong answer, and one that
            // hid a broken copy behind a codec message. The copy is only playable when it
            // is the file that was put in the vault.
            target.length() == header.plainSize && (expected.isEmpty() || written == expected)
        }.getOrDefault(false)
    }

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
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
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
        // A file picked from some providers comes with no type at all. Dropping it there
        // was why a video could be chosen and then simply never appear in the vault.
        val reported = resolver.getType(uri)
        val mime = if (reported.isNullOrBlank() || reported == "application/octet-stream") {
            // The name first, then the file's own first bytes. Only when neither can say
            // what it is does the file keep the generic type - it is never dropped, which
            // is how a chosen video used to vanish without a word.
            mimeFromName(name) ?: sniffMime(uri) ?: reported ?: "application/octet-stream"
        } else {
            reported
        }
        return SourceMetadata(name = name, mimeType = mime, size = size)
    }

    /**
     * What the file's first bytes say it is. Some providers hand over a file with no type
     * and no extension at all, and a video picked from one of those was refused outright.
     */
    private fun sniffMime(uri: Uri): String? {
        val head = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArray(16)
                val read = stream.read(buffer)
                if (read <= 0) null else buffer.copyOf(read)
            }
        }.getOrNull() ?: return null
        fun at(index: Int): Int = if (index < head.size) head[index].toInt() and 0xFF else -1
        // ISO base media: ....ftyp
        if (head.size >= 12 && at(4) == 0x66 && at(5) == 0x74 && at(6) == 0x79 && at(7) == 0x70) {
            val brand = String(head, 8, 4, Charsets.US_ASCII)
            return when {
                brand.startsWith("qt") -> "video/quicktime"
                brand.startsWith("M4A") -> "audio/mp4"
                brand.startsWith("3gp") -> "video/3gpp"
                brand.startsWith("M4V") -> "video/mp4"
                else -> "video/mp4"
            }
        }
        return when {
            at(0) == 0xFF && at(1) == 0xD8 -> "image/jpeg"
            at(0) == 0x89 && at(1) == 0x50 && at(2) == 0x4E && at(3) == 0x47 -> "image/png"
            at(0) == 0x47 && at(1) == 0x49 && at(2) == 0x46 -> "image/gif"
            at(0) == 0x52 && at(1) == 0x49 && at(2) == 0x46 && at(3) == 0x46 &&
                at(8) == 0x57 && at(9) == 0x45 -> "audio/wav"
            at(0) == 0x49 && at(1) == 0x44 && at(2) == 0x33 -> "audio/mpeg"
            at(0) == 0x4F && at(1) == 0x67 && at(2) == 0x67 && at(3) == 0x53 -> "audio/ogg"
            at(0) == 0x66 && at(1) == 0x4C && at(2) == 0x61 && at(3) == 0x43 -> "audio/flac"
            at(0) == 0x1A && at(1) == 0x45 && at(2) == 0xDF && at(3) == 0xA3 -> "video/x-matroska"
            at(0) == 0xFF && (at(1) and 0xE0) == 0xE0 -> "audio/mpeg"
            else -> null
        }
    }

    /** The type a file's own extension promises, when the provider does not say. */
    private fun mimeFromName(name: String): String? =
        when (name.substringAfterLast('.', "").lowercase()) {
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "3gp" -> "video/3gpp"
            "avi" -> "video/x-msvideo"
            "mov" -> "video/quicktime"
            "ts" -> "video/mp2t"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "heic", "heif" -> "image/heic"
            "gif" -> "image/gif"
            "bmp" -> "image/bmp"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "aac" -> "audio/aac"
            "wav" -> "audio/wav"
            "ogg" -> "audio/ogg"
            "flac" -> "audio/flac"
            "opus" -> "audio/opus"
            else -> null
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

    /**
     * What a file really is. A picker that reports application/octet-stream for a video
     * used to get it filed as a photo, which is why videos never showed up as videos.
     */
    private fun kindOf(mimeType: String, name: String): VaultKind {
        val byMime = when {
            mimeType.startsWith("video/") -> VaultKind.VIDEO
            mimeType.startsWith("audio/") -> VaultKind.AUDIO
            mimeType.startsWith("image/") -> VaultKind.PHOTO
            else -> null
        }
        if (byMime != null) return byMime
        return when (mimeFromName(name)?.substringBefore('/')) {
            "video" -> VaultKind.VIDEO
            "audio" -> VaultKind.AUDIO
            else -> VaultKind.PHOTO
        }
    }

    private fun readIndex(): List<VaultItem> {
        // Locked is not damaged.
        if (VaultCrypto.currentVaultKey() == null) return itemsState.value
        decodeIndex(indexFile)?.let {
            indexDamagedState.value = false
            return it
        }
        // A damaged index must never look like an empty vault.
        decodeIndex(backupFile())?.let {
            indexDamagedState.value = true
            return it
        }
        indexDamagedState.value = indexFile.exists()
        return emptyList()
    }

    private suspend fun writeIndex(items: List<VaultItem>) {
        // The index is written to a temporary file and renamed, so a crash can never
        // leave a half-written index. The previous version is kept as a backup.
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
        val payload = JSONObject().put("version", 2).put("items", array).toString().toByteArray()
        val temp = File(vaultDir, "index.tmp")
        VaultCrypto.encryptBytes(payload, temp)
        // The new index is read back before it is allowed to replace the old one: a write
        // that cannot be decrypted must never become the vault's index.
        val readable = decodeIndex(temp) != null
        if (!readable) {
            temp.delete()
            return
        }
        if (indexFile.exists()) {
            runCatching { indexFile.copyTo(backupFile(), overwrite = true) }
        }
        if (!temp.renameTo(indexFile)) {
            runCatching { temp.copyTo(indexFile, overwrite = true) }
            temp.delete()
        }
        writeLockedSummary(items)
    }

    /**
     * The locked screen may show how many files are inside and three empty tiles, but the
     * index itself is encrypted. Only the numbers and the newest ids are kept in the clear,
     * never a file name: enough for the card, nothing worth reading.
     */
    private suspend fun writeLockedSummary(items: List<VaultItem>) {
        val photos = items.count { it.kind == VaultKind.PHOTO }
        val videos = items.count { it.kind != VaultKind.PHOTO }
        val recent = items.sortedByDescending { it.addedAtMs }.take(3).map { it.id }
        runCatching {
            dataStore.edit { preferences ->
                preferences[VaultKeys.PHOTO_COUNT] = photos
                preferences[VaultKeys.VIDEO_COUNT] = videos
                preferences[VaultKeys.RECENT_IDS] = recent.toSet()
            }
        }
    }

    private fun backupFile(): File = File(vaultDir, "index.bak")

    private fun decodeIndex(file: File): List<VaultItem>? {
        if (!file.exists()) return null
        val bytes = runCatching { VaultCrypto.decryptAll(file, MAX_INDEX_BYTES) }.getOrNull()
            ?: return null
        val json = runCatching { JSONObject(String(bytes)) }.getOrNull() ?: return null
        val array = json.optJSONArray("items") ?: return null
        val items = mutableListOf<VaultItem>()
        for (index in 0 until array.length()) {
            val entry = array.optJSONObject(index) ?: continue
            // One malformed entry must never cost the whole index: getString threw on a
            // missing field, and that exception took every other file with it.
            val id = entry.optString("id")
            if (id.isEmpty()) continue
            items.add(
                VaultItem(
                    id = id,
                    displayName = entry.optString("name"),
                    mimeType = entry.optString("mime"),
                    kind = runCatching { VaultKind.valueOf(entry.optString("kind")) }
                        .getOrDefault(VaultKind.PHOTO),
                    plainSizeBytes = entry.optLong("size"),
                    addedAtMs = entry.optLong("added"),
                    sha256 = entry.optString("sha"),
                    state = runCatching { VaultState.valueOf(entry.optString("state")) }
                        .getOrDefault(VaultState.DONE),
                    originalUri = entry.optString("original").takeIf { it.isNotEmpty() },
                    hasThumbnail = entry.optBoolean("thumb"),
                ),
            )
        }
        return items.sortedByDescending { it.addedAtMs }
    }

    private data class SourceMetadata(val name: String, val mimeType: String, val size: Long)

    /** Reads the plaintext of an old file chunk by chunk, so migration never loads it whole. */
    private class DecryptingInputStream(
        private val header: VaultHeader,
        private val file: File,
    ) : java.io.InputStream() {

        private var chunkIndex = 0
        private var chunk = ByteArray(0)
        private var position = 0

        override fun read(): Int {
            val single = ByteArray(1)
            val count = read(single, 0, 1)
            return if (count <= 0) -1 else single[0].toInt() and 0xFF
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (length == 0) return 0
            if (position >= chunk.size) {
                if (chunkIndex >= header.chunks) return -1
                chunk = VaultCrypto.decryptChunkUsing(header, file, chunkIndex)
                chunkIndex++
                position = 0
                if (chunk.isEmpty()) return -1
            }
            val count = minOf(length, chunk.size - position)
            System.arraycopy(chunk, position, buffer, offset, count)
            position += count
            return count
        }
    }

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
    val LOCK_FAILS = androidx.datastore.preferences.core.intPreferencesKey("vault_lock_fails")
    val LOCK_BLOCK = androidx.datastore.preferences.core.longPreferencesKey("vault_lock_block")
    val WRAP_SALT = androidx.datastore.preferences.core.stringPreferencesKey("vault_wrap_salt")
    val WRAP_BLOB = androidx.datastore.preferences.core.stringPreferencesKey("vault_wrap_blob")
    val ANSWER_WRAP_SALT = androidx.datastore.preferences.core.stringPreferencesKey("vault_answer_wrap_salt")
    val ANSWER_WRAP_BLOB = androidx.datastore.preferences.core.stringPreferencesKey("vault_answer_wrap_blob")
    val LAST_UNLOCK_MS = androidx.datastore.preferences.core.longPreferencesKey("vault_last_unlock_ms")
    val PHOTO_COUNT = androidx.datastore.preferences.core.intPreferencesKey("vault_photo_count")
    val VIDEO_COUNT = androidx.datastore.preferences.core.intPreferencesKey("vault_video_count")
    val RECENT_IDS = androidx.datastore.preferences.core.stringSetPreferencesKey("vault_recent_ids")
    val BIOMETRIC_BLOB = androidx.datastore.preferences.core.stringPreferencesKey("vault_biometric_blob")
}

/** How far the file currently being moved into the vault has got. */
data class TransferProgress(
    val name: String,
    val doneBytes: Long,
    val totalBytes: Long,
) {
    val fraction: Float
        get() = if (totalBytes <= 0L) 0f else (doneBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
}

/** How far the one-time re-encryption of old files has got. */
data class MigrationProgress(
    val total: Int = 0,
    val done: Int = 0,
    val finished: Boolean = false,
)
