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
import com.example.wasaeti.ui.navigation.MediaDestination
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
        val destinations = MediaDestination.entries
        var current by mutableStateOf(MediaDestination.VIDEOS)
        val moves = mutableListOf<MediaDestination>()

        composeTestRule.setContent {
            MediaTheme {
                MediaBottomBar(
                    currentRoute = current.route,
                    onNavigate = { destination ->
                        current = destination
                        moves.add(destination)
                    },
                )
            }
        }

        // One pass over every section, then the same pass twenty five times: a hundred
        // moves in all, which is what "repeated navigation" means on a phone in his hand.
        // Only the taps are timed: the assertions cost more than the taps on an emulator
        // and timing them would measure the harness, not the app.
        val started = System.nanoTime()
        repeat(25) {
            destinations.forEach { destination ->
                composeTestRule.onNodeWithText(context.getString(destination.labelRes)).performClick()
                composeTestRule.waitForIdle()
            }
        }
        val elapsedMs = (System.nanoTime() - started) / 1_000_000

        // Every section is still on screen after a hundred moves.
        destinations.forEach { destination ->
            composeTestRule.onNodeWithText(context.getString(destination.labelRes)).assertIsDisplayed()
        }

        // The first tap lands on the section already showing, and a tap on the section you
        // are already in is not a move - the bar correctly reports nothing. Every other tap
        // must be reported exactly once.
        assertEquals(
            "every move to a different section must be reported once",
            25 * destinations.size - 1,
            moves.size,
        )
        assertEquals("every section must be reachable", destinations.size, moves.toSet().size)
        // A smoke bound, not a frame-timing measurement: if a hundred taps take longer than
        // twenty seconds on an emulator, something is rebuilding the bar on every tap.
        assertTrue("a hundred section taps took ${elapsedMs}ms", elapsedMs < 20_000)
    }
}
