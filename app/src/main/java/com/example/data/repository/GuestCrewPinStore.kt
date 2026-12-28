package com.example.data.repository

import com.example.data.local.ChatKind
import com.example.data.local.CountdownEntity
import com.example.data.local.CrewDoc
import com.example.data.local.CrewMessageEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FriendEntity
import com.example.data.local.InsideJokeEntity
import com.example.data.local.JamTrackEntity
import com.example.data.local.LocationPingEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.MovieNightEntity
import com.example.data.local.PingKind
import com.example.data.local.PollEntity
import com.example.data.local.PublicProfileDoc
import com.example.data.local.QuoteEntity
import com.example.data.local.SpotCategory
import com.example.data.local.SpotEntity
import com.example.data.local.TimeCapsuleEntity
import com.example.data.local.TypingStatusDoc
import com.example.data.local.UserProfileDoc
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Date
import java.util.UUID
import java.util.concurrent.TimeUnit

const val GUEST_USER_ID = "guest_preview_local"
const val GUEST_CREW_ID = "guest_crew_weekend"

class GuestCrewPinStore(defaultCurrency: String) {
    private val now = System.currentTimeMillis()
    private fun ts(offsetMinutes: Long): Timestamp =
        Timestamp(Date(now + TimeUnit.MINUTES.toMillis(offsetMinutes)))

    private fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"

    private val _profile = MutableStateFlow(
        UserProfileDoc(
            id = GUEST_USER_ID,
            userId = GUEST_USER_ID,
            displayName = "Guest",
            emoji = "😎",
            activeCrewId = GUEST_CREW_ID,
            createdAt = ts(-600),
            updatedAt = ts(-5)
        )
    )
    val profile: StateFlow<UserProfileDoc?> = _profile.asStateFlow()

    private val _crews = MutableStateFlow(
        listOf(
            CrewDoc(
                id = GUEST_CREW_ID,
                ownerId = GUEST_USER_ID,
                name = "Weekend Crew",
                inviteCode = "DEMO-ONLY",
                currencySymbol = defaultCurrency,
                memberUids = listOf(GUEST_USER_ID),
                adminUids = listOf(GUEST_USER_ID),
                bannedUids = emptyList(),
                createdAt = ts(-600),
                updatedAt = ts(-5)
            )
        )
    )
    val crews: StateFlow<List<CrewDoc>> = _crews.asStateFlow()

    private val _friends = MutableStateFlow(
        listOf(
            FriendEntity("f1", GUEST_USER_ID, "Maya", "DJ Noodles", "🎧", "Playlist Boss", 0, false, ts(-500), ts(-500)),
            FriendEntity("f2", GUEST_USER_ID, "Sam", "Snack Scout", "🍕", "Late Night Chef", 1, false, ts(-490), ts(-490)),
            FriendEntity("f3", GUEST_USER_ID, "Priya", "Map Captain", "🧭", "Trip Planner", 2, false, ts(-480), ts(-480)),
            FriendEntity("f4", GUEST_USER_ID, "Leo", "Quote Keeper", "📸", "Memory Archivist", 3, false, ts(-470), ts(-470))
        )
    )
    val friends: StateFlow<List<FriendEntity>> = _friends.asStateFlow()

    private val _pings = MutableStateFlow(
        listOf(
            LocationPingEntity(
                id = "p1", userId = "f1", friendName = "Maya", emoji = "🎧",
                statusText = "Saving a booth at Harbor Coffee", mapX = 0.34, mapY = 0.42,
                kind = PingKind.COME_THROUGH.name, expiresAtMs = now + TimeUnit.HOURS.toMillis(2),
                active = true, createdAt = ts(-18), updatedAt = ts(-18)
            ),
            LocationPingEntity(
                id = "p2", userId = "f2", friendName = "Sam", emoji = "🍕",
                statusText = "Picking up dumplings near Market St", mapX = 0.66, mapY = 0.56,
                kind = PingKind.LIVE_OUT.name, expiresAtMs = now + TimeUnit.HOURS.toMillis(1),
                active = true, createdAt = ts(-9), updatedAt = ts(-9)
            ),
            LocationPingEntity(
                id = "p3", userId = "f3", friendName = "Priya", emoji = "🧭",
                statusText = "Made it home safe!", mapX = 0.5, mapY = 0.5,
                kind = PingKind.HOME_SAFE.name, active = true, createdAt = ts(-45), updatedAt = ts(-45)
            )
        )
    )
    val pings: StateFlow<List<LocationPingEntity>> = _pings.asStateFlow()

