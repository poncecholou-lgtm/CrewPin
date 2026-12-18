package com.example

import com.example.data.local.*
import com.example.data.repository.CrewPinRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrewPinDomainTest {

    @Test
    fun calculateSettlements_computesMinimalTransfers() {
        val expenses = listOf(
            ExpenseEntity(
                id = "e1",
                title = "Pizza",
                paidBy = "Alex",
                amount = 60.0,
                splitAmong = listOf("Alex", "Sam", "Mia")
            ),
            ExpenseEntity(
                id = "e2",
                title = "Drinks",
                paidBy = "Sam",
                amount = 30.0,
                splitAmong = listOf("Alex", "Sam", "Mia")
            )
        )

        val transfers = CrewPinRepository.calculateSettlements(expenses)
        // Each owes 30. Alex net +30, Sam net 0, Mia net -30.
        assertEquals(1, transfers.size)
        assertEquals("Mia", transfers[0].fromName)
        assertEquals("Alex", transfers[0].toName)
        assertEquals(30.0, transfers[0].amount, 0.01)
    }

    @Test
    fun calculateAwards_picksTopContributors() {
        val awards = CrewPinRepository.calculateAwards(
            quotes = listOf(
                QuoteEntity(id = "q1", quoteText = "Wait what", speakerName = "Sam"),
                QuoteEntity(id = "q2", quoteText = "5 mins away", speakerName = "Sam"),
                QuoteEntity(id = "q3", quoteText = "Let's go", speakerName = "Alex")
            ),
            memories = listOf(
                MemoryEntity(id = "m1", title = "Beach", addedBy = "Mia")
            ),
            tracks = listOf(
                JamTrackEntity(id = "t1", title = "Song", addedBy = "Alex")
            ),
            pings = listOf(
                LocationPingEntity(id = "p1", friendName = "Mia", kind = PingKind.HOME_SAFE.name)
            ),
            expenses = listOf(
                ExpenseEntity(id = "e1", title = "Snacks", paidBy = "Alex", amount = 25.0, splitAmong = listOf("Alex", "Sam"))
            )
        )

        assertEquals(5, awards.size)
        assertEquals("Sam", awards.first { it.title == "Most Quotable" }.winnerName)
        assertEquals("Mia", awards.first { it.title == "Memory Keeper" }.winnerName)
        assertEquals("Alex", awards.first { it.title == "Crew DJ" }.winnerName)
        assertEquals("Mia", awards.first { it.title == "Safe & Sound" }.winnerName)
        assertEquals("Alex", awards.first { it.title == "Snack Sponsor" }.winnerName)
    }

    @Test
    fun entityHelpers_handleUnknownEnumsAndMissingPollCountsSafely() {
        val spot = SpotEntity(id = "s1", category = "UNKNOWN_CAT", rating = 9L)
        assertEquals(SpotCategory.HANGOUT, spot.spotCategory)
        assertEquals(5, spot.ratingInt)

        val poll = PollEntity(
            id = "p1",
            question = "Food?",
            options = listOf("Ramen", "Tacos", "Pizza"),
            voteCounts = listOf(2L)
        )
        assertEquals(listOf(2, 0, 0), poll.safeVoteCounts)
        assertEquals(2, poll.totalVotes)

        val msg = CrewMessageEntity(id = "m1", kind = "FUTURE_KIND")
        assertEquals(ChatKind.TEXT, msg.chatKind)
        assertTrue(msg.reactions.isEmpty())
    }

    @Test
    fun crewShareHelper_formatsRealSpotifyAndYoutubeLinks() {
        val sp = com.example.ui.CrewShareHelper.spotifyLinkForTrack("Levitating", "Dua Lipa")
        val yt = com.example.ui.CrewShareHelper.youtubeLinkForTrack("Levitating", "Dua Lipa")
        val ytm = com.example.ui.CrewShareHelper.youtubeMusicLinkForTrack("Levitating", "Dua Lipa")
        assertTrue(sp.startsWith("https://open.spotify.com/search/"))
        assertTrue(yt.startsWith("https://www.youtube.com/results?search_query="))
        assertTrue(ytm.startsWith("https://music.youtube.com/search?q="))

        val explicitYt = "https://youtu.be/abc123"
        assertEquals(explicitYt, com.example.ui.CrewShareHelper.youtubeLinkForTrack("Song", "Artist", explicitYt))

        val text = com.example.ui.CrewShareHelper.formatSoundtripShareText(
            crewName = "Weekend Crew",
            tracks = listOf(JamTrackEntity(id = "j1", title = "Good Days", artist = "SZA"))
        )
        assertTrue(text.contains("Weekend Crew Soundtrip"))
        assertTrue(text.contains("Good Days"))
        assertTrue(text.contains("Spotify:"))
        assertTrue(text.contains("YouTube:"))
    }

    @Test
    fun crewShareHelper_formatsMusicTasteChartsAndChatSummaryWithinLimits() {
        assertTrue(com.example.ui.CrewShareHelper.youtubeChartsUrl().startsWith("https://charts.youtube.com"))
        assertTrue(com.example.ui.CrewShareHelper.spotifyChartsUrl().startsWith("https://open.spotify.com/"))
        assertEquals(
            "https://www.youtube.com/@lofigirl",
            com.example.ui.CrewShareHelper.youtubeChannelUrl("@lofigirl")
        )
        assertEquals(
            "https://open.spotify.com/user/alex",
            com.example.ui.CrewShareHelper.spotifyProfileUrl("https://open.spotify.com/user/alex")
        )

        val tracks = (1..12).map { idx ->
            JamTrackEntity(id = "t$idx", title = "Track Number $idx With Long Title", artist = "Artist $idx", mood = "Chill")
        }
        val chatSummary = com.example.ui.CrewShareHelper.formatSoundtripChatSummary("Night Owls", tracks)
        assertTrue(chatSummary.length <= 1000)
        assertTrue(chatSummary.contains("Night Owls Soundtrip Playlist (12 songs)"))
        assertTrue(chatSummary.contains("+6 more"))

        val settings = com.example.data.prefs.CrewSettings(
            crewName = "Night Owls",
            myName = "Alex",
            myEmoji = "🎧",
            spotifyAccount = "https://open.spotify.com/user/alex",
            youtubeAccount = "@alexmusic",
            favoriteGenres = "OPM, R&B",
            favoriteArtists = "SZA, Ben&Ben",
            signatureAnthem = "Good Days"
        )
        val taste = com.example.ui.CrewShareHelper.formatMusicTasteText("Alex", "🎧", settings)
        assertTrue(taste.contains("Alex's Music Taste"))
        assertTrue(taste.contains("OPM, R&B"))
        assertTrue(taste.contains("SZA, Ben&Ben"))
        assertTrue(taste.contains("Good Days"))
        assertTrue(taste.contains("https://open.spotify.com/user/alex"))
        assertTrue(taste.contains("https://www.youtube.com/@alexmusic"))

        val uiState = com.example.ui.CrewPinUiState(
            settings = settings,
            jamTracks = tracks.take(2),
            quotes = listOf(QuoteEntity(id = "q1", quoteText = "Wait for me!", speakerName = "Sam"))
        )
        val recap = com.example.ui.CrewShareHelper.formatFullCrewRecap(uiState)
        assertTrue(recap.contains("Night Owls — CrewPin Recap"))
        assertTrue(recap.contains("Wait for me!"))
    }

    @Test
    fun presenceAndNotes_filtersAndResolvesCrewStateCorrectly() {
        val statuses = com.example.data.prefs.PresenceStatus.entries.map { it.name }.toSet()
        assertTrue("ONLINE" in statuses)
        assertTrue("OFFLINE" in statuses)
        assertTrue("SLEEPING" in statuses)
        assertTrue("BUSY" in statuses)
        assertTrue("STUDYING" in statuses)

        val msgs = listOf(
            CrewMessageEntity(id = "c1", senderName = "Maya", content = "Hey!", kind = "TEXT", refLabel = ""),
            CrewMessageEntity(id = "s1", senderName = "Maya", content = "Finals week", kind = "TEXT", refLabel = "STATUS:STUDYING", createdAt = com.google.firebase.Timestamp(100, 0)),
            CrewMessageEntity(id = "n1", senderName = "Maya", content = "Traffic was wild today", kind = "TEXT", refLabel = "NOTE:Rant", createdAt = com.google.firebase.Timestamp(200, 0))
        )
        val uiState = com.example.ui.CrewPinUiState(
            settings = com.example.data.prefs.CrewSettings(
                myName = "Guest",
                presenceStatus = com.example.data.prefs.PresenceStatus.SLEEPING,
                noteBubble = "Nap time"
            ),
            friends = listOf(FriendEntity(id = "f1", name = "Maya", emoji = "🎧")),
            chatMessages = msgs
        )

        assertEquals(1, uiState.crewNotes.size)
        assertEquals("n1", uiState.crewNotes.first().id)
        assertEquals(2, uiState.visibleChatMessages.size)
        assertTrue(uiState.visibleChatMessages.none { it.refLabel.startsWith("STATUS:") })

        val presences = uiState.memberPresences.associateBy { it.name }
        assertEquals(com.example.data.prefs.PresenceStatus.SLEEPING, presences["Guest"]?.status)
        assertEquals("Nap time", presences["Guest"]?.thoughtBubble)
        assertEquals(com.example.data.prefs.PresenceStatus.STUDYING, presences["Maya"]?.status)
        assertEquals("Finals week", presences["Maya"]?.thoughtBubble)
    }
}
