package com.example.ui.screens

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

/**
 * Pure Kotlin helpers for CrewPin chat fun features:
 * slash-command games, emoji bursts, spoilers, buzzes, This or That, and per-crew chat themes.
 */
sealed interface ChatSlashCommand {
    data class PostMessage(val content: String, val refLabel: String = "") : ChatSlashCommand
    data class ThisOrThat(val optionA: String, val optionB: String) : ChatSlashCommand
    data class StartChess(val opponentName: String) : ChatSlashCommand
}

private val MAGIC_8_BALL_ANSWERS = listOf(
    "It is certain.",
    "Without a doubt.",
    "Yes — definitely!",
    "Looks good to me.",
    "Most likely.",
    "Signs point to yes.",
    "Ask again later.",
    "Better not tell you now.",
    "Cannot predict right now.",
    "Don't count on it.",
    "My reply is no.",
    "Very doubtful."
)

fun parseChatSlashCommand(
    raw: String,
    memberNames: List<String>,
    senderName: String,
    random: Random = Random.Default
): ChatSlashCommand? {
    val trimmed = raw.trim()
    if (!trimmed.startsWith("/")) return null
    val parts = trimmed.split(Regex("\\s+"), limit = 2)
    val cmd = parts[0].lowercase()
    val arg = parts.getOrNull(1)?.trim().orEmpty()

    return when (cmd) {
        "/roll", "/dice" -> {
            val rollMatch = Regex("^(\\d{1,2})d(\\d{1,3})$", RegexOption.IGNORE_CASE).matchEntire(arg)
            val singleSides = arg.toIntOrNull()
            when {
                rollMatch != null -> {
                    val count = rollMatch.groupValues[1].toInt().coerceIn(1, 10)
                    val sides = rollMatch.groupValues[2].toInt().coerceIn(2, 100)
                    val rolls = List(count) { random.nextInt(1, sides + 1) }
                    val total = rolls.sum()
                    ChatSlashCommand.PostMessage(
                        content = "🎲 $senderName rolled ${count}d${sides}: ${rolls.joinToString(" + ")} = $total",
                        refLabel = "GAME"
                    )
                }
                singleSides != null -> {
                    val sides = singleSides.coerceIn(2, 1000)
                    val value = random.nextInt(1, sides + 1)
                    ChatSlashCommand.PostMessage(
                        content = "🎲 $senderName rolled a d$sides and got $value!",
                        refLabel = "GAME"
                    )
                }
                else -> {
                    val value = random.nextInt(1, 7)
                    ChatSlashCommand.PostMessage(
                        content = "🎲 $senderName rolled a $value!",
                        refLabel = "GAME"
                    )
                }
            }
        }

        "/flip", "/coin" -> {
            val side = if (random.nextBoolean()) "Heads" else "Tails"
            ChatSlashCommand.PostMessage(
                content = "🪙 $senderName flipped a coin: $side!",
                refLabel = "GAME"
            )
        }

        "/8ball" -> {
            val answer = MAGIC_8_BALL_ANSWERS[random.nextInt(MAGIC_8_BALL_ANSWERS.size)]
            val body = if (arg.isNotBlank()) {
                "🎱 \"$arg\"\n$answer"
            } else {
                "🎱 $answer"
            }
            ChatSlashCommand.PostMessage(content = body, refLabel = "GAME")
        }

        "/who" -> {
            val pool = memberNames.map { it.trim() }.filter { it.isNotBlank() }.distinct()
                .ifEmpty { listOf(senderName.ifBlank { "You" }) }
            val pick = pool[random.nextInt(pool.size)]
            val body = if (arg.isNotBlank()) {
                "👉 $arg — $pick!"
            } else {
                "👉 Random pick: $pick!"
            }
            ChatSlashCommand.PostMessage(content = body, refLabel = "GAME")
        }

        "/spoiler", "/hide" -> {
            if (arg.isBlank()) return null
            ChatSlashCommand.PostMessage(content = arg, refLabel = SPOILER_REF_LABEL)
        }

        "/buzz", "/poke" -> {
            val target = arg.removePrefix("@").trim().ifBlank { BUZZ_ALL_TARGET }
            ChatSlashCommand.PostMessage(
                content = if (target == BUZZ_ALL_TARGET) {
                    "⚡ $senderName buzzed the whole crew!"
                } else {
                    "⚡ $senderName buzzed $target!"
                },
                refLabel = "$BUZZ_REF_PREFIX${target.take(48)}"
            )
        }

        "/tot", "/thisorthat" -> {
            val split = arg.split("|", " or ", ignoreCase = true)
                .map { it.trim() }
                .filter { it.isNotBlank() }
            if (split.size >= 2) {
                ChatSlashCommand.ThisOrThat(split[0].take(60), split[1].take(60))
            } else null
        }

        "/chess" -> {
            val opponent = arg.removePrefix("@").trim().take(40)
            ChatSlashCommand.StartChess(opponent)
        }

        else -> null
    }
}

