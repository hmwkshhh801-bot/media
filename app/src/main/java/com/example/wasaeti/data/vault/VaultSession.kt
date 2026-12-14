package com.example.wasaeti.data.vault

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * One place that says "the vault must shut now". Leaving the vault for another section
 * raises it, and the vault screen - which may be kept alive by the navigation library while
 * he is away - listens and locks itself instead of coming back open.
 */
object VaultSession {

    private val lockRequestInternal = MutableStateFlow(0L)

    /** Ticks once for every request to lock. */
    val lockRequests: StateFlow<Long> = lockRequestInternal.asStateFlow()

    fun requestLock() {
        lockRequestInternal.value = lockRequestInternal.value + 1
    }
}
