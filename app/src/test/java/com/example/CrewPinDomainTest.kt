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
}