const val SPOILER_REF_LABEL = "SPOILER"
const val BUZZ_REF_PREFIX = "BUZZ:"
const val BUZZ_ALL_TARGET = "ALL"
const val TOT_REF_PREFIX = "TOT:"
const val CHESS_REF_PREFIX = "CHESS:"

fun isSpoilerMessage(refLabel: String): Boolean = refLabel == SPOILER_REF_LABEL

fun isBuzzMessage(refLabel: String): Boolean = refLabel.startsWith(BUZZ_REF_PREFIX)

fun buzzTargetName(refLabel: String): String =
    refLabel.removePrefix(BUZZ_REF_PREFIX).trim().ifBlank { BUZZ_ALL_TARGET }

fun isBuzzTargetedAtMe(refLabel: String, myName: String): Boolean {
    if (!isBuzzMessage(refLabel)) return false
    val target = buzzTargetName(refLabel)
    return target.equals(BUZZ_ALL_TARGET, ignoreCase = true) ||
        (myName.isNotBlank() && target.equals(myName.trim(), ignoreCase = true))
}

fun thisOrThatPollId(refLabel: String): String? =
    if (refLabel.startsWith(TOT_REF_PREFIX)) {
        refLabel.removePrefix(TOT_REF_PREFIX).trim().takeIf { it.isNotBlank() }
    } else null

fun chessGameIdFromRef(refLabel: String): String? =
    if (refLabel.startsWith(CHESS_REF_PREFIX)) {
        refLabel.removePrefix(CHESS_REF_PREFIX).trim().takeIf { it.isNotBlank() }
    } else null

fun detectEmojiBurst(text: String): List<String>? {
    val lower = text.lowercase()
    return when {
        lower.contains("happy birthday") -> listOf("🎉", "🎂", "🎈", "🥳", "✨")
        text.contains("🎉") -> listOf("🎉", "🎊", "✨", "🥳")
        text.contains("❤️") || text.contains("❤") -> listOf("❤️", "💕", "💖", "💗")
        else -> null
    }
}

data class CrewChatThemeOption(
    val id: Int,
    val label: String,
    val sunnyTint: Color,
    val midnightTint: Color,
    val swatch: Color
)

val CREW_CHAT_THEMES: List<CrewChatThemeOption> = listOf(
    CrewChatThemeOption(0, "Default", Color.Transparent, Color.Transparent, Color(0xFF94A3B8)),
    CrewChatThemeOption(1, "Sage", Color(0x182E7D52), Color(0x1C22C55E), Color(0xFF22C55E)),
    CrewChatThemeOption(2, "Ocean", Color(0x181D4ED8), Color(0x1C38BDF8), Color(0xFF38BDF8)),
    CrewChatThemeOption(3, "Sunset", Color(0x18EA580C), Color(0x1CFB923C), Color(0xFFFB923C)),
    CrewChatThemeOption(4, "Berry", Color(0x18BE185D), Color(0x1CF472B6), Color(0xFFF472B6)),
    CrewChatThemeOption(5, "Violet", Color(0x186D28D9), Color(0x1CA78BFA), Color(0xFFA78BFA))
)

fun parseCrewThemeMap(csv: String): Map<String, Int> {
    if (csv.isBlank()) return emptyMap()
    return csv.split(",").mapNotNull { entry ->
        val idx = entry.lastIndexOf(':')
        if (idx <= 0) return@mapNotNull null
        val key = entry.substring(0, idx).trim()
        val value = entry.substring(idx + 1).trim().toIntOrNull()
        if (key.isBlank() || value == null) null else key to value.coerceIn(0, CREW_CHAT_THEMES.lastIndex)
    }.toMap()
}

fun putCrewTheme(csv: String, crewId: String, themeIndex: Int): String {
    if (crewId.isBlank()) return csv
    val map = parseCrewThemeMap(csv).toMutableMap()
    map[crewId] = themeIndex.coerceIn(0, CREW_CHAT_THEMES.lastIndex)
    return map.entries.joinToString(",") { "${it.key}:${it.value}" }
}

