package com.example.data.local

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale
import kotlin.math.ceil

const val USERNAME_CHANGE_COOLDOWN_DAYS = 30L
const val USERNAME_CHANGE_COOLDOWN_MS = USERNAME_CHANGE_COOLDOWN_DAYS * 24L * 60L * 60L * 1000L
const val MAX_BIO_LENGTH = 80
const val MAX_DISPLAY_NAME_LENGTH = 30
const val MIN_USERNAME_LENGTH = 3
const val MAX_USERNAME_LENGTH = 20

private val USERNAME_REGEX = Regex("^[a-z0-9_]{3,20}$")

enum class UserGender(
    val storageKey: String,
    val label: String,
    val suggestedAvatarChoice: String
) {
    MALE("MALE", "Male", "blue"),
    FEMALE("FEMALE", "Female", "purple"),
    OTHER("OTHER", "Other", "blue"),
    PREFER_NOT_TO_SAY("PREFER_NOT_TO_SAY", "Prefer not to say", "blue");

    companion object {
        fun fromStorageKey(raw: String?): UserGender? {
            if (raw.isNullOrBlank()) return null
            val normalized = raw.trim().uppercase(Locale.US)
            return entries.firstOrNull { it.storageKey == normalized }
        }
    }
}

enum class AvatarChoice(val key: String, val label: String) {
    BLUE("blue", "Blue"),
    PURPLE("purple", "Purple"),
    GOOGLE("google", "My photo");

