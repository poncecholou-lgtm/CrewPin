package com.example

import com.example.data.local.CrewMessageEntity
import com.example.ui.screens.BUZZ_ALL_TARGET
import com.example.ui.screens.BUZZ_REF_PREFIX
import com.example.ui.screens.CHESS_REF_PREFIX
import com.example.ui.screens.ChatSlashCommand
import com.example.ui.screens.ChessColor
import com.example.ui.screens.ChessGameState
import com.example.ui.screens.ChessStatus
import com.example.ui.screens.MentionCandidate
import com.example.ui.screens.SPOILER_REF_LABEL
import com.example.ui.screens.applyChessMove
import com.example.ui.screens.applyMentionInsertion
import com.example.ui.screens.detectEmojiBurst
import com.example.ui.screens.extractActiveMentionQuery
import com.example.ui.screens.filterMentionCandidates
import com.example.ui.screens.findMentionSpans
import com.example.ui.screens.isBuzzTargetedAtMe
import com.example.ui.screens.isMessageMentioningName
import com.example.ui.screens.latestChessStatesByGameId
import com.example.ui.screens.legalChessMoves
import com.example.ui.screens.parseChatSlashCommand
import com.example.ui.screens.putCrewTheme
import com.example.ui.screens.resignChessGame
import com.example.ui.screens.resolveCrewChatTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChatFunAndChessTest {

    @Test
    fun slashCommands_rollFlip8BallWhoSpoilerBuzzTotChess_parseCleanly() {
        val rng = Random(42)
        val roll = parseChatSlashCommand("/roll 2d6", listOf("Alice", "Bob"), "Alice", rng)
        assertTrue(roll is ChatSlashCommand.PostMessage)
        assertTrue((roll as ChatSlashCommand.PostMessage).content.contains("2d6"))
        assertEquals("GAME", roll.refLabel)

        val d20 = parseChatSlashCommand("/roll 20", listOf("Alice"), "Alice", rng)
        assertTrue(d20 is ChatSlashCommand.PostMessage)
        assertTrue((d20 as ChatSlashCommand.PostMessage).content.contains("d20"))

        val flip = parseChatSlashCommand("/flip", listOf("Alice"), "Alice", rng)
        assertTrue(flip is ChatSlashCommand.PostMessage)
        val flipContent = (flip as ChatSlashCommand.PostMessage).content
        assertTrue(flipContent.contains("Heads") || flipContent.contains("Tails"))

        val ball = parseChatSlashCommand("/8ball pizza tonight?", listOf("Alice"), "Alice", rng)
        assertTrue(ball is ChatSlashCommand.PostMessage)
        assertTrue((ball as ChatSlashCommand.PostMessage).content.contains("pizza tonight?"))

        val who = parseChatSlashCommand("/who pays next", listOf("Alice", "Bob"), "Alice", rng)
        assertTrue(who is ChatSlashCommand.PostMessage)
        val whoText = (who as ChatSlashCommand.PostMessage).content
        assertTrue(whoText.contains("Alice") || whoText.contains("Bob"))

        val spoiler = parseChatSlashCommand("/spoiler Darth Vader is Luke's dad", emptyList(), "Alice", rng)
        assertEquals(ChatSlashCommand.PostMessage("Darth Vader is Luke's dad", SPOILER_REF_LABEL), spoiler)

        val buzzTarget = parseChatSlashCommand("/buzz @Bob", listOf("Alice", "Bob"), "Alice", rng)
        assertTrue(buzzTarget is ChatSlashCommand.PostMessage)
        assertEquals("${BUZZ_REF_PREFIX}Bob", (buzzTarget as ChatSlashCommand.PostMessage).refLabel)

        val buzzAll = parseChatSlashCommand("/poke", listOf("Alice", "Bob"), "Alice", rng)
        assertEquals("${BUZZ_REF_PREFIX}$BUZZ_ALL_TARGET", (buzzAll as ChatSlashCommand.PostMessage).refLabel)

        val tot = parseChatSlashCommand("/tot Ramen | Tacos", emptyList(), "Alice", rng)
        assertEquals(ChatSlashCommand.ThisOrThat("Ramen", "Tacos"), tot)

        val chess = parseChatSlashCommand("/chess @Bob", emptyList(), "Alice", rng)
        assertEquals(ChatSlashCommand.StartChess("Bob"), chess)
    }

    @Test
    fun emojiBursts_and_buzzTargeting_behaveAsExpected() {
        assertNotNull(detectEmojiBurst("Happy Birthday Alice!!"))
        assertNotNull(detectEmojiBurst("Let's celebrate 🎉"))
        assertNotNull(detectEmojiBurst("Miss you ❤️"))
        assertNull(detectEmojiBurst("Just grabbing coffee"))

        assertTrue(isBuzzTargetedAtMe("${BUZZ_REF_PREFIX}bob", "Bob"))
        assertTrue(isBuzzTargetedAtMe("${BUZZ_REF_PREFIX}$BUZZ_ALL_TARGET", "Bob"))
        assertFalse(isBuzzTargetedAtMe("${BUZZ_REF_PREFIX}Alice", "Bob"))
        assertFalse(isBuzzTargetedAtMe("SPOILER", "Bob"))
    }

    @Test
    fun perCrewChatTheme_persistsPerCrewId() {
        var csv = ""
        csv = putCrewTheme(csv, "crew_1", 2)
        csv = putCrewTheme(csv, "crew_2", 4)
        assertEquals(2, resolveCrewChatTheme(csv, "crew_1").id)
        assertEquals(4, resolveCrewChatTheme(csv, "crew_2").id)
        assertEquals(0, resolveCrewChatTheme(csv, "crew_other").id)
    }

    @Test
    fun chess_encodeDecode_legalMoves_and_scholarsMateCheckmate() {
        val initial = ChessGameState(
            gameId = "g1",
            whiteUid = "u1",
            whiteName = "Alice",
            blackName = "Bob"
        )
        val roundTrip = ChessGameState.decode(initial.encode())
        assertEquals(initial, roundTrip)

        // Scholar's mate sequence: 1. e4 e5 2. Qh5 Nc6 3. Bc4 Nf6 4. Qxf7#
        val e2 = 6 * 8 + 4
        val e4 = 4 * 8 + 4
        assertTrue(e4 in legalChessMoves(initial.board, e2, ChessColor.WHITE))
        val s1 = applyChessMove(initial, e2, e4, "u1", "Alice")!!
        assertEquals(ChessColor.BLACK, s1.turn)

        val e7 = 1 * 8 + 4
        val e5 = 3 * 8 + 4
        val s2 = applyChessMove(s1, e7, e5, "u2", "Bob")!!
        assertEquals("u2", s2.blackUid)

        val d1 = 7 * 8 + 3
        val h5 = 3 * 8 + 7
        val s3 = applyChessMove(s2, d1, h5, "u1", "Alice")!!

        val b8 = 0 * 8 + 1
        val c6 = 2 * 8 + 2
        val s4 = applyChessMove(s3, b8, c6, "u2", "Bob")!!

        val f1 = 7 * 8 + 5
        val c4 = 4 * 8 + 2
        val s5 = applyChessMove(s4, f1, c4, "u1", "Alice")!!

        val g8 = 0 * 8 + 6
        val f6 = 2 * 8 + 5
        val s6 = applyChessMove(s5, g8, f6, "u2", "Bob")!!

        val f7 = 1 * 8 + 5
        val s7 = applyChessMove(s6, h5, f7, "u1", "Alice")!!
        assertEquals(ChessStatus.CHECKMATE, s7.status)
        assertEquals("Alice", s7.winnerName)
        assertTrue(s7.isFinished())

        val resigned = resignChessGame(s6, ChessColor.BLACK)
        assertEquals(ChessStatus.RESIGNED, resigned.status)
        assertEquals("Alice", resigned.winnerName)

        val messages = listOf(
            CrewMessageEntity(id = "m1", content = initial.encode(), refLabel = "${CHESS_REF_PREFIX}g1"),
            CrewMessageEntity(id = "m2", content = s7.encode(), refLabel = "${CHESS_REF_PREFIX}g1")
        )
        val latest = latestChessStatesByGameId(messages)
        assertEquals(7, latest["g1"]?.moveCount)
        assertEquals(ChessStatus.CHECKMATE, latest["g1"]?.status)
    }

    @Test
    fun chess_stalemate_isDetected() {
        val boardChars = CharArray(64) { '.' }
        boardChars[7] = 'k'   // h8
        boardChars[13] = 'K'  // f7
        boardChars[21] = 'Q'  // f6 -> move to g6 (22)
        val preStalemate = ChessGameState(
            gameId = "stale1",
            whiteUid = "u1",
            whiteName = "Alice",
            blackUid = "u2",
            blackName = "Bob",
            board = String(boardChars),
            turn = ChessColor.WHITE
        )
        val after = applyChessMove(preStalemate, 21, 22, "u1", "Alice")!!
        assertEquals(ChessStatus.STALEMATE, after.status)
        assertTrue(after.isFinished())
    }

    @Test
    fun mentionAutocomplete_extractsFiltersInsertsAndHighlightsCleanly() {
        val candidates = listOf(
            MentionCandidate(name = "Alice", isOnline = false, isSelf = true),
            MentionCandidate(name = "Bob", isOnline = true, isSelf = false),
            MentionCandidate(name = "Bob Lee", isOnline = false, isSelf = false),
            MentionCandidate(name = "Bella", isOnline = false, isSelf = false)
        )

        // Trigger on bare '@' or '@b' or '/buzz @b', but NOT inside emails or '@ '
        val bare = extractActiveMentionQuery("@")
        assertNotNull(bare)
        assertEquals("", bare?.query)
        val bareList = filterMentionCandidates(candidates, bare!!.query)
        // Other online first, then other offline alphabetically, then self
        assertEquals(listOf("Bob", "Bella", "Bob Lee", "Alice"), bareList.map { it.name })

        // Space right after '@' (e.g. "meet @ 7") must NOT open popup
        assertNull(extractActiveMentionQuery("@ "))
        assertNull(extractActiveMentionQuery("meet @ 7"))

        // Last-name matching for multi-word names
        val lastNameQuery = extractActiveMentionQuery("yo @lee")!!
        assertEquals(listOf("Bob Lee"), filterMentionCandidates(candidates, lastNameQuery.query).map { it.name })

        val partial = extractActiveMentionQuery("Hey @b")!!
        assertEquals("b", partial.query)
        assertEquals(listOf("Bob", "Bella", "Bob Lee"), filterMentionCandidates(candidates, partial.query).map { it.name })

        // Ignore email addresses like user@b
        assertNull(extractActiveMentionQuery("test@gmail.com"))

        // Inserting preserves newlines after cursor and places cursor right after trailing space
        val multiLineDraft = "Hey @b\nsee you"
        val multiQuery = extractActiveMentionQuery(multiLineDraft, cursorIndex = 6)!!
        val (insertedText, nextCursor) = applyMentionInsertion(multiLineDraft, multiQuery, "Bob")
        assertEquals("Hey @Bob \nsee you", insertedText)
        assertEquals(9, nextCursor)

        // Longest-first mention span highlighting in messages without false positives
        val allNames = listOf("Bob", "Bob Lee", "Alice")
        val msg = "Hey @Bob Lee and @alice! Email me@bob.com"
        val spans = findMentionSpans(msg, allNames)
        assertEquals(listOf(4..11, 17..22), spans)
        assertTrue(isMessageMentioningName(msg, "Alice", allNames))
        assertFalse(isMessageMentioningName(msg, "Bob", allNames))
    }
}
