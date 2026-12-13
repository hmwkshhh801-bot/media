package com.reda.media.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reda.media.R
import com.reda.media.domain.models.HomeSummary
import com.reda.media.ui.components.SectionCard
import com.reda.media.ui.components.StatTile
import com.reda.media.ui.navigation.MediaDestination
import com.reda.media.ui.theme.MediaTheme
import com.reda.media.ui.theme.MediaTypography

@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenDestination: (MediaDestination) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        uiState = uiState,
        onOpenSettings = onOpenSettings,
        onOpenDestination = onOpenDestination,
        modifier = modifier,
    )
}

@Composable
private fun HomeContent(
    uiState: HomeUiState,
    onOpenSettings: () -> Unit,
    onOpenDestination: (MediaDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sections = listOf(
        HomeSection(
            icon = Icons.Filled.VideoLibrary,
            title = stringResource(R.string.section_videos),
            count = uiState.summary.videoCount,
            emptyMessage = stringResource(R.string.empty_videos_message),
            destination = MediaDestination.VIDEOS,
        ),
        HomeSection(
            icon = Icons.Filled.PhotoLibrary,
            title = stringResource(R.string.section_photos),
            count = uiState.summary.photoCount,
            emptyMessage = stringResource(R.string.empty_photos_message),
            destination = MediaDestination.PHOTOS,
        ),
        HomeSection(
            icon = Icons.Filled.MusicNote,
            title = stringResource(R.string.section_music),
            count = uiState.summary.audioCount,
            emptyMessage = stringResource(R.string.empty_music_message),
            destination = MediaDestination.MUSIC,
        ),
        HomeSection(
            icon = Icons.Filled.Lock,
            title = stringResource(R.string.section_vault),
            count = uiState.summary.vaultCount,
            emptyMessage = stringResource(R.string.empty_vault_message),
            destination = MediaDestination.VAULT,
        ),
        HomeSection(
            icon = Icons.Filled.Favorite,
            title = stringResource(R.string.section_favorites),
            count = uiState.summary.favoriteCount,
            emptyMessage = stringResource(R.string.empty_favorites_message),
            destination = null,
        ),
        HomeSection(
            icon = Icons.Filled.History,
            title = stringResource(R.string.section_recent),
            count = uiState.summary.recentCount,
            emptyMessage = stringResource(R.string.empty_recent_message),
            destination = null,
        ),
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { HomeHeader(onOpenSettings = onOpenSettings) }

        if (uiState.isLoading) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        uiState.errorMessage?.let { message ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                ) {
                    Text(
                        text = message.asString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }

        item { StatsCard(summary = uiState.summary) }

        items(
            count = sections.size,
            key = { index -> sections[index].title },
        ) { index ->
            val section = sections[index]
            SectionCard(
                icon = section.icon,
                title = section.title,
                count = section.count,
                emptyMessage = section.emptyMessage,
                onClick = section.destination?.let { destination ->
                    { onOpenDestination(destination) }
                },
            )
        }
    }
}

@Composable
private fun HomeHeader(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MediaTypography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun StatsCard(summary: HomeSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.padding(vertical = 18.dp, horizontal = 12.dp)) {
            Text(
                text = stringResource(R.string.home_stats_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, bottom = 14.dp),
            )
            Row(modifier = Modifier.fillMaxWidth()) {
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
                StatTile(
                    icon = Icons.Filled.MusicNote,
                    value = summary.audioCount,
                    label = stringResource(R.string.stat_music),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    icon = Icons.Filled.Lock,
                    value = summary.vaultCount,
                    label = stringResource(R.string.stat_vault),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private data class HomeSection(
    val icon: ImageVector,
    val title: String,
    val count: Int,
    val emptyMessage: String,
    val destination: MediaDestination?,
)

@Preview(showBackground = true, locale = "ar")
@Composable
private fun HomeContentPreview() {
    MediaTheme {
        HomeContent(
            uiState = HomeUiState(isLoading = false, summary = HomeSummary.Empty),
            onOpenSettings = {},
            onOpenDestination = {},
        )
    }
}
