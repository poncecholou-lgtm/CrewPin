package com.example

import com.example.ui.screens.buildMemoryDeck
import com.example.ui.screens.calculateMatchStars
import com.example.ui.screens.gradeReactionMs
import com.example.ui.screens.resolveCrewRoster
import com.example.ui.screens.resolveVoteWinner
import com.example.ui.screens.shuffledPrompts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CrewArcadeLogicTest {

    @Test
    fun gradeReactionMs_bucketsSpeedAccurately() {
        assertEquals("Lightning", gradeReactionMs(190L).label)
        assertEquals("Sharp", gradeReactionMs(280L).label)
        assertEquals("Solid", gradeReactionMs(390L).label)
        assertEquals("Sleepy", gradeReactionMs(510L).label)
    }

    @Test
    fun buildMemoryDeck_createsExactMatchedPairs() {
        val deck = buildMemoryDeck(seed = 42L, pairCount = 6)
        assertEquals(12, deck.size)
        val countsByEmoji = deck.groupingBy { it.emoji }.eachCount()
        assertEquals(6, countsByEmoji.size)
        assertTrue(countsByEmoji.values.all { it == 2 })
    }

    @Test
    fun resolveVoteWinner_handlesVotesAndEmptyMap() {
        assertNull(resolveVoteWinner(emptyMap()))
        assertNull(resolveVoteWinner(mapOf("Alex" to 0)))
        val winner = resolveVoteWinner(mapOf("Alex" to 1, "Sam" to 3, "Mia" to 2))
        assertNotNull(winner)
        assertEquals("Sam", winner?.first)
        assertEquals(3, winner?.second)
    }

    @Test
    fun calculateMatchStars_awardsExpectedRatings() {
        assertEquals(3, calculateMatchStars(moves = 8, pairCount = 6))
        assertEquals(2, calculateMatchStars(moves = 12, pairCount = 6))
        assertEquals(1, calculateMatchStars(moves = 16, pairCount = 6))
    }

    @Test
    fun resolveCrewRoster_usesCrewNamesOrFallbackForSolo() {
        assertEquals(listOf("Alex", "Mia"), resolveCrewRoster(listOf("Alex", "Mia", " "), "Alex"))
        assertEquals(listOf("Alex", "Bestie", "MVP", "Wildcard"), resolveCrewRoster(listOf("Alex"), "Alex"))
        assertEquals(listOf("Sam", "Bestie", "MVP", "Wildcard"), resolveCrewRoster(emptyList(), "Sam"))
    }

    @Test
    fun shuffledPrompts_preservesFullPromptSet() {
        val p1 = shuffledPrompts(1L)
        val p2 = shuffledPrompts(2L)
        assertEquals(p1.size, p2.size)
        assertEquals(p1.toSet(), p2.toSet())
    }
}