fun resolveCrewChatTheme(csv: String, crewId: String?): CrewChatThemeOption {
    val idx = if (crewId.isNullOrBlank()) 0 else (parseCrewThemeMap(csv)[crewId] ?: 0)
    return CREW_CHAT_THEMES.getOrElse(idx) { CREW_CHAT_THEMES.first() }
}

data class MentionQuery(
    val atIndex: Int,
    val cursorIndex: Int,
    val query: String
)

data class MentionCandidate(
    val name: String,
    val emoji: String = "😄",
    val userId: String = "",
    val photoUrl: String? = null,
    val avatarChoice: String = "",
    val isOnline: Boolean = false,
    val isSelf: Boolean = false
)

/**
 * Extracts an active `@query` immediately preceding [cursorIndex] when `@` starts at index 0
 * or right after whitespace, returning null for emails or finished mentions.
 */
fun extractActiveMentionQuery(text: String, cursorIndex: Int = text.length): MentionQuery? {
    val safeCursor = cursorIndex.coerceIn(0, text.length)
    val prefix = text.substring(0, safeCursor)
    val atIndex = prefix.lastIndexOf('@')
    if (atIndex < 0) return null
    if (atIndex > 0 && !prefix[atIndex - 1].isWhitespace()) return null
    val tail = prefix.substring(atIndex + 1)
    if (tail.firstOrNull()?.isWhitespace() == true) return null
    if (tail.contains('\n') || tail.length > 40) return null
    return MentionQuery(atIndex = atIndex, cursorIndex = safeCursor, query = tail)
}

fun filterMentionCandidates(
    candidates: List<MentionCandidate>,
    query: String
): List<MentionCandidate> {
    if (query.firstOrNull()?.isWhitespace() == true) return emptyList()
    val filtered = if (query.isEmpty()) {
        candidates
    } else {
        candidates.filter { c ->
            c.name.startsWith(query, ignoreCase = true) ||
                c.name.split(" ").any { part -> part.startsWith(query, ignoreCase = true) }
        }
    }
    return filtered.sortedWith(
        compareBy<MentionCandidate> { it.isSelf }
            .thenByDescending { it.isOnline }
            .thenBy { it.name.lowercase() }
    )
}

fun applyMentionInsertion(
    text: String,
    mention: MentionQuery,
    pickedName: String
): Pair<String, Int> {
    val before = text.substring(0, mention.atIndex)
    val after = text.substring(mention.cursorIndex.coerceIn(mention.atIndex, text.length))
    val insertion = "@${pickedName.trim()} "
    val nextText = before + insertion + after.trimStart(' ', '\t')
    return nextText to (before.length + insertion.length)
}

/**
 * Finds `@MemberName` character ranges inside a chat message using longest-first matching
 * and word boundaries so partial prefixes or email addresses are never mis-highlighted.
 */
fun findMentionSpans(text: String, memberNames: List<String>): List<IntRange> {
    if (!text.contains('@') || memberNames.isEmpty()) return emptyList()
    val sortedNames = memberNames
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }
        .sortedByDescending { it.length }
    if (sortedNames.isEmpty()) return emptyList()

    val spans = mutableListOf<IntRange>()
    var i = 0
    while (i < text.length) {
        if (text[i] == '@' && (i == 0 || text[i - 1].isWhitespace())) {
            val matched = sortedNames.firstOrNull { name ->
                val endIdx = i + 1 + name.length
                endIdx <= text.length &&
                    text.regionMatches(i + 1, name, 0, name.length, ignoreCase = true) &&
                    (endIdx == text.length || !text[endIdx].isLetterOrDigit())
            }
            if (matched != null) {
                val endInclusive = i + matched.length
                spans.add(i..endInclusive)
                i = endInclusive + 1
                continue
            }
        }
        i++
    }
    return spans
}

fun isMessageMentioningName(
    text: String,
    targetName: String,
    memberNames: List<String> = listOf(targetName)
): Boolean {
    val clean = targetName.trim()
    if (clean.isEmpty()) return false
    val combined = (memberNames + clean).distinctBy { it.trim().lowercase() }
    return findMentionSpans(text, combined).any { range ->
        text.substring(range.first + 1, range.last + 1).equals(clean, ignoreCase = true)
    }
}