    private val _spots = MutableStateFlow(
        listOf(
            SpotEntity("s1", GUEST_USER_ID, "Harbor Coffee", SpotCategory.CAFE.name, "Best corner booths and iced oat lattes.", 5L, "Maya", null, null, 0.32, 0.40, ts(-300), ts(-300)),
            SpotEntity("s2", GUEST_USER_ID, "Midnight Ramen", SpotCategory.FOOD.name, "Open until 2 AM after movie nights.", 5L, "Sam", null, null, 0.68, 0.60, ts(-250), ts(-250)),
            SpotEntity("s3", GUEST_USER_ID, "Rooftop Pier", SpotCategory.HANGOUT.name, "Golden hour skyline view with zero crowds.", 4L, "Priya", null, null, 0.52, 0.28, ts(-200), ts(-200)),
            SpotEntity("s4", GUEST_USER_ID, "Main St Parking", SpotCategory.AVOID.name, "Never again — $20 to leave after 5 minutes.", 1L, "Leo", null, null, 0.75, 0.78, ts(-150), ts(-150))
        )
    )
    val spots: StateFlow<List<SpotEntity>> = _spots.asStateFlow()

    private val _memories = MutableStateFlow(
        listOf(
            MemoryEntity("m1", GUEST_USER_ID, "Rainy Rooftop Picnic", "It poured halfway through so we ate cold fries under one giant umbrella laughing non-stop.", null, null, "Rooftop Pier", "#CoreMemory", "Leo", null, null, 0.52, 0.28, ts(-1440), ts(-1440)),
            MemoryEntity("m2", GUEST_USER_ID, "2 AM Karaoke Encore", "Sam convinced the whole diner to clap along during the chorus.", null, null, "Midnight Ramen", "#Chaos", "Maya", null, null, 0.68, 0.60, ts(-2880), ts(-2880))
        )
    )
    val memories: StateFlow<List<MemoryEntity>> = _memories.asStateFlow()

    private val _quotes = MutableStateFlow(
        listOf(
            QuoteEntity("q1", GUEST_USER_ID, "I know a shortcut — it only adds 25 minutes of character development.", "Priya", "Taking the scenic detour to the beach", "Highway 1", ts(-1200), ts(-1200)),
            QuoteEntity("q2", GUEST_USER_ID, "Is cereal technically cold breakfast soup?", "Sam", "Waiting for the waffle iron to heat up", "Harbor Coffee", ts(-600), ts(-600))
        )
    )
    val quotes: StateFlow<List<QuoteEntity>> = _quotes.asStateFlow()

    private val _jokes = MutableStateFlow(
        listOf(
            InsideJokeEntity("j1", GUEST_USER_ID, "Scenic Route Activated", "[MEME_STICKER:💀|BRO??|Anytime someone misses a turn, we salute and pretend it was planned.]", null, "Priya", 14L, ts(-4000), ts(-20)),
            InsideJokeEntity("j2", GUEST_USER_ID, "Emergency Dumpling Fund", "[MEME_STICKER:🍜|REAL|Whenever plans fall through, Sam pulls out a backup dumpling spot in 5 mins.]", null, "Sam", 9L, ts(-3000), ts(-50))
        )
    )
    val jokes: StateFlow<List<InsideJokeEntity>> = _jokes.asStateFlow()

    private val _capsules = MutableStateFlow(
        listOf(
            TimeCapsuleEntity("c1", GUEST_USER_ID, "End of Year Note", "Hope we finally took that weekend cabin trip and didn't forget the board games!", null, null, "Maya", now - TimeUnit.HOURS.toMillis(1), false, ts(-10000), ts(-10000)),
            TimeCapsuleEntity("c2", GUEST_USER_ID, "Next Summer Predictions", "Bet Leo buys another disposable camera before June.", null, null, "Leo", now + TimeUnit.DAYS.toMillis(30), false, ts(-500), ts(-500))
        )
    )
    val capsules: StateFlow<List<TimeCapsuleEntity>> = _capsules.asStateFlow()

    private val _jamTracks = MutableStateFlow(
        listOf(
            JamTrackEntity(
                "t1", GUEST_USER_ID, "Levitating", "Dua Lipa",
                "Maya", "Hype", "https://open.spotify.com/search/Levitating%20Dua%20Lipa",
                6L, true, "Main Jam", ts(-90), ts(-20)
            ),
            JamTrackEntity(
                "t2", GUEST_USER_ID, "Blinding Lights", "The Weeknd",
                "Leo", "Roadtrip", "https://open.spotify.com/search/Blinding%20Lights%20The%20Weeknd",
                4L, false, "Main Jam", ts(-60), ts(-60)
            ),
            JamTrackEntity(
                "t3", GUEST_USER_ID, "Good Days", "SZA",
                "Priya", "Chill", "https://open.spotify.com/search/Good%20Days%20SZA",
                3L, false, "Main Jam", ts(-30), ts(-30)
            )
        )
    )
    val jamTracks: StateFlow<List<JamTrackEntity>> = _jamTracks.asStateFlow()

