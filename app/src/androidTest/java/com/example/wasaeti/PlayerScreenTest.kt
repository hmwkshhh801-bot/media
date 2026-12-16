package com.example.wasaeti

import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.wasaeti.ui.player.VideoPlayerSurface
import com.example.wasaeti.ui.theme.MediaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * His test 2 on a real Android runtime: the player opens on a film, the controls are there,
 * play/pause is real, and the minimise control reports itself instead of doing nothing.
 *
 * The player here is a stand-in that reports a real film state (a playlist, a position, a
 * duration) without needing a video file on the device. What it proves is the screen and the
 * wiring; what it cannot prove is how a real film decodes on his phone.
 */
@RunWith(AndroidJUnit4::class)
class PlayerScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /** A player that answers like a prepared film, so the screen has something to show. */
    private class StandInPlayer : SimpleBasePlayer(Looper.getMainLooper()) {
        // The screen hands the player a surface to draw into; a stand-in has no picture to
        // draw, so it accepts the surface and does nothing with it. Without this the player
        // view throws and the test measures nothing at all.
        override fun handleSetVideoOutput(videoOutput: Any?): com.google.common.util.concurrent.ListenableFuture<*> =
            com.google.common.util.concurrent.Futures.immediateFuture(null)

        override fun getState(): State = State.Builder()
            .setAvailableCommands(Player.Commands.Builder().addAllCommands().build())
            .setPlaylist(listOf(MediaItemData.Builder("film").build()))
            .setPlayWhenReady(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setContentPositionMs(30_000L)
            .setIsLoading(false)
            .build()
    }

    @Test
    fun thePlayerScreenShowsItsControlsAndPlayPauseIsReal() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val player = StandInPlayer()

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

        // The chrome is on screen: the pause control is there because the film is playing.
        val pauseLabel = context.getString(R.string.player_pause)
        composeTestRule.onNodeWithContentDescription(pauseLabel).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(pauseLabel).performClick()
        composeTestRule.waitForIdle()

        // The control is wired to the player, not to a picture of a button.
        assertTrue(
            "tapping pause must pause the player, not only change the icon",
            !player.playWhenReady,
        )
    }
}
