package com.example.wasaeti.ui.components

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.wasaeti.R
import com.example.wasaeti.data.media.ThumbnailCache

/**
 * A grid cell picture. It reads a small thumbnail from the system thumbnail store
 * through [ThumbnailCache], never a full image, and shows a quiet placeholder until
 * the thumbnail is ready so the grid never flashes empty rows.
 */
@Composable
fun ThumbnailImage(
    uri: Uri,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf(ThumbnailCache.peek(uri)) }

    LaunchedEffect(uri) {
        if (bitmap == null) {
            bitmap = ThumbnailCache.load(context, uri)
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Image,
                contentDescription = stringResource(R.string.cd_thumbnail_pending),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