    private val _movies = MutableStateFlow(
        listOf(
            MovieNightEntity("mv1", GUEST_USER_ID, "Knives Out", "Mystery", "Netflix", "Priya", 4L, now + TimeUnit.DAYS.toMillis(2), false, 0L, "", ts(-200), ts(-200)),
            MovieNightEntity("mv2", GUEST_USER_ID, "Palm Springs", "Comedy", "Hulu", "Maya", 3L, null, false, 0L, "", ts(-160), ts(-160)),
            MovieNightEntity("mv3", GUEST_USER_ID, "Spider-Verse", "Animation", "Disney+", "Sam", 6L, now - TimeUnit.DAYS.toMillis(7), true, 5L, "Still everyone's favorite soundtrack!", ts(-10000), ts(-9000))
        )
    )
    val movies: StateFlow<List<MovieNightEntity>> = _movies.asStateFlow()

    private val _polls = MutableStateFlow(
        listOf(
            PollEntity("pl1", GUEST_USER_ID, "Friday hangout move?", listOf("Tacos + Rooftop", "Board Games", "Bowling"), listOf(3L, 2L, 1L), "Priya", ts(-120), ts(-15))
        )
    )
    val polls: StateFlow<List<PollEntity>> = _polls.asStateFlow()

    private val _countdowns = MutableStateFlow(
        listOf(
            CountdownEntity("cd1", GUEST_USER_ID, "Friday Movie Night", "🍿", now + TimeUnit.DAYS.toMillis(2), ts(-500), ts(-500)),
            CountdownEntity("cd2", GUEST_USER_ID, "Coastal Road Trip", "🚗", now + TimeUnit.DAYS.toMillis(18), ts(-400), ts(-400))
        )
    )
    val countdowns: StateFlow<List<CountdownEntity>> = _countdowns.asStateFlow()

    private val _messages = MutableStateFlow(
        listOf(
            CrewMessageEntity("msg1", "f1", "Maya", "🎧", "Anyone free for iced coffee before 5?", null, ChatKind.TEXT.name, "", listOf("❤️"), ts(-35), ts(-35)),
            CrewMessageEntity("msg2", "f2", "Sam", "🍕", "On my way! Bringing extra napkins this time.", null, ChatKind.TEXT.name, "", listOf("😂"), ts(-24), ts(-24)),
            CrewMessageEntity("msg3", "f3", "Priya", "🧭", "Voted for Tacos + Rooftop in Hangout!", null, ChatKind.TEXT.name, "", listOf("🔥"), ts(-12), ts(-12)),
            CrewMessageEntity("msg4", "f1", "Maya", "🎧", "Dropped a Come Through pin at Harbor Coffee", null, ChatKind.COME_THROUGH.name, "Harbor Coffee", emptyList(), ts(-8), ts(-8)),
            CrewMessageEntity("st1", "f1", "Maya", "🎧", "Reviewing notes with lo-fi beats", null, ChatKind.TEXT.name, "STATUS:STUDYING", emptyList(), ts(-20), ts(-20)),
            CrewMessageEntity("st2", "f2", "Sam", "🍕", "One more ranked game then sleep", null, ChatKind.TEXT.name, "STATUS:GAMING", emptyList(), ts(-15), ts(-15)),
            CrewMessageEntity("st3", "f3", "Priya", "🧭", "Nap mode til dinner", null, ChatKind.TEXT.name, "STATUS:SLEEPING", emptyList(), ts(-10), ts(-10)),
            CrewMessageEntity("nt1", "f1", "Maya", "🎧", "Why did my morning commute take 90 minutes today 😭 I just want iced matcha and peace.", null, ChatKind.TEXT.name, "NOTE:Rant", listOf("🫂", "😭"), ts(-18), ts(-18)),
            CrewMessageEntity("nt2", "f2", "Sam", "🍕", "Finally finished my project presentation! Life feels 10x lighter tonight.", null, ChatKind.TEXT.name, "NOTE:Win", listOf("🔥", "❤️"), ts(-7), ts(-7)),
            CrewMessageEntity("nt3", "f3", "Priya", "🧭", "Listening to the new Soundtrip playlist while reorganizing my room.", null, ChatKind.TEXT.name, "NOTE:Doing", listOf("❤️"), ts(-4), ts(-4))
        )
    )
    val messages: StateFlow<List<CrewMessageEntity>> = _messages.asStateFlow()

