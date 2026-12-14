package com.example.wasaeti.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wasaeti.BuildConfig
import com.example.wasaeti.CrashLogger
import com.example.wasaeti.R
import com.example.wasaeti.domain.models.AccentTone
import com.example.wasaeti.domain.models.AppAppearance
import com.example.wasaeti.domain.models.BackgroundTone
import com.example.wasaeti.data.datastore.HapticPreference
import com.example.wasaeti.domain.models.ThemeMode
import com.example.wasaeti.domain.models.ThemePalette
import com.example.wasaeti.ui.screens.vault.VaultLockChangeDialog
import com.example.wasaeti.ui.screens.vault.VaultSecuritySettingsDialog
import com.example.wasaeti.ui.screens.vault.securityQuestionText
import com.example.wasaeti.ui.theme.LocalMediaColors
import com.example.wasaeti.ui.theme.appearanceColorScheme
import com.example.wasaeti.ui.theme.previewColor
import com.example.wasaeti.ui.theme.resolveDark

/**
 * Settings. The appearance block comes first: the light/dark mode, then the theme
 * customisation with a live preview, ready-made palettes, a button colour, a
 * background tone and a way back to the default. Every other section keeps its place.
 */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onOpenAppearance: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()
    val securityQuestion by viewModel.securityQuestion.collectAsStateWithLifecycle()
    val lockMode by viewModel.lockMode.collectAsStateWithLifecycle()
    val lastUnlockMs by viewModel.lastUnlockMs.collectAsStateWithLifecycle()
    var showSecurityQuestion by remember { mutableStateOf(false) }
    var showLockChange by remember { mutableStateOf(false) }
    var showCrash by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SettingsGroup(title = stringResource(R.string.settings_appearance)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAppearance() }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_appearance_change),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(appearance.palette.labelRes) + " · " +
                                when (appearance.mode) {
                                    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                                    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                                    ThemeMode.DARK -> stringResource(R.string.theme_dark)
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.settings_vault)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLockChange = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_change_lock),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_change_lock_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showSecurityQuestion = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_security_question),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (securityQuestion == null) {
                                stringResource(R.string.settings_security_unset)
                            } else {
                                securityQuestionText(securityQuestion)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (showLockChange) {
                    VaultLockChangeDialog(
                        mode = lockMode,
                        onVerify = { secret, result -> viewModel.verifyLock(secret, result) },
                        onChange = { current, newSecret, confirmation, newMode, done ->
                            viewModel.changeLock(current, newSecret, confirmation, newMode, done)
                        },
                        onDismiss = { showLockChange = false },
                    )
                }
                if (showSecurityQuestion) {
                    VaultSecuritySettingsDialog(
                        mode = lockMode,
                        initialQuestion = securityQuestion,
                        onVerify = { secret, result -> viewModel.verifyLock(secret, result) },
                        onSave = { question, answer, done ->
                            viewModel.saveSecurityQuestion(question, answer) { saved ->
                                if (saved) showSecurityQuestion = false
                                done(saved)
                            }
                        },
                        onDismiss = { showSecurityQuestion = false },
                    )
                }
            }
        }

        item {
            // The app's own haptic switch. The phone's setting always wins on top of it.
            val hapticContext = androidx.compose.ui.platform.LocalContext.current
            var hapticsOn by remember { mutableStateOf(HapticPreference.isEnabled(hapticContext)) }
            SettingsGroup(title = stringResource(R.string.settings_haptics)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_haptics_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_haptics_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = hapticsOn,
                        onCheckedChange = { value ->
                            hapticsOn = value
                            HapticPreference.setEnabled(hapticContext, value)
                        },
                    )
                }
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.settings_support)) {
                val context = androidx.compose.ui.platform.LocalContext.current
                var crash by remember { mutableStateOf(CrashLogger.lastCrash(context)) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (crash == null) crash = CrashLogger.lastCrash(context)
                            showCrash = true
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_crash_log),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (crash == null) {
                                stringResource(R.string.settings_crash_none)
                            } else {
                                stringResource(R.string.settings_crash_present)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (showCrash) {
                    val context2 = androidx.compose.ui.platform.LocalContext.current
                    val text = crash ?: stringResource(R.string.settings_crash_none)
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showCrash = false },
                        title = { Text(text = stringResource(R.string.settings_crash_log)) },
                        text = {
                            androidx.compose.foundation.layout.Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = text.take(2000),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val share = android.content.Intent(android.content.Intent.ACTION_SEND)
                                    .setType("text/plain")
                                    .putExtra(android.content.Intent.EXTRA_TEXT, text)
                                runCatching {
                                    context2.startActivity(
                                        android.content.Intent.createChooser(
                                            share,
                                            context2.getString(R.string.crash_share),
                                        ),
                                    )
                                }
                            }) { Text(text = stringResource(R.string.crash_share)) }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                CrashLogger.clear(context2)
                                crash = null
                                showCrash = false
                            }) { Text(text = stringResource(R.string.settings_crash_clear)) }
                        },
                    )
                }
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.settings_about)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_version),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                InfoRow(label = stringResource(R.string.settings_version), value = BuildConfig.VERSION_NAME)
                lastUnlockMs?.let { elapsed ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    InfoRow(
                        label = stringResource(R.string.settings_last_unlock),
                        value = stringResource(
                            R.string.settings_last_unlock_value,
                            String.format(java.util.Locale.US, "%.1f", elapsed / 1000f),
                        ),
                    )
                }
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.settings_privacy_title)) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = LocalMediaColors.current.success,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(R.string.settings_privacy_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/** A small sample of the app drawn with the chosen colours, before anything else changes. */
@Composable
internal fun ThemePreviewCard(
    appearance: AppAppearance,
    modifier: Modifier = Modifier,
) {
    val scheme = appearanceColorScheme(
        appearance = appearance,
        dark = appearance.resolveDark(isSystemInDarkTheme()),
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.background)
            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_theme_preview_title),
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onBackground,
        )
        Text(
            text = stringResource(R.string.settings_theme_preview_body),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(scheme.primary)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_theme_preview_button),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onPrimary,
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(scheme.primaryContainer),
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(scheme.surface),
            )
        }
    }
}

/** One row of colour choices with a label under each one. */
@Composable
internal fun <T> SwatchRow(
    title: String,
    items: List<T>,
    selected: T,
    color: @Composable (T) -> Color,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(count = items.size, key = { index -> index }) { index ->
                val item = items[index]
                val isSelected = item == selected
                Column(
                    modifier = Modifier
                        .width(60.dp)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onSelect(item) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(color(item))
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = CircleShape,
                            ),
                    )
                    Text(
                        text = label(item),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.medium,
        ) {
            content()
        }
    }
}

@Composable
internal fun ThemeModeRow(
    mode: ThemeMode,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val label = when (mode) {
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
internal fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
