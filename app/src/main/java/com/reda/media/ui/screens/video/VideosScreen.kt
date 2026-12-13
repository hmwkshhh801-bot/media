package com.reda.media.ui.screens.video

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.reda.media.R
import com.reda.media.ui.components.SectionEmptyScreen

/**
 * Videos destination. Phase 2 adds the permission request, the MediaStore query, the
 * thumbnail grid and the ExoPlayer screen on top of this empty state.
 */
@Composable
fun VideosScreen(modifier: Modifier = Modifier) {
    SectionEmptyScreen(
        icon = Icons.Filled.VideoLibrary,
        emptyTitle = stringResource(R.string.empty_videos_title),
        emptyMessage = stringResource(R.string.empty_videos_message),
        modifier = modifier,
    )
}