    private val _typingStatuses = MutableStateFlow<List<TypingStatusDoc>>(emptyList())
    val typingStatuses: StateFlow<List<TypingStatusDoc>> = _typingStatuses.asStateFlow()

    private val _expenses = MutableStateFlow(
        listOf(
            ExpenseEntity("ex1", GUEST_USER_ID, "Late-night Ramen", "Sam", 48.0, listOf("Guest", "Maya", "Sam", "Leo"), "Midnight Ramen", ts(-200), ts(-200)),
            ExpenseEntity("ex2", GUEST_USER_ID, "Coffee Round", "Maya", 24.0, listOf("Guest", "Maya", "Priya"), "Harbor Coffee", ts(-90), ts(-90))
        )
    )
    val expenses: StateFlow<List<ExpenseEntity>> = _expenses.asStateFlow()

    private fun appendChat(
        senderName: String,
        senderEmoji: String,
        content: String,
        kind: ChatKind,
        refLabel: String = "",
        thumbUri: String? = null,
        replyToId: String? = null,
        replyToSender: String? = null,
        replyToPreview: String? = null
    ) {
        _messages.update { list ->
            list + CrewMessageEntity(
                id = newId("msg"),
                userId = GUEST_USER_ID,
                senderName = senderName,
                senderEmoji = senderEmoji,
                content = content,
                thumbUri = thumbUri,
                kind = kind.name,
                refLabel = refLabel,
                reactions = emptyList(),
                createdAt = ts(0),
                updatedAt = ts(0),
                replyToId = replyToId?.trim()?.takeIf { it.isNotBlank() }?.take(128),
                replyToSender = replyToSender?.trim()?.takeIf { it.isNotBlank() }?.take(50),
                replyToPreview = replyToPreview?.trim()?.takeIf { it.isNotBlank() }?.take(140)
            )
        }
    }

    fun setMessagePinned(messageId: String, pinned: Boolean, pinnedBy: String) {
        _messages.update { list ->
            list.map { msg ->
                if (msg.id == messageId) {
                    msg.copy(
                        pinned = pinned,
                        pinnedBy = if (pinned) pinnedBy.take(50) else null,
                        pinnedAtMs = if (pinned) System.currentTimeMillis() else null
                    )
                } else msg
            }
        }
    }

    fun updateProfile(displayName: String, emoji: String) {
        _profile.update { it.copy(displayName = displayName.trim().ifBlank { "Guest" }, emoji = emoji.ifBlank { "😎" }, updatedAt = ts(0)) }
    }

    fun updateCrewSettings(crewId: String, crewName: String, currency: String) {
        _crews.update { list ->
            list.map {
                if (it.id == crewId) it.copy(name = crewName.trim().ifBlank { it.name }, currencySymbol = currency.ifBlank { it.currencySymbol }, updatedAt = ts(0))
                else it
            }
        }
    }

    fun createCrew(name: String, currencySymbol: String): CrewDoc {
        val crew = CrewDoc(
            id = newId("crew"),
            ownerId = GUEST_USER_ID,
            name = name.trim(),
            inviteCode = "DEMO-ONLY",
            currencySymbol = currencySymbol,
            memberUids = listOf(GUEST_USER_ID),
            adminUids = listOf(GUEST_USER_ID),
            bannedUids = emptyList(),
            createdAt = ts(0),
            updatedAt = ts(0)
        )
        _crews.update { listOf(crew) + it }
        _profile.update { it.copy(activeCrewId = crew.id) }
        return crew
    }

    fun selectCrew(crewId: String) {
        _profile.update { it.copy(activeCrewId = crewId) }
    }

    fun deleteCrew(crewId: String) {
        val remaining = _crews.value.filterNot { it.id == crewId }
        _crews.value = remaining
        _profile.update { it.copy(activeCrewId = remaining.firstOrNull()?.id ?: "") }
    }

    fun regenerateInviteCode(crewId: String): String {
        val suffix = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
        val nextCode = "DEMO-$suffix"
        _crews.update { list ->
            list.map {
                if (it.id == crewId) it.copy(inviteCode = nextCode, updatedAt = ts(0)) else it
            }
        }
        return nextCode
    }

    fun kickMemberOrFriend(crewId: String, targetId: String, isFriendRoster: Boolean) {
        if (isFriendRoster) {
            _friends.update { list -> list.filterNot { it.id == targetId } }
        }
        val adminKey = if (isFriendRoster) "LOCAL_ADMIN:$targetId" else targetId
        _crews.update { list ->
            list.map { crew ->
                if (crew.id == crewId) {
                    crew.copy(
                        memberUids = if (isFriendRoster) crew.memberUids else crew.memberUids.filterNot { it == targetId },
                        adminUids = crew.adminUids.filterNot { it == adminKey },
                        updatedAt = ts(0)
                    )
                } else crew
            }
        }
    }

