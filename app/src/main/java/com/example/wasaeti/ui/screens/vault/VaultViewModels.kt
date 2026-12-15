package com.example.wasaeti.ui.screens.vault

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wasaeti.data.vault.VaultDataSource
import com.example.wasaeti.data.vault.VaultPlaybackController
import com.example.wasaeti.data.vault.VaultItem
import com.example.wasaeti.data.vault.VaultKind
import com.example.wasaeti.data.vault.VaultState
import com.example.wasaeti.data.vault.VaultRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/** The photo viewer for one vault item. */
@HiltViewModel
class VaultPhotoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: VaultRepository,
) : ViewModel() {

    val id: String = savedStateHandle.get<String>(ARG_ID).orEmpty()

    /** The other photos in the vault, so the viewer can swipe between them. */
    val photoIds: List<String> = repository.items.value
        .filter { it.kind == VaultKind.PHOTO && it.state == VaultState.DONE }
        .map { it.id }

    suspend fun photoBytes(id: String): ByteArray? = repository.photoBytes(id)

    /** Puts a file back on the phone, decrypted, wherever he chooses. */
    fun restore(id: String, target: android.net.Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch { onDone(repository.restore(id, target)) }
    }

    /** Deletes a file from the vault for good, after the confirmation. */
    fun delete(id: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.deleteFromVault(id)
            onDone()
        }
    }

    companion object {
        const val ARG_ID = "id"
    }
}

/** The player for one vault video or audio file, reading straight from the vault. */
@HiltViewModel
class VaultPlayerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: VaultRepository,
    private val controller: VaultPlaybackController,
) : ViewModel() {

    val id: String = savedStateHandle.get<String>(ARG_ID).orEmpty()
    val item: VaultItem? = repository.itemById(id)
    val state = controller.state

    fun start() {
        item?.let { controller.play(it) }
    }

    fun player() = controller.sharedPlayer()

    /** The player as state, so the surface attaches as soon as it is ready. */
    val playerFlow = controller.playerFlow

    fun startPosition(): Long = controller.savedPosition(id)

    fun rememberPosition() = controller.rememberPosition()

    fun minimize() = controller.setMinimized(true)

    fun close() = controller.close()

    /** Puts the video back on the phone, decrypted, wherever he chooses. */
    fun restore(id: String, target: android.net.Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch { onDone(repository.restore(id, target)) }
    }

    /** Deletes the video from the vault for good, after the confirmation. */
    fun delete(id: String, onDone: () -> Unit) {
        viewModelScope.launch {
            controller.close()
            repository.deleteFromVault(id)
            onDone()
        }
    }

    companion object {
        const val ARG_ID = "id"
    }
}

/** Shared helper so the grid can decode a thumbnail off the main thread. */
suspend fun loadVaultThumbnail(repository: VaultRepository, id: String): Bitmap? =
    repository.thumbnail(id)
