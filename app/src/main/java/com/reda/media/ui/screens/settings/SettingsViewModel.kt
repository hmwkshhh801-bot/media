package com.reda.media.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reda.media.domain.models.AccentTone
import com.reda.media.domain.models.AppAppearance
import com.reda.media.domain.models.BackgroundTone
import com.reda.media.domain.models.ThemeMode
import com.reda.media.domain.models.ThemePalette
import com.reda.media.domain.usecases.ObserveAppearanceUseCase
import com.reda.media.domain.usecases.ResetAppearanceUseCase
import com.reda.media.domain.usecases.SetAccentUseCase
import com.reda.media.domain.usecases.SetBackgroundUseCase
import com.reda.media.domain.usecases.SetPaletteUseCase
import com.reda.media.data.vault.VaultRecovery
import com.reda.media.ui.screens.vault.LockMode
import com.reda.media.data.vault.VaultRepository
import com.reda.media.domain.usecases.SetThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Every appearance change is written to DataStore the moment it is tapped, so the
 * choice survives a restart and the preview on this screen is the real theme.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeAppearance: ObserveAppearanceUseCase,
    private val setThemeMode: SetThemeModeUseCase,
    private val setPalette: SetPaletteUseCase,
    private val setAccent: SetAccentUseCase,
    private val setBackground: SetBackgroundUseCase,
    private val resetAppearance: ResetAppearanceUseCase,
    private val vaultRepository: VaultRepository,
) : ViewModel() {

    val securityQuestion: StateFlow<String?> = vaultRepository.securityQuestion
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    val lockMode: StateFlow<LockMode> = vaultRepository.lockMode
        .map { stored -> if (stored == "PIN") LockMode.PIN else LockMode.PATTERN }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LockMode.PATTERN,
        )

    /** Checks the current lock before the question can be changed. */
    fun verifyLock(secret: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(vaultRepository.checkPin(secret)) }
    }

    /** Changes the vault lock from settings, after checking the current one. */
    fun changeLock(
        current: String,
        newSecret: String,
        confirmation: String,
        mode: LockMode,
        onDone: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val valid = if (mode == LockMode.PIN) {
                Regex("^\\d{4,6}$").matches(newSecret)
            } else {
                Regex("^\\d(-\\d){3,8}$").matches(newSecret)
            }
            val ok = vaultRepository.checkPin(current) && valid && newSecret == confirmation
            if (ok && vaultRepository.unlockVaultKey(current)) {
                vaultRepository.setPin(newSecret, if (mode == LockMode.PIN) "PIN" else "PATTERN")
                vaultRepository.wrapUnderSecret(newSecret)
                vaultRepository.lockVaultKey()
            }
            onDone(ok)
        }
    }

    fun saveSecurityQuestion(questionId: String, answer: String): Boolean {
        if (!VaultRecovery.isValidQuestion(questionId)) return false
        if (VaultRecovery.normalize(answer).isEmpty()) return false
        viewModelScope.launch { vaultRepository.setSecurityQuestion(questionId, answer) }
        return true
    }

    val appearance: StateFlow<AppAppearance> = observeAppearance()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppAppearance.Default,
        )

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch { setThemeMode(mode) }
    }

    fun onPaletteSelected(palette: ThemePalette) {
        viewModelScope.launch { setPalette(palette) }
    }

    fun onAccentSelected(accent: AccentTone) {
        viewModelScope.launch { setAccent(accent) }
    }

    fun onBackgroundSelected(background: BackgroundTone) {
        viewModelScope.launch { setBackground(background) }
    }

    fun onResetAppearance() {
        viewModelScope.launch { resetAppearance() }
    }
}