    fun banMemberOrFriend(crewId: String, targetId: String, displayName: String, isFriendRoster: Boolean) {
        if (isFriendRoster) {
            _friends.update { list -> list.filterNot { it.id == targetId } }
        }
        val adminKey = if (isFriendRoster) "LOCAL_ADMIN:$targetId" else targetId
        val banEntry = if (isFriendRoster) "LOCAL_BAN:${displayName.trim().ifBlank { targetId }}" else targetId
        _crews.update { list ->
            list.map { crew ->
                if (crew.id == crewId) {
                    crew.copy(
                        memberUids = if (isFriendRoster) crew.memberUids else crew.memberUids.filterNot { it == targetId },
                        adminUids = crew.adminUids.filterNot { it == adminKey },
                        bannedUids = (crew.bannedUids + banEntry).distinct(),
                        updatedAt = ts(0)
                    )
                } else crew
            }
        }
    }

    fun unbanMemberOrFriend(crewId: String, bannedEntry: String) {
        _crews.update { list ->
            list.map { crew ->
                if (crew.id == crewId) {
                    crew.copy(
                        bannedUids = crew.bannedUids.filterNot { it == bannedEntry },
                        updatedAt = ts(0)
                    )
                } else crew
            }
        }
    }

    fun toggleMemberAdmin(crewId: String, targetId: String, isFriendRoster: Boolean, makeAdmin: Boolean) {
        val adminKey = if (isFriendRoster) "LOCAL_ADMIN:$targetId" else targetId
        _crews.update { list ->
            list.map { crew ->
                if (crew.id == crewId) {
                    val nextAdmins = if (makeAdmin) {
                        (crew.adminUids + adminKey).distinct()
                    } else {
                        crew.adminUids.filterNot { it == adminKey }
                    }
                    crew.copy(adminUids = nextAdmins, updatedAt = ts(0))
                } else crew
            }
        }
    }

    fun clearCrewChatMessages() {
        _messages.value = emptyList()
    }

    fun addFriend(name: String, nickname: String, emoji: String, roleTag: String, colorIndex: Int) {
        _friends.update { list ->
            list + FriendEntity(newId("f"), GUEST_USER_ID, name.trim(), nickname.trim(), emoji, roleTag.trim().ifBlank { "Crew" }, colorIndex, false, ts(0), ts(0))
        }
    }

    fun deleteFriend(id: String) = _friends.update { list -> list.filterNot { it.id == id } }

    fun startLiveOut(myName: String, myEmoji: String, statusText: String, durationMinutes: Int?, x: Double, y: Double) {
        val exp = durationMinutes?.let { System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(it.toLong()) }
        val cleanStatus = statusText.trim().ifBlank { "Out & about" }
        _pings.update { list ->
            val cleaned = list.filterNot { it.userId == GUEST_USER_ID && it.pingKind == PingKind.LIVE_OUT }
            listOf(
                LocationPingEntity(newId("p"), GUEST_USER_ID, myName, myEmoji, cleanStatus, null, null, x, y, PingKind.LIVE_OUT.name, exp, true, ts(0), ts(0))
            ) + cleaned
        }
        val spotText = durationMinutes?.let { "Shared your spot for $it min" } ?: "Shared your spot until off"
        appendChat(myName, myEmoji, "$spotText: $cleanStatus", ChatKind.COME_THROUGH, "Shared Spot")
    }

    fun stopLiveOut() {
        _pings.update { list -> list.filterNot { it.userId == GUEST_USER_ID && it.pingKind == PingKind.LIVE_OUT } }
    }

    fun dropComeThrough(myName: String, myEmoji: String, placeText: String, durationMinutes: Int, x: Double, y: Double) {
        val exp = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(durationMinutes.toLong())
        _pings.update { list ->
            listOf(
                LocationPingEntity(newId("p"), GUEST_USER_ID, myName, myEmoji, placeText.trim(), null, null, x, y, PingKind.COME_THROUGH.name, exp, true, ts(0), ts(0))
            ) + list
        }
        appendChat(myName, myEmoji, "Come through: $placeText", ChatKind.COME_THROUGH, placeText)
    }

    fun checkInHomeSafe(myName: String, myEmoji: String, note: String) {
        _pings.update { list ->
            listOf(
                LocationPingEntity(newId("p"), GUEST_USER_ID, myName, myEmoji, note, null, null, 0.5, 0.5, PingKind.HOME_SAFE.name, null, true, ts(0), ts(0))
            ) + list
        }
        appendChat(myName, myEmoji, note, ChatKind.HOME_SAFE)
    }

