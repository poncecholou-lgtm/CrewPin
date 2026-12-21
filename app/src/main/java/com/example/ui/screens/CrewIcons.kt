package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Default profile avatars shown whenever a user has no custom profile photo.
 * Round variants are used for circular avatar slots; 512px variants are kept for
 * the profile screen and uploads.
 */
enum class DefaultAvatar(
    val prefKey: String,
    val label: String,
    @param:DrawableRes val roundRes: Int,
    @param:DrawableRes val squareRes: Int
) {
    BLUE("blue", "Blue", R.drawable.avatar_blue_round, R.drawable.avatar_blue_512),
    PURPLE("purple", "Purple", R.drawable.avatar_purple_round, R.drawable.avatar_purple_512)
}

/**
 * Deterministically picks a default avatar from an explicit user choice ("blue" / "purple")
 * or a stable FNV-1a hash of the user ID (falling back to display name if ID is blank).
 */
fun resolveDefaultAvatar(
    userId: String = "",
    fallbackName: String = "",
    preferred: String = ""
): DefaultAvatar {
    return when (preferred.trim().lowercase()) {
        DefaultAvatar.BLUE.prefKey -> DefaultAvatar.BLUE
        DefaultAvatar.PURPLE.prefKey -> DefaultAvatar.PURPLE
        else -> {
            val seed = userId.trim().ifBlank { fallbackName.trim() }
            if (seed.isEmpty()) DefaultAvatar.BLUE
            else {
                var hash = 0x811c9dc5u
                for (ch in seed) {
                    hash = hash xor ch.code.toUInt()
                    hash *= 0x01000193u
                }
                if ((hash and 1u) == 0u) DefaultAvatar.BLUE else DefaultAvatar.PURPLE
            }
        }
    }
}

/**
 * Maps every Lucide outline icon name (matching app/src/main/assets/icons/<name>.svg)
 * to its compiled Android Vector Drawable resource for zero-overhead currentColor tinting.
 */
@DrawableRes
fun crewIconDrawable(name: String): Int = when (name) {
    // Navigation
    "nav-chat" -> R.drawable.ic_crew_nav_chat
    "nav-map" -> R.drawable.ic_crew_nav_map
    "nav-music" -> R.drawable.ic_crew_nav_music
    "nav-vault" -> R.drawable.ic_crew_nav_vault
    "nav-crew" -> R.drawable.ic_crew_nav_crew

    // Actions
    "add" -> R.drawable.ic_crew_add
    "search" -> R.drawable.ic_crew_search
    "send" -> R.drawable.ic_crew_send
    "voice" -> R.drawable.ic_crew_voice
    "camera" -> R.drawable.ic_crew_camera
    "attach" -> R.drawable.ic_crew_attach
    "check" -> R.drawable.ic_crew_check
    "close" -> R.drawable.ic_crew_close
    "back" -> R.drawable.ic_crew_back
    "more" -> R.drawable.ic_crew_more
    "chevron-right" -> R.drawable.ic_crew_chevron_right
    "chevron-down" -> R.drawable.ic_crew_chevron_down
    "share" -> R.drawable.ic_crew_share
    "copy" -> R.drawable.ic_crew_copy
    "qr" -> R.drawable.ic_crew_qr
    "delete" -> R.drawable.ic_crew_delete
    "edit" -> R.drawable.ic_crew_edit
    "invite-link" -> R.drawable.ic_crew_invite_link
    "undo" -> R.drawable.ic_crew_undo
    "reply" -> R.drawable.ic_crew_reply

    // Status and map
    "im-out" -> R.drawable.ic_crew_im_out
    "home-safe" -> R.drawable.ic_crew_home_safe
    "live" -> R.drawable.ic_crew_live
    "meetup-pin" -> R.drawable.ic_crew_meetup_pin
    "my-location" -> R.drawable.ic_crew_my_location

    // Music
    "listening" -> R.drawable.ic_crew_listening
    "play" -> R.drawable.ic_crew_play
    "pause" -> R.drawable.ic_crew_pause
    "song" -> R.drawable.ic_crew_song
    "playlist" -> R.drawable.ic_crew_playlist
    "shuffle" -> R.drawable.ic_crew_shuffle
    "volume" -> R.drawable.ic_crew_volume

    // Features
    "plan" -> R.drawable.ic_crew_plan
    "poll" -> R.drawable.ic_crew_poll
    "bills" -> R.drawable.ic_crew_bills
    "bingo" -> R.drawable.ic_crew_bingo
    "recap" -> R.drawable.ic_crew_recap
    "quotes" -> R.drawable.ic_crew_quotes
    "memories" -> R.drawable.ic_crew_memories
    "movies" -> R.drawable.ic_crew_movies
    "pin-message" -> R.drawable.ic_crew_pin_message
    "save" -> R.drawable.ic_crew_save
    "reaction-add" -> R.drawable.ic_crew_reaction_add
    "like" -> R.drawable.ic_crew_like

    // Settings and account
    "settings" -> R.drawable.ic_crew_settings
    "appearance" -> R.drawable.ic_crew_appearance
    "admin" -> R.drawable.ic_crew_admin
    "leave" -> R.drawable.ic_crew_leave
    "notifications" -> R.drawable.ic_crew_notifications
    "profile" -> R.drawable.ic_crew_profile
    "hide" -> R.drawable.ic_crew_hide
    "dark" -> R.drawable.ic_crew_dark
    "light" -> R.drawable.ic_crew_light
    "refresh" -> R.drawable.ic_crew_refresh
    "lock" -> R.drawable.ic_crew_lock
    "timer" -> R.drawable.ic_crew_timer
    "time" -> R.drawable.ic_crew_time

    // Feedback
    "warning" -> R.drawable.ic_crew_warning
    "info" -> R.drawable.ic_crew_info
    "success" -> R.drawable.ic_crew_success
    "offline" -> R.drawable.ic_crew_offline
    "download" -> R.drawable.ic_crew_download
    "upload" -> R.drawable.ic_crew_upload

    else -> R.drawable.ic_crew_info
}

/**
 * Renders one of the bundled 1.75px Lucide outline icons by name, tinted like CSS currentColor.
 * Use 24.dp in headers and 20.dp in the bottom navigation bar.
 */
@Composable
fun CrewIcon(
    name: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current
) {
    Icon(
        painter = painterResource(id = crewIconDrawable(name)),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size)
    )
}
