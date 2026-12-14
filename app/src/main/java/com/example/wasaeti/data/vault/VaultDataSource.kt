package com.example.wasaeti.data.vault

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import java.io.File
import java.io.RandomAccessFile

/**
 * Plays a file straight out of the vault. Nothing is ever decrypted to disk: the player
 * asks for a byte range, this class works out which encrypted chunk holds it, decrypts
 * that chunk in memory and returns the requested slice. Seeking is therefore a normal
 * read at a different offset.
 *
 * The URI is vault://<id>; the file name comes from the id, so no lookup is needed on
 * the loading thread.
 */
class VaultDataSource(private val vaultDir: File) : BaseDataSource(true) {

    private var file: RandomAccessFile? = null
    private var openedFile: File? = null
    private var header: VaultHeader? = null
    private var uri: Uri? = null

    private var chunkIndex = -1
    private var chunk: ByteArray = ByteArray(0)
    private var positionInChunk = 0
    private var bytesRemaining = 0L

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        uri = dataSpec.uri
        val id = dataSpec.uri.lastPathSegment ?: throw java.io.IOException("Bad vault uri")
        val target = File(vaultDir, "$id.vlt")
        if (!target.exists()) throw java.io.IOException("Vault file is missing")

        val opened = RandomAccessFile(target, "r")
        file = opened
        openedFile = target
        val parsed = VaultCrypto.headerOf(target)
        header = parsed

        if (dataSpec.position > parsed.plainSize) throw java.io.IOException("Seek past end")
        val available = parsed.plainSize - dataSpec.position
        bytesRemaining = if (dataSpec.length == C.LENGTH_UNSET.toLong()) {
            available
        } else {
            minOf(dataSpec.length, available)
        }

        val startChunk = (dataSpec.position / parsed.chunkSize).toInt()
        val offsetInChunk = (dataSpec.position % parsed.chunkSize).toInt()
        loadChunk(startChunk)
        // loadChunk leaves the chunk at its first byte; the request may start later in it.
        positionInChunk = offsetInChunk.coerceAtMost(chunk.size)

        transferStarted(dataSpec)
        return bytesRemaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining <= 0) return C.RESULT_END_OF_INPUT

        val current = chunk
        if (positionInChunk >= current.size) {
            loadChunk(chunkIndex + 1)
            if (chunk.isEmpty()) return C.RESULT_END_OF_INPUT
        }

        val available = chunk.size - positionInChunk
        val toCopy = minOf(length.toLong(), available.toLong(), bytesRemaining).toInt()
        System.arraycopy(chunk, positionInChunk, buffer, offset, toCopy)
        positionInChunk += toCopy
        bytesRemaining -= toCopy
        bytesTransferred(toCopy)
        return toCopy
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        try {
            file?.close()
        } finally {
            file = null
            chunk = ByteArray(0)
            chunkIndex = -1
            transferEnded()
        }
    }

    private fun loadChunk(index: Int) {
        val parsed = header ?: return
        if (index < 0 || index >= parsed.chunks) {
            chunk = ByteArray(0)
            positionInChunk = 0
            return
        }
        val source = openedFile ?: return
        chunk = VaultCrypto.decryptChunkUsing(parsed, source, index)
        chunkIndex = index
        positionInChunk = 0
    }

    /** Builds data sources for vault:// URIs and leaves every other URI alone. */
    class Factory(
        private val vaultDir: File,
        private val context: android.content.Context,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource = Resolving(vaultDir, context)
    }

    private class Resolving(
        private val vaultDir: File,
        context: android.content.Context,
    ) : DataSource {
        private val vault = VaultDataSource(vaultDir)
        private val fallback = androidx.media3.datasource.DefaultDataSource.Factory(context)
            .createDataSource()
        private var active: DataSource = fallback

        override fun open(dataSpec: DataSpec): Long {
            active = if (dataSpec.uri.scheme == SCHEME) vault else fallback
            return active.open(dataSpec)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
            active.read(buffer, offset, length)

        override fun getUri(): Uri? = active.uri

        override fun close() = active.close()

        override fun addTransferListener(transferListener: androidx.media3.datasource.TransferListener) {
            vault.addTransferListener(transferListener)
            fallback.addTransferListener(transferListener)
        }
    }

    companion object {
        const val SCHEME = "vault"

        fun uriFor(id: String): Uri = Uri.parse("$SCHEME://$id")
    }
}