    companion object {
        fun fromKey(raw: String?): AvatarChoice = when (raw?.trim()?.lowercase(Locale.US)) {
            "purple" -> PURPLE
            "google" -> GOOGLE
            else -> BLUE
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PublicProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarChoice: String = "blue",
    val photoUrl: String? = null,
    val bio: String = "",
    val gender: String? = null,
    val showGender: Boolean = false,
    val visibleToUids: List<String> = emptyList(),
    val crewIds: List<String> = emptyList(),
    val statusText: String = "",
    val isOnline: Boolean = false,
    val lastSeenAtMs: Long = 0L,
    val streakCount: Long = 0L,
    val listeningTrack: String? = null,
    val listeningArtist: String? = null,
    val listeningArtworkUrl: String? = null,
    val listeningActive: Boolean = false,
    val sharingLocation: Boolean = false,
    val locationExpiresAtMs: Long? = null,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val joinedAtMs: Long
        get() = joinedAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class MemberProfileTarget(
    val userId: String = "",
    val fallbackName: String = "",
    val fallbackEmoji: String = "😄",
    val fallbackAvatarChoice: String = "",
    val fallbackPhotoUrl: String? = null,
    val originScreen: String = ""
)

sealed class UsernameValidationResult {
    data object Valid : UsernameValidationResult()
    data class Invalid(val message: String) : UsernameValidationResult()
}

fun normalizeUsernameInput(raw: String): String =
    raw.trim().removePrefix("@").lowercase(Locale.US)

fun validateUsername(raw: String): UsernameValidationResult {
    val clean = normalizeUsernameInput(raw)
    return when {
        clean.isEmpty() -> UsernameValidationResult.Invalid("Choose a username.")
        clean.length < MIN_USERNAME_LENGTH ->
            UsernameValidationResult.Invalid("Use at least $MIN_USERNAME_LENGTH characters.")
        clean.length > MAX_USERNAME_LENGTH ->
            UsernameValidationResult.Invalid("Use at most $MAX_USERNAME_LENGTH characters.")
        !USERNAME_REGEX.matches(clean) ->
            UsernameValidationResult.Invalid("Use lowercase letters, numbers, and underscores only.")
        else -> UsernameValidationResult.Valid
    }
}

fun isValidUsername(raw: String): Boolean = validateUsername(raw) is UsernameValidationResult.Valid

fun validateDisplayName(raw: String): String? {
    val clean = raw.trim()
    return when {
        clean.isEmpty() -> "Display name can't be empty."
        clean.length > MAX_DISPLAY_NAME_LENGTH -> "Keep display name to $MAX_DISPLAY_NAME_LENGTH characters or fewer."
        else -> null
    }
}

fun validateBio(raw: String): String? =
    if (raw.length > MAX_BIO_LENGTH) "Keep bio to $MAX_BIO_LENGTH characters or fewer." else null

fun suggestAvatarForGender(gender: UserGender?): AvatarChoice = when (gender) {
    UserGender.FEMALE -> AvatarChoice.PURPLE
    UserGender.MALE, UserGender.OTHER, UserGender.PREFER_NOT_TO_SAY, null -> AvatarChoice.BLUE
}

/**
 * Returns remaining whole days before the user can change their username again (0 if unlocked).
 */
fun daysUntilUsernameChange(
    lastChangedAtMs: Long,
    nowMs: Long = System.currentTimeMillis()
): Int {
    if (lastChangedAtMs <= 0L) return 0
    val elapsed = nowMs - lastChangedAtMs
    if (elapsed >= USERNAME_CHANGE_COOLDOWN_MS) return 0
    val remainingMs = USERNAME_CHANGE_COOLDOWN_MS - elapsed
    return ceil(remainingMs.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toInt().coerceAtLeast(1)
}

/**
 * Masks an email for UI display, e.g. "hotline@gmail.com" -> "hot***@gmail.com".
 */
fun maskEmail(email: String?): String {
    val clean = email?.trim().orEmpty()
    val at = clean.indexOf('@')
    if (at <= 0 || at >= clean.lastIndex) return clean
    val local = clean.substring(0, at)
    val domain = clean.substring(at)
    val visible = when {
        local.length <= 1 -> local
        local.length <= 3 -> local.take(1)
        else -> local.take(3)
    }
    return "$visible***$domain"
}

/**
 * Checks whether a viewer shares a crew with a target member AND the target opted into showing gender.
 */
fun canViewMemberGender(
    isOwner: Boolean,
    showGender: Boolean,
    sharesCrew: Boolean
): Boolean = isOwner || (showGender && sharesCrew)

/**
 * Mutual block filter: hides items authored by anyone I blocked OR anyone who blocked me.
 */
fun isHiddenByBlock(
    authorUserId: String,
    currentUserId: String,
    myBlockedUids: Set<String>,
    blockedMeUids: Set<String>
): Boolean {
    if (authorUserId.isBlank() || authorUserId == currentUserId) return false
    return authorUserId in myBlockedUids || authorUserId in blockedMeUids
}

fun formatRelativeShort(tsMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (tsMs <= 0L) return ""
    val diff = (nowMs - tsMs).coerceAtLeast(0L)
    val mins = diff / 60_000L
    val hours = diff / 3_600_000L
    val days = diff / 86_400_000L
    return when {
        mins < 1L -> "Just now"
        mins < 60L -> "${mins}m ago"
        hours < 24L -> "${hours}h ago"
        days == 1L -> "Yesterday"
        days < 7L -> "${days}d ago"
        else -> "${days / 7L}w ago"
    }
}

const val PRESENCE_ONLINE_WINDOW_MS: Long = 180_000L

/**
 * Returns true only when the user explicitly has isOnline=true AND their heartbeat
 * timestamp is within [windowMs] (allowing slight forward clock skew between devices).
 */
fun isPresenceActuallyOnline(
    isOnline: Boolean,
    lastSeenAtMs: Long,
    nowMs: Long = System.currentTimeMillis(),
    windowMs: Long = PRESENCE_ONLINE_WINDOW_MS
): Boolean {
    if (!isOnline || lastSeenAtMs <= 0L) return false
    val ageMs = nowMs - lastSeenAtMs
    return ageMs in -60_000L..windowMs
}

fun formatLastSeen(isOnline: Boolean, lastSeenAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (isPresenceActuallyOnline(isOnline, lastSeenAtMs, nowMs)) return "online now"
    val rel = formatRelativeShort(lastSeenAtMs, nowMs)
    return if (rel.isBlank()) "offline" else "last seen $rel"
}
