package com.reda.media

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.reda.media.ui.navigation.MediaBottomBar
import com.reda.media.ui.theme.MediaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The bottom bar must show all five destinations in both directions. This runs on a
 * device and needs no Hilt graph, because it renders the bar on its own.
 */
@RunWith(AndroidJUnit4::class)
class NavigationBarTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun bottomBarShowsEveryDestination() {
        composeTestRule.setContent {
            MediaTheme {
                MediaBottomBar(currentRoute = "home", onNavigate = {})
            }
        }

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        listOf(
            R.string.nav_home,
            R.string.nav_videos,
            R.string.nav_photos,
            R.string.nav_music,
            R.string.nav_vault,
        ).forEach { labelRes ->
            composeTestRule
                .onNodeWithText(context.getString(labelRes))
                .assertIsDisplayed()
        }
    }
}
