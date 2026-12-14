package com.example.wasaeti.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wasaeti.domain.models.AccentTone
import com.example.wasaeti.domain.models.AppAppearance
import com.example.wasaeti.domain.models.BackgroundTone
import com.example.wasaeti.domain.models.ThemeMode
import com.example.wasaeti.domain.models.ThemePalette
import com.example.wasaeti.domain.usecases.ObserveAppearanceUseCase
import com.example.wasaeti.domain.usecases.ResetAppearanceUseCase
import com.example.wasaeti.domain.usecases.SetAccentUseCase
import com.example.wasaeti.domain.usecases.SetBackgroundUseCase
import com.example.wasaeti.domain.usecases.SetPaletteUseCase
import com.example.wasaeti.data.vault.VaultRecovery
import com.example.wasaeti.ui.screens.vault.LockMode
import com.example.wasaeti.data.vault.VaultRepository
import com.example.wasaeti.domain.usecases.SetThemeModeUseCase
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

    /** How long the last vault unlock took, in milliseconds. */
    val lastUnlockMs: StateFlow<Long?> = vaultRepository.lastUnlockMs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    /** Checks the current lock before the question can be changed. */
    fun verifyLock(secret: String, onResult: (Boolean) -> Unit) {
        // The same unlock the vault itself uses: it checks the stored pattern hash first and
        // only then opens the key copy, and it moves an older lock onto the current scheme.
        // The old check here opened the key copy alone, so a correct pattern was rejected
        // whenever that copy was stale - which is what he kept hitting in this dialog.
        viewModelScope.launch { onResult(vaultRepository.unlockWithSecret(secret)) }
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
            if (!valid || newSecret != confirmation) {
                onDone(false)
                return@launch
            }
            // Opening the vault with the current secret both proves it and puts the vault
            // key in hand, so the new lock can be written in one more derivation instead of
            // the four the old path paid for.
            if (!vaultRepository.unlockVaultKey(current)) {
                onDone(false)
                return@launch
            }
            val changed = vaultRepository.changeLockTo(
                newSecret,
                if (mode == LockMode.PIN) "PIN" else "PATTERN",
            )
            vaultRepository.lockVaultKey()
            onDone(changed)
        }
    }

    /**
     * Saves the question and its answer, then wraps a copy of the vault key under that
     * answer so it can actually recover the vault. Reports the real result: the answer is
     * only accepted when the key copy was written, never before.
     */
    fun saveSecurityQuestion(questionId: String, answer: String, onDone: (Boolean) -> Unit) {
        if (!VaultRecovery.isValidQuestion(questionId)) {
            onDone(false)
            return
        }
        if (VaultRecovery.normalize(answer).isEmpty()) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            val wrapped = vaultRepository.saveSecurityQuestionWithWrap(questionId, answer)
            onDone(wrapped)
        }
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
