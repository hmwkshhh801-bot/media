package com.example.wasaeti.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wasaeti.data.vault.VaultRepository
import com.example.wasaeti.data.vault.VaultSession
import com.example.wasaeti.domain.models.AppAppearance
import com.example.wasaeti.domain.usecases.ObserveAppearanceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Lives as long as the activity and keeps the saved appearance available before the
 * first frame, so the app never flashes the wrong theme.
 */
@HiltViewModel
class AppViewModel @Inject constructor(
    private val observeAppearance: ObserveAppearanceUseCase,
    private val vaultRepository: VaultRepository,
) : ViewModel() {

    /** The route the app was on at the previous frame. */
    private var lastRoute: String? = null

    /**
     * The vault locks the moment the app leaves it. Leaving for another section throws the
     * vault key out of memory, so coming back always asks for the pattern again - a timer
     * alone would leave it open when he switches away and back in a few seconds. Opening
     * the vault's own photo or video viewer is not leaving, so those routes are exempt.
     */
    fun noteRoute(route: String?) {
        val wasInVault = lastRoute != null && isVaultRoute(lastRoute)
        val isInVault = isVaultRoute(route)
        lastRoute = route
        if (wasInVault && !isInVault) {
            // Throw the key out of memory and tell the vault screen to shut, even when the
            // navigation library keeps it alive in the background.
            viewModelScope.launch { vaultRepository.lockVaultKey() }
            VaultSession.requestLock()
        }
    }

    private fun isVaultRoute(route: String?): Boolean = route != null && route.startsWith("vault")

    val appearance: StateFlow<AppAppearance> = observeAppearance()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppAppearance.Default,
        )

    private val readyState = kotlinx.coroutines.flow.MutableStateFlow(false)

    /**
     * True once the saved theme has been read, so the first real frame is already drawn
     * with the right colours instead of flashing the default ones.
     */
    val ready: StateFlow<Boolean> = readyState

    init {
        viewModelScope.launch {
            kotlinx.coroutines.withTimeoutOrNull(700) { observeAppearance().first() }
            readyState.value = true
        }
    }
}
