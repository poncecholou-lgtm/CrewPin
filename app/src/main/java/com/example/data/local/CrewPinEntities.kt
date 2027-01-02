package com.example.data.local

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PingKind {
    LIVE_OUT,
    COME_THROUGH,
    HOME_SAFE
}

enum class SpotCategory(val label: String, val emoji: String) {
    CAFE("Café", "☕"),
    FOOD("Food", "🍜"),
    HANGOUT("Hangout", "📍"),
    AVOID("Never Again", "🚫")
}

enum class ChatKind {
    TEXT,
    HOME_SAFE,
    COME_THROUGH,
    MEMORY,
    JAM,
    MOVIE,
    EXPENSE
}

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val usernameChangedAtMs: Long = 0L,
    val displayName: String = "You",
    val emoji: String = "😎",
    val bio: String = "",
    val gender: String? = null,
    val showGender: Boolean = false,
    val avatarChoice: String = "",
    val photoUrl: String? = null,
    val email: String? = null,
    val activeCrewId: String? = null,
    val blockedUids: List<String> = emptyList(),
    val mutedUids: List<String> = emptyList(),
    val theme: String? = null,
    val themeTransition: String? = null,
    val themePicked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CrewDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "My Crew",
    val inviteCode: String = "",
    val currencySymbol: String = "$",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val bannedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val nickname: String = "",
    val emoji: String = "😄",
    val roleTag: String = "Crew",
    val colorIndex: Int = 0,
    val selfFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class LocationPingEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val friendName: String = "",
    val emoji: String = "📍",
    val statusText: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val mapX: Double = 0.5,
    val mapY: Double = 0.5,
    val kind: String = PingKind.LIVE_OUT.name,
    val expiresAtMs: Long? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val pingKind: PingKind
        get() = enumValues<PingKind>().firstOrNull { it.name == kind } ?: PingKind.LIVE_OUT

    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class SpotEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = SpotCategory.HANGOUT.name,
    val note: String = "",
    val rating: Long = 5L,
    val addedBy: String = "You",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val mapX: Double = 0.5,
    val mapY: Double = 0.5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val spotCategory: SpotCategory
        get() = enumValues<SpotCategory>().firstOrNull { it.name == category } ?: SpotCategory.HANGOUT

    @get:Exclude
    val ratingInt: Int
        get() = rating.toInt().coerceIn(1, 5)

    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class MemoryEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val story: String = "",
    val photoUri: String? = null,
    val thumbUri: String? = null,
    val locationLabel: String = "",
    val tag: String = "#CoreMemory",
    val addedBy: String = "You",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val mapX: Double = 0.5,
    val mapY: Double = 0.5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class QuoteEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quoteText: String = "",
    val speakerName: String = "",
    val contextNote: String = "",
    val locationLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class InsideJokeEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val backstory: String = "",
    val thumbUri: String? = null,
    val startedBy: String = "Crew",
    val useCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class TimeCapsuleEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val photoUri: String? = null,
    val thumbUri: String? = null,
    val createdBy: String = "You",
    val unlockAtMs: Long = 0L,
    val opened: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class JamTrackEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val artist: String = "",
    val addedBy: String = "You",
    val mood: String = "Chill",
    val linkUrl: String = "",
    val votes: Long = 1L,
    val playing: Boolean = false,
    val sessionName: String = "Main Jam",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class MovieNightEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val genre: String = "Comedy",
    val platform: String = "Netflix",
    val suggestedBy: String = "You",
    val votes: Long = 1L,
    val scheduledAtMs: Long? = null,
    val watched: Boolean = false,
    val rating: Long = 0L,
    val crewReview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val ratingInt: Int
        get() = rating.toInt().coerceIn(0, 5)

    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class PollEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val voteCounts: List<Long> = emptyList(),
    val createdBy: String = "You",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val totalVotes: Int
        get() = voteCounts.sumOf { it.toInt() }

    @get:Exclude
    val safeVoteCounts: List<Int>
        get() = List(options.size) { index -> voteCounts.getOrElse(index) { 0L }.toInt() }

    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class CountdownEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val emoji: String = "🎉",
    val targetAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class CrewMessageEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderName: String = "",
    val senderEmoji: String = "😄",
    val content: String = "",
    val thumbUri: String? = null,
    val kind: String = ChatKind.TEXT.name,
    val refLabel: String = "",
    val reactions: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val replyToId: String? = null,
    val replyToSender: String? = null,
    val replyToPreview: String? = null,
    val pinned: Boolean = false,
    val pinnedBy: String? = null,
    val pinnedAtMs: Long? = null
) {
    @get:Exclude
    val hasReply: Boolean
        get() = !replyToId.isNullOrBlank() || !replyToSender.isNullOrBlank()

    @get:Exclude
    val chatKind: ChatKind
        get() = enumValues<ChatKind>().firstOrNull { it.name == kind } ?: ChatKind.TEXT

    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L

    @get:Exclude
    val updatedAtMs: Long
        get() = updatedAt?.toDate()?.time ?: 0L

    @get:Exclude
    val isEdited: Boolean
        get() = updatedAtMs > createdAtMs + 2_000L
}

@Keep
@IgnoreExtraProperties
data class TypingStatusDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val isTyping: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val updatedAtMs: Long
        get() = updatedAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class ReadReceiptDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val lastReadAtMs: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val updatedAtMs: Long
        get() = updatedAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class ExpenseEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val paidBy: String = "",
    val amount: Double = 0.0,
    val splitAmong: List<String> = emptyList(),
    val linkedPlace: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class ArcadeScoreDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val bestReflexMs: Long = 0L,
    val bestMatchMoves: Int = 0,
    val bestMatchSeconds: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val updatedAtMs: Long
        get() = updatedAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class ArcadeRoundDoc(
    @DocumentId val id: String = "",
    val roundId: Int = 0,
    val promptIndex: Int = 0,
    val deckSeed: Long = 1L,
    val revealed: Boolean = false,
    val promptId: String = "",
    val promptText: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val updatedAtMs: Long
        get() = updatedAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class ArcadeVoteDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roundId: Int = 0,
    val targetName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val updatedAtMs: Long
        get() = updatedAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class MostLikelyQuestionDoc(
    @DocumentId val id: String = "",
    val text: String = "",
    val createdBy: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L

    @get:Exclude
    val updatedAtMs: Long
        get() = updatedAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class PickWheelChoiceDoc(
    @DocumentId val id: String = "",
    val tab: String = "eat",
    val label: String = "",
    val emoji: String = "",
    val createdBy: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMs: Long
        get() = createdAt?.toDate()?.time ?: 0L

    @get:Exclude
    val updatedAtMs: Long
        get() = updatedAt?.toDate()?.time ?: 0L
}

