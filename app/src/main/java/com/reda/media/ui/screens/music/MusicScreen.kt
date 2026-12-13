package com.reda.media.ui.screens.music

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.reda.media.R
import com.reda.media.ui.components.SectionEmptyScreen

/**
 * Music destination. Phase 4 adds the song list, the MediaSessionService player and
 * the notification controls on top of this empty state.
 */
@Composable
fun MusicScreen(modifier: Modifier = Modifier) {
    SectionEmptyScreen(
        icon = Icons.Filled.MusicNote,
        emptyTitle = stringResource(R.string.empty_music_title),
        emptyMessage = stringResource(R.string.empty_music_message),
        modifier = modifier,
    )
}