    fun deletePing(id: String) = _pings.update { list -> list.filterNot { it.id == id } }

    fun addSpot(name: String, category: SpotCategory, note: String, rating: Int, addedBy: String, x: Double, y: Double) {
        _spots.update { list ->
            listOf(SpotEntity(newId("s"), GUEST_USER_ID, name.trim(), category.name, note.trim(), rating.toLong(), addedBy, null, null, x, y, ts(0), ts(0))) + list
        }
    }

    fun deleteSpot(id: String) = _spots.update { list -> list.filterNot { it.id == id } }

    fun addMemory(title: String, story: String, photoUri: String?, thumbUri: String?, locationLabel: String, tag: String, addedBy: String, addedByEmoji: String, x: Double, y: Double) {
        _memories.update { list ->
            listOf(MemoryEntity(newId("m"), GUEST_USER_ID, title.trim(), story.trim(), photoUri, thumbUri, locationLabel.trim(), tag.ifBlank { "#CoreMemory" }, addedBy, null, null, x, y, ts(0), ts(0))) + list
        }
        appendChat(addedBy, addedByEmoji, "Pinned memory: ${title.trim()}", ChatKind.MEMORY, locationLabel)
    }

    fun deleteMemory(id: String) = _memories.update { list -> list.filterNot { it.id == id } }

    fun addQuote(quoteText: String, speakerName: String, contextNote: String, locationLabel: String) {
        _quotes.update { list ->
            listOf(QuoteEntity(newId("q"), GUEST_USER_ID, quoteText.trim(), speakerName.trim(), contextNote.trim(), locationLabel.trim(), ts(0), ts(0))) + list
        }
    }

    fun deleteQuote(id: String) = _quotes.update { list -> list.filterNot { it.id == id } }

    fun addJoke(title: String, backstory: String, startedBy: String, thumbUri: String? = null) {
        _jokes.update { list ->
            listOf(InsideJokeEntity(newId("j"), GUEST_USER_ID, title.trim(), backstory.trim(), thumbUri, startedBy.ifBlank { "Crew" }, 1L, ts(0), ts(0))) + list
        }
    }

    fun incrementJoke(id: String) = _jokes.update { list ->
        list.map { if (it.id == id) it.copy(useCount = it.useCount + 1L, updatedAt = ts(0)) else it }
    }

    fun deleteJoke(id: String) = _jokes.update { list -> list.filterNot { it.id == id } }

    fun addCapsule(title: String, message: String, photoUri: String?, thumbUri: String?, createdBy: String, unlockAtMs: Long) {
        _capsules.update { list ->
            listOf(TimeCapsuleEntity(newId("c"), GUEST_USER_ID, title.trim(), message.trim(), photoUri, thumbUri, createdBy, unlockAtMs, false, ts(0), ts(0))) + list
        }
    }

    fun openCapsule(id: String) = _capsules.update { list ->
        list.map { if (it.id == id) it.copy(opened = true, updatedAt = ts(0)) else it }
    }

    fun deleteCapsule(id: String) = _capsules.update { list -> list.filterNot { it.id == id } }

    fun addJamTrack(
        title: String,
        artist: String,
        addedBy: String,
        addedByEmoji: String,
        mood: String,
        linkUrl: String,
        playImmediately: Boolean = false
    ): String {
        val id = newId("t")
        _jamTracks.update { list ->
            val base = if (playImmediately) list.map { it.copy(playing = false) } else list
            base + JamTrackEntity(id, GUEST_USER_ID, title.trim(), artist.trim(), addedBy, mood, linkUrl.trim(), 1L, playImmediately, "Main Jam", ts(0), ts(0))
        }
        val verb = if (playImmediately) "Started live stream" else "Queued \"${title.trim()}\" in Jam"
        val msg = if (playImmediately) "🔴 $addedBy is streaming live: \"${title.trim()}\" by ${artist.ifBlank { "Unknown" }}" else verb
        appendChat(addedBy, addedByEmoji, msg, ChatKind.JAM, if (playImmediately) "Live Stream" else artist)
        return id
    }

    fun voteJamTrack(id: String) = _jamTracks.update { list ->
        list.map { if (it.id == id) it.copy(votes = it.votes + 1L, updatedAt = ts(0)) else it }
            .sortedByDescending { it.votes }
    }

    fun playJamTrack(id: String) = _jamTracks.update { list ->
        list.map { it.copy(playing = it.id == id, updatedAt = ts(0)) }
    }

