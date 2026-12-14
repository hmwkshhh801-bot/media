package com.reda.media.ui.screens.vault

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.reda.media.R

/** One vault photo, decrypted in memory for the screen and never written anywhere. */
@Composable
fun VaultPhotoScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VaultPhotoViewModel = hiltViewModel(),
) {
    SecureScreen()
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val maxDimensionPx = remember(configuration) {
        with(density) {
            maxOf(configuration.screenWidthDp.dp.toPx(), configuration.screenHeightDp.dp.toPx()).toInt()
        }
    }
    var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.id) {
        val bytes = viewModel.photoBytes(viewModel.id)
        if (bytes == null) {
            failed = true
        } else {
            // Decoded at screen size: a 50 megapixel photo must not allocate 200 MB.
            bitmap = withContext(Dispatchers.IO) { decodeScaled(bytes, maxDimensionPx) }
            if (bitmap == null) failed = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val image = bitmap
        when {
            image != null -> Image(
                bitmap = image.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )

            failed -> Text(
                text = stringResource(R.string.vault_open_failed),
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
            )

            else -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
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
    }
}

/** Decodes the smallest bitmap that still fills the screen. */
private fun decodeScaled(bytes: ByteArray, maxDimensionPx: Int): android.graphics.Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    val largest = maxOf(bounds.outWidth, bounds.outHeight)
    while (largest / sample > maxDimensionPx * 2 && sample < 16) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}
