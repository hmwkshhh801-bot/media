package com.example.wasaeti.ui.player

import androidx.annotation.StringRes
import androidx.media3.ui.AspectRatioFrameLayout
import com.example.wasaeti.R

/**
 * How the picture sits in the screen. The first six follow the video itself; the rest
 * force a fixed frame. Each one maps to a resize mode and, when it has one, a fixed
 * frame ratio, so changing it is a recomposition and never a restart of playback.
 */
enum class AspectRatioOption(
    @param:StringRes val labelRes: Int,
    val resizeMode: Int,
    val frameRatio: Float? = null,
) {
    FIT(R.string.aspect_fit, AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FIT_HORIZONTAL(R.string.aspect_fit_h, AspectRatioFrameLayout.RESIZE_MODE_FIT),
    STRETCH(R.string.aspect_stretch, AspectRatioFrameLayout.RESIZE_MODE_FILL),
    ORIGINAL(R.string.aspect_original, AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FULL(R.string.aspect_full, AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    CROP(R.string.aspect_crop, AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    RATIO_18_9(R.string.aspect_18_9, AspectRatioFrameLayout.RESIZE_MODE_FIT, 18f / 9f),
    RATIO_16_9(R.string.aspect_16_9, AspectRatioFrameLayout.RESIZE_MODE_FIT, 16f / 9f),
    RATIO_4_3(R.string.aspect_4_3, AspectRatioFrameLayout.RESIZE_MODE_FIT, 4f / 3f),
    RATIO_19_5_9(R.string.aspect_19_5_9, AspectRatioFrameLayout.RESIZE_MODE_FIT, 19.5f / 9f),
    RATIO_20_9(R.string.aspect_20_9, AspectRatioFrameLayout.RESIZE_MODE_FIT, 20f / 9f),
    RATIO_1_85(R.string.aspect_1_85, AspectRatioFrameLayout.RESIZE_MODE_FIT, 1.85f),
    RATIO_2_21(R.string.aspect_2_21, AspectRatioFrameLayout.RESIZE_MODE_FIT, 2.21f),
    RATIO_2_35(R.string.aspect_2_35, AspectRatioFrameLayout.RESIZE_MODE_FIT, 2.35f),
    RATIO_2_39(R.string.aspect_2_39, AspectRatioFrameLayout.RESIZE_MODE_FIT, 2.39f),
}