    fun stopJamTrack() = _jamTracks.update { list ->
        list.map { if (it.playing) it.copy(playing = false, updatedAt = ts(0)) else it }
    }

    fun deleteJamTrack(id: String) = _jamTracks.update { list -> list.filterNot { it.id == id } }

    fun addMovie(title: String, genre: String, platform: String, suggestedBy: String, suggestedByEmoji: String, scheduledAtMs: Long?) {
        _movies.update { list ->
            listOf(MovieNightEntity(newId("mv"), GUEST_USER_ID, title.trim(), genre, platform, suggestedBy, 1L, scheduledAtMs, false, 0L, "", ts(0), ts(0))) + list
        }
        appendChat(suggestedBy, suggestedByEmoji, "Pitched movie: ${title.trim()}", ChatKind.MOVIE, platform)
    }

    fun voteMovie(id: String) = _movies.update { list ->
        list.map { if (it.id == id) it.copy(votes = it.votes + 1L, updatedAt = ts(0)) else it }
    }

    fun markMovieWatched(id: String, rating: Int, review: String) = _movies.update { list ->
        list.map {
            if (it.id == id) it.copy(watched = true, rating = rating.toLong().coerceIn(0L, 5L), crewReview = review.trim(), updatedAt = ts(0))
            else it
        }
    }

    fun deleteMovie(id: String) = _movies.update { list -> list.filterNot { it.id == id } }

