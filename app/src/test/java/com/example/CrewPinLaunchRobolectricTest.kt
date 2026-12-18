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
@Config(sdk = [36])
class CrewPinLaunchRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun clearFirebaseAppsToSimulateMissingGoogleServices() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        FirebaseApp.getApps(ctx).toList().forEach { app ->
            runCatching { app.delete() }
        }
    }

    @Test
    fun appLaunchesWithoutFirebaseAndGuestModeNavigatesAllTabs() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guest_mode_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_map").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_vault").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hangout").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_real_music_button").assertIsDisplayed()
        composeRule.onNodeWithTag("share_soundtrip_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_chat").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_crew").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guest_sign_in_button").assertIsDisplayed()
    }
}
