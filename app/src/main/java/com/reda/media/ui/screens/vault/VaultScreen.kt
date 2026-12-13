package com.reda.media.ui.screens.vault

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.reda.media.R
import com.reda.media.ui.components.SectionEmptyScreen

/**
 * Vault destination. Phases 6 to 10 add the encrypted store, the lock screen and the
 * move and restore flows; until then the vault honestly reports that it is empty and
 * says that access needs its own passcode.
 */
@Composable
fun VaultScreen(modifier: Modifier = Modifier) {
    SectionEmptyScreen(
        icon = Icons.Filled.Lock,
        emptyTitle = stringResource(R.string.empty_vault_title),
        emptyMessage = stringResource(R.string.empty_vault_message),
        footnote = stringResource(R.string.screen_vault_locked_note),
        modifier = modifier,
    )
}
