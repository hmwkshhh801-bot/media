package com.reda.media.ui.screens.gallery

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.reda.media.R
import com.reda.media.ui.components.SectionEmptyScreen

/**
 * Photos destination. Phase 3 adds the paged grid, the albums and the zoomable viewer
 * on top of this empty state.
 */
@Composable
fun PhotosScreen(modifier: Modifier = Modifier) {
    SectionEmptyScreen(
        icon = Icons.Filled.PhotoLibrary,
        emptyTitle = stringResource(R.string.empty_photos_title),
        emptyMessage = stringResource(R.string.empty_photos_message),
        modifier = modifier,
    )
}
