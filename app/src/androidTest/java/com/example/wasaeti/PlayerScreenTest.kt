package com.example.wasaeti

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.media3.exoplayer.ExoPlayer
import com.example.wasaeti.ui.player.VideoPlayerSurface
import com.example.wasaeti.ui.theme.MediaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * His test 2 on a real Android runtime: the player screen draws its chrome, and the
 * transport is wired to a real player rather than to a picture of a button.
 *
 * There is no film loaded, so this proves the screen and the wiring, not decoding. Decoding
 * on his phone is what his own testing covers.
 */
@RunWith(AndroidJUnit4::class)
class PlayerScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun thePlayerScreenShowsItsControlsAndPlayPauseIsReal() {
        // A real player, with nothing loaded: PlayerView needs a real player to hand its
        // surface to, and the chrome is what this test is about.
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        // A player may only be built and read on the main thread; the test thread is not it.
        lateinit var player: ExoPlayer
        instrumentation.runOnMainSync { player = ExoPlayer.Builder(context).build() }

        composeTestRule.setContent {
            MediaTheme {
                VideoPlayerSurface(
                    player = player,
                    title = "Khamsen.E14.mp4",
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // The chrome is on screen and the transport is wired to the player.
        val playLabel = context.getString(R.string.cd_play)
        composeTestRule.onNodeWithContentDescription(playLabel).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(playLabel).performClick()
        composeTestRule.waitForIdle()

        var playing = false
        instrumentation.runOnMainSync { playing = player.playWhenReady }
        assertTrue(
            "tapping play must start the player, not only change the icon",
            playing,
        )
    }
}