    fun addPoll(question: String, options: List<String>, createdBy: String) {
        val cleanOpts = options.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanOpts.size < 2) return
        _polls.update { list ->
            listOf(PollEntity(newId("pl"), GUEST_USER_ID, question.trim(), cleanOpts, List(cleanOpts.size) { 0L }, createdBy, ts(0), ts(0))) + list
        }
    }

    fun votePoll(pollId: String, optionIndex: Int) = _polls.update { list ->
        list.map { poll ->
            if (poll.id == pollId && optionIndex in poll.options.indices) {
                val updated = List(poll.options.size) { idx ->
                    poll.voteCounts.getOrElse(idx) { 0L } + if (idx == optionIndex) 1L else 0L
                }
                poll.copy(voteCounts = updated, updatedAt = ts(0))
            } else poll
        }
    }

    fun deletePoll(id: String) = _polls.update { list -> list.filterNot { it.id == id } }

    fun addCountdown(title: String, emoji: String, targetAtMs: Long) {
        _countdowns.update { list ->
            (list + CountdownEntity(newId("cd"), GUEST_USER_ID, title.trim(), emoji, targetAtMs, ts(0), ts(0)))
                .sortedBy { it.targetAtMs }
        }
    }

    fun deleteCountdown(id: String) = _countdowns.update { list -> list.filterNot { it.id == id } }

    fun postChat(
        senderName: String,
        senderEmoji: String,
        content: String,
        kind: ChatKind = ChatKind.TEXT,
        refLabel: String = "",
        thumbUri: String? = null,
        replyToId: String? = null,
        replyToSender: String? = null,
        replyToPreview: String? = null
    ) {
        appendChat(
            senderName = senderName,
            senderEmoji = senderEmoji,
            content = content.trim(),
            kind = kind,
            refLabel = refLabel,
            thumbUri = thumbUri,
            replyToId = replyToId,
            replyToSender = replyToSender,
            replyToPreview = replyToPreview
        )
    }

    fun toggleReaction(messageId: String, emoji: String) = _messages.update { list ->
        list.map { msg ->
            if (msg.id == messageId) {
                val updated = if (emoji in msg.reactions) msg.reactions - emoji else msg.reactions + emoji
                msg.copy(reactions = updated, updatedAt = ts(0))
            } else msg
        }
    }

    fun editChatMessage(id: String, newContent: String) {
        val clean = newContent.trim().take(1000)
        if (clean.isBlank()) return
        _messages.update { list ->
            list.map { msg ->
                if (msg.id == id && msg.content != clean) {
                    val editTimeMs = maxOf(System.currentTimeMillis(), msg.createdAtMs + 3_000L)
                    msg.copy(content = clean, updatedAt = com.google.firebase.Timestamp(java.util.Date(editTimeMs)))
                } else msg
            }
        }
    }

    fun deleteChatMessage(id: String) = _messages.update { list -> list.filterNot { it.id == id } }

    fun restoreChatMessage(message: CrewMessageEntity) = _messages.update { list ->
        if (list.any { it.id == message.id }) list
        else (list + message).sortedBy { it.createdAtMs }
    }

    fun addExpense(title: String, paidBy: String, paidByEmoji: String, amount: Double, splitAmong: List<String>, linkedPlace: String, currencySymbol: String) {
        _expenses.update { list ->
            listOf(ExpenseEntity(newId("ex"), GUEST_USER_ID, title.trim(), paidBy, amount, splitAmong, linkedPlace.trim(), ts(0), ts(0))) + list
        }
        appendChat(paidBy, paidByEmoji, "Logged $currencySymbol${"%.2f".format(amount)} for ${title.trim()}", ChatKind.EXPENSE, linkedPlace)
    }

    fun deleteExpense(id: String) = _expenses.update { list -> list.filterNot { it.id == id } }

    private val _publicProfiles = MutableStateFlow(
        listOf(
            PublicProfileDoc(
                id = "f1", userId = "f1", username = "maya_dj", displayName = "Maya",
                avatarChoice = "purple", bio = "Night shift, day dreamer. Always bringing iced matcha.",
                gender = "FEMALE", showGender = true, visibleToUids = listOf(GUEST_USER_ID),
                crewIds = listOf(GUEST_CREW_ID), statusText = "online now", isOnline = true,
                lastSeenAtMs = now, streakCount = 4L,
                listeningTrack = "Levitating", listeningArtist = "Dua Lipa", listeningActive = true,
                sharingLocation = true, locationExpiresAtMs = now + TimeUnit.MINUTES.toMillis(54),
                joinedAt = ts(-40000), updatedAt = ts(-2)
            ),
            PublicProfileDoc(
                id = "f2", userId = "f2", username = "sam_snacks", displayName = "Sam",
                avatarChoice = "blue", bio = "Backup dumpling fund manager.",
                gender = "MALE", showGender = false, visibleToUids = listOf(GUEST_USER_ID),
                crewIds = listOf(GUEST_CREW_ID), statusText = "last seen 12m ago", isOnline = false,
                lastSeenAtMs = now - TimeUnit.MINUTES.toMillis(12), streakCount = 2L,
                sharingLocation = true, locationExpiresAtMs = now + TimeUnit.HOURS.toMillis(1),
                joinedAt = ts(-35000), updatedAt = ts(-12)
            ),
            PublicProfileDoc(
                id = "f3", userId = "f3", username = "priya_maps", displayName = "Priya",
                avatarChoice = "purple", bio = "Shortcuts are just scenic character development.",
                gender = "FEMALE", showGender = true, visibleToUids = listOf(GUEST_USER_ID),
                crewIds = listOf(GUEST_CREW_ID), statusText = "last seen 45m ago", isOnline = false,
                lastSeenAtMs = now - TimeUnit.MINUTES.toMillis(45), streakCount = 5L,
                joinedAt = ts(-30000), updatedAt = ts(-45)
            ),
            PublicProfileDoc(
                id = "f4", userId = "f4", username = "leo_quotes", displayName = "Leo",
                avatarChoice = "blue", bio = "Disposable camera enthusiast.",
                gender = null, showGender = false, visibleToUids = listOf(GUEST_USER_ID),
                crewIds = listOf(GUEST_CREW_ID), statusText = "last seen 2h ago", isOnline = false,
                lastSeenAtMs = now - TimeUnit.HOURS.toMillis(2), streakCount = 1L,
                joinedAt = ts(-25000), updatedAt = ts(-120)
            )
        )
    )
    val publicProfiles: StateFlow<List<PublicProfileDoc>> = _publicProfiles.asStateFlow()

    fun updateFullProfile(
        username: String,
        displayName: String,
        bio: String,
        gender: String?,
        showGender: Boolean,
        avatarChoice: String,
        photoUrl: String?
    ) {
        val nowMs = System.currentTimeMillis()
        _profile.update { current ->
            val usernameChanged = username != current.username
            current.copy(
                username = username,
                usernameChangedAtMs = if (usernameChanged) nowMs else current.usernameChangedAtMs,
                displayName = displayName,
                bio = bio,
                gender = gender,
                showGender = showGender,
                avatarChoice = avatarChoice,
                photoUrl = photoUrl,
                updatedAt = ts(0)
            )
        }
    }

    fun setBlocked(targetUid: String, block: Boolean) {
        _profile.update { cur ->
            val updated = if (block) (cur.blockedUids + targetUid).distinct() else cur.blockedUids - targetUid
            cur.copy(blockedUids = updated, updatedAt = ts(0))
        }
    }

    fun setMuted(targetUid: String, mute: Boolean) {
        _profile.update { cur ->
            val updated = if (mute) (cur.mutedUids + targetUid).distinct() else cur.mutedUids - targetUid
            cur.copy(mutedUids = updated, updatedAt = ts(0))
        }
    }
}

