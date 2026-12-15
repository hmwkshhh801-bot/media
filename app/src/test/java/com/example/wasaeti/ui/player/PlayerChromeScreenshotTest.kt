package com.example.wasaeti.ui.player

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The player chrome, drawn by the app itself on the JVM and written out as a PNG, so the
 * layout can be looked at instead of described. This is the picture compared with his
 * reference: the real composable, the real colours, the real spacing.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PlayerChromeScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun landscape() = render("player-landscape", dragging = false)

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun landscapeScrubbing() = render("player-landscape-scrub", dragging = true)

    @Test
    @Config(qualifiers = "w360dp-h800dp-port-xhdpi")
    fun portrait() = render("player-portrait", dragging = false)

    // His phone runs Arabic, right to left, so the picture that matches what he sees is the
    // mirrored one: the name against the back arrow at the right edge.
    @Test
    @Config(qualifiers = "ar-rSA-w800dp-h360dp-land-xhdpi-ldrtl")
    fun landscapeArabic() = render("player-landscape-arabic", dragging = false)

    @Test
    @Config(qualifiers = "ar-rSA-w360dp-h800dp-port-xhdpi-ldrtl")
    fun portraitArabic() = render("player-portrait-arabic", dragging = false)

    private fun render(name: String, dragging: Boolean) {
        val positionMs = 185_000L
        val durationMs = 1_832_000L
        compose.setContent {
            MaterialTheme {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                    ProPlayerControls(
                        title = "Khamsen.E14.mp4",
                        resolutionLabel = "1080p",
                        onQuality = {},
                        isPlaying = true,
                        locked = false,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        scrubPreview = if (dragging) {
                            ScrubPreview(frame = null, positionMs = positionMs)
                        } else {
                            null
                        },
                        dragging = dragging,
                        speed = 1.0f,
                        aspect = PlayerAspect.FIT_H,
                        fullscreen = true,
                        subtitleTracks = 0,
                        hasPrevious = true,
                        hasNext = true,
                        sleepLabel = null,
                        onBack = {},
                        onTogglePlay = {},
                        onBack10 = {},
                        onForward10 = {},
                        onPrevious = {},
                        onNext = {},
                        onSpeed = {},
                        onLock = {},
                        onUnlock = {},
                        onAspect = {},
                        onMenu = {},
                        onQueue = {},
                        onSubtitles = {},
                        onRotate = {},
                        onFullscreen = {},
                        onFloat = {},
                        brightness = 0.6f,
                        volume = 0.45f,
                        onBrightness = {},
                        onVolume = {},
                        onSeekStart = {},
                        onSeek = {},
                        onSeekFinished = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }
}
