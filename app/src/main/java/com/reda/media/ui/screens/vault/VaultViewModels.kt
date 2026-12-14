package com.reda.media.ui.screens.vault

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.reda.media.data.vault.VaultDataSource
import com.reda.media.data.vault.VaultItem
import com.reda.media.data.vault.VaultRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** The photo viewer for one vault item. */
@HiltViewModel
class VaultPhotoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: VaultRepository,
) : ViewModel() {

    val id: String = savedStateHandle.get<String>(ARG_ID).orEmpty()

    suspend fun photoBytes(id: String): ByteArray? = repository.photoBytes(id)

    companion object {
        const val ARG_ID = "id"
    }
}

/** The player for one vault video or audio file, reading straight from the vault. */
@HiltViewModel
class VaultPlayerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: VaultRepository,
    val dataSourceFactory: VaultDataSource.Factory,
) : ViewModel() {

    val id: String = savedStateHandle.get<String>(ARG_ID).orEmpty()
    val item: VaultItem? = repository.itemById(id)

    companion object {
        const val ARG_ID = "id"
    }
}

/** Shared helper so the grid can decode a thumbnail off the main thread. */
suspend fun loadVaultThumbnail(repository: VaultRepository, id: String): Bitmap? =
    repository.thumbnail(id)
