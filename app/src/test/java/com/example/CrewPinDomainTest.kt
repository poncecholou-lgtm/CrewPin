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

        val nowSec = System.currentTimeMillis() / 1000L
        val msgs = listOf(
            CrewMessageEntity(id = "c1", senderName = "Maya", content = "Hey!", kind = "TEXT", refLabel = ""),
            CrewMessageEntity(id = "s1", senderName = "Maya", content = "Finals week", kind = "TEXT", refLabel = "STATUS:STUDYING", createdAt = com.google.firebase.Timestamp(nowSec - 120L, 0)),
            CrewMessageEntity(id = "n1", senderName = "Maya", content = "Traffic was wild today", kind = "TEXT", refLabel = "NOTE:Rant", createdAt = com.google.firebase.Timestamp(nowSec - 60L, 0)),
            CrewMessageEntity(id = "n_old", senderName = "Maya", content = "Old expired note", kind = "TEXT", refLabel = "NOTE:Life", createdAt = com.google.firebase.Timestamp(nowSec - 90_000L, 0))
        )
        val nowMs = nowSec * 1000L
        val uiState = com.example.ui.CrewPinUiState(
            settings = com.example.data.prefs.CrewSettings(
                myName = "Guest",
                presenceStatus = com.example.data.prefs.PresenceStatus.SLEEPING,
                noteBubble = "Nap time"
            ),
            publicProfiles = listOf(
                PublicProfileDoc(
                    userId = "f1",
                    displayName = "Maya",
                    isOnline = true,
                    lastSeenAtMs = nowMs - 15_000L
                ),
                PublicProfileDoc(
                    userId = "f2",
                    displayName = "Aran",
                    isOnline = true,
                    lastSeenAtMs = nowMs - 600_000L // stale heartbeat -> must be offline
                )
            ),
            friends = listOf(
                FriendEntity(id = "f1", name = "Maya", emoji = "🎧"),
                FriendEntity(id = "f2", name = "Aran", emoji = "😄")
            ),
            chatMessages = msgs
        )

        assertEquals(1, uiState.crewNotes.size)
        assertEquals("n1", uiState.crewNotes.first().id)
        assertEquals(3, uiState.visibleChatMessages.size)
        assertTrue(uiState.visibleChatMessages.none { it.refLabel.startsWith("STATUS:") })

        val presences = uiState.memberPresencesAt(nowMs).associateBy { it.name }
        assertEquals(com.example.data.prefs.PresenceStatus.SLEEPING, presences["Guest"]?.status)
        assertEquals("Nap time", presences["Guest"]?.thoughtBubble)
        assertTrue(presences["Guest"]?.isActuallyOnline == true)
        assertEquals(com.example.data.prefs.PresenceStatus.STUDYING, presences["Maya"]?.status)
        assertEquals("Finals week", presences["Maya"]?.thoughtBubble)
        assertTrue(presences["Maya"]?.isActuallyOnline == true)
        assertEquals(com.example.data.prefs.PresenceStatus.OFFLINE, presences["Aran"]?.status)
        assertTrue(presences["Aran"]?.isActuallyOnline == false)
        assertEquals(2, uiState.onlineMemberCount(nowMs))
        assertEquals("online now", formatLastSeen(true, nowMs - 15_000L, nowMs))
        assertEquals("last seen 10m ago", formatLastSeen(true, nowMs - 600_000L, nowMs))
    }

    @Test
    fun uiSettingsAndBackgroundStyles_haveCleanDefaults() {
        val defaults = com.example.data.prefs.CrewSettings()
        assertEquals(1.0f, defaults.uiScale, 0.001f)
        assertEquals(1.0f, defaults.fontScale, 0.001f)
        assertEquals(0, defaults.chatBgPreset)
        assertTrue(com.example.data.prefs.AppBackgroundStyle.entries.size >= 8)
        assertEquals(3, com.example.data.music.SpotifyAuthService.VALID_TOP_RANGES.size)
        val track = com.example.data.music.MusicSearchResult(
            id = "sp_1",
            title = "Test Song",
            artist = "Test Artist",
            albumName = "Album",
            artworkUrl = null,
            previewUrl = null,
            appleMusicUrl = null,
            genre = "Spotify",
            spotifyUrl = "https://open.spotify.com/track/123"
        )
        assertEquals("https://open.spotify.com/track/123", track.openSpotifyUrl)
    }

    @Test
    fun chatMediaEncoding_roundTripsAllAttachmentTypes() {
        val (imgRef, imgContent) = com.example.data.media.encodeChatMedia(
            type = com.example.data.media.ChatMediaType.IMAGE,
            label = "sunset|beach.jpg",
            uriString = "file:///data/user/0/crew_media/img_1.jpg"
        )
        val parsedImg = com.example.data.media.parseChatAttachment(
            CrewMessageEntity(id = "m1", refLabel = imgRef, content = imgContent)
        )
        assertEquals(com.example.data.media.ChatMediaType.IMAGE, parsedImg?.type)
        assertEquals("sunset beach.jpg", parsedImg?.label)
        assertEquals("file:///data/user/0/crew_media/img_1.jpg", parsedImg?.uriString)

        val (camRef, camContent) = com.example.data.media.encodeChatMedia(
            type = com.example.data.media.ChatMediaType.CAMERA,
            label = "Camera Photo",
            uriString = "file:///data/user/0/crew_media/cam_1.jpg"
        )
        val parsedCam = com.example.data.media.parseChatAttachment(
            CrewMessageEntity(id = "m2", refLabel = camRef, content = camContent)
        )
        assertEquals(com.example.data.media.ChatMediaType.CAMERA, parsedCam?.type)

        val (fileRef, fileContent) = com.example.data.media.encodeChatMedia(
            type = com.example.data.media.ChatMediaType.FILE,
            label = "itinerary.pdf",
            uriString = "file:///data/user/0/crew_media/file_1.pdf",
            sizeBytes = 2048L
        )
        val parsedFile = com.example.data.media.parseChatAttachment(
            CrewMessageEntity(id = "m3", refLabel = fileRef, content = fileContent)
        )
        assertEquals(com.example.data.media.ChatMediaType.FILE, parsedFile?.type)
        assertEquals("itinerary.pdf", parsedFile?.label)
        assertEquals(2048L, parsedFile?.sizeBytes)

        val (voiceRef, voiceContent) = com.example.data.media.encodeChatMedia(
            type = com.example.data.media.ChatMediaType.VOICE,
            label = "Voice Message",
            uriString = "file:///data/user/0/crew_media/voice_1.m4a",
            durationSec = 17
        )
        val parsedVoice = com.example.data.media.parseChatAttachment(
            CrewMessageEntity(id = "m4", refLabel = voiceRef, content = voiceContent)
        )
        assertEquals(com.example.data.media.ChatMediaType.VOICE, parsedVoice?.type)
        assertEquals(17, parsedVoice?.durationSec)
    }

    @Test
    fun listeningAndLastPlayedStatus_parsesHttpsArtworkAndRejectsInsecureUrls() {
        val nowSec = System.currentTimeMillis() / 1000L
        val msgs = listOf(
            CrewMessageEntity(
                id = "sp1",
                senderName = "Maya",
                content = "Listening now: Midnight City, M83",
                kind = "TEXT",
                refLabel = "STATUS:LISTENING|https://i.scdn.co/image/abc123",
                createdAt = com.google.firebase.Timestamp(nowSec - 30L, 0)
            ),
            CrewMessageEntity(
                id = "sp2",
                senderName = "Leo",
                content = "Last played: Sunset, The Midnight",
                kind = "TEXT",
                refLabel = "STATUS:LAST_PLAYED|https://i.scdn.co/image/xyz789",
                createdAt = com.google.firebase.Timestamp(nowSec - 150L, 0)
            ),
            CrewMessageEntity(
                id = "sp3",
                senderName = "Kai",
                content = "Listening now: Demo, Artist",
                kind = "TEXT",
                refLabel = "STATUS:LISTENING|http://insecure.example/cover.jpg",
                createdAt = com.google.firebase.Timestamp(nowSec - 20L, 0)
            ),
            CrewMessageEntity(
                id = "sp4",
                senderName = "Zoe",
                content = "Listening now: Test, Artist",
                kind = "TEXT",
                refLabel = "STATUS:LISTENING|javascript:alert(1)",
                createdAt = com.google.firebase.Timestamp(nowSec - 10L, 0)
            )
        )
        val nowMs = nowSec * 1000L
        val uiState = com.example.ui.CrewPinUiState(
            settings = com.example.data.prefs.CrewSettings(myName = "Guest"),
            publicProfiles = listOf(
                PublicProfileDoc(userId = "f1", displayName = "Maya", isOnline = true, lastSeenAtMs = nowMs),
                PublicProfileDoc(userId = "f2", displayName = "Leo", isOnline = true, lastSeenAtMs = nowMs),
                PublicProfileDoc(userId = "f3", displayName = "Kai", isOnline = true, lastSeenAtMs = nowMs),
                PublicProfileDoc(userId = "f4", displayName = "Zoe", isOnline = true, lastSeenAtMs = nowMs)
            ),
            friends = listOf(
                FriendEntity(id = "f1", name = "Maya", emoji = "🎧"),
                FriendEntity(id = "f2", name = "Leo", emoji = "🎶"),
                FriendEntity(id = "f3", name = "Kai", emoji = "🎵"),
                FriendEntity(id = "f4", name = "Zoe", emoji = "🎤")
            ),
            chatMessages = msgs
        )

        val byName = uiState.memberPresences.associateBy { it.name }
        assertEquals(com.example.data.prefs.PresenceStatus.LISTENING, byName["Maya"]?.status)
        assertEquals("https://i.scdn.co/image/abc123", byName["Maya"]?.artworkUrl)
        assertEquals(false, byName["Maya"]?.isLastPlayed)

        assertEquals(com.example.data.prefs.PresenceStatus.LISTENING, byName["Leo"]?.status)
        assertEquals("https://i.scdn.co/image/xyz789", byName["Leo"]?.artworkUrl)
        assertEquals(true, byName["Leo"]?.isLastPlayed)

        assertEquals(com.example.data.prefs.PresenceStatus.LISTENING, byName["Kai"]?.status)
        assertEquals(null, byName["Kai"]?.artworkUrl)

        assertEquals(com.example.data.prefs.PresenceStatus.LISTENING, byName["Zoe"]?.status)
        assertEquals(null, byName["Zoe"]?.artworkUrl)
    }

    @Test
    fun profileValidation_enforcesUsernameDisplayNameBioAndCooldown() {
        assertEquals("alex_99", normalizeUsernameInput("  @Alex_99  "))
        assertTrue(validateUsername("alex_01") is UsernameValidationResult.Valid)
        assertTrue(validateUsername("ab") is UsernameValidationResult.Invalid)
        assertTrue(validateUsername("a".repeat(21)) is UsernameValidationResult.Invalid)
        assertTrue(!isValidUsername("Alex!"))
        assertTrue(!isValidUsername("alex-01"))
        assertTrue(isValidUsername("crew_member_2026"))

        assertEquals("Display name can't be empty.", validateDisplayName("   "))
        assertEquals(null, validateDisplayName("Alex"))
        assertTrue(validateDisplayName("x".repeat(31)) != null)

        assertEquals(null, validateBio("Always down for late night ramen."))
        assertTrue(validateBio("b".repeat(81)) != null)

        val now = 1_750_000_000_000L
        assertEquals(0, daysUntilUsernameChange(0L, now))
        assertEquals(30, daysUntilUsernameChange(now, now))
        assertEquals(15, daysUntilUsernameChange(now - (15L * 24L * 60L * 60L * 1000L), now))
        assertEquals(0, daysUntilUsernameChange(now - USERNAME_CHANGE_COOLDOWN_MS, now))
    }

    @Test
    fun profilePrivacyAndDefaults_enforceGenderVisibilityAvatarSuggestionEmailMaskAndBlocks() {
        assertEquals(AvatarChoice.PURPLE, suggestAvatarForGender(UserGender.FEMALE))
        assertEquals(AvatarChoice.BLUE, suggestAvatarForGender(UserGender.MALE))
        assertEquals(AvatarChoice.BLUE, suggestAvatarForGender(UserGender.OTHER))
        assertEquals(AvatarChoice.BLUE, suggestAvatarForGender(UserGender.PREFER_NOT_TO_SAY))
        assertEquals(AvatarChoice.BLUE, suggestAvatarForGender(null))

        assertEquals("hot***@gmail.com", maskEmail("hotline@gmail.com"))
        assertEquals("a***@crewpin.app", maskEmail("al@crewpin.app"))
        assertEquals("", maskEmail(null))

        // Owner always sees own gender even if showGender is false
        assertTrue(canViewMemberGender(isOwner = true, showGender = false, sharesCrew = true))
        // Crew member sees gender only when showGender is true
        assertTrue(!canViewMemberGender(isOwner = false, showGender = false, sharesCrew = true))
        assertTrue(canViewMemberGender(isOwner = false, showGender = true, sharesCrew = true))
        // Non-crew-member never sees gender
        assertTrue(!canViewMemberGender(isOwner = false, showGender = true, sharesCrew = false))

        // Mutual block hiding: hides if blocked by me OR if they blocked me, never hides self
        val me = "uid_me"
        assertTrue(!isHiddenByBlock(me, me, setOf("uid_a"), setOf("uid_b")))
        assertTrue(isHiddenByBlock("uid_a", me, setOf("uid_a"), emptySet()))
        assertTrue(isHiddenByBlock("uid_b", me, emptySet(), setOf("uid_b")))
        assertTrue(!isHiddenByBlock("uid_c", me, setOf("uid_a"), setOf("uid_b")))
    }

    @Test
    fun mediaPipeline_scalesDimensionsNormalizesGifUrlsAndPreservesBrokenChatMediaState() {
        // Landscape > 1600px scales long side to 1600
        val (w1, h1) = com.example.data.media.computeScaledDimensions(4000, 3000, 1600)
        assertEquals(1600, w1)
        assertEquals(1200, h1)

        // Portrait thumbnail > 400px scales long side to 400
        val (tw, th) = com.example.data.media.computeScaledDimensions(1200, 2400, 400)
        assertEquals(200, tw)
        assertEquals(400, th)

        // Small image stays untouched
        val (sw, sh) = com.example.data.media.computeScaledDimensions(800, 600, 1600)
        assertEquals(800, sw)
        assertEquals(600, sh)

        // Download URL checks
        val validStorageUrl = "https://firebasestorage.googleapis.com/v0/b/demo.firebasestorage.app/o/crews%2Fc1%2Fchat%2Fimg.jpg?alt=media&token=abc-123"
        assertTrue(com.example.data.media.isValidFirebaseDownloadUrl(validStorageUrl))
        assertTrue(!com.example.data.media.isValidFirebaseDownloadUrl("file:///data/user/0/crew_media/img.jpg"))
        assertTrue(!com.example.data.media.isValidFirebaseDownloadUrl("https://firebasestorage.googleapis.com/no-token.jpg"))
        assertTrue(com.example.data.media.isDeviceLocalUri("file:///data/user/0/img.jpg"))
        assertTrue(com.example.data.media.isDeviceLocalUri("content://media/picker/1"))
        assertTrue(com.example.data.media.isRemoteHttpUrl(validStorageUrl))

        // Giphy webpage link normalizes to direct animated .gif
        assertEquals(
            "https://media.giphy.com/media/l0MYt5jPR6QX5pnqM/giphy.gif",
            com.example.data.media.normalizeDirectGifOrMediaUrl("https://giphy.com/gifs/happy-dance-l0MYt5jPR6QX5pnqM")
        )
        assertEquals(
            "https://i.imgur.com/abc123.gif",
            com.example.data.media.normalizeDirectGifOrMediaUrl("http://i.imgur.com/abc123.gifv")
        )
        assertTrue(com.example.data.media.isHtmlSharePageHost("https://tenor.com/view/cat-vibe-12345"))

        // ChatAttachment round-trips thumbUri and keeps broken/blank MEDIA:IMG visible for retry state
        val thumbUrl = "https://firebasestorage.googleapis.com/v0/b/demo/o/thumb.jpg?alt=media&token=t1"
        val (imgRef, imgContent) = com.example.data.media.encodeChatMedia(
            type = com.example.data.media.ChatMediaType.IMAGE,
            label = "trip.jpg",
            uriString = validStorageUrl
        )
        val parsed = com.example.data.media.parseChatAttachment(
            CrewMessageEntity(id = "c_img", refLabel = imgRef, content = imgContent, thumbUri = thumbUrl)
        )
        assertEquals(validStorageUrl, parsed?.uriString)
        assertEquals(thumbUrl, parsed?.thumbUriString)

        val brokenParsed = com.example.data.media.parseChatAttachment(
            CrewMessageEntity(id = "c_broken", refLabel = "MEDIA:IMG", content = "Photo|")
        )
        assertEquals(com.example.data.media.ChatMediaType.IMAGE, brokenParsed?.type)
        assertEquals("", brokenParsed?.uriString)
    }

    @Test
    fun chatReplyMetadataAndPreviewWorkCorrectly() {
        val textMsg = CrewMessageEntity(id = "m1", senderName = "Maya", content = "  Line one\nLine two   ")
        assertEquals("Line one Line two", com.example.ui.screens.buildReplyPreviewText(textMsg))
        org.junit.Assert.assertFalse(textMsg.hasReply)

        val (imgRef, imgContent) = com.example.data.media.encodeChatMedia(
            type = com.example.data.media.ChatMediaType.IMAGE,
            label = "party.gif",
            uriString = "https://media.giphy.com/media/abc/giphy.gif"
        )
        val gifMsg = CrewMessageEntity(id = "m2", senderName = "Sam", refLabel = imgRef, content = imgContent)
        assertEquals("GIF", com.example.ui.screens.buildReplyPreviewText(gifMsg))

        val (voiceRef, voiceContent) = com.example.data.media.encodeChatMedia(
            type = com.example.data.media.ChatMediaType.VOICE,
            label = "Voice Message",
            uriString = "file:///tmp/v.m4a",
            durationSec = 9
        )
        val voiceMsg = CrewMessageEntity(id = "m3", senderName = "Priya", refLabel = voiceRef, content = voiceContent)
        assertEquals("Voice message (0:09)", com.example.ui.screens.buildReplyPreviewText(voiceMsg))

        val store = com.example.data.repository.GuestCrewPinStore(defaultCurrency = "$")
        store.postChat(
            senderName = "Guest",
            senderEmoji = "😎",
            content = "I'm in!",
            replyToId = "msg1",
            replyToSender = "Maya",
            replyToPreview = "Anyone free for iced coffee before 5?"
        )
        val latest = store.messages.value.last()
        assertTrue(latest.hasReply)
        assertEquals("msg1", latest.replyToId)
        assertEquals("Maya", latest.replyToSender)
        assertEquals("Anyone free for iced coffee before 5?", latest.replyToPreview)
    }

    @Test
    fun crewInviteLinksAndSyncedMembers_extractCleanlyAndMergeRoster() {
        assertEquals(
            "crewpin://join?code=CREW-AB12CD",
            com.example.ui.CrewShareHelper.crewInviteDeepLink(" crew-ab12cd ")
        )
        val share = com.example.ui.CrewShareHelper.formatCrewInviteShareText("Night Owls", "CREW-AB12CD")
        assertTrue(share.contains("crewpin://join?code=CREW-AB12CD"))
        assertTrue(share.contains("CREW-AB12CD"))

        assertEquals(
            "CREW-AB12CD",
            com.example.ui.CrewShareHelper.extractInviteCode("crewpin://join?code=crew-ab12cd")
        )
        assertEquals(
            "CREW-99ZZAA",
            com.example.ui.CrewShareHelper.extractInviteCode("crewpin://invite/CREW-99ZZAA")
        )
        assertEquals(
            "CREW-XY77KQ",
            com.example.ui.CrewShareHelper.extractInviteCode(share.replace("CREW-AB12CD", "CREW-XY77KQ"))
        )
        assertEquals(
            "CREW-1234",
            com.example.ui.CrewShareHelper.extractInviteCode("  crew-1234 ")
        )

        val state = com.example.ui.CrewPinUiState(
            currentUserId = "uid_me",
            settings = com.example.data.prefs.CrewSettings(myName = "Alex"),
            activeCrew = CrewDoc(
                id = "c1",
                name = "Night Owls",
                memberUids = listOf("uid_me", "uid_sam", "uid_kai")
            ),
            publicProfiles = listOf(
                PublicProfileDoc(
                    userId = "uid_sam",
                    displayName = "Sam",
                    isOnline = true,
                    lastSeenAtMs = System.currentTimeMillis()
                ),
                PublicProfileDoc(userId = "uid_kai", displayName = "Kai", isOnline = false)
            ),
            friends = listOf(FriendEntity(id = "f1", name = "Maya", emoji = "🎧"))
        )
        assertEquals(listOf("Alex", "Sam", "Kai", "Maya"), state.memberNames)
        val presences = state.memberPresences.associateBy { it.name }
        assertEquals(com.example.data.prefs.PresenceStatus.ONLINE, presences["Sam"]?.status)
        assertEquals(com.example.data.prefs.PresenceStatus.OFFLINE, presences["Kai"]?.status)
    }

    @Test
    fun parseYouTubeApiError_extractsActivationUrlAndFriendlyMessage() {
        val raw403 = """
            {
              "error": {
                "code": 403,
                "message": "YouTube Data API v3 has not been used in project 227953655586 before or it is disabled. Enable it by visiting https://console.developers.google.com/apis/api/youtube.googleapis.com/overview?project=227953655586 then retry.",
                "errors": [
                  {
                    "message": "YouTube Data API v3 has not been used in project 227953655586 before or it is disabled.",
                    "domain": "usageLimits",
                    "reason": "accessNotConfigured"
                  }
                ]
              }
            }
        """.trimIndent()

        val parsed = com.example.data.music.parseYouTubeApiError(
            httpCode = 403,
            rawBody = raw403,
            errorLabel = "YouTube channel error"
        )
        assertTrue(parsed.isApiDisabled)
        assertEquals(
            "https://console.developers.google.com/apis/api/youtube.googleapis.com/overview?project=227953655586",
            parsed.actionUrl
        )
        assertTrue(parsed.userMessage.contains("YouTube Data API v3"))
        assertTrue(!parsed.userMessage.contains("https://console"))
    }

    @Test
    fun extractYouTubeVideoId_supportsCommonUrlsAndRejectsInvalid() {
        val id = "dQw4w9WgXcQ"
        assertEquals(id, com.example.ui.CrewShareHelper.extractYouTubeVideoId(id))
        assertEquals(id, com.example.ui.CrewShareHelper.extractYouTubeVideoId("https://youtu.be/$id?t=12"))
        assertEquals(id, com.example.ui.CrewShareHelper.extractYouTubeVideoId("https://www.youtube.com/watch?v=$id&list=PL123"))
        assertEquals(id, com.example.ui.CrewShareHelper.extractYouTubeVideoId("https://music.youtube.com/watch?v=$id"))
        assertEquals(id, com.example.ui.CrewShareHelper.extractYouTubeVideoId("https://www.youtube.com/shorts/$id"))
        assertEquals(id, com.example.ui.CrewShareHelper.extractYouTubeVideoId("https://www.youtube.com/embed/$id"))
        assertEquals(id, com.example.ui.CrewShareHelper.extractYouTubeVideoId("https://www.youtube.com/live/$id?feature=share"))
        assertEquals(null, com.example.ui.CrewShareHelper.extractYouTubeVideoId("https://www.youtube.com/results?search_query=test"))
        assertEquals(null, com.example.ui.CrewShareHelper.extractYouTubeVideoId("not-valid"))
        assertEquals(null, com.example.ui.CrewShareHelper.extractYouTubeVideoId("https://example.com/watch?v=$id"))
        assertEquals(null, com.example.ui.CrewShareHelper.extractYouTubeVideoId(null))
    }

    @Test
    fun crewPreferenceHelpers_roundTripWatermarksMutedIdsAndUnreadCounts() {
        val map = mapOf("crew_a" to 1000L, "crew_b" to 2500L)
        val csv = com.example.data.prefs.formatCrewTimestampMap(map)
        assertEquals(map, com.example.data.prefs.parseCrewTimestampMap(csv))
        assertTrue(com.example.data.prefs.parseCrewTimestampMap("bad_entry,crew_x:abc").isEmpty())

        val muted = setOf("crew_1", "crew_2")
        val mutedCsv = com.example.data.prefs.formatMutedCrewIds(muted)
        assertEquals(muted, com.example.data.prefs.parseMutedCrewIds(mutedCsv))
        assertTrue(com.example.data.prefs.parseMutedCrewIds(" , ").isEmpty())

        val timestamps = listOf(500L, 1000L, 1500L, 2000L)
        assertEquals(2, com.example.data.prefs.countUnreadAfterWatermark(timestamps, 1000L))
        assertEquals(4, com.example.data.prefs.countUnreadAfterWatermark(timestamps, 0L))
        assertEquals(0, com.example.data.prefs.countUnreadAfterWatermark(timestamps, 2500L))
    }

    @Test
    fun calculateSettlements_cancelsOutWhenSettlementExpenseIsLogged() {
        val initial = listOf(
            ExpenseEntity(
                id = "e1",
                title = "Dinner",
                paidBy = "Alex",
                amount = 60.0,
                splitAmong = listOf("Alex", "Sam", "Mia")
            )
        )
        val pending = CrewPinRepository.calculateSettlements(initial)
        assertEquals(2, pending.size)

        val afterSettleAll = initial + pending.mapIndexed { idx, transfer ->
            ExpenseEntity(
                id = "s$idx",
                title = "Settled up with ${transfer.toName}",
                paidBy = transfer.fromName,
                amount = transfer.amount,
                splitAmong = listOf(transfer.toName),
                linkedPlace = "SETTLEMENT"
            )
        }
        assertTrue(CrewPinRepository.calculateSettlements(afterSettleAll).isEmpty())
    }

    @Test
    fun voiceDataUri_roundTripsWithoutTruncation() {
        val fakeBase64 = "A".repeat(4000)
        val dataUri = "data:audio/mp4;base64,$fakeBase64"
        assertTrue(com.example.data.media.isAudioDataUri(dataUri))
        val parsed = com.example.data.media.parseAudioDataUri(dataUri)
        assertEquals("audio/mp4", parsed?.first)
        assertEquals(fakeBase64, parsed?.second)

        val (ref, content) = com.example.data.media.encodeChatMedia(
            type = com.example.data.media.ChatMediaType.VOICE,
            label = "Voice Message",
            uriString = dataUri,
            durationSec = 12
        )
        val att = com.example.data.media.parseChatAttachment(
            CrewMessageEntity(id = "v1", refLabel = ref, content = content)
        )
        assertEquals(com.example.data.media.ChatMediaType.VOICE, att?.type)
        assertEquals(12, att?.durationSec)
        assertEquals(dataUri, att?.uriString)
        assertEquals(null, com.example.data.media.parseAudioDataUri("https://example.com/a.m4a"))
        assertEquals(null, com.example.data.media.parseAudioDataUri("data:image/jpeg;base64,abc"))
    }

    @Test
    fun clusterMapPins_groupsOverlappingAndSeparatesDistantPins() {
        val accent = androidx.compose.ui.graphics.Color.Magenta
        val pins = listOf(
            com.example.ui.screens.MapPinNode(
                id = "m1", title = "Alex", subtitle = "Coffee", emoji = "☕",
                accent = accent, mapX = 0.5f, mapY = 0.5f, lat = 14.5995, lng = 120.9842,
                badge = "LIVE", isMemberPin = true, memberName = "Alex"
            ),
            com.example.ui.screens.MapPinNode(
                id = "m2", title = "Sam", subtitle = "Mall", emoji = "🛍️",
                accent = accent, mapX = 0.5f, mapY = 0.5f, lat = 14.5996, lng = 120.9843,
                badge = "NOW", isMemberPin = true, memberName = "Sam"
            ),
            com.example.ui.screens.MapPinNode(
                id = "m3", title = "Mia", subtitle = "Far away", emoji = "🏖️",
                accent = accent, mapX = 0.5f, mapY = 0.5f, lat = 14.6500, lng = 121.0500,
                badge = "NOW", isMemberPin = true, memberName = "Mia"
            )
        )

        val clustered = com.example.ui.screens.clusterMapPins(
            pins = pins,
            anchorLat = 14.5995,
            anchorLng = 120.9842,
            zoomLevel = 14.5,
            thresholdPx = 46.0
        )
        assertEquals(2, clustered.size)
        val group = clustered.first { it.isCluster }
        assertEquals(2, group.pins.size)
        val solo = clustered.first { !it.isCluster }
        assertEquals("m3", solo.singlePin?.id)

        // Zooming very close should split nearby pins apart
        val zoomedIn = com.example.ui.screens.clusterMapPins(
            pins = pins,
            anchorLat = 14.5995,
            anchorLng = 120.9842,
            zoomLevel = 19.5,
            thresholdPx = 46.0
        )
        assertEquals(3, zoomedIn.size)
    }

    @Test
    fun selectBestSpotifyImageUrl_prefersMediumHttpsAndSkipsInvalidEntries() {
        val picked = com.example.data.music.SpotifyAuthService.selectBestSpotifyImageUrl(
            listOf(
                "" to 640,
                "null" to 640,
                "http://i.scdn.co/image/large" to 640,
                "http://i.scdn.co/image/medium" to 300,
                "https://i.scdn.co/image/small" to 64
            )
        )
        assertEquals("https://i.scdn.co/image/medium", picked)

        val fallbackLargest = com.example.data.music.SpotifyAuthService.selectBestSpotifyImageUrl(
            listOf(
                "https://i.scdn.co/image/hd" to 640
            )
        )
        assertEquals("https://i.scdn.co/image/hd", fallbackLargest)

        val empty = com.example.data.music.SpotifyAuthService.selectBestSpotifyImageUrl(
            listOf("" to 0, "null" to 300, null to 640)
        )
        assertEquals(null, empty)
    }
}
