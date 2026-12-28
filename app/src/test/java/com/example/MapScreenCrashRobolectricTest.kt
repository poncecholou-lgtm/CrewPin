package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.firebase.FirebaseApp
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class MapScreenCrashRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun clearFirebaseApps() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        FirebaseApp.getApps(ctx).toList().forEach { app ->
            runCatching { app.delete() }
        }
    }

    @Test
    fun switchBetweenTabsAndOpenMapRepeatedlyWithoutCrashing() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("early_dev_notice_got_it_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guest_mode_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Match exact navigation flow: Chat -> Vault -> Music -> Chat -> Vault -> Music -> Map
        composeRule.onNodeWithTag("nav_vault").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hangout").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_chat").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_vault").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hangout").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_map").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crew_osm_map_view").assertIsDisplayed()

        // Re-enter map tab after leaving it (exercises onDetach -> recreate)
        composeRule.onNodeWithTag("nav_vault").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_map").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crew_osm_map_view").assertIsDisplayed()
    }
}
