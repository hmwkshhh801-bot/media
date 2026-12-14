package com.example.wasaeti.ui.screens.settings

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wasaeti.R
import com.example.wasaeti.domain.models.AccentTone
import com.example.wasaeti.domain.models.BackgroundTone
import com.example.wasaeti.domain.models.ThemeMode
import com.example.wasaeti.domain.models.ThemePalette
import com.example.wasaeti.ui.theme.previewColor
import com.example.wasaeti.ui.theme.resolveDark

/**
 * The appearance page, reached from one row in settings. Everything about the look of
 * the app lives here: the mode, the live preview, the ready themes, the button colour
 * and the background. Each choice is written the moment it is tapped, so it survives
 * closing the app, and the preview on this page is the real theme.
 */
@Composable
fun AppearanceScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SettingsGroup(title = stringResource(R.string.settings_appearance)) {
                Column(modifier = Modifier.selectableGroup()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        if (index > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        }
                        ThemeModeRow(
                            mode = mode,
                            selected = mode == appearance.mode,
                            onSelect = { viewModel.onThemeModeSelected(mode) },
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.settings_appearance_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                )
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.settings_theme_title)) {
                Column(
                    modifier = Modifier.padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ThemePreviewCard(
                        appearance = appearance,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )

                    SwatchRow(
                        title = stringResource(R.string.settings_theme_palette),
                        items = ThemePalette.entries,
                        selected = appearance.palette,
                        color = { palette ->
                            palette.previewColor(appearance.resolveDark(isSystemInDarkTheme()))
                        },
                        label = { palette -> stringResource(palette.labelRes) },
                        onSelect = viewModel::onPaletteSelected,
                    )

                    SwatchRow(
                        title = stringResource(R.string.settings_theme_accent),
                        items = AccentTone.entries,
                        selected = appearance.accent,
                        color = { tone ->
                            tone.previewColor(
                                dark = appearance.resolveDark(isSystemInDarkTheme()),
                                palette = appearance.palette,
                            )
                        },
                        label = { tone -> stringResource(tone.labelRes) },
                        onSelect = viewModel::onAccentSelected,
                    )

                    SwatchRow(
                        title = stringResource(R.string.settings_theme_background),
                        items = BackgroundTone.entries,
                        selected = appearance.background,
                        color = { tone ->
                            tone.previewColor(
                                dark = appearance.resolveDark(isSystemInDarkTheme()),
                                palette = appearance.palette,
                            )
                        },
                        label = { tone -> stringResource(tone.labelRes) },
                        onSelect = viewModel::onBackgroundSelected,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_theme_auto_saved),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = viewModel::onResetAppearance) {
                            Text(text = stringResource(R.string.settings_theme_reset))
                        }
                    }
                }
            }
        }
    }
}
