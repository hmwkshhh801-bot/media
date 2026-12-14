package com.example.wasaeti.ui.screens.vault

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.wasaeti.ui.components.rememberGuardedBack
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.wasaeti.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Vault photos, one page at a time: swipe to move between them, pinch to zoom. Every
 * photo is decrypted in memory for the screen and never written anywhere.
 */
@Composable
fun VaultPhotoScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VaultPhotoViewModel = hiltViewModel(),
) {
    val guardedBack = rememberGuardedBack(onBack)
    SecureScreen()

    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val maxDimensionPx = remember(configuration) {
        with(density) {
            maxOf(
                configuration.screenWidthDp.dp.toPx(),
                configuration.screenHeightDp.dp.toPx(),
            ).toInt()
        }
    }

    val ids = remember(viewModel.id) {
        val all = viewModel.photoIds
        if (all.contains(viewModel.id) || all.isEmpty()) all else listOf(viewModel.id) + all
    }
    val startIndex = remember(ids) { ids.indexOf(viewModel.id).coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = startIndex) { ids.size }

    // A tap on the photo shows its actions; a second tap puts them away. Swiping between
    // photos keeps working either way.
    var showActions by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var restoreTarget by remember { mutableStateOf<String?>(null) }
    val currentId = ids.getOrNull(pagerState.currentPage) ?: viewModel.id

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { target ->
        val id = restoreTarget
        restoreTarget = null
        if (target != null && id != null) viewModel.restore(id, target) { }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 0,
        ) { page ->
            val pageId = ids.getOrNull(page) ?: return@HorizontalPager
            VaultPhotoPage(
                id = pageId,
                maxDimensionPx = maxDimensionPx,
                loadBytes = { id -> viewModel.photoBytes(id) },
                onTap = { showActions = !showActions },
            )
        }

        if (showActions) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = androidx.compose.foundation.layout.WindowInsets
                            .navigationBars
                            .asPaddingValues()
                            .calculateBottomPadding() + 20.dp,
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VaultViewerAction(
                    icon = Icons.Filled.LockOpen,
                    label = stringResource(R.string.vault_restore),
                    onClick = {
                        showActions = false
                        restoreTarget = currentId
                        restoreLauncher.launch("vault-$currentId")
                    },
                )
                VaultViewerAction(
                    icon = Icons.Filled.Delete,
                    label = stringResource(R.string.vault_delete),
                    onClick = {
                        showActions = false
                        confirmDelete = true
                    },
                )
            }
        }

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text(text = stringResource(R.string.vault_delete_title)) },
                text = { Text(text = stringResource(R.string.vault_delete_body)) },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        viewModel.delete(currentId) { guardedBack() }
                    }) { Text(text = stringResource(R.string.vault_delete)) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) {
                        Text(text = stringResource(R.string.close))
                    }
                },
            )
        }

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = Color.White,
            )
        }

        if (ids.size > 1) {
            Text(
                text = "${pagerState.currentPage + 1} / ${ids.size}",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
            )
        }
    }
}

@Composable
private fun VaultPhotoPage(
    id: String,
    maxDimensionPx: Int,
    loadBytes: suspend (String) -> ByteArray?,
    onTap: () -> Unit = {},
) {
    var bitmap by remember(id) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(id) { mutableStateOf(false) }
    var scale by remember(id) { mutableFloatStateOf(1f) }
    var offsetX by remember(id) { mutableFloatStateOf(0f) }
    var offsetY by remember(id) { mutableFloatStateOf(0f) }

    LaunchedEffect(id) {
        val bytes = loadBytes(id)
        if (bytes == null) {
            failed = true
        } else {
            bitmap = withContext(Dispatchers.IO) { decodeScaled(bytes, maxDimensionPx) }
            if (bitmap == null) failed = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // A zoomed photo must stay inside its own page.
            .clipToBounds()
            .pointerInput(id) {
                detectTapGestures { onTap() }
            }
            .pointerInput(id) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 5f)
                    if (scale > 1f) {
                        offsetX += pan.x
                        offsetY += pan.y
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        when {
            image != null -> Image(
                bitmap = image.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offsetX,
                        translationY = offsetY,
                    ),
            )

            failed -> Text(
                text = stringResource(R.string.vault_open_failed),
                color = Color.White,
                modifier = Modifier.padding(24.dp),
            )

            else -> CircularProgressIndicator()
        }
    }
}

/** Decodes the smallest bitmap that still fills the screen. */
private fun decodeScaled(bytes: ByteArray, maxDimensionPx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    val largest = maxOf(bounds.outWidth, bounds.outHeight)
    while (largest / sample > maxDimensionPx * 2 && sample < 16) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}

/** One action in the vault viewer's bar, with a full 48dp touch target. */
@Composable
private fun VaultViewerAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}
