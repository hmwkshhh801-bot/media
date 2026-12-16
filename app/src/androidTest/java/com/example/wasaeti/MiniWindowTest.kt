package com.example.wasaeti

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.wasaeti.ui.player.MiniPlayerWindow
import com.example.wasaeti.ui.theme.MediaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * His small window, on a real Android runtime: it is there, it can be moved, and the close
 * control really reports itself instead of being a picture of a button.
 *
 * The film is a real player with nothing loaded, so this proves the window and its wiring,
 * not decoding. What it cannot prove is how the window feels under his finger.
 */
@RunWith(AndroidJUnit4::class)
class MiniWindowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun theWindowShowsMovesAndCloses() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        lateinit var player: ExoPlayer
        instrumentation.runOnMainSync { player = ExoPlayer.Builder(context).build() }
        var closed = false
        var restored = false

        composeTestRule.setContent {
            MediaTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    MiniPlayerWindow(
                        player = player,
                        title = "Khamsen.E14.mp4",
                        onRestore = { restored = true },
                        onClose = { closed = true },
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // It is on screen with its own controls.
        val playLabel = context.getString(R.string.cd_play)
        composeTestRule.onNodeWithContentDescription(playLabel).assertIsDisplayed()

        // One finger moves it, and moving it does not remove it.
        composeTestRule.onNodeWithContentDescription(playLabel).performTouchInput {
            swipe(start = center, end = center.copy(x = center.x - 120f, y = center.y - 120f), durationMillis = 300)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription(playLabel).assertIsDisplayed()

        // Close reports itself.
        val closeLabel = context.getString(R.string.player_close_float)
        composeTestRule.onNodeWithContentDescription(closeLabel).performClick()
        composeTestRule.waitForIdle()
        assertTrue("the close control must report itself", closed)
        assertTrue("tapping the picture is what restores it, not the close", !restored)
    }
}
