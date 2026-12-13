package com.reda.media.ui.screens.home

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reda.media.R
import com.reda.media.data.media.MediaPermissions
import com.reda.media.domain.models.HomeSummary
import com.reda.media.ui.components.SectionCard
import com.reda.media.ui.components.StatTile
import com.reda.media.ui.navigation.MediaDestination

/**
 * The home screen. One scrolling column of content-sized cards: nothing here has a
 * fixed height, so Arabic labels wrap instead of clipping and a large font scale just
 * makes the list longer.
 */
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenDestination: (MediaDestination) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var permissionStatus by remember { mutableStateOf(MediaPermissions.status(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        permissionStatus = MediaPermissions.status(context)
        viewModel.refresh()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permissionStatus = MediaPermissions.status(context)
        viewModel.refresh()
    }

    HomeContent(
        uiState = uiState,
        showPermissionHint = !permissionStatus.canRead,
        onRequestPermission = { permissionLauncher.launch(MediaPermissions.required()) },
        onOpenSettings = onOpenSettings,
        onOpenSystemSettings = {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ),
            )
        },
        onOpenDestination = onOpenDestination,
        modifier = modifier,
    )
}

@Composable
private fun HomeContent(
    uiState: HomeUiState,
    showPermissionHint: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenDestination: (MediaDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            HomeHeader(onOpenSettings = onOpenSettings)
        }

        if (showPermissionHint) {
            item(key = "permission") {
                PermissionHint(
                    onRequest = onRequestPermission,
                    onOpenSystemSettings = onOpenSystemSettings,
                )
            }
        }

        val errorMessage = uiState.errorMessage
        if (errorMessage != null) {
            item(key = "error") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                ) {
                    Text(
                        text = errorMessage.asString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }

        item(key = "stats") {
            StatsCard(summary = uiState.summary)
        }

        item(key = "section_videos") {
            SectionCard(
                icon = Icons.Filled.VideoLibrary,
                title = stringResource(R.string.section_videos),
                count = uiState.summary.videoCount,
                emptyMessage = stringResource(R.string.empty_videos_message),
                onClick = { onOpenDestination(MediaDestination.VIDEOS) },
            )
        }
        item(key = "section_photos") {
            SectionCard(
                icon = Icons.Filled.PhotoLibrary,
                title = stringResource(R.string.section_photos),
                count = uiState.summary.photoCount,
                emptyMessage = stringResource(R.string.empty_photos_message),
                onClick = { onOpenDestination(MediaDestination.PHOTOS) },
            )
        }
        item(key = "section_music") {
            SectionCard(
                icon = Icons.Filled.MusicNote,
                title = stringResource(R.string.section_music),
                count = uiState.summary.audioCount,
                emptyMessage = stringResource(R.string.empty_music_message),
                onClick = { onOpenDestination(MediaDestination.MUSIC) },
            )
        }
        item(key = "section_vault") {
            SectionCard(
                icon = Icons.Filled.Lock,
                title = stringResource(R.string.section_vault),
                count = uiState.summary.vaultCount,
                emptyMessage = stringResource(R.string.empty_vault_message),
                onClick = { onOpenDestination(MediaDestination.VAULT) },
            )
        }
        item(key = "section_favourites") {
            SectionCard(
                icon = Icons.Filled.Favorite,
                title = stringResource(R.string.section_favorites),
                count = uiState.summary.favoriteCount,
                emptyMessage = stringResource(R.string.empty_favorites_message),
                onClick = null,
            )
        }
        item(key = "section_recent") {
            SectionCard(
                icon = Icons.Filled.History,
                title = stringResource(R.string.section_recent),
                count = uiState.summary.recentCount,
                emptyMessage = stringResource(R.string.empty_recent_message),
                onClick = null,
            )
        }
    }
}

@Composable
private fun HomeHeader(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        IconButton(onClick = onOpenSettings) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun PermissionHint(
    onRequest: () -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.permission_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.permission_message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = onRequest) {
                    Text(text = stringResource(R.string.permission_allow))
                }
                TextButton(onClick = onOpenSystemSettings) {
                    Text(text = stringResource(R.string.permission_settings))
                }
            }
        }
    }
}

@Composable
private fun StatsCard(summary: HomeSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.home_stats_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(
                    icon = Icons.Filled.VideoLibrary,
                    value = summary.videoCount,
                    label = stringResource(R.string.stat_videos),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    icon = Icons.Filled.PhotoLibrary,
                    value = summary.photoCount,
                    label = stringResource(R.string.stat_photos),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(
                    icon = Icons.Filled.MusicNote,
                    value = summary.audioCount,
                    label = stringResource(R.string.stat_music),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    icon = Icons.Filled.Favorite,
                    value = summary.favoriteCount,
                    label = stringResource(R.string.stat_favourites),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
