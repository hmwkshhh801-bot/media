package com.example.wasaeti

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.wasaeti.ui.navigation.MediaBottomBar
import com.example.wasaeti.ui.theme.MediaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * His tests 3 and 12, on a real Android runtime: move between every section, again and
 * again, and see whether the app keeps up and keeps its place.
 *
 * The bar is rendered on its own, so this needs no Hilt graph and no data on the phone.
 * What it proves is the navigation itself - every destination is reachable, the right one
 * is reported every time, and a hundred moves do not slow down or leave the bar in a
 * broken state. It does not prove what each screen draws; that is said plainly rather than
 * assumed.
 */
@RunWith(AndroidJUnit4::class)
class NavigationStressTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun everySectionIsReachableAndRepeatedNavigationKeepsUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val labels = listOf(
            "videos" to R.string.nav_videos,
            "photos" to R.string.nav_photos,
            "music" to R.string.nav_music,
            "vault" to R.string.nav_vault,
        )
        var current by mutableStateOf("videos")
        val moves = mutableListOf<String>()

        composeTestRule.setContent {
            MediaTheme {
                MediaBottomBar(
                    currentRoute = current,
                    onNavigate = { route ->
                        current = route
                        moves.add(route)
                    },
                )
            }
        }

        // One pass over every section, then the same pass twenty five times: a hundred
        // moves in all, which is what "repeated navigation" means on a phone in his hand.
        val started = System.nanoTime()
        repeat(25) {
            labels.forEach { (route, labelRes) ->
                composeTestRule.onNodeWithText(context.getString(labelRes)).performClick()
                composeTestRule.waitForIdle()
                composeTestRule.onNodeWithText(context.getString(labelRes)).assertIsDisplayed()
                assertEquals("the bar must report the section that was tapped", route, current)
            }
        }
        val elapsedMs = (System.nanoTime() - started) / 1_000_000

        assertEquals("every move must be reported once", 100, moves.size)
        // A hundred moves through the bar is a few frames each; if it takes longer than
        // ten seconds something is being rebuilt on every tap and he would feel it.
        assertTrue("a hundred section moves took ${elapsedMs}ms", elapsedMs < 10_000)
    }
}
