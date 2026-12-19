package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.google.firebase.FirebaseApp
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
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
        composeRule.onNodeWithTag("vault_tab_notes").assertIsDisplayed()
        composeRule.onNodeWithTag("my_active_status_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("post_note_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_hangout").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_real_music_button").assertIsDisplayed()
        composeRule.onNodeWithTag("upload_song_button").assertIsDisplayed()
        composeRule.onNodeWithTag("share_playlist_chat_button").assertIsDisplayed()
        composeRule.onNodeWithTag("share_soundtrip_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chill_music_section").assertIsDisplayed()
        composeRule.onNodeWithTag("hangout_lazy_column").performScrollToNode(hasTestTag("live_stream_room_card"))
        composeRule.onNodeWithTag("live_stream_room_card").assertIsDisplayed()
        composeRule.onNodeWithTag("live_stream_toggle_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_chat").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("my_active_status_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_post_note_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_attach_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_quick_camera").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_crew").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guest_sign_in_button").assertIsDisplayed()
        composeRule.onNodeWithTag("crew_lazy_column").performScrollToNode(hasTestTag("account_profile_card"))
        composeRule.onNodeWithTag("account_profile_card").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_account_button").assertIsDisplayed()
        composeRule.onNodeWithTag("crew_change_status_button").assertIsDisplayed()
        composeRule.onNodeWithTag("crew_lazy_column").performScrollToNode(hasTestTag("app_settings_card"))
        composeRule.onNodeWithTag("app_settings_card").assertIsDisplayed()
        composeRule.onNodeWithTag("ui_scale_slider").assertIsDisplayed()

        // Test global top-right profile trigger -> Profile Hub -> Organized Settings
        composeRule.onNodeWithTag("top_right_profile_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_hub_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_edit_profile_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_settings_gear_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("organized_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_bg_color_row").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_ui_size_row").assertIsDisplayed()
    }
}
