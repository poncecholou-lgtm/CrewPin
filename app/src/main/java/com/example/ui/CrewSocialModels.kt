package com.example.ui

import com.example.data.local.CrewMessageEntity
import com.example.data.local.LocationPingEntity
import com.example.data.local.PublicProfileDoc

data class CrewBadge(
    val id: String,
    val label: String,
    val description: String,
    val iconName: String,
    val earned: Boolean,
    val tone: String // "purple", "yellow", "pink", "mint"
)

data class CrewLeaderboardEntry(
    val userId: String,
    val name: String,
    val emoji: String,
    val streakDays: Int,
    val messageCount: Int,
    val checkInCount: Int,
    val isMe: Boolean,
    val rank: Int,
    val score: Int
)

fun computeCrewLeaderboard(state: CrewPinUiState): List<CrewLeaderboardEntry> {
    val myUid = state.currentUserId
    val myName = state.settings.myName.ifBlank { "You" }
    val myEmoji = state.settings.myEmoji.ifBlank { "😎" }

    val msgCountByUid = state.chatMessages
        .filterNot { it.refLabel.startsWith("STATUS:") || it.refLabel.startsWith("NOTE:") }
        .groupingBy { it.userId.ifBlank { it.senderName } }
        .eachCount()

    val msgCountByName = state.chatMessages
        .filterNot { it.refLabel.startsWith("STATUS:") || it.refLabel.startsWith("NOTE:") }
        .groupingBy { it.senderName.lowercase() }
        .eachCount()

    val pingCountByUid = state.pings.groupingBy { it.userId }.eachCount()
    val pingCountByName = state.pings.groupingBy { it.friendName.lowercase() }.eachCount()

    data class RawRow(
        val key: String,
        val userId: String,
        val name: String,
        val emoji: String,
        val streakDays: Int,
        val messageCount: Int,
        val checkInCount: Int,
        val isMe: Boolean
    )

    val seenNames = mutableSetOf<String>()
    val seenUids = mutableSetOf<String>()
    val rawRows = mutableListOf<RawRow>()

    // 1. Current user
    val myMsgs = (msgCountByUid[myUid] ?: 0).coerceAtLeast(msgCountByName[myName.lowercase()] ?: 0)
    val myPings = (pingCountByUid[myUid] ?: 0).coerceAtLeast(pingCountByName[myName.lowercase()] ?: 0)
    rawRows += RawRow(
        key = myUid.ifBlank { myName.lowercase() },
        userId = myUid,
        name = myName,
        emoji = myEmoji,
        streakDays = state.settings.streakCount.coerceAtLeast(0),
        messageCount = myMsgs,
        checkInCount = myPings,
        isMe = true
    )
    if (myUid.isNotBlank()) seenUids += myUid
    seenNames += myName.lowercase()

    // 2. Active crew members from publicProfiles
    val crewId = state.activeCrew?.id.orEmpty()
    val crewMemberUids = state.activeCrew?.memberUids?.toSet().orEmpty()
    val relevantProfiles: List<PublicProfileDoc> = state.publicProfiles.filter { p ->
        p.userId != myUid &&
            p.userId !in seenUids &&
            !state.isHiddenMember(p.userId) &&
            (p.userId in crewMemberUids || (crewId.isNotBlank() && crewId in p.crewIds))
    }
    relevantProfiles.forEach { p ->
        val cleanName = p.displayName.ifBlank { "Member" }
        val msgs = (msgCountByUid[p.userId] ?: 0).coerceAtLeast(msgCountByName[cleanName.lowercase()] ?: 0)
        val pings = (pingCountByUid[p.userId] ?: 0).coerceAtLeast(pingCountByName[cleanName.lowercase()] ?: 0)
        rawRows += RawRow(
            key = p.userId,
            userId = p.userId,
            name = cleanName,
            emoji = "😄",
            streakDays = p.streakCount.toInt().coerceAtLeast(0),
            messageCount = msgs,
            checkInCount = pings,
            isMe = false
        )
        seenUids += p.userId
        seenNames += cleanName.lowercase()
    }

    // 3. Roster friends not already matched by publicProfiles (e.g., guest/demo friends)
    state.friends.forEach { f ->
        val keyName = f.name.lowercase()
        if (keyName !in seenNames && f.userId !in seenUids) {
            val msgs = msgCountByName[keyName] ?: 0
            val pings = pingCountByName[keyName] ?: 0
            rawRows += RawRow(
                key = f.id,
                userId = f.userId,
                name = f.name,
                emoji = f.emoji.ifBlank { "😄" },
                streakDays = 0,
                messageCount = msgs,
                checkInCount = pings,
                isMe = false
            )
            seenNames += keyName
        }
    }

    return rawRows
        .sortedWith(
            compareByDescending<RawRow> { it.streakDays }
                .thenByDescending { it.streakDays * 10 + it.checkInCount * 4 + it.messageCount }
                .thenBy { it.name.lowercase() }
        )
        .mapIndexed { idx, r ->
            CrewLeaderboardEntry(
                userId = r.userId,
                name = r.name,
                emoji = r.emoji,
                streakDays = r.streakDays,
                messageCount = r.messageCount,
                checkInCount = r.checkInCount,
                isMe = r.isMe,
                rank = idx + 1,
                score = r.streakDays * 10 + r.checkInCount * 4 + r.messageCount
            )
        }
}

fun computeMyCrewBadges(state: CrewPinUiState): List<CrewBadge> {
    val myUid = state.currentUserId
    val myNameLower = state.settings.myName.lowercase()
    val streak = state.settings.streakCount
    val myMsgs = state.chatMessages.count {
        !it.refLabel.startsWith("STATUS:") &&
            !it.refLabel.startsWith("NOTE:") &&
            (it.userId == myUid || it.senderName.equals(myNameLower, ignoreCase = true))
    }
    val myPins = state.pings.count {
        it.userId == myUid || it.friendName.equals(myNameLower, ignoreCase = true)
    }
    val pinnedCount = state.chatMessages.count { it.pinned }
    val bingoChecked = state.settings.bingoCheckedCsv
        .split(",")
        .count { it.trim().toIntOrNull() != null }

    return listOf(
        CrewBadge(
            id = "first_checkin",
            label = "First check-in",
            description = "Started your daily streak",
            iconName = "success",
            earned = streak >= 1,
            tone = "mint"
        ),
        CrewBadge(
            id = "streak_3",
            label = "3-day spark",
            description = "Checked in 3 days in a row",
            iconName = "warning",
            earned = streak >= 3,
            tone = "yellow"
        ),
        CrewBadge(
            id = "streak_7",
            label = "Week warrior",
            description = "Held a 7-day crew streak",
            iconName = "admin",
            earned = streak >= 7,
            tone = "purple"
        ),
        CrewBadge(
            id = "active_voice",
            label = "Active voice",
            description = "Sent 5+ messages in chat",
            iconName = "nav-chat",
            earned = myMsgs >= 5,
            tone = "purple"
        ),
        CrewBadge(
            id = "safe_crew",
            label = "Safe crew",
            description = "Shared a Home Safe or Meetup ping",
            iconName = "nav-map",
            earned = myPins >= 1,
            tone = "mint"
        ),
        CrewBadge(
            id = "curator",
            label = "Pin curator",
            description = "Crew has a pinned chat message",
            iconName = "pin-message",
            earned = pinnedCount >= 1 || bingoChecked >= 3,
            tone = "pink"
        )
    )
}
