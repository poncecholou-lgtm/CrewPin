package com.example

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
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
    fun appLaunchesWithoutFirebaseAndHidesGuestOption() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("early_dev_notice_got_it_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("guest_mode_button").assertDoesNotExist()
    }

    @Test
    fun mainAppNavigationAndFeaturesWork() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val guestVm = com.example.ui.CrewPinViewModel(
            repository = null,
            currentUserId = com.example.data.repository.GUEST_USER_ID,
            initialDisplayName = "Guest",
            initialEmail = null,
            guestStore = com.example.data.repository.GuestCrewPinStore("$"),
            prefsRepo = com.example.data.prefs.CrewPreferencesRepository(ctx)
        )
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                com.example.ui.theme.CrewPinTheme {
                    com.example.ui.CrewPinApp(viewModel = guestVm)
                }
            }
        }
        composeRule.waitForIdle()

        // Launch opens directly to full-width Chat with compact crew switcher chip and Quick Jump search
        composeRule.onNodeWithTag("crew_switcher_chip").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crew_switcher_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("crew_switcher_add_button").assertIsDisplayed()
        composeRule.onNodeWithText("1 members").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_jump_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_jump_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_jump_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_jump_dialog").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close Quick Jump").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("my_active_status_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("notes_toggle_row").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("my_active_status_chip").assertDoesNotExist()
        composeRule.onNodeWithTag("notes_toggle_row").performClick()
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

        // Tapping a message bubble shows the quick reaction bar and allows reacting via quick emojis or full picker
        composeRule.onNodeWithTag("chat_lazy_column").performScrollToNode(hasTestTag("chat_message_row_msg1"))
        // Calendar day dividers are displayed in Chat
        composeRule.onAllNodesWithTag("chat_date_divider").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("chat_message_row_msg1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_quick_reaction_bar_msg1").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_more_reactions_msg1").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_emoji_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_picker_emoji_🎉").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_reaction_chip_msg1_🎉").assertIsDisplayed()

        // Holding a member's message opens the action sheet with emoji reactions + admin moderation + delete
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Anyone free for iced coffee before 5?", useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag("chat_message_row_msg1")
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnLongClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("message_action_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("message_action_more_reactions").assertIsDisplayed()
        composeRule.onNodeWithTag("message_action_delete").assertIsDisplayed()
        composeRule.onNodeWithTag("message_action_kick").assertIsDisplayed()
        composeRule.onNodeWithTag("message_action_ban").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        // Send a message as Guest, hold it, and verify Edit + Delete are shown and editing works
        composeRule.onNodeWithTag("crew_chat_input").performTextInput("Quick test ping")
        composeRule.onNodeWithTag("crew_chat_send").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Quick test ping", useUnmergedTree = true)
            .performTouchInput { longClick(durationMillis = 800L) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("message_action_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("message_action_edit").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_message_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_message_input").performTextReplacement("Edited test ping")
        composeRule.onNodeWithTag("edit_message_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Edited test ping").assertIsDisplayed()

        // Holding a member's status chip opens the profile moderation sheet for admin
        composeRule.onNodeWithTag("member_status_chip_Maya").performTouchInput { longClick(durationMillis = 1000L) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("member_action_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("member_action_kick").assertIsDisplayed()
        composeRule.onNodeWithTag("member_action_ban").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_map").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_map").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_vault").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vault_tab_notes").assertIsDisplayed()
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
        composeRule.onNodeWithTag("live_stream_room_card").assertIsDisplayed()
        composeRule.onNodeWithTag("live_stream_toggle_button").assertIsDisplayed()
        composeRule.onNodeWithTag("search_real_music_button").assertIsDisplayed()
        composeRule.onNodeWithTag("upload_song_button").assertIsDisplayed()
        composeRule.onNodeWithTag("share_playlist_chat_button").assertIsDisplayed()
        composeRule.onNodeWithTag("share_soundtrip_button").assertIsDisplayed()

        composeRule.onNodeWithTag("hangout_tab_my_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spotify_library_section").assertIsDisplayed()
        composeRule.onNodeWithTag("hangout_lazy_column").performScrollToNode(hasTestTag("youtube_library_section"))
        composeRule.onNodeWithTag("youtube_library_section").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_crew").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guest_sign_in_button").assertDoesNotExist()
        composeRule.onAllNodes(androidx.compose.ui.test.hasText("Maya"), useUnmergedTree = true)
            .onFirst()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("member_profile_message_button").assertIsDisplayed()
        composeRule.onNodeWithTag("member_profile_plan_button").assertIsDisplayed()
        composeRule.onNodeWithTag("member_profile_share_button").assertIsDisplayed()
        composeRule.onNodeWithTag("member_profile_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crew_lazy_column").performScrollToNode(hasTestTag("crew_rituals_card"))
        composeRule.onNodeWithTag("crew_rituals_card").assertIsDisplayed()
        composeRule.onNodeWithTag("streak_check_in_button").assertIsDisplayed()
        composeRule.onNodeWithTag("crew_lazy_column").performScrollToNode(hasTestTag("open_play_screen_row"))
        composeRule.onNodeWithTag("open_play_screen_row").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crew_play_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("play_open_bingo_row").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crew_bingo_grid").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Done").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("play_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crew_lazy_column").performScrollToNode(hasTestTag("open_weekly_recap_button"))
        composeRule.onNodeWithTag("open_weekly_recap_button").assertIsDisplayed()

        // Test global top-right profile trigger -> Profile Hub (incl. Admin controls) -> Organized Settings
        composeRule.onNodeWithTag("top_right_profile_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_hub_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Update status…").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_edit_profile_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_display_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_bio_input").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_save_changes_button").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_delete_account_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("edit_profile_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_controls_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crew_admin_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_save_server_button").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close admin controls").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_settings_gear_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("organized_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_appearance_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_ui_size_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_navigation_row").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("navigation_customizer_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("save_navigation_button").assertIsDisplayed()
    }
}
