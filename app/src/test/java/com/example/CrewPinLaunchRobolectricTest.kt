package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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

        // Launch opens directly to full-width Chat with compact crew switcher chip and Quick Jump search
        composeRule.onNodeWithTag("crew_switcher_chip").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crew_switcher_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("crew_switcher_add_button").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_jump_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_jump_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_jump_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_jump_dialog").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("my_active_status_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_post_note_chip").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("instagram_note_composer").assertIsDisplayed()
        composeRule.onNodeWithTag("note_tool_music").assertIsDisplayed()
        composeRule.onNodeWithTag("note_tool_tag").assertIsDisplayed()
        composeRule.onNodeWithTag("note_tool_status").assertIsDisplayed()
        composeRule.onNodeWithTag("note_composer_close_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chat_attach_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_quick_camera").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_lazy_column").performScrollToNode(hasTestTag("chat_date_divider"))
        composeRule.onAllNodesWithTag("chat_date_divider").onFirst().assertIsDisplayed()

        composeRule.onNodeWithTag("nav_map").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_map").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_vault").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vault_tab_notes").assertIsDisplayed()
        composeRule.onNodeWithTag("my_active_status_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("post_note_button").assertIsDisplayed()
        composeRule.onNodeWithTag("vault_lazy_column").performScrollToNode(hasTestTag("vault_add_reaction_button"))
        composeRule.onAllNodesWithTag("vault_add_reaction_button").onFirst().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vault_reaction_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("vault_reaction_picker_done").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vault_tab_memes").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vault_add_fab").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_meme_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("meme_mode_sticker").assertIsDisplayed()
        composeRule.onNodeWithTag("meme_mode_photo").assertIsDisplayed()
        composeRule.onNodeWithTag("meme_mode_gif").assertIsDisplayed()
        composeRule.onNodeWithTag("meme_title_input").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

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

        composeRule.onNodeWithTag("nav_crew").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guest_sign_in_button").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_controls_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crew_admin_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_save_server_button").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close admin controls").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crew_lazy_column").performScrollToNode(hasTestTag("crew_rituals_card"))
        composeRule.onNodeWithTag("crew_rituals_card").assertIsDisplayed()
        composeRule.onNodeWithTag("streak_check_in_button").assertIsDisplayed()
        composeRule.onNodeWithTag("crew_bingo_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("open_weekly_recap_button").assertIsDisplayed()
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
        composeRule.onNodeWithText("Update status…").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_edit_profile_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_settings_gear_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("organized_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_bg_color_row").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_accent_color_row").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_ui_size_row").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_navigation_row").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("navigation_customizer_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("save_navigation_button").assertIsDisplayed()
    }
}
