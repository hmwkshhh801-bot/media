package com.example.wasaeti.data.vault

/** What a vault entry holds. */
enum class VaultKind { PHOTO, VIDEO, AUDIO }

/**
 * Where one transfer stands. Every state is written to the index before the next step
 * starts, so an app that is killed mid-way comes back showing exactly what happened.
 */
enum class VaultState {
    PENDING,
    COPYING,
    ENCRYPTING,
    WAITING_CONSENT,
    DONE,
    ORIGINAL_KEPT,
    FAILED,
    ;

    val isBusy: Boolean
        get() = this == PENDING || this == COPYING || this == ENCRYPTING || this == WAITING_CONSENT
}

/** One file inside the vault. The name never leaves the vault screens. */
data class VaultItem(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val kind: VaultKind,
    val plainSizeBytes: Long,
    val addedAtMs: Long,
    val sha256: String,
    val state: VaultState,
    val originalUri: String? = null,
    val hasThumbnail: Boolean = false,
)
