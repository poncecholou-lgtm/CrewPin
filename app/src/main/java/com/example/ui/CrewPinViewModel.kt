package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.local.*
import com.example.data.media.ChatMediaType
import com.example.data.media.CrewMediaUploader
import com.example.data.media.PendingChatMessage
import com.example.data.media.PendingChatUpload
import com.example.data.media.encodeChatMedia
import com.example.data.media.isGifMediaHint
import com.example.data.music.ChartHitTrack
import com.example.data.music.MusicLinkMetadata
import com.example.data.music.MusicSearchRepository
import com.example.data.music.MusicSearchResult
import com.example.data.music.PreviewPlayerState
import com.example.data.music.SoundtripAudioPlayer
import com.example.data.music.SpotifyAccessDeniedException
import com.example.data.music.SpotifyArtistItem
import com.example.data.music.SpotifyAuthService
import com.example.data.music.SpotifyNowPlayingTrack
import com.example.data.music.SpotifyPlaylistItem
import com.example.data.music.SpotifyRateLimitedException
import com.example.data.music.SpotifyTokenSession
import com.example.data.music.SpotifyTokenVault
import com.example.data.music.SpotifyUnauthorizedException
import com.example.data.music.YouTubeApiService
import com.example.data.music.YouTubePlaylistItem
import com.example.data.music.YouTubeSubscriptionItem
import com.example.data.music.YouTubeUnauthorizedException
import com.example.data.music.YouTubeVideoItem
import com.example.data.prefs.AppBackgroundStyle
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.CrewPetKind
import com.example.data.prefs.CrewPreferencesRepository
import com.example.data.prefs.CrewSettings
import com.example.data.prefs.PresenceStatus
import com.example.data.repository.CrewAward
import com.example.data.repository.CrewPinRepository
import com.example.data.repository.GuestCrewPinStore
import com.example.data.repository.SettlementTransfer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.google.firebase.auth.auth
import java.util.Currency
import java.util.Locale

const val NOTES_TTL_MS = 24L * 60L * 60L * 1000L

data class CrewPinUiState(
    val isLoading: Boolean = true,
    val isGuestMode: Boolean = false,
    val isDeviceOnline: Boolean = true,
    val currentUserId: String = "",
    val currentUserEmail: String? = null,
    val googlePhotoUrl: String? = null,
    val profile: UserProfileDoc? = null,
    val needsProfileSetup: Boolean = false,
    val publicProfiles: List<PublicProfileDoc> = emptyList(),
    val blockedByUids: Set<String> = emptySet(),
    val crews: List<CrewDoc> = emptyList(),
    val activeCrew: CrewDoc? = null,
    val settings: CrewSettings = CrewSettings(),
    val friends: List<FriendEntity> = emptyList(),
    val pings: List<LocationPingEntity> = emptyList(),
    val spots: List<SpotEntity> = emptyList(),
    val memories: List<MemoryEntity> = emptyList(),
    val quotes: List<QuoteEntity> = emptyList(),
    val jokes: List<InsideJokeEntity> = emptyList(),
    val capsules: List<TimeCapsuleEntity> = emptyList(),
    val jamTracks: List<JamTrackEntity> = emptyList(),
    val movies: List<MovieNightEntity> = emptyList(),
    val polls: List<PollEntity> = emptyList(),
    val countdowns: List<CountdownEntity> = emptyList(),
    val chatMessages: List<CrewMessageEntity> = emptyList(),
    val typingStatuses: List<TypingStatusDoc> = emptyList(),
    val readReceipts: List<ReadReceiptDoc> = emptyList(),
    val arcadeScores: List<ArcadeScoreDoc> = emptyList(),
    val arcadeMostLikelyRound: ArcadeRoundDoc? = null,
    val arcadeMostLikelyVotes: List<ArcadeVoteDoc> = emptyList(),
    val mostLikelyQuestions: List<MostLikelyQuestionDoc> = emptyList(),
    val pickWheelChoices: List<PickWheelChoiceDoc> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val snackbarMessage: String? = null,
    val errorMessage: String? = null
) {
    val pinnedMessages: List<CrewMessageEntity>
        get() = chatMessages
            .filter { it.pinned && !it.refLabel.startsWith("STATUS:") && !it.refLabel.startsWith("NOTE:") }
            .sortedByDescending { it.pinnedAtMs ?: it.updatedAtMs }
    val myBlockedUids: Set<String>
        get() = profile?.blockedUids?.toSet().orEmpty()

    val myMutedUids: Set<String>
        get() = profile?.mutedUids?.toSet().orEmpty()

    fun isHiddenMember(userId: String): Boolean =
        isHiddenByBlock(userId, currentUserId, myBlockedUids, blockedByUids)

    fun publicProfileFor(userId: String, fallbackName: String = ""): PublicProfileDoc? =
        publicProfiles.firstOrNull { userId.isNotBlank() && it.userId == userId }
            ?: if (fallbackName.isNotBlank()) publicProfiles.firstOrNull {
                it.displayName.equals(fallbackName, ignoreCase = true)
            } else null

    fun resolveMemberAvatarChoice(userId: String, fallbackName: String = ""): String {
        if (userId == currentUserId || (fallbackName.isNotBlank() && fallbackName == settings.myName)) {
            return profile?.avatarChoice?.takeIf { it.isNotBlank() } ?: settings.defaultAvatarChoice
        }
        return publicProfileFor(userId, fallbackName)?.avatarChoice.orEmpty()
    }

    fun resolveMemberPhotoUrl(userId: String, fallbackName: String = ""): String? {
        if (userId == currentUserId || (fallbackName.isNotBlank() && fallbackName == settings.myName)) {
            val choice = profile?.avatarChoice?.lowercase().orEmpty()
            return if (choice == "blue" || choice == "purple") null
            else settings.profilePhotoUri.takeIf { it.isNotBlank() } ?: profile?.photoUrl
        }
        val pub = publicProfileFor(userId, fallbackName)
        return if (pub?.avatarChoice.equals("google", ignoreCase = true)) pub?.photoUrl else null
    }
    val activeLiveOut: LocationPingEntity?
        get() = pings.firstOrNull {
            it.active && it.pingKind == PingKind.LIVE_OUT &&
                it.userId == currentUserId &&
                (it.expiresAtMs == null || it.expiresAtMs > System.currentTimeMillis())
        }

    val activeComeThroughs: List<LocationPingEntity>
        get() = pings.filter {
            it.active && (it.pingKind == PingKind.COME_THROUGH || it.pingKind == PingKind.LIVE_OUT) &&
                (it.expiresAtMs == null || it.expiresAtMs > System.currentTimeMillis()) &&
                !isHiddenMember(it.userId)
        }

    val recentHomeSafe: List<LocationPingEntity>
        get() = pings.filter { it.pingKind == PingKind.HOME_SAFE }.take(5)

    val nowPlaying: JamTrackEntity?
        get() = jamTracks.firstOrNull { it.playing }

    val syncedCrewMembers: List<PublicProfileDoc>
        get() {
            val uids = activeCrew?.memberUids.orEmpty()
            return uids.mapNotNull { uid ->
                if (uid.isBlank() || uid == currentUserId || isHiddenMember(uid)) null
                else publicProfileFor(uid)
            }
        }

    val memberNames: List<String>
        get() {
            val combined = buildList {
                add(settings.myName)
                syncedCrewMembers.forEach { pub ->
                    if (pub.displayName.isNotBlank()) add(pub.displayName)
                }
                friends.forEach { friend ->
                    if (friend.name.isNotBlank()) add(friend.name)
                }
            }
            return combined.distinctBy { it.lowercase() }
        }

    val settlements: List<SettlementTransfer>
        get() = CrewPinRepository.calculateSettlements(expenses)

    val awards: List<CrewAward>
        get() = CrewPinRepository.calculateAwards(quotes, memories, jamTracks, pings, expenses)

    val unlockedCapsuleCount: Int
        get() = capsules.count { !it.opened && System.currentTimeMillis() >= it.unlockAtMs }

    val isActiveCrewMuted: Boolean
        get() {
            val crewId = activeCrew?.id ?: return false
            return com.example.data.prefs.parseMutedCrewIds(settings.mutedCrewIdsCsv).contains(crewId)
        }

    val unreadChatCount: Int
        get() {
            val crewId = activeCrew?.id ?: return 0
            val lastRead = com.example.data.prefs.parseCrewTimestampMap(settings.lastReadChatMsByCrewCsv)[crewId] ?: 0L
            val timestamps = chatMessages
                .filter {
                    !it.refLabel.startsWith("STATUS:") &&
                        !it.refLabel.startsWith("NOTE:") &&
                        it.userId.isNotBlank() &&
                        it.userId != currentUserId &&
                        !isHiddenMember(it.userId)
                }
                .map { it.createdAtMs }
            return com.example.data.prefs.countUnreadAfterWatermark(timestamps, lastRead)
        }

    val unreadMapCount: Int
        get() {
            val crewId = activeCrew?.id ?: return 0
            val lastSeen = com.example.data.prefs.parseCrewTimestampMap(settings.lastSeenMapMsByCrewCsv)[crewId] ?: 0L
            val timestamps = pings
                .filter {
                    it.userId.isNotBlank() &&
                        it.userId != currentUserId &&
                        !isHiddenMember(it.userId)
                }
                .map { it.createdAtMs }
            return com.example.data.prefs.countUnreadAfterWatermark(timestamps, lastSeen)
        }

    val unsettledBillsCount: Int
        get() = settlements.size

    val isCrewOwner: Boolean
        get() = activeCrew?.ownerId == currentUserId

    val isCrewAdmin: Boolean
        get() = isCrewOwner || (activeCrew?.adminUids?.contains(currentUserId) == true)

    val crewNotes: List<CrewMessageEntity>
        get() {
            val cutoff = System.currentTimeMillis() - NOTES_TTL_MS
            return chatMessages
                .filter {
                    it.refLabel.startsWith("NOTE:") &&
                        it.createdAtMs >= cutoff &&
                        !isHiddenMember(it.userId)
                }
                .sortedByDescending { it.createdAtMs }
        }

    val visibleChatMessages: List<CrewMessageEntity>
        get() = chatMessages.filterNot { it.refLabel.startsWith("STATUS:") }

    val memberPresences: List<CrewMemberPresence>
        get() = memberPresencesAt(System.currentTimeMillis())

    fun onlineMemberCount(nowMs: Long = System.currentTimeMillis()): Int =
        memberPresencesAt(nowMs).count { it.isActuallyOnline }

    fun memberPresencesAt(nowMs: Long = System.currentTimeMillis()): List<CrewMemberPresence> {
        val cutoff = nowMs - NOTES_TTL_MS
        val latestByMember = chatMessages
            .filter { it.refLabel.startsWith("STATUS:") && it.createdAtMs >= cutoff }
            .groupBy { it.senderName }
            .mapValues { (_, msgs) -> msgs.maxByOrNull { it.createdAtMs } }

        return memberNames.mapNotNull { name ->
            val isMe = name == settings.myName
            val latestStatusMsg = latestByMember[name]
            val rawStatusKey = latestStatusMsg?.refLabel
                ?.removePrefix("STATUS:")
                ?.substringBefore("|")
            val rawArtwork = latestStatusMsg?.refLabel
                ?.takeIf { it.startsWith("STATUS:") && it.contains("|") }
                ?.substringAfter("|")
                ?.trim()
                ?.takeIf { it.startsWith("https://", ignoreCase = true) }
            val isLastPlayedStatus = rawStatusKey == "LAST_PLAYED"
            val parsedFromMsg = when (rawStatusKey) {
                "LAST_PLAYED" -> PresenceStatus.LISTENING
                else -> rawStatusKey?.let { key -> PresenceStatus.entries.firstOrNull { it.name == key } }
            }
            val friend = friends.firstOrNull { it.name == name }

            if (isMe) {
                val myBubble = settings.noteBubble.ifBlank {
                    latestStatusMsg?.content ?: settings.presenceStatus.hint
                }
                val myIsLastPlayed = myBubble.startsWith("Last played:", ignoreCase = true) || isLastPlayedStatus
                val selfOnline = !isGuestMode && isDeviceOnline && settings.presenceStatus != PresenceStatus.OFFLINE
                CrewMemberPresence(
                    userId = currentUserId,
                    name = name,
                    emoji = settings.myEmoji,
                    photoUri = resolveMemberPhotoUrl(currentUserId, name),
                    status = if (selfOnline) settings.presenceStatus else PresenceStatus.OFFLINE,
                    thoughtBubble = myBubble,
                    updatedAtMs = latestStatusMsg?.createdAtMs ?: 0L,
                    artworkUrl = if (settings.presenceStatus == PresenceStatus.LISTENING || myIsLastPlayed) rawArtwork else null,
                    isLastPlayed = myIsLastPlayed,
                    isActuallyOnline = selfOnline,
                    lastSeenAtMs = if (selfOnline) nowMs else 0L
                )
            } else {
                val pub = publicProfileFor("", name)
                val resolvedUid = latestStatusMsg?.userId?.takeIf { it.isNotBlank() }
                    ?: chatMessages.lastOrNull { it.senderName == name && it.userId.isNotBlank() }?.userId
                    ?: pub?.userId?.takeIf { it.isNotBlank() }
                    ?: friend?.id
                    ?: ""
                if (isHiddenMember(resolvedUid)) return@mapNotNull null
                val resolvedPub = pub ?: publicProfileFor(resolvedUid, name)
                val realOnline = resolvedPub != null && isPresenceActuallyOnline(
                    isOnline = resolvedPub.isOnline,
                    lastSeenAtMs = resolvedPub.lastSeenAtMs,
                    nowMs = nowMs
                )
                val resolvedStatus = if (!realOnline) {
                    PresenceStatus.OFFLINE
                } else {
                    parsedFromMsg ?: PresenceStatus.ONLINE
                }
                val resolvedBubble = latestStatusMsg?.content?.takeIf { it.isNotBlank() }
                    ?: friend?.roleTag?.takeIf { it.isNotBlank() }
                    ?: resolvedStatus.hint
                val otherIsLastPlayed = isLastPlayedStatus || resolvedBubble.startsWith("Last played:", ignoreCase = true)
                CrewMemberPresence(
                    userId = resolvedUid,
                    name = name,
                    emoji = friend?.emoji ?: latestStatusMsg?.senderEmoji ?: "😄",
                    photoUri = resolveMemberPhotoUrl(resolvedUid, name),
                    status = resolvedStatus,
                    thoughtBubble = resolvedBubble,
                    updatedAtMs = latestStatusMsg?.createdAtMs ?: 0L,
                    artworkUrl = rawArtwork,
                    isLastPlayed = otherIsLastPlayed,
                    isActuallyOnline = realOnline,
                    lastSeenAtMs = resolvedPub?.lastSeenAtMs ?: 0L
                )
            }
        }
    }
}

data class CrewMemberPresence(
    val userId: String = "",
    val name: String,
    val emoji: String,
    val photoUri: String?,
    val status: PresenceStatus,
    val thoughtBubble: String,
    val updatedAtMs: Long,
    val artworkUrl: String? = null,
    val isLastPlayed: Boolean = false,
    val isActuallyOnline: Boolean = false,
    val lastSeenAtMs: Long = 0L
)

data class MusicSearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<MusicSearchResult> = emptyList(),
    val errorMessage: String? = null
)

data class ChartHitsUiState(
    val regionCode: String = "us",
    val isLoading: Boolean = false,
    val hits: List<ChartHitTrack> = emptyList(),
    val errorMessage: String? = null
)

data class LinkImportUiState(
    val isLoading: Boolean = false,
    val imported: MusicLinkMetadata? = null,
    val errorMessage: String? = null
)

data class LiveStreamUiState(
    val tunedInLive: Boolean = false,
    val autoPlayQueue: Boolean = true,
    val currentStreamerName: String? = null
)

data class ActiveAudioMeta(
    val title: String = "",
    val artist: String = "",
    val artworkUrl: String? = null
)

data class YouTubeEmbedUiState(
    val trackId: String? = null,
    val videoId: String? = null,
    val title: String = "",
    val artist: String = "",
    val isVisible: Boolean = false,
    val isPlaying: Boolean = false,
    val errorMessage: String? = null
)

data class SpotifyAuthUiState(
    val isConfigured: Boolean = false,
    val isConnected: Boolean = false,
    val isAuthorizing: Boolean = false,
    val isSyncing: Boolean = false,
    val displayName: String = "",
    val profileUrl: String = "",
    val autoStreamSync: Boolean = true,
    val currentlyPlaying: SpotifyNowPlayingTrack? = null,
    val lastPlayedTrack: SpotifyNowPlayingTrack? = null,
    val isLastPlayedDimmed: Boolean = false,
    val showStoppedListeningSheet: Boolean = false,
    val recentTracks: List<MusicSearchResult> = emptyList(),
    val topTimeRange: String = "short_term",
    val isLoadingLibrary: Boolean = false,
    val needsReconnectForScopes: Boolean = false,
    val topTracks: List<MusicSearchResult> = emptyList(),
    val topArtists: List<SpotifyArtistItem> = emptyList(),
    val savedTracks: List<MusicSearchResult> = emptyList(),
    val playlists: List<SpotifyPlaylistItem> = emptyList(),
    val libraryError: String? = null,
    val statusNote: String? = null,
    val clientIdPreview: String = ""
)

data class YouTubeAuthUiState(
    val isConnected: Boolean = false,
    val isAuthorizing: Boolean = false,
    val isLoadingLibrary: Boolean = false,
    val connectedAccountEmail: String = "",
    val channelTitle: String = "",
    val channelHandle: String = "",
    val channelUrl: String = "",
    val channelAvatarUrl: String? = null,
    val playlists: List<YouTubePlaylistItem> = emptyList(),
    val likedVideos: List<YouTubeVideoItem> = emptyList(),
    val subscriptions: List<YouTubeSubscriptionItem> = emptyList(),
    val errorMessage: String? = null,
    val actionUrl: String? = null
)

data class NoteMusicPickerUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<MusicSearchResult> = emptyList(),
    val isLoadingSuggestions: Boolean = false,
    val suggestions: List<MusicSearchResult> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class CrewPinViewModel(
    private val repository: CrewPinRepository?,
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String?,
    private val initialGooglePhotoUrl: String? = null,
    private val guestStore: GuestCrewPinStore? = null,
    private val prefsRepo: CrewPreferencesRepository? = null,
    private val musicRepository: MusicSearchRepository = MusicSearchRepository(),
    private val audioPlayer: SoundtripAudioPlayer = SoundtripAudioPlayer(),
    private val spotifyAuthService: SpotifyAuthService = SpotifyAuthService(),
    private val spotifyTokenVault: SpotifyTokenVault? = null,
    private val youTubeApiService: YouTubeApiService = YouTubeApiService()
) : ViewModel() {

    private val isGuestMode: Boolean = guestStore != null
    private val snackbarFlow = MutableStateFlow<String?>(null)
    private val _pendingUndoMessage = MutableStateFlow<CrewMessageEntity?>(null)
    val pendingUndoMessage: StateFlow<CrewMessageEntity?> = _pendingUndoMessage.asStateFlow()
    private val errorFlow = MutableStateFlow<String?>(null)
    private val selectedCrewIdFlow = MutableStateFlow<String?>(null)
    private val isBootstrappingFlow = MutableStateFlow(!isGuestMode)
    private val selectedPetFlow = MutableStateFlow(CrewPetKind.CAT)
    private val showGuideFlow = MutableStateFlow(true)
    private val musicProfileFlow = MutableStateFlow(MusicProfileSlice())
    private val appSettingsFlow = MutableStateFlow(AppSettingsSlice())

    private val _musicSearchState = MutableStateFlow(MusicSearchUiState())
    val musicSearchState: StateFlow<MusicSearchUiState> = _musicSearchState.asStateFlow()

    private val _chartHitsState = MutableStateFlow(ChartHitsUiState())
    val chartHitsState: StateFlow<ChartHitsUiState> = _chartHitsState.asStateFlow()

    private val _linkImportState = MutableStateFlow(LinkImportUiState())
    val linkImportState: StateFlow<LinkImportUiState> = _linkImportState.asStateFlow()

    private val _liveStreamState = MutableStateFlow(LiveStreamUiState())
    val liveStreamState: StateFlow<LiveStreamUiState> = _liveStreamState.asStateFlow()

    private val _activeAudioMeta = MutableStateFlow<ActiveAudioMeta?>(null)
    val activeAudioMeta: StateFlow<ActiveAudioMeta?> = _activeAudioMeta.asStateFlow()

    private val _youTubeEmbedState = MutableStateFlow(YouTubeEmbedUiState())
    val youTubeEmbedState: StateFlow<YouTubeEmbedUiState> = _youTubeEmbedState.asStateFlow()

    private val _spotifyAuthState = MutableStateFlow(
        SpotifyAuthUiState(
            isConfigured = spotifyAuthService.isConfigured(),
            clientIdPreview = maskClientId(spotifyAuthService.clientId())
        )
    )
    val spotifyAuthState: StateFlow<SpotifyAuthUiState> = _spotifyAuthState.asStateFlow()
    private var lastHandledSpotifyCode: String? = null

    private var youTubeAccessToken: String? = null
    private val _youTubeAuthState = MutableStateFlow(YouTubeAuthUiState())
    val youTubeAuthState: StateFlow<YouTubeAuthUiState> = _youTubeAuthState.asStateFlow()

    private val _noteMusicPickerState = MutableStateFlow(NoteMusicPickerUiState())
    val noteMusicPickerState: StateFlow<NoteMusicPickerUiState> = _noteMusicPickerState.asStateFlow()

    private val _memberProfileTarget = MutableStateFlow<MemberProfileTarget?>(null)
    val memberProfileTarget: StateFlow<MemberProfileTarget?> = _memberProfileTarget.asStateFlow()

    private val _focusedMapMemberUid = MutableStateFlow<String?>(null)
    val focusedMapMemberUid: StateFlow<String?> = _focusedMapMemberUid.asStateFlow()

    private val _draftChatMention = MutableStateFlow<String?>(null)
    val draftChatMention: StateFlow<String?> = _draftChatMention.asStateFlow()

    private val _profileSaveInProgress = MutableStateFlow(false)
    val profileSaveInProgress: StateFlow<Boolean> = _profileSaveInProgress.asStateFlow()

    private val _pendingChatUploads = MutableStateFlow<List<PendingChatUpload>>(emptyList())
    val pendingChatUploads: StateFlow<List<PendingChatUpload>> = _pendingChatUploads.asStateFlow()

    private val _pendingChatMessages = MutableStateFlow<List<PendingChatMessage>>(emptyList())
    val pendingChatMessages: StateFlow<List<PendingChatMessage>> = _pendingChatMessages.asStateFlow()

    private val _isDeviceOnline = MutableStateFlow(true)
    private var isAppOnline: Boolean = true
    private var wasPreviouslyOffline: Boolean = false

    private val _profileSetupCompletedOnce = MutableStateFlow(false)

    private var spotifyTokenSession: SpotifyTokenSession = SpotifyTokenSession("", "", 0L)
    private var inMemoryPkceVerifier: String = ""
    private var inMemoryPkceState: String = ""
    private var lastAutoBroadcastSpotifyKey: String? = null
    private var lastActiveSpotifyTrack: SpotifyNowPlayingTrack? = null
    private var spotifyStoppedAtMs: Long? = null
    private var spotifyBackoffDelayMs: Long = 20_000L
    private var spotifyPausedDueToAccessDenied: Boolean = false
    private var isAppForeground: Boolean = true
    private var activeRoute: String = "crew_chat"
    private var spotifyPollJob: Job? = null
    private var presenceHeartbeatJob: Job? = null

    private var appContext: Context? = null
    private val seenMessageIds = LinkedHashSet<String>()
    private var messagesNotifSeeded = false
    private val seenPingIds = LinkedHashSet<String>()
    private var pingsNotifSeeded = false

    private fun recordSeenId(set: LinkedHashSet<String>, id: String, maxSize: Int = 500): Boolean {
        if (id.isBlank()) return false
        val added = set.add(id)
        if (added && set.size > maxSize) {
            val it = set.iterator()
            if (it.hasNext()) {
                it.next()
                it.remove()
            }
        }
        return added
    }
    private var lastNotifCrewId: String? = null
    private var lastTypingWriteMs: Long = 0L
    private var lastTypingCrewId: String? = null
    private var typingAutoClearJob: Job? = null

    val audioPlayerState: StateFlow<PreviewPlayerState> = audioPlayer.state

    private val _trackMediaCache = MutableStateFlow<Map<String, MusicSearchResult>>(emptyMap())
    val trackMediaCache: StateFlow<Map<String, MusicSearchResult>> = _trackMediaCache.asStateFlow()

    private val _localAudioUriCache = MutableStateFlow<Map<String, String>>(emptyMap())
    val localAudioUriCache: StateFlow<Map<String, String>> = _localAudioUriCache.asStateFlow()

    private val defaultCurrency: String = runCatching {
        Currency.getInstance(Locale.getDefault()).symbol
    }.getOrDefault("$")

    private fun <T> Flow<List<T>>.catchFirestore(fallbackLabel: String): Flow<List<T>> =
        catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            errorFlow.value = root.message ?: fallbackLabel
            emit(emptyList())
        }

    private val profileFlow: Flow<UserProfileDoc?> =
        (guestStore?.profile
            ?: requireNotNull(repository).observeUserProfile(currentUserId)
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    errorFlow.value = root.message ?: "Failed to load profile"
                    emit(null)
                })
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), replay = 1)

    private val crewsFlow: Flow<List<CrewDoc>> =
        (guestStore?.crews
            ?: requireNotNull(repository).observeMyCrews(currentUserId)
                .catchFirestore("Failed to load crews"))
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), replay = 1)

    private val publicProfilesFlow: Flow<List<PublicProfileDoc>> =
        (guestStore?.publicProfiles
            ?: requireNotNull(repository).observeCrewPublicProfiles(currentUserId)
                .catchFirestore("Failed to load profiles"))
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), replay = 1)

    private val blockedByUidsFlow: Flow<Set<String>> =
        (if (guestStore != null) flowOf(emptySet())
        else requireNotNull(repository).observeBlockedByUids(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptySet())
            })
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), replay = 1)

    private val activeCrewFlow: Flow<CrewDoc?> = combine(
        profileFlow,
        crewsFlow,
        selectedCrewIdFlow
    ) { profile, crews, selectedId ->
        crews.firstOrNull { it.id == selectedId }
            ?: crews.firstOrNull { it.id == profile?.activeCrewId }
            ?: crews.firstOrNull()
    }.distinctUntilChanged { old, new -> old?.id == new?.id && old?.memberUids == new?.memberUids && old?.name == new?.name && old?.adminUids == new?.adminUids }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), replay = 1)

    private fun <T> crewListFlow(loader: (String) -> Flow<List<T>>, label: String): Flow<List<T>> =
        activeCrewFlow
            .map { it?.id }
            .distinctUntilChanged()
            .flatMapLatest { crewId ->
                if (crewId == null) flowOf(emptyList())
                else loader(crewId).catchFirestore(label)
            }

    private val friendsFlow = guestStore?.friends ?: crewListFlow({ requireNotNull(repository).observeFriends(it, currentUserId) }, "Failed to load crew")
    private val pingsFlow = (guestStore?.pings ?: crewListFlow({ requireNotNull(repository).observePings(it, currentUserId) }, "Failed to load map pins"))
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), replay = 1)
    private val spotsFlow = guestStore?.spots ?: crewListFlow({ requireNotNull(repository).observeSpots(it, currentUserId) }, "Failed to load spots")
    private val memoriesFlow = guestStore?.memories ?: crewListFlow({ requireNotNull(repository).observeMemories(it, currentUserId) }, "Failed to load memories")
    private val quotesFlow = guestStore?.quotes ?: crewListFlow({ requireNotNull(repository).observeQuotes(it, currentUserId) }, "Failed to load quotes")
    private val jokesFlow = guestStore?.jokes ?: crewListFlow({ requireNotNull(repository).observeJokes(it, currentUserId) }, "Failed to load jokes")
    private val capsulesFlow = guestStore?.capsules ?: crewListFlow({ requireNotNull(repository).observeCapsules(it, currentUserId) }, "Failed to load capsules")
    private val jamTracksFlow = guestStore?.jamTracks ?: crewListFlow({ requireNotNull(repository).observeJamTracks(it, currentUserId) }, "Failed to load jam queue")
    private val moviesFlow = guestStore?.movies ?: crewListFlow({ requireNotNull(repository).observeMovies(it, currentUserId) }, "Failed to load movies")
    private val pollsFlow = guestStore?.polls ?: crewListFlow({ requireNotNull(repository).observePolls(it, currentUserId) }, "Failed to load polls")
    private val countdownsFlow = guestStore?.countdowns ?: crewListFlow({ requireNotNull(repository).observeCountdowns(it, currentUserId) }, "Failed to load countdowns")
    private val messagesFlow = (guestStore?.messages ?: crewListFlow({ requireNotNull(repository).observeMessages(it, currentUserId) }, "Failed to load chat"))
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), replay = 1)
    private val typingStatusesFlow = guestStore?.typingStatuses ?: crewListFlow({ requireNotNull(repository).observeTypingStatuses(it, currentUserId) }, "Failed to load typing")
    private val readReceiptsFlow = if (guestStore != null) flowOf(emptyList()) else crewListFlow({ requireNotNull(repository).observeReadReceipts(it, currentUserId) }, "Failed to load read receipts")
    private val localArcadeScores = MutableStateFlow<List<ArcadeScoreDoc>>(emptyList())
    private val localArcadeRound = MutableStateFlow<ArcadeRoundDoc?>(null)
    private val localArcadeVotes = MutableStateFlow<List<ArcadeVoteDoc>>(emptyList())
    private val localMostLikelyQuestions = MutableStateFlow<List<MostLikelyQuestionDoc>>(emptyList())
    private val localPickWheelChoices = MutableStateFlow<List<PickWheelChoiceDoc>>(emptyList())
    private val arcadeScoresFlow = if (guestStore != null) localArcadeScores else crewListFlow({ requireNotNull(repository).observeArcadeScores(it, currentUserId) }, "Failed to load arcade scores")
    private val arcadeRoundFlow = if (guestStore != null) localArcadeRound else crewListFlow({ requireNotNull(repository).observeArcadeRounds(it, currentUserId) }, "Failed to load arcade round").map { list -> list.firstOrNull { it.id == "mostLikely" } ?: list.firstOrNull() }
    private val arcadeVotesFlow = if (guestStore != null) localArcadeVotes else crewListFlow({ requireNotNull(repository).observeArcadeVotes(it, currentUserId) }, "Failed to load arcade votes")
    private val mostLikelyQuestionsFlow = if (guestStore != null) localMostLikelyQuestions else crewListFlow({ requireNotNull(repository).observeMostLikelyQuestions(it, currentUserId) }, "Couldn't load questions")
    private val pickWheelChoicesFlow = if (guestStore != null) localPickWheelChoices else crewListFlow({ requireNotNull(repository).observePickWheelChoices(it, currentUserId) }, "Couldn't load wheel choices")
    private val expensesFlow = guestStore?.expenses ?: crewListFlow({ requireNotNull(repository).observeExpenses(it, currentUserId) }, "Failed to load expenses")

    private val localPrefsFlow = combine(
        selectedPetFlow,
        showGuideFlow,
        musicProfileFlow,
        appSettingsFlow
    ) { pet, guide, musicProfile, appExtra ->
        LocalPrefsSlice(pet, guide, musicProfile, appExtra)
    }

    private val metaFlow = combine(
        profileFlow,
        crewsFlow,
        activeCrewFlow,
        isBootstrappingFlow,
        localPrefsFlow
    ) { profile, crews, activeCrew, bootstrapping, localPrefs ->
        MetaSlice(
            profile = profile,
            crews = crews,
            activeCrew = activeCrew,
            bootstrapping = bootstrapping,
            petKind = localPrefs.petKind,
            showGuide = localPrefs.showGuide,
            musicProfile = localPrefs.musicProfile,
            appExtra = localPrefs.appExtra
        )
    }

    private val socialFlow = combine(friendsFlow, pingsFlow, spotsFlow) { friends, pings, spots ->
        SocialSlice(friends, pings, spots)
    }

    private val vaultFlow = combine(memoriesFlow, quotesFlow, jokesFlow, capsulesFlow) { m, q, j, c ->
        VaultSlice(m, q, j, c)
    }

    private val hangoutFlow = combine(jamTracksFlow, moviesFlow, pollsFlow, countdownsFlow) { t, m, p, c ->
        HangoutSlice(t, m, p, c)
    }

    private val commFlow = combine(
        messagesFlow,
        expensesFlow,
        typingStatusesFlow,
        readReceiptsFlow,
        snackbarFlow,
        errorFlow
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        CommSlice(
            messages = args[0] as List<CrewMessageEntity>,
            expenses = args[1] as List<ExpenseEntity>,
            typingStatuses = args[2] as List<TypingStatusDoc>,
            readReceipts = args[3] as List<ReadReceiptDoc>,
            snackbar = args[4] as String?,
            error = args[5] as String?
        )
    }

    private val directoryFlow = combine(
        publicProfilesFlow,
        blockedByUidsFlow,
        _profileSetupCompletedOnce,
        _isDeviceOnline
    ) { pubs, blockedBy, setupDone, deviceOnline ->
        DirectorySlice(pubs, blockedBy, setupDone, deviceOnline)
    }

    private val arcadeFlow = combine(
        arcadeScoresFlow,
        arcadeRoundFlow,
        arcadeVotesFlow,
        mostLikelyQuestionsFlow,
        pickWheelChoicesFlow
    ) { scores, round, votes, questions, choices ->
        ArcadeSlice(scores, round, votes, questions, choices)
    }

    private val userEmail: String? = initialEmail

    val uiState: StateFlow<CrewPinUiState> = combine(
        metaFlow,
        socialFlow,
        vaultFlow,
        hangoutFlow,
        commFlow,
        directoryFlow,
        arcadeFlow
    ) { values ->
        val meta = values[0] as MetaSlice
        val social = values[1] as SocialSlice
        val vault = values[2] as VaultSlice
        val hangout = values[3] as HangoutSlice
        val comm = values[4] as CommSlice
        val dir = values[5] as DirectorySlice
        val arcade = values[6] as ArcadeSlice
        val crew = meta.activeCrew
        val profile = meta.profile
        val mp = meta.musicProfile
        val ax = meta.appExtra
        val resolvedAvatarChoice = profile?.avatarChoice?.takeIf { it.isNotBlank() } ?: ax.defaultAvatarChoice
        val resolvedPhotoUri = when (resolvedAvatarChoice.lowercase()) {
            "blue", "purple" -> ""
            "google" -> profile?.photoUrl?.takeIf { it.isNotBlank() } ?: initialGooglePhotoUrl.orEmpty()
            else -> ax.profilePhotoUri.ifBlank { initialGooglePhotoUrl.orEmpty() }
        }
        val derivedSettings = CrewSettings(
            crewName = crew?.name ?: "My Crew",
            myName = profile?.displayName ?: initialDisplayName.ifBlank { "You" },
            myUsername = profile?.username?.ifBlank { ax.myUsername } ?: ax.myUsername,
            myGender = profile?.gender ?: ax.myGender,
            myShowGender = profile?.showGender ?: ax.myShowGender,
            myEmoji = profile?.emoji ?: "😎",
            profilePhotoUri = resolvedPhotoUri,
            defaultAvatarChoice = resolvedAvatarChoice,
            bio = profile?.bio?.ifBlank { ax.bio } ?: ax.bio,
            statusLine = ax.statusLine,
            presenceStatus = ax.presenceStatus,
            noteBubble = ax.noteBubble,
            currencySymbol = crew?.currencySymbol ?: defaultCurrency,
            inviteCode = crew?.inviteCode ?: "",
            petKind = meta.petKind,
            showBeginnerGuide = meta.showGuide,
            themeMode = ax.themeMode,
            backgroundStyle = ax.backgroundStyle,
            uiScale = ax.uiScale,
            fontScale = ax.fontScale,
            chatBgPreset = ax.chatBgPreset,
            preferredHitsRegion = ax.preferredHitsRegion,
            compactCards = ax.compactCards,
            spotifyAccount = mp.spotifyAccount,
            youtubeAccount = mp.youtubeAccount,
            favoriteGenres = mp.favoriteGenres,
            favoriteArtists = mp.favoriteArtists,
            signatureAnthem = mp.signatureAnthem,
            navOrderCsv = ax.navOrderCsv,
            startRoute = ax.startRoute,
            showNavLabels = ax.showNavLabels,
            hiddenNavRoutesCsv = ax.hiddenNavRoutesCsv,
            accentColorIndex = ax.accentColorIndex,
            isSunny = when {
                // A theme picked on this device is authoritative; use the cloud value only before any local pick.
                ax.themePicked -> ax.isSunny
                profile?.theme != null && profile.themePicked -> !profile.theme.equals("midnight", ignoreCase = true)
                else -> ax.isSunny
            },
            transitionMode = ax.transitionMode,
            welcomeBannerShown = ax.welcomeBannerShown || (profile?.themePicked == true),
            themePicked = ax.themePicked || (profile?.themePicked == true),
            streakCount = ax.streakCount,
            lastCheckInDay = ax.lastCheckInDay,
            bingoCheckedCsv = ax.bingoCheckedCsv,
            lastReadChatMsByCrewCsv = ax.lastReadChatMsByCrewCsv,
            lastSeenMapMsByCrewCsv = ax.lastSeenMapMsByCrewCsv,
            lastSeenBillsMsByCrewCsv = ax.lastSeenBillsMsByCrewCsv,
            mutedCrewIdsCsv = ax.mutedCrewIdsCsv,
            chatThemeByCrewCsv = ax.chatThemeByCrewCsv
        )
        val requiresSetup = !isGuestMode && !meta.bootstrapping && !dir.setupDone &&
            (profile == null || profile.username.isBlank())
        CrewPinUiState(
            isLoading = meta.bootstrapping,
            isGuestMode = isGuestMode,
            isDeviceOnline = dir.isDeviceOnline,
            currentUserId = currentUserId,
            currentUserEmail = userEmail ?: profile?.email?.takeIf { it.isNotBlank() },
            googlePhotoUrl = initialGooglePhotoUrl ?: profile?.photoUrl,
            profile = profile,
            needsProfileSetup = requiresSetup,
            publicProfiles = dir.publicProfiles,
            blockedByUids = dir.blockedByUids,
            crews = meta.crews,
            activeCrew = crew,
            settings = derivedSettings,
            friends = social.friends,
            pings = social.pings,
            spots = social.spots,
            memories = vault.memories,
            quotes = vault.quotes,
            jokes = vault.jokes,
            capsules = vault.capsules,
            jamTracks = hangout.tracks,
            movies = hangout.movies,
            polls = hangout.polls,
            countdowns = hangout.countdowns,
            chatMessages = comm.messages,
            typingStatuses = comm.typingStatuses,
            readReceipts = comm.readReceipts,
            arcadeScores = arcade.scores,
            arcadeMostLikelyRound = arcade.round,
            arcadeMostLikelyVotes = arcade.votes,
            mostLikelyQuestions = arcade.questions,
            pickWheelChoices = arcade.choices,
            expenses = comm.expenses,
            snackbarMessage = comm.snackbar,
            errorMessage = comm.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = CrewPinUiState(
            isLoading = !isGuestMode,
            isGuestMode = isGuestMode,
            currentUserId = currentUserId,
            currentUserEmail = initialEmail
        )
    )

    init {
        viewModelScope.launch {
            audioPlayer.state.collect { audio ->
                val err = audio.errorMessage
                if (!err.isNullOrBlank()) {
                    snackbarFlow.value = err
                    audioPlayer.clearError()
                }
            }
        }
        viewModelScope.launch {
            audioPlayer.completedTrackEvents.collect { completedId ->
                val live = _liveStreamState.value
                val state = uiState.value
                val nowPlaying = state.nowPlaying
                if (live.tunedInLive && nowPlaying != null && completedId == nowPlaying.id) {
                    if (live.autoPlayQueue && state.jamTracks.size > 1) {
                        playNextLiveTrack(appContext)
                    } else if (live.autoPlayQueue) {
                        streamTrackForced(nowPlaying, appContext)
                    }
                }
            }
        }
        if (repository != null) {
            viewModelScope.launch {
                combine(profileFlow, crewsFlow) { profile, crews ->
                    val peerUids = crews.flatMap { it.memberUids }.filter { it != currentUserId }.distinct().sorted()
                    val crewIds = crews.map { it.id }.distinct().sorted()
                    Triple(profile?.username.orEmpty(), peerUids, crewIds)
                }
                    .distinctUntilChanged()
                    .collect { (username, _, _) ->
                        if (username.isNotBlank()) {
                            syncPublicProfileSnapshot(isOnline = isAppForeground && isAppOnline)
                            restartPresenceHeartbeat()
                        }
                    }
            }
        }
        viewModelScope.launch {
            activeCrewFlow.collect { crew ->
                if (crew?.id != lastNotifCrewId) {
                    lastNotifCrewId = crew?.id
                    seenMessageIds.clear()
                    messagesNotifSeeded = false
                    seenPingIds.clear()
                    pingsNotifSeeded = false
                }
            }
        }
        viewModelScope.launch {
            messagesFlow.collect { list ->
                val state = uiState.value
                val currentCrewId = state.activeCrew?.id
                if (currentCrewId == null) return@collect
                if (!messagesNotifSeeded) {
                    list.takeLast(500).forEach { recordSeenId(seenMessageIds, it.id) }
                    messagesNotifSeeded = true
                    return@collect
                }
                val ctx = appContext ?: run {
                    list.takeLast(500).forEach { recordSeenId(seenMessageIds, it.id) }
                    return@collect
                }
                val myMuted = state.myMutedUids
                val crewMuted = state.isActiveCrewMuted
                val suppressInChat = isAppForeground && activeRoute == "crew_chat"
                list.forEach { msg ->
                    if (recordSeenId(seenMessageIds, msg.id)) {
                        val isRealChat = !msg.refLabel.startsWith("STATUS:") && !msg.refLabel.startsWith("NOTE:")
                        val isFromOther = msg.userId.isNotBlank() && msg.userId != currentUserId
                        val isAllowed = msg.userId !in myMuted && !state.isHiddenMember(msg.userId)
                        // Older messages can re-enter the 300-message window; don't notify for those
                        val isRecent = System.currentTimeMillis() - msg.createdAtMs < 24L * 60 * 60 * 1000
                        if (isRecent && isRealChat && isFromOther && isAllowed && !crewMuted && !suppressInChat && !isAppForeground) {
                            val preview = if (msg.refLabel.startsWith("MEDIA:")) "Sent an attachment" else msg.content
                            com.example.notifications.CrewNotificationHelper.notifyNewMessage(
                                context = ctx,
                                messageId = msg.id,
                                senderName = msg.senderName.ifBlank { "Crew member" },
                                preview = preview,
                                crewName = state.settings.crewName
                            )
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            pingsFlow.collect { list ->
                val state = uiState.value
                val currentCrewId = state.activeCrew?.id
                if (currentCrewId == null) return@collect
                if (!pingsNotifSeeded) {
                    list.takeLast(500).forEach { recordSeenId(seenPingIds, it.id) }
                    pingsNotifSeeded = true
                    return@collect
                }
                val ctx = appContext ?: run {
                    list.takeLast(500).forEach { recordSeenId(seenPingIds, it.id) }
                    return@collect
                }
                val myMuted = state.myMutedUids
                val crewMuted = state.isActiveCrewMuted
                val suppressInMap = isAppForeground && activeRoute == "crew_map"
                list.forEach { ping ->
                    if (recordSeenId(seenPingIds, ping.id)) {
                        val isFromOther = ping.userId.isNotBlank() && ping.userId != currentUserId
                        val isAllowed = ping.userId !in myMuted && !state.isHiddenMember(ping.userId)
                        if (isFromOther && isAllowed && !crewMuted && !suppressInMap && !isAppForeground) {
                            val label = when (ping.pingKind) {
                                PingKind.HOME_SAFE -> "Home safe"
                                PingKind.COME_THROUGH -> "Come through"
                                PingKind.LIVE_OUT -> "Shared spot"
                            }
                            com.example.notifications.CrewNotificationHelper.notifyNewCheckIn(
                                context = ctx,
                                pingId = ping.id,
                                memberName = ping.friendName.ifBlank { "Crew member" },
                                statusLabel = label,
                                placeLabel = ping.statusText
                            )
                        }
                    }
                }
            }
        }
        if (prefsRepo != null) {
            appSettingsFlow.update {
                it.copy(
                    isSunny = prefsRepo.getIsSunnySync(),
                    transitionMode = prefsRepo.getTransitionModeSync(),
                    welcomeBannerShown = prefsRepo.getWelcomeBannerShownSync(),
                    themePicked = prefsRepo.getThemePickedSync()
                )
            }
            viewModelScope.launch {
                prefsRepo.settings.collect { prefs ->
                    selectedPetFlow.value = prefs.petKind
                    showGuideFlow.value = prefs.showBeginnerGuide
                    musicProfileFlow.value = MusicProfileSlice(
                        spotifyAccount = prefs.spotifyAccount,
                        youtubeAccount = prefs.youtubeAccount,
                        favoriteGenres = prefs.favoriteGenres,
                        favoriteArtists = prefs.favoriteArtists,
                        signatureAnthem = prefs.signatureAnthem
                    )
                    appSettingsFlow.value = AppSettingsSlice(
                        myUsername = prefs.myUsername,
                        myGender = prefs.myGender,
                        myShowGender = prefs.myShowGender,
                        profilePhotoUri = prefs.profilePhotoUri,
                        defaultAvatarChoice = prefs.defaultAvatarChoice,
                        bio = prefs.bio,
                        statusLine = prefs.statusLine,
                        presenceStatus = prefs.presenceStatus,
                        noteBubble = prefs.noteBubble,
                        themeMode = prefs.themeMode,
                        backgroundStyle = prefs.backgroundStyle,
                        uiScale = prefs.uiScale,
                        fontScale = prefs.fontScale,
                        chatBgPreset = prefs.chatBgPreset,
                        preferredHitsRegion = prefs.preferredHitsRegion,
                        compactCards = prefs.compactCards,
                        navOrderCsv = prefs.navOrderCsv,
                        startRoute = prefs.startRoute,
                        showNavLabels = prefs.showNavLabels,
                        hiddenNavRoutesCsv = prefs.hiddenNavRoutesCsv,
                        accentColorIndex = prefs.accentColorIndex,
                        isSunny = prefs.isSunny,
                        transitionMode = prefs.transitionMode,
                        welcomeBannerShown = prefs.welcomeBannerShown,
                        themePicked = prefs.themePicked,
                        streakCount = prefs.streakCount,
                        lastCheckInDay = prefs.lastCheckInDay,
                        bingoCheckedCsv = prefs.bingoCheckedCsv,
                        lastReadChatMsByCrewCsv = prefs.lastReadChatMsByCrewCsv,
                        lastSeenMapMsByCrewCsv = prefs.lastSeenMapMsByCrewCsv,
                        lastSeenBillsMsByCrewCsv = prefs.lastSeenBillsMsByCrewCsv,
                        mutedCrewIdsCsv = prefs.mutedCrewIdsCsv,
                        chatThemeByCrewCsv = prefs.chatThemeByCrewCsv
                    )
                    if (_chartHitsState.value.hits.isEmpty() && !_chartHitsState.value.isLoading) {
                        _chartHitsState.update { it.copy(regionCode = prefs.preferredHitsRegion) }
                    }
                }
            }
            viewModelScope.launch {
                prefsRepo.spotifyAutoStreamSyncFlow.collect { enabled ->
                    _spotifyAuthState.update { it.copy(autoStreamSync = enabled) }
                    restartSpotifySyncLoop()
                }
            }
            viewModelScope.launch {
                val vaulted = spotifyTokenVault?.loadSession()
                if (vaulted != null && vaulted.isConnected) {
                    spotifyTokenSession = vaulted
                    _spotifyAuthState.update {
                        it.copy(
                            isConfigured = spotifyAuthService.isConfigured(),
                            isConnected = true,
                            displayName = vaulted.displayName,
                            profileUrl = vaulted.profileUrl
                        )
                    }
                    restartSpotifySyncLoop()
                }
            }
        }
        if (repository != null) {
            viewModelScope.launch {
                profileFlow.collect { profile ->
                    // Adopt the cloud theme only once, before a local pick exists, so a stale profile snapshot
                    // cannot revert a theme change that is still being saved.
                    val localThemePicked = appSettingsFlow.value.themePicked
                    if (profile != null && profile.themePicked && !localThemePicked) {
                        val remoteSunny = !profile.theme.equals("midnight", ignoreCase = true)
                        val remoteTransition = if (profile.themeTransition.equals("fade", ignoreCase = true)) "fade" else "ripple"
                        appSettingsFlow.update {
                            it.copy(
                                isSunny = remoteSunny,
                                transitionMode = remoteTransition,
                                themePicked = true,
                                welcomeBannerShown = true
                            )
                        }
                        prefsRepo?.setIsSunny(remoteSunny)
                        prefsRepo?.setTransitionMode(remoteTransition)
                        prefsRepo?.setThemePicked(true)
                        prefsRepo?.setWelcomeBannerShown(true)
                    }
                }
            }
            viewModelScope.launch {
                // Wait briefly for the first Firestore profile snapshot without auto-creating an incomplete profile doc.
                delay(450L)
                isBootstrappingFlow.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.stop()
    }

    fun setPetKind(petKind: CrewPetKind) {
        selectedPetFlow.value = petKind
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setPetKind(petKind) }
        }
    }

    fun dismissBeginnerGuide() {
        showGuideFlow.value = false
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setShowBeginnerGuide(false) }
        }
    }

    fun restoreBeginnerGuide() {
        showGuideFlow.value = true
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setShowBeginnerGuide(true) }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        appSettingsFlow.update { it.copy(themeMode = mode) }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setThemeMode(mode) }
        }
        snackbarFlow.value = "Theme set to ${mode.label}"
    }

    fun setIsSunny(isSunny: Boolean, showSnackbar: Boolean = false) {
        val themeKey = if (isSunny) "sunny" else "midnight"
        appSettingsFlow.update {
            it.copy(isSunny = isSunny, themePicked = true, welcomeBannerShown = true)
        }
        prefsRepo?.let { repo ->
            viewModelScope.launch {
                repo.setIsSunny(isSunny)
                repo.setThemePicked(true)
                repo.setWelcomeBannerShown(true)
            }
        }
        repository?.let { repo ->
            viewModelScope.launch {
                repo.updateThemePreferences(theme = themeKey, themePicked = true)
            }
        }
        if (showSnackbar) {
            snackbarFlow.value = if (isSunny) "Switched to Sunny theme" else "Switched to Midnight theme"
        }
    }

    fun setTransitionMode(mode: String) {
        val clean = if (mode.equals("fade", ignoreCase = true)) "fade" else "ripple"
        appSettingsFlow.update { it.copy(transitionMode = clean) }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setTransitionMode(clean) }
        }
        repository?.let { repo ->
            viewModelScope.launch {
                repo.updateThemePreferences(themeTransition = clean)
            }
        }
    }

    fun setWelcomeBannerShown(shown: Boolean) {
        appSettingsFlow.update { it.copy(welcomeBannerShown = shown) }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setWelcomeBannerShown(shown) }
        }
    }

    fun keepSunnyFromBanner() {
        setIsSunny(isSunny = true, showSnackbar = false)
    }

    fun setBackgroundStyle(style: AppBackgroundStyle) {
        appSettingsFlow.update { it.copy(backgroundStyle = style) }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setBackgroundStyle(style) }
        }
    }

    fun setUiScale(scale: Float) {
        val clamped = scale.coerceIn(0.85f, 1.25f)
        appSettingsFlow.update { it.copy(uiScale = clamped) }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setUiScale(clamped) }
        }
    }

    fun setFontScale(scale: Float) {
        val clamped = scale.coerceIn(0.85f, 1.30f)
        appSettingsFlow.update { it.copy(fontScale = clamped) }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setFontScale(clamped) }
        }
    }

    fun setChatBgPreset(preset: Int) {
        val clamped = preset.coerceIn(0, 5)
        appSettingsFlow.update { it.copy(chatBgPreset = clamped) }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setChatBgPreset(clamped) }
        }
    }

    fun setCrewChatTheme(themeIndex: Int) {
        val crewId = uiState.value.activeCrew?.id ?: return
        val nextCsv = com.example.ui.screens.putCrewTheme(
            appSettingsFlow.value.chatThemeByCrewCsv,
            crewId,
            themeIndex
        )
        appSettingsFlow.update { it.copy(chatThemeByCrewCsv = nextCsv) }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setChatThemeByCrewCsv(nextCsv) }
        }
    }

    fun setPreferredHitsRegion(regionCode: String) {
        val clean = regionCode.lowercase().takeIf { it.length == 2 } ?: "us"
        appSettingsFlow.update { it.copy(preferredHitsRegion = clean) }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setPreferredHitsRegion(clean) }
        }
        loadTopHits(regionCode = clean, force = true)
    }

    fun setCompactCards(compact: Boolean) {
        appSettingsFlow.update { it.copy(compactCards = compact) }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setCompactCards(compact) }
        }
    }

    fun setNavigationPrefs(
        navOrderCsv: String,
        startRoute: String,
        showNavLabels: Boolean,
        hiddenNavRoutesCsv: String
    ) {
        appSettingsFlow.update {
            it.copy(
                navOrderCsv = navOrderCsv,
                startRoute = startRoute,
                showNavLabels = showNavLabels,
                hiddenNavRoutesCsv = hiddenNavRoutesCsv
            )
        }
        prefsRepo?.let { repo ->
            viewModelScope.launch {
                repo.setNavigationPrefs(navOrderCsv, startRoute, showNavLabels, hiddenNavRoutesCsv)
            }
        }
        snackbarFlow.value = "Navigation updated!"
    }

    fun setAccentColorIndex(index: Int) {
        val clamped = index.coerceIn(0, 5)
        appSettingsFlow.update { it.copy(accentColorIndex = clamped) }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setAccentColorIndex(clamped) }
        }
    }

    fun checkInDailyStreak(promptTitle: String, postToChat: Boolean = true) {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        val current = appSettingsFlow.value
        if (current.lastCheckInDay == today) {
            snackbarFlow.value = "Already checked in today (${current.streakCount}-day streak)"
            return
        }
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val yesterday = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)
        val nextCount = if (current.lastCheckInDay == yesterday) current.streakCount + 1 else 1
        appSettingsFlow.update { it.copy(streakCount = nextCount, lastCheckInDay = today) }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setStreakState(nextCount, today) }
        }
        if (postToChat) {
            sendChat("Checked in for Day $nextCount: $promptTitle", uiState.value.settings.myName)
        }
        syncPublicProfileSnapshot(isOnline = isAppForeground)
        snackbarFlow.value = "Streak extended to Day $nextCount"
    }

    fun toggleBingoTile(tileIndex: Int) {
        val currentSet = appSettingsFlow.value.bingoCheckedCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toMutableSet()
        if (tileIndex in currentSet) currentSet.remove(tileIndex) else currentSet.add(tileIndex)
        val nextCsv = currentSet.sorted().joinToString(",")
        appSettingsFlow.update { it.copy(bingoCheckedCsv = nextCsv) }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setBingoCheckedCsv(nextCsv) }
        }
    }

    fun resetBingo() {
        appSettingsFlow.update { it.copy(bingoCheckedCsv = "") }
        prefsRepo?.let { repo ->
            viewModelScope.launch { repo.setBingoCheckedCsv("") }
        }
        snackbarFlow.value = "Bingo board cleared"
    }

    fun clearMusicArtworkCache() {
        _trackMediaCache.value = emptyMap()
        snackbarFlow.value = "Cleared cached song artwork & previews"
    }

    fun saveAccountProfile(
        crewName: String,
        myName: String,
        myEmoji: String,
        currency: String,
        bio: String,
        statusLine: String,
        pickedPhotoUri: String?,
        clearPhoto: Boolean,
        defaultAvatarChoice: String? = null
    ) {
        val cleanBio = bio.trim().take(160)
        val cleanStatus = statusLine.trim().ifBlank { "Down to hang!" }.take(60)
        val resolvedChoice = (defaultAvatarChoice ?: appSettingsFlow.value.defaultAvatarChoice)
            .trim()
            .lowercase()
            .takeIf { it == "blue" || it == "purple" } ?: ""
        updateCrewSettings(crewName, myName, myEmoji, currency)

        viewModelScope.launch {
            val resolvedPhoto = when {
                clearPhoto -> {
                    prefsRepo?.clearProfileAvatar()
                    ""
                }
                !pickedPhotoUri.isNullOrBlank() && pickedPhotoUri != appSettingsFlow.value.profilePhotoUri -> {
                    prefsRepo?.persistProfileAvatarFromPicker(pickedPhotoUri) ?: pickedPhotoUri
                }
                else -> appSettingsFlow.value.profilePhotoUri
            }
            appSettingsFlow.update {
                it.copy(
                    profilePhotoUri = resolvedPhoto,
                    defaultAvatarChoice = resolvedChoice,
                    bio = cleanBio,
                    statusLine = cleanStatus
                )
            }
            prefsRepo?.updateAccountExtras(
                profilePhotoUri = resolvedPhoto,
                bio = cleanBio,
                statusLine = cleanStatus,
                defaultAvatarChoice = resolvedChoice
            )
            snackbarFlow.value = "Account & profile updated"
        }
    }

    fun updatePresenceStatus(
        status: PresenceStatus,
        thoughtBubble: String,
        silent: Boolean = false,
        customRefOverride: String? = null
    ) {
        val cleanThought = thoughtBubble.trim().take(120)
        val broadcastText = cleanThought.ifBlank { status.hint }
        val statusRef = customRefOverride ?: "STATUS:${status.name}"
        appSettingsFlow.update {
            it.copy(
                presenceStatus = status,
                noteBubble = cleanThought
            )
        }
        prefsRepo?.let { repo ->
            viewModelScope.launch {
                repo.setPresenceStatus(status, cleanThought)
            }
        }
        val s = uiState.value.settings
        guestStore?.let { store ->
            store.postChat(s.myName, s.myEmoji, broadcastText, ChatKind.TEXT, statusRef)
            if (!silent) {
                snackbarFlow.value = "Status updated to ${status.label}"
            }
            return
        }
        val crewId = uiState.value.activeCrew?.id
        val repo = repository
        if (crewId != null && repo != null) {
            viewModelScope.launch {
                repo.postChatMessage(crewId, s.myName, s.myEmoji, broadcastText, ChatKind.TEXT, statusRef)
            }
            syncPublicProfileSnapshot(isOnline = isAppForeground && isAppOnline)
            restartPresenceHeartbeat()
        }
        if (!silent) {
            snackbarFlow.value = "Status updated to ${status.label}"
        }
    }

    fun clearMyActiveNote() {
        lastAutoBroadcastSpotifyKey = null
        lastActiveSpotifyTrack = null
        spotifyStoppedAtMs = null
        _spotifyAuthState.update {
            it.copy(
                isLastPlayedDimmed = false,
                showStoppedListeningSheet = false,
                lastPlayedTrack = null
            )
        }
        updatePresenceStatus(PresenceStatus.ONLINE, "", silent = true)
        snackbarFlow.value = "Note deleted"
    }

    fun dismissStoppedListeningSheet() {
        _spotifyAuthState.update { it.copy(showStoppedListeningSheet = false) }
    }

    fun bindAppContext(context: Context) {
        val app = context.applicationContext
        appContext = app
        com.example.notifications.CrewNotificationHelper.ensureChannels(app)
    }

    fun setAppForeground(foreground: Boolean) {
        if (isAppForeground == foreground) return
        isAppForeground = foreground
        if (foreground) {
            restartSpotifySyncLoop()
            restartPresenceHeartbeat()
        } else {
            spotifyPollJob?.cancel()
            spotifyPollJob = null
            presenceHeartbeatJob?.cancel()
            presenceHeartbeatJob = null
            clearTypingStatus()
        }
    }

    /**
     * Unified 24-hour Note rule: updates the user's active note bubble AND posts a matching
     * NOTE entry to Chat & Vault, showing a single accurate confirmation toast.
     */
    fun shareNote(
        category: String,
        content: String,
        authorName: String,
        status: PresenceStatus
    ) {
        val cleanContent = content.trim().take(120)
        if (cleanContent.isBlank()) return
        val cleanCat = category.trim().ifBlank { "Life" }.take(24)
        updatePresenceStatus(status = status, thoughtBubble = cleanContent, silent = true)
        val refLabel = "NOTE:$cleanCat"
        val sender = authorName.ifBlank { uiState.value.settings.myName }
        val emoji = emojiForMember(sender)
        val toastMsg = "Note shared with crew (24h)"
        guestStore?.let {
            it.postChat(sender, emoji, cleanContent, ChatKind.TEXT, refLabel)
            snackbarFlow.value = toastMsg
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.postChatMessage(crewId, sender, emoji, cleanContent, ChatKind.TEXT, refLabel),
                toastMsg
            )
        }
    }

    fun postCrewNote(category: String, content: String, authorName: String) {
        if (content.isBlank()) return
        val cleanCat = category.trim().ifBlank { "Life" }.take(24)
        val refLabel = "NOTE:$cleanCat"
        val cleanContent = content.trim().take(950)
        val sender = authorName.ifBlank { uiState.value.settings.myName }
        val emoji = emojiForMember(sender)
        guestStore?.let {
            it.postChat(sender, emoji, cleanContent, ChatKind.TEXT, refLabel)
            snackbarFlow.value = "Note shared with crew (24h)"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.postChatMessage(crewId, sender, emoji, cleanContent, ChatKind.TEXT, refLabel),
                "Note shared with crew (24h)"
            )
        }
    }

    fun searchMusic(query: String) {
        _musicSearchState.update { it.copy(query = query, isSearching = query.isNotBlank(), errorMessage = null) }
        if (query.isBlank()) {
            _musicSearchState.value = MusicSearchUiState()
            return
        }
        viewModelScope.launch {
            val result = musicRepository.searchSongs(query)
            result.onSuccess { list ->
                _musicSearchState.update { state ->
                    if (state.query == query) state.copy(isSearching = false, results = list, errorMessage = null)
                    else state
                }
            }.onFailure { err ->
                _musicSearchState.update {
                    it.copy(isSearching = false, errorMessage = err.localizedMessage ?: "Could not search songs right now")
                }
            }
        }
    }

    fun clearMusicSearch() {
        _musicSearchState.value = MusicSearchUiState()
    }

    fun cacheTrackMetadata(title: String, artist: String, result: MusicSearchResult) {
        val key = trackCacheKey(title, artist)
        _trackMediaCache.update { it + (key to result) }
    }

    fun resolveArtworkIfNeeded(track: JamTrackEntity) {
        resolveArtworkForTrack(track.title, track.artist)
    }

    fun resolveArtworkForTrack(title: String, artist: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        val key = trackCacheKey(cleanTitle, artist)
        if (_trackMediaCache.value.containsKey(key)) return
        viewModelScope.launch {
            val resolved = musicRepository.resolveBestMatch(cleanTitle, artist)
            if (resolved != null) {
                _trackMediaCache.update { it + (key to resolved) }
            }
        }
    }

    fun toggleJamPreview(track: JamTrackEntity, context: Context? = null) {
        if (context != null) appContext = context.applicationContext
        val current = audioPlayerState.value
        if (current.activeTrackId == track.id && (current.isPlaying || current.isBuffering)) {
            audioPlayer.stop()
            return
        }
        streamTrackForced(track, context ?: appContext)
    }

    private fun streamTrackForced(track: JamTrackEntity, context: Context? = null) {
        if (context != null) appContext = context.applicationContext
        stopYouTubeInApp()
        val ctx = context ?: appContext
        val key = trackCacheKey(track.title, track.artist)
        val localUri = _localAudioUriCache.value[key]
        if (!localUri.isNullOrBlank()) {
            _activeAudioMeta.value = ActiveAudioMeta(track.title, track.artist, _trackMediaCache.value[key]?.artworkUrl)
            audioPlayer.playPreview(track.id, localUri, ctx, toggleIfSame = false)
            return
        }
        val cached = _trackMediaCache.value[key]
        if (cached?.previewUrl != null) {
            _activeAudioMeta.value = ActiveAudioMeta(track.title, track.artist, cached.artworkUrl)
            audioPlayer.playPreview(track.id, cached.previewUrl, ctx, toggleIfSame = false)
            return
        }
        viewModelScope.launch {
            val resolved = musicRepository.resolveBestMatch(track.title, track.artist)
            if (resolved != null) {
                _trackMediaCache.update { it + (key to resolved) }
            }
            val url = resolved?.previewUrl
            if (url != null) {
                _activeAudioMeta.value = ActiveAudioMeta(track.title, track.artist, resolved.artworkUrl)
                audioPlayer.playPreview(track.id, url, ctx, toggleIfSame = false)
            } else {
                snackbarFlow.value = "No 30s audio preview found for \"${track.title}\" — tap Spotify or YouTube!"
            }
        }
    }

    fun toggleLiveStreamSync(enabled: Boolean, context: Context? = null) {
        if (context != null) appContext = context.applicationContext
        _liveStreamState.update { it.copy(tunedInLive = enabled) }
        if (!enabled) {
            audioPlayer.stop()
            snackbarFlow.value = "Left Live Stream"
            return
        }
        val state = uiState.value
        val active = state.nowPlaying
        if (active != null) {
            streamTrackForced(active, context ?: appContext)
            snackbarFlow.value = "Tuned in live to \"${active.title}\"!"
        } else {
            val first = state.jamTracks.firstOrNull()
            if (first != null) {
                playJamTrack(first.id)
                streamTrackForced(first, context ?: appContext)
                snackbarFlow.value = "Started Live Stream with \"${first.title}\"!"
            } else {
                snackbarFlow.value = "Live Stream armed — add a song to start!"
            }
        }
    }

    fun setAutoPlayQueue(enabled: Boolean) {
        _liveStreamState.update { it.copy(autoPlayQueue = enabled) }
    }

    fun onNowPlayingChangedRemotely(nowPlaying: JamTrackEntity?, context: Context? = null) {
        if (context != null) appContext = context.applicationContext
        if (!_liveStreamState.value.tunedInLive) return
        if (nowPlaying == null) {
            audioPlayer.stop()
            return
        }
        val currentAudio = audioPlayerState.value
        if (currentAudio.activeTrackId != nowPlaying.id) {
            streamTrackForced(nowPlaying, context ?: appContext)
        }
    }

    fun broadcastTrackLive(
        track: JamTrackEntity,
        context: Context? = null,
        announceInChat: Boolean = true
    ) {
        if (context != null) appContext = context.applicationContext
        val sender = uiState.value.settings.myName
        _liveStreamState.update { it.copy(tunedInLive = true, currentStreamerName = sender) }
        playJamTrack(track.id)
        streamTrackForced(track, context ?: appContext)
        if (announceInChat) {
            val msg = "🔴 $sender is streaming live: \"${track.title}\" by ${track.artist.ifBlank { "Unknown" }} — tap Soundtrip to listen together!"
            postSoundtripChat(msg, "Live Stream", "Streaming \"${track.title}\" live to your crew!")
        } else {
            snackbarFlow.value = "Now streaming \"${track.title}\" live!"
        }
    }

    fun broadcastCurrentlyListening(
        title: String,
        artist: String,
        mood: String,
        linkUrl: String,
        context: Context? = null
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        if (context != null) appContext = context.applicationContext
        val cleanArtist = artist.trim()
        val cleanMood = mood.trim().ifBlank { "Live Vibe" }
        val sender = uiState.value.settings.myName
        val safeLink = linkUrl.trim().ifBlank { CrewShareHelper.spotifyLinkForTrack(cleanTitle, cleanArtist) }
        _liveStreamState.update { it.copy(tunedInLive = true, currentStreamerName = sender) }

        guestStore?.let { store ->
            val newId = store.addJamTrack(
                title = cleanTitle,
                artist = cleanArtist,
                addedBy = sender,
                addedByEmoji = emojiForMember(sender),
                mood = cleanMood,
                linkUrl = safeLink,
                playImmediately = true
            )
            streamTrackForced(
                JamTrackEntity(id = newId, title = cleanTitle, artist = cleanArtist, linkUrl = safeLink),
                context ?: appContext
            )
            snackbarFlow.value = "Streaming \"$cleanTitle\" live to your crew!"
            return
        }

        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            val addRes = repo.addJamTrack(crewId, cleanTitle, cleanArtist, sender, emojiForMember(sender), cleanMood, safeLink)
            addRes.onSuccess { newId ->
                repo.setNowPlaying(crewId, newId)
                streamTrackForced(
                    JamTrackEntity(id = newId, title = cleanTitle, artist = cleanArtist, linkUrl = safeLink),
                    context ?: appContext
                )
                postSoundtripChat(
                    "🔴 $sender is listening live to \"$cleanTitle\" by ${cleanArtist.ifBlank { "Unknown" }} — join in Soundtrip!",
                    "Live Stream",
                    "Streaming \"$cleanTitle\" live to your crew!"
                )
            }.onFailure { err ->
                errorFlow.value = err.localizedMessage ?: "Couldn't start live stream"
            }
        }
    }

    fun playNextLiveTrack(context: Context? = null) {
        if (context != null) appContext = context.applicationContext
        val tracks = uiState.value.jamTracks
        if (tracks.isEmpty()) return
        val currentIdx = tracks.indexOfFirst { it.id == uiState.value.nowPlaying?.id }
        val nextTrack = if (currentIdx >= 0) tracks[(currentIdx + 1) % tracks.size] else tracks.first()
        playJamTrack(nextTrack.id)
        if (_liveStreamState.value.tunedInLive) {
            streamTrackForced(nextTrack, context ?: appContext)
        }
    }

    fun playYouTubeInApp(track: JamTrackEntity) {
        val videoId = CrewShareHelper.extractYouTubeVideoId(track.linkUrl)
        if (videoId == null) {
            snackbarFlow.value = "No direct YouTube video link on this track — tap YouTube to search."
            return
        }
        audioPlayer.stop()
        _activeAudioMeta.value = ActiveAudioMeta(track.title, track.artist, _trackMediaCache.value[trackCacheKey(track.title, track.artist)]?.artworkUrl)
        _youTubeEmbedState.value = YouTubeEmbedUiState(
            trackId = track.id,
            videoId = videoId,
            title = track.title,
            artist = track.artist,
            isVisible = true,
            isPlaying = true,
            errorMessage = null
        )
        playJamTrack(track.id)
    }

    fun stopYouTubeInApp() {
        val cur = _youTubeEmbedState.value
        if (cur.isVisible || cur.videoId != null) {
            _youTubeEmbedState.value = YouTubeEmbedUiState()
        }
    }

    fun setYouTubePlaying(isPlaying: Boolean) {
        _youTubeEmbedState.update { it.copy(isPlaying = isPlaying) }
    }

    fun onYouTubeError(message: String) {
        _youTubeEmbedState.update { it.copy(isPlaying = false, errorMessage = message) }
    }

    fun onYouTubeEnded(context: Context? = null) {
        if (context != null) appContext = context.applicationContext
        val live = _liveStreamState.value
        val tracks = uiState.value.jamTracks
        if (live.autoPlayQueue && tracks.size > 1) {
            val currentId = _youTubeEmbedState.value.trackId ?: uiState.value.nowPlaying?.id
            val idx = tracks.indexOfFirst { it.id == currentId }
            val next = if (idx >= 0) tracks[(idx + 1) % tracks.size] else tracks.first()
            if (CrewShareHelper.extractYouTubeVideoId(next.linkUrl) != null) {
                playYouTubeInApp(next)
            } else {
                stopYouTubeInApp()
                playJamTrack(next.id)
                if (live.tunedInLive) streamTrackForced(next, context ?: appContext)
            }
        } else {
            _youTubeEmbedState.update { it.copy(isPlaying = false) }
        }
    }

    fun setActiveRoute(route: String) {
        activeRoute = route
        when (route) {
            "crew_chat" -> markActiveCrewChatRead()
            "crew_map" -> markActiveCrewMapSeen()
        }
    }

    fun markActiveCrewChatRead() {
        val crewId = uiState.value.activeCrew?.id ?: return
        val maxTs = uiState.value.chatMessages
            .filter { !it.refLabel.startsWith("STATUS:") && !it.refLabel.startsWith("NOTE:") }
            .maxOfOrNull { it.createdAtMs }
            ?: System.currentTimeMillis()
        val nowTs = maxOf(maxTs, System.currentTimeMillis())
        val repo = prefsRepo ?: return
        viewModelScope.launch { repo.markCrewChatRead(crewId, nowTs) }
    }

    fun markActiveCrewMapSeen() {
        val crewId = uiState.value.activeCrew?.id ?: return
        val maxTs = uiState.value.pings.maxOfOrNull { it.createdAtMs } ?: System.currentTimeMillis()
        val nowTs = maxOf(maxTs, System.currentTimeMillis())
        val repo = prefsRepo ?: return
        viewModelScope.launch { repo.markCrewMapSeen(crewId, nowTs) }
    }

    fun markActiveCrewBillsSeen() {
        val crewId = uiState.value.activeCrew?.id ?: return
        val maxTs = uiState.value.expenses.maxOfOrNull { it.createdAtMs } ?: System.currentTimeMillis()
        val nowTs = maxOf(maxTs, System.currentTimeMillis())
        val repo = prefsRepo ?: return
        viewModelScope.launch { repo.markCrewBillsSeen(crewId, nowTs) }
    }

    fun toggleActiveCrewMuted() {
        val crewId = uiState.value.activeCrew?.id ?: return
        val crewName = uiState.value.settings.crewName
        val repo = prefsRepo ?: return
        viewModelScope.launch {
            val muted = repo.toggleCrewMuted(crewId)
            snackbarFlow.value = if (muted) {
                "Muted notifications for $crewName"
            } else {
                "Unmuted notifications for $crewName"
            }
        }
    }

    fun toggleSearchResultPreview(result: MusicSearchResult) {
        stopYouTubeInApp()
        val url = result.previewUrl
        if (url.isNullOrBlank()) {
            snackbarFlow.value = "No 30s audio preview for this song — tap Spotify or YouTube!"
            return
        }
        _activeAudioMeta.value = ActiveAudioMeta(result.title, result.artist, result.artworkUrl)
        audioPlayer.playPreview("search_${result.id}", url)
    }

    fun toggleChartHitPreview(hit: ChartHitTrack) {
        val url = hit.track.previewUrl
        if (url.isNullOrBlank()) {
            snackbarFlow.value = "No 30s audio preview for this hit — tap Spotify or YouTube!"
            return
        }
        stopYouTubeInApp()
        _activeAudioMeta.value = ActiveAudioMeta(hit.track.title, hit.track.artist, hit.track.artworkUrl)
        audioPlayer.playPreview("hit_${hit.track.id}", url)
    }

    fun toggleTrackPreview(track: MusicSearchResult) {
        val trackId = "sp_preview_${track.id}"
        if (audioPlayerState.value.activeTrackId == trackId && (audioPlayerState.value.isPlaying || audioPlayerState.value.isBuffering)) {
            stopAudioPreview()
            return
        }
        stopYouTubeInApp()
        val directUrl = track.previewUrl
        if (!directUrl.isNullOrBlank()) {
            _activeAudioMeta.value = ActiveAudioMeta(track.title, track.artist, track.artworkUrl)
            audioPlayer.playPreview(trackId, directUrl, toggleIfSame = false)
            return
        }
        // Spotify often omits preview_url; fall back to matching a 30s preview clip via catalog search
        viewModelScope.launch {
            val match = musicRepository.resolveBestMatch(track.title, track.artist)
            val fallbackUrl = match?.previewUrl
            if (!fallbackUrl.isNullOrBlank()) {
                _activeAudioMeta.value = ActiveAudioMeta(
                    track.title,
                    track.artist,
                    track.artworkUrl ?: match.artworkUrl
                )
                audioPlayer.playPreview(trackId, fallbackUrl, toggleIfSame = false)
            } else {
                snackbarFlow.value = "No 30s preview available for \"${track.title}\"."
            }
        }
    }

    fun loadTopHits(regionCode: String = _chartHitsState.value.regionCode, force: Boolean = false) {
        val current = _chartHitsState.value
        if (!force && current.regionCode == regionCode && current.hits.isNotEmpty()) return
        if (current.isLoading && current.regionCode == regionCode) return
        _chartHitsState.update { it.copy(regionCode = regionCode, isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            musicRepository.fetchTopHits(countryCode = regionCode, limit = 15)
                .onSuccess { list ->
                    _chartHitsState.update { state ->
                        if (state.regionCode == regionCode) {
                            state.copy(isLoading = false, hits = list, errorMessage = null)
                        } else state
                    }
                }
                .onFailure { err ->
                    _chartHitsState.update { state ->
                        if (state.regionCode == regionCode) {
                            state.copy(
                                isLoading = false,
                                errorMessage = err.localizedMessage ?: "Couldn't load Top Hits right now"
                            )
                        } else state
                    }
                }
        }
    }

    fun importMusicLink(url: String) {
        if (url.isBlank()) {
            _linkImportState.value = LinkImportUiState(errorMessage = "Paste a Spotify or YouTube link first")
            return
        }
        _linkImportState.value = LinkImportUiState(isLoading = true)
        viewModelScope.launch {
            musicRepository.resolveMusicLinkMetadata(url)
                .onSuccess { meta ->
                    _linkImportState.value = LinkImportUiState(isLoading = false, imported = meta)
                }
                .onFailure { err ->
                    _linkImportState.value = LinkImportUiState(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Could not fetch song details from that link"
                    )
                }
        }
    }

    fun clearImportedLink() {
        _linkImportState.value = LinkImportUiState()
    }

    fun uploadLocalSong(title: String, artist: String, localUri: String, mood: String, addedBy: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        val cleanArtist = artist.trim().ifBlank { "Uploaded Audio" }
        val key = trackCacheKey(cleanTitle, cleanArtist)
        if (localUri.isNotBlank()) {
            _localAudioUriCache.update { it + (key to localUri) }
        }
        addJamTrack(
            title = cleanTitle,
            artist = cleanArtist,
            mood = mood,
            linkUrl = CrewShareHelper.youtubeLinkForTrack(cleanTitle, cleanArtist),
            addedBy = addedBy
        )
    }

    fun updateMusicConnections(
        spotify: String,
        youtube: String,
        genres: String,
        artists: String,
        anthem: String
    ) {
        val next = MusicProfileSlice(
            spotifyAccount = spotify.trim(),
            youtubeAccount = youtube.trim(),
            favoriteGenres = genres.trim(),
            favoriteArtists = artists.trim(),
            signatureAnthem = anthem.trim()
        )
        musicProfileFlow.value = next
        prefsRepo?.let { repo ->
            viewModelScope.launch {
                repo.updateMusicProfile(
                    spotifyAccount = next.spotifyAccount,
                    youtubeAccount = next.youtubeAccount,
                    favoriteGenres = next.favoriteGenres,
                    favoriteArtists = next.favoriteArtists,
                    signatureAnthem = next.signatureAnthem
                )
            }
        }
        snackbarFlow.value = "Saved music profile & links"
    }

    fun connectSpotifyWithAuth(context: Context) {
        appContext = context.applicationContext
        if (!spotifyAuthService.isConfigured()) {
            snackbarFlow.value = "Add SPOTIFY_CLIENT_ID in AI Studio Secrets (redirect URI: crewpin://spotify-callback) to enable real Spotify login."
            return
        }
        val verifier = spotifyAuthService.generateCodeVerifier()
        val state = spotifyAuthService.generateState()
        inMemoryPkceVerifier = verifier
        inMemoryPkceState = state
        viewModelScope.launch {
            spotifyTokenVault?.savePkcePending(verifier, state)
            spotifyAuthService.launchSpotifyAuth(context, verifier, state)
                .onFailure { err ->
                    snackbarFlow.value = err.localizedMessage ?: "Could not open Spotify sign-in"
                }
        }
    }

    fun handleSpotifyAuthCallback(uri: Uri) {
        val err = uri.getQueryParameter("error")
        if (!err.isNullOrBlank()) {
            snackbarFlow.value = "Spotify login cancelled ($err)"
            return
        }
        val code = uri.getQueryParameter("code")
        if (code.isNullOrBlank()) return
        if (code == lastHandledSpotifyCode) return
        lastHandledSpotifyCode = code
        val callbackState = uri.getQueryParameter("state").orEmpty()

        _spotifyAuthState.update { it.copy(isAuthorizing = true, statusNote = null) }
        viewModelScope.launch {
            val (storedVerifier, storedState) = spotifyTokenVault?.consumePkcePending() ?: ("" to "")
            val verifier = storedVerifier.ifBlank { inMemoryPkceVerifier }
            val expectedState = storedState.ifBlank { inMemoryPkceState }
            inMemoryPkceVerifier = ""
            inMemoryPkceState = ""

            if (verifier.isBlank() || (expectedState.isNotBlank() && expectedState != callbackState)) {
                _spotifyAuthState.update {
                    it.copy(isAuthorizing = false, statusNote = "Spotify sign-in expired. Please try connecting again.")
                }
                snackbarFlow.value = "Spotify sign-in expired. Please try again."
                return@launch
            }

            spotifyAuthService.exchangeCodeForToken(code, verifier)
                .onSuccess { rawSession ->
                    val profileRes = spotifyAuthService.fetchCurrentUser(rawSession.accessToken)
                    val profile = profileRes.getOrNull()
                    val profileError = profileRes.exceptionOrNull()?.message
                    val fullSession = rawSession.copy(
                        userId = profile?.id.orEmpty(),
                        displayName = profile?.displayName ?: "Spotify Listener",
                        profileUrl = profile?.profileUrl.orEmpty()
                    )
                    spotifyTokenSession = fullSession
                    spotifyPausedDueToAccessDenied = false
                    spotifyBackoffDelayMs = 20_000L
                    spotifyTokenVault?.saveSession(fullSession)
                    prefsRepo?.saveSpotifyProfileMeta(fullSession.userId, fullSession.displayName, fullSession.profileUrl)
                    if (fullSession.profileUrl.isNotBlank()) {
                        musicProfileFlow.update { it.copy(spotifyAccount = fullSession.profileUrl) }
                    }
                    _spotifyAuthState.update {
                        it.copy(
                            isConfigured = true,
                            isConnected = true,
                            isAuthorizing = false,
                            displayName = fullSession.displayName,
                            profileUrl = fullSession.profileUrl,
                            libraryError = profileError ?: it.libraryError,
                            statusNote = profileError ?: "Connected as ${fullSession.displayName}"
                        )
                    }
                    snackbarFlow.value = if (profileError != null) {
                        profileError
                    } else {
                        "Connected Spotify as ${fullSession.displayName}"
                    }
                    pollSpotifyPlaybackOnce(autoBroadcast = _spotifyAuthState.value.autoStreamSync, showFeedback = false)
                    refreshSpotifyLibrary(force = true)
                    restartSpotifySyncLoop()
                }
                .onFailure { failure ->
                    val friendly = when (failure) {
                        is SpotifyAccessDeniedException -> failure.message
                        else -> failure.localizedMessage ?: "Couldn't complete Spotify sign-in"
                    }
                    _spotifyAuthState.update {
                        it.copy(isAuthorizing = false, statusNote = friendly)
                    }
                    snackbarFlow.value = friendly ?: "Couldn't connect Spotify"
                }
        }
    }

    fun disconnectSpotifyAuth() {
        spotifyPollJob?.cancel()
        spotifyPollJob = null
        lastAutoBroadcastSpotifyKey = null
        lastActiveSpotifyTrack = null
        spotifyStoppedAtMs = null
        spotifyPausedDueToAccessDenied = false
        spotifyBackoffDelayMs = 20_000L
        spotifyTokenSession = SpotifyTokenSession("", "", 0L)
        _spotifyAuthState.update {
            it.copy(
                isConnected = false,
                isSyncing = false,
                displayName = "",
                profileUrl = "",
                currentlyPlaying = null,
                lastPlayedTrack = null,
                isLastPlayedDimmed = false,
                showStoppedListeningSheet = false,
                recentTracks = emptyList(),
                topTimeRange = "short_term",
                isLoadingLibrary = false,
                needsReconnectForScopes = false,
                topTracks = emptyList(),
                topArtists = emptyList(),
                savedTracks = emptyList(),
                playlists = emptyList(),
                libraryError = null,
                statusNote = null
            )
        }
        viewModelScope.launch {
            spotifyTokenVault?.clearSession()
            prefsRepo?.clearSpotifySession()
        }
        val currentNote = uiState.value.settings.noteBubble
        if (currentNote.startsWith("Listening now:", ignoreCase = true) ||
            currentNote.startsWith("Last played:", ignoreCase = true) ||
            currentNote.contains("🎵 ")
        ) {
            updatePresenceStatus(PresenceStatus.ONLINE, "", silent = true)
        }
        snackbarFlow.value = "Disconnected Spotify"
    }

    fun setSpotifyAutoStreamSync(enabled: Boolean) {
        spotifyPausedDueToAccessDenied = false
        _spotifyAuthState.update {
            it.copy(
                autoStreamSync = enabled,
                statusNote = if (enabled) it.statusNote else "Listening note sharing is paused."
            )
        }
        viewModelScope.launch {
            prefsRepo?.setSpotifyAutoStreamSync(enabled)
        }
        if (!enabled) {
            spotifyStoppedAtMs = null
            lastAutoBroadcastSpotifyKey = null
        }
        restartSpotifySyncLoop()
    }

    fun refreshSpotifyNowPlaying(manual: Boolean = true) {
        if (!spotifyTokenSession.isConnected) {
            if (manual) snackbarFlow.value = "Connect Spotify first to share what you're listening to"
            return
        }
        spotifyPausedDueToAccessDenied = false
        spotifyBackoffDelayMs = 20_000L
        viewModelScope.launch {
            pollSpotifyPlaybackOnce(autoBroadcast = _spotifyAuthState.value.autoStreamSync, showFeedback = manual)
        }
    }

    fun setSpotifyTopTimeRange(range: String) {
        val safeRange = range.takeIf { it in SpotifyAuthService.VALID_TOP_RANGES } ?: "short_term"
        if (_spotifyAuthState.value.topTimeRange == safeRange && _spotifyAuthState.value.topTracks.isNotEmpty()) {
            return
        }
        _spotifyAuthState.update { it.copy(topTimeRange = safeRange) }
        refreshSpotifyLibrary(force = true, timeRange = safeRange)
    }

    fun refreshSpotifyLibrary(force: Boolean = false, timeRange: String? = null) {
        if (!spotifyTokenSession.isConnected) return
        val current = _spotifyAuthState.value
        val hasAnyData = current.recentTracks.isNotEmpty() ||
            current.topTracks.isNotEmpty() ||
            current.topArtists.isNotEmpty() ||
            current.savedTracks.isNotEmpty() ||
            current.playlists.isNotEmpty()
        if (!force && (current.isLoadingLibrary || hasAnyData)) return

        val targetRange = (timeRange ?: current.topTimeRange)
            .takeIf { it in SpotifyAuthService.VALID_TOP_RANGES } ?: "short_term"

        _spotifyAuthState.update {
            it.copy(
                isLoadingLibrary = true,
                libraryError = null,
                topTimeRange = targetRange
            )
        }

        viewModelScope.launch {
            val token = ensureValidSpotifyToken() ?: run {
                _spotifyAuthState.update {
                    it.copy(
                        isLoadingLibrary = false,
                        libraryError = "Couldn't refresh Spotify session. Try reconnecting."
                    )
                }
                return@launch
            }

            suspend fun <T> callWithRefresh(block: suspend (String) -> Result<T>): Result<T> {
                val first = block(token)
                return if (first.exceptionOrNull() is SpotifyUnauthorizedException) {
                    val fresh = ensureValidSpotifyToken(forceRefresh = true)
                    if (fresh != null) block(fresh) else first
                } else {
                    first
                }
            }

            val fetched = coroutineScope {
                val recentDeferred = async { callWithRefresh { spotifyAuthService.fetchRecentlyPlayed(it, limit = 15) } }
                val topTracksDeferred = async { callWithRefresh { spotifyAuthService.fetchTopTracks(it, timeRange = targetRange, limit = 15) } }
                val topArtistsDeferred = async { callWithRefresh { spotifyAuthService.fetchTopArtists(it, timeRange = targetRange, limit = 12) } }
                val savedDeferred = async { callWithRefresh { spotifyAuthService.fetchSavedTracks(it, limit = 15) } }
                val playlistsDeferred = async { callWithRefresh { spotifyAuthService.fetchUserPlaylists(it, limit = 12) } }
                SpotifyLibraryFetch(
                    recent = recentDeferred.await(),
                    topTracks = topTracksDeferred.await(),
                    topArtists = topArtistsDeferred.await(),
                    saved = savedDeferred.await(),
                    playlists = playlistsDeferred.await()
                )
            }

            val allResults = listOf(fetched.recent, fetched.topTracks, fetched.topArtists, fetched.saved, fetched.playlists)
            val allFailures = allResults.mapNotNull { it.exceptionOrNull() }
            val needsReconnect = allFailures.any { it is SpotifyAccessDeniedException && it.isScopeMissing }
            val anySuccess = allResults.any { it.isSuccess }
            val errorMsg = when {
                !anySuccess && allFailures.isNotEmpty() -> {
                    allFailures.firstOrNull()?.message
                        ?: allFailures.firstOrNull()?.localizedMessage
                        ?: "Couldn't load your Spotify library right now."
                }
                allFailures.any { it is SpotifyAccessDeniedException && !it.isScopeMissing } -> {
                    allFailures.firstOrNull { it is SpotifyAccessDeniedException && !it.isScopeMissing }?.message
                }
                else -> null
            }

            _spotifyAuthState.update { state ->
                state.copy(
                    isLoadingLibrary = false,
                    needsReconnectForScopes = needsReconnect,
                    recentTracks = fetched.recent.getOrNull() ?: state.recentTracks,
                    topTracks = fetched.topTracks.getOrNull() ?: state.topTracks,
                    topArtists = fetched.topArtists.getOrNull() ?: state.topArtists,
                    savedTracks = fetched.saved.getOrNull() ?: state.savedTracks,
                    playlists = fetched.playlists.getOrNull() ?: state.playlists,
                    libraryError = errorMsg
                )
            }
        }
    }

    private data class SpotifyLibraryFetch(
        val recent: Result<List<MusicSearchResult>>,
        val topTracks: Result<List<MusicSearchResult>>,
        val topArtists: Result<List<SpotifyArtistItem>>,
        val saved: Result<List<MusicSearchResult>>,
        val playlists: Result<List<SpotifyPlaylistItem>>
    )

    private fun maskClientId(raw: String): String {
        val clean = raw.trim()
        if (clean.isBlank() || clean.startsWith("YOUR_", ignoreCase = true)) return "not set"
        return if (clean.length <= 10) clean else "${clean.take(6)}…${clean.takeLast(4)}"
    }

    fun beginYouTubeAuth() {
        _youTubeAuthState.update { it.copy(isAuthorizing = true, errorMessage = null) }
    }

    fun cancelYouTubeAuth() {
        _youTubeAuthState.update { it.copy(isAuthorizing = false) }
    }

    fun setYouTubeAuthError(message: String) {
        _youTubeAuthState.update {
            it.copy(isAuthorizing = false, isLoadingLibrary = false, errorMessage = message)
        }
        snackbarFlow.value = message
    }

    fun onYouTubeAuthorized(accessToken: String, accountEmail: String? = null) {
        youTubeAccessToken = accessToken
        val nextEmail = accountEmail?.trim()?.takeIf { it.isNotBlank() }
        val switchingAccount = nextEmail != null &&
            _youTubeAuthState.value.connectedAccountEmail.isNotBlank() &&
            !_youTubeAuthState.value.connectedAccountEmail.equals(nextEmail, ignoreCase = true)
        _youTubeAuthState.update {
            if (switchingAccount) {
                YouTubeAuthUiState(
                    isConnected = true,
                    isAuthorizing = false,
                    connectedAccountEmail = nextEmail
                )
            } else {
                it.copy(
                    isConnected = true,
                    isAuthorizing = false,
                    connectedAccountEmail = nextEmail ?: it.connectedAccountEmail,
                    errorMessage = null
                )
            }
        }
        refreshYouTubeLibrary(accessToken = accessToken, force = true)
    }

    fun refreshYouTubeLibrary(accessToken: String? = null, force: Boolean = false) {
        val token = accessToken ?: youTubeAccessToken
        if (token.isNullOrBlank()) {
            _youTubeAuthState.update {
                it.copy(isLoadingLibrary = false, errorMessage = "Tap Connect YouTube to sign in again.")
            }
            return
        }
        val current = _youTubeAuthState.value
        val hasAnyData = current.playlists.isNotEmpty() ||
            current.likedVideos.isNotEmpty() ||
            current.subscriptions.isNotEmpty()
        if (!force && (current.isLoadingLibrary || hasAnyData)) return

        _youTubeAuthState.update { it.copy(isLoadingLibrary = true, errorMessage = null) }
        viewModelScope.launch {
            val fetched = coroutineScope {
                val channelDeferred = async { youTubeApiService.fetchMyChannel(token) }
                val playlistsDeferred = async { youTubeApiService.fetchMyPlaylists(token, maxResults = 15) }
                val likedDeferred = async { youTubeApiService.fetchLikedVideos(token, maxResults = 15) }
                val subsDeferred = async { youTubeApiService.fetchMySubscriptions(token, maxResults = 15) }
                YouTubeLibraryFetch(
                    channel = channelDeferred.await(),
                    playlists = playlistsDeferred.await(),
                    liked = likedDeferred.await(),
                    subs = subsDeferred.await()
                )
            }

            val allResults = listOf(fetched.channel, fetched.playlists, fetched.liked, fetched.subs)
            val allFailures = allResults.mapNotNull { it.exceptionOrNull() }
            val anyUnauthorized = allFailures.any { it is YouTubeUnauthorizedException }
            if (anyUnauthorized) {
                youTubeAccessToken = null
            }

            val channelProfile = fetched.channel.getOrNull()
            if (channelProfile != null && channelProfile.channelUrl.isNotBlank()) {
                musicProfileFlow.update { it.copy(youtubeAccount = channelProfile.channelUrl) }
            }

            val anySuccess = allResults.any { it.isSuccess }
            val primaryApiException = allFailures.filterIsInstance<com.example.data.music.YouTubeApiException>().firstOrNull()
            val errorMsg = when {
                anyUnauthorized -> "YouTube access expired. Tap Reconnect to sign in again."
                !anySuccess && allFailures.isNotEmpty() -> {
                    primaryApiException?.message
                        ?: allFailures.firstOrNull()?.message
                        ?: allFailures.firstOrNull()?.localizedMessage
                        ?: "Couldn't load your YouTube library right now."
                }
                else -> null
            }
            val actionUrl = if (!anySuccess && !anyUnauthorized) primaryApiException?.actionUrl else null

            _youTubeAuthState.update { state ->
                state.copy(
                    isConnected = !anyUnauthorized,
                    isLoadingLibrary = false,
                    channelTitle = channelProfile?.title ?: state.channelTitle,
                    channelHandle = channelProfile?.handle ?: state.channelHandle,
                    channelUrl = channelProfile?.channelUrl ?: state.channelUrl,
                    channelAvatarUrl = channelProfile?.avatarUrl ?: state.channelAvatarUrl,
                    playlists = fetched.playlists.getOrNull() ?: state.playlists,
                    likedVideos = fetched.liked.getOrNull() ?: state.likedVideos,
                    subscriptions = fetched.subs.getOrNull() ?: state.subscriptions,
                    errorMessage = errorMsg,
                    actionUrl = actionUrl
                )
            }

            if (channelProfile != null && force) {
                snackbarFlow.value = "Connected YouTube as ${channelProfile.title}"
            } else if (errorMsg != null && force) {
                snackbarFlow.value = errorMsg
            }
        }
    }

    fun disconnectYouTube() {
        youTubeAccessToken = null
        _youTubeAuthState.value = YouTubeAuthUiState()
        musicProfileFlow.update { it.copy(youtubeAccount = "") }
        snackbarFlow.value = "Disconnected YouTube"
    }

    private data class YouTubeLibraryFetch(
        val channel: Result<com.example.data.music.YouTubeChannelProfile?>,
        val playlists: Result<List<YouTubePlaylistItem>>,
        val liked: Result<List<YouTubeVideoItem>>,
        val subs: Result<List<YouTubeSubscriptionItem>>
    )

    private fun restartSpotifySyncLoop() {
        spotifyPollJob?.cancel()
        spotifyPollJob = null
        if (!spotifyTokenSession.isConnected || !isAppForeground || !_spotifyAuthState.value.autoStreamSync || spotifyPausedDueToAccessDenied) {
            return
        }
        spotifyPollJob = viewModelScope.launch {
            while (isActive && spotifyTokenSession.isConnected && isAppForeground && _spotifyAuthState.value.autoStreamSync && !spotifyPausedDueToAccessDenied) {
                pollSpotifyPlaybackOnce(autoBroadcast = true, showFeedback = false)
                val waitMs = spotifyBackoffDelayMs.coerceAtLeast(20_000L)
                delay(waitMs)
            }
        }
    }

    private suspend fun ensureValidSpotifyToken(forceRefresh: Boolean = false): String? {
        val current = spotifyTokenSession
        if (!current.isConnected) return null
        if (!forceRefresh && !current.isExpired()) return current.accessToken
        val refreshed = spotifyAuthService.refreshAccessToken(current.refreshToken).getOrNull() ?: return null
        val merged = refreshed.copy(
            userId = current.userId,
            displayName = current.displayName,
            profileUrl = current.profileUrl
        )
        spotifyTokenSession = merged
        spotifyTokenVault?.saveSession(merged)
        return merged.accessToken
    }

    private suspend fun pollSpotifyPlaybackOnce(autoBroadcast: Boolean, showFeedback: Boolean = false) {
        val token = ensureValidSpotifyToken() ?: return
        _spotifyAuthState.update { it.copy(isSyncing = true) }
        val result = spotifyAuthService.fetchCurrentlyPlaying(token).let { res ->
            if (res.exceptionOrNull() is SpotifyUnauthorizedException) {
                val fresh = ensureValidSpotifyToken(forceRefresh = true)
                if (fresh != null) spotifyAuthService.fetchCurrentlyPlaying(fresh) else res
            } else res
        }
        result.onSuccess { track ->
            spotifyBackoffDelayMs = 20_000L
            if (track != null && track.isPlaying) {
                spotifyStoppedAtMs = null
                lastActiveSpotifyTrack = track
                _spotifyAuthState.update {
                    it.copy(
                        isSyncing = false,
                        currentlyPlaying = track,
                        lastPlayedTrack = track,
                        isLastPlayedDimmed = false,
                        showStoppedListeningSheet = false,
                        statusNote = null
                    )
                }
                if (autoBroadcast) {
                    val key = "PLAYING|${track.trackId}|${track.title}|${track.artist}"
                    // Only write to Firebase when the track actually changes (or manual feedback)
                    if (key != lastAutoBroadcastSpotifyKey || showFeedback) {
                        lastAutoBroadcastSpotifyKey = key
                        broadcastSpotifyTrackAutomatically(track, showFeedback)
                    }
                }
            } else {
                // 204 (nothing playing) or paused: wait 2 minutes before dimming to "Last played"
                _spotifyAuthState.update { it.copy(isSyncing = false, currentlyPlaying = track) }
                val previous = lastActiveSpotifyTrack
                if (autoBroadcast && previous != null) {
                    val now = System.currentTimeMillis()
                    val stoppedSince = spotifyStoppedAtMs ?: now.also { spotifyStoppedAtMs = it }
                    val elapsedMs = now - stoppedSince
                    val lastPlayedKey = "LAST_PLAYED|${previous.trackId}|${previous.title}|${previous.artist}"
                    if (elapsedMs >= 120_000L && lastAutoBroadcastSpotifyKey != lastPlayedKey) {
                        lastAutoBroadcastSpotifyKey = lastPlayedKey
                        val safeArt = previous.artworkUrl?.takeIf { it.startsWith("https://", ignoreCase = true) }
                        val ref = if (safeArt != null) "STATUS:LAST_PLAYED|$safeArt" else "STATUS:LAST_PLAYED"
                        val text = "Last played: ${previous.title}, ${previous.artist}".take(120)
                        updatePresenceStatus(PresenceStatus.LISTENING, text, silent = true, customRefOverride = ref)
                        _spotifyAuthState.update {
                            it.copy(
                                isLastPlayedDimmed = true,
                                showStoppedListeningSheet = true
                            )
                        }
                    }
                } else if (showFeedback) {
                    snackbarFlow.value = if (track == null) {
                        "Nothing playing on Spotify right now."
                    } else {
                        "Spotify is paused on \"${track.title}\"."
                    }
                }
            }
        }.onFailure { err ->
            when (err) {
                is SpotifyRateLimitedException -> {
                    spotifyBackoffDelayMs = (err.retryAfterSeconds * 1000L).coerceAtLeast(20_000L)
                    _spotifyAuthState.update {
                        it.copy(isSyncing = false, statusNote = err.message)
                    }
                }
                is SpotifyAccessDeniedException -> {
                    spotifyPausedDueToAccessDenied = true
                    _spotifyAuthState.update {
                        it.copy(isSyncing = false, statusNote = err.message)
                    }
                    if (showFeedback) snackbarFlow.value = err.message
                }
                else -> {
                    _spotifyAuthState.update { it.copy(isSyncing = false) }
                    if (showFeedback) {
                        snackbarFlow.value = err.localizedMessage ?: "Couldn't read Spotify playback"
                    }
                }
            }
        }
    }

    private suspend fun broadcastSpotifyTrackAutomatically(track: SpotifyNowPlayingTrack, showFeedback: Boolean) {
        val resolved = musicRepository.resolveBestMatch(track.title, track.artist)
        if (resolved != null) {
            cacheTrackMetadata(track.title, track.artist, resolved.copy(artworkUrl = track.artworkUrl ?: resolved.artworkUrl))
        }

        // Write clean "Listening now: Song, Artist" note + safe https artwork URL to Firebase
        val updatedNote = "Listening now: ${track.title}, ${track.artist}".take(120)
        val safeArt = track.artworkUrl?.takeIf { it.startsWith("https://", ignoreCase = true) }
        val statusRef = if (safeArt != null) "STATUS:LISTENING|$safeArt" else "STATUS:LISTENING"
        updatePresenceStatus(PresenceStatus.LISTENING, updatedNote, silent = true, customRefOverride = statusRef)

        // 2. Broadcast to Soundtrip queue
        val sender = uiState.value.settings.myName
        _liveStreamState.update { it.copy(currentStreamerName = sender) }
        val existing = uiState.value.jamTracks.firstOrNull {
            it.title.equals(track.title, ignoreCase = true) && it.artist.equals(track.artist, ignoreCase = true)
        }
        if (existing != null) {
            playJamTrack(existing.id)
            if (_liveStreamState.value.tunedInLive) {
                streamTrackForced(existing, appContext)
            }
        } else {
            guestStore?.let { store ->
                val newId = store.addJamTrack(
                    title = track.title,
                    artist = track.artist,
                    addedBy = sender,
                    addedByEmoji = emojiForMember(sender),
                    mood = "Spotify Live",
                    linkUrl = track.spotifyUrl,
                    playImmediately = true
                )
                if (_liveStreamState.value.tunedInLive) {
                    streamTrackForced(
                        JamTrackEntity(id = newId, title = track.title, artist = track.artist, linkUrl = track.spotifyUrl),
                        appContext
                    )
                }
            } ?: run {
                val crewId = uiState.value.activeCrew?.id ?: return@run
                val repo = repository ?: return@run
                repo.addJamTrack(
                    crewId = crewId,
                    title = track.title,
                    artist = track.artist,
                    addedBy = sender,
                    addedByEmoji = emojiForMember(sender),
                    mood = "Spotify Live",
                    linkUrl = track.spotifyUrl
                ).onSuccess { newId ->
                    repo.setNowPlaying(crewId, newId)
                    if (_liveStreamState.value.tunedInLive) {
                        streamTrackForced(
                            JamTrackEntity(id = newId, title = track.title, artist = track.artist, linkUrl = track.spotifyUrl),
                            appContext
                        )
                    }
                }
            }
        }
        if (showFeedback) {
            snackbarFlow.value = "Synced \"${track.title}\" to your Note & Soundtrip!"
        }
    }

    fun syncSpotifyTrackToNoteNow() {
        val track = _spotifyAuthState.value.currentlyPlaying
        if (track == null || !track.isPlaying) {
            refreshSpotifyNowPlaying(manual = true)
            return
        }
        val currentNote = uiState.value.settings.noteBubble
        val currentCustomNote = when {
            currentNote.contains(" • 🎵 ") -> currentNote.substringBefore(" • 🎵 ").trim()
            currentNote.startsWith("🎵 ") -> ""
            else -> currentNote.trim()
        }
        val songTag = "🎵 ${track.title} — ${track.artist}"
        val updatedNote = if (currentCustomNote.isNotBlank()) {
            "$currentCustomNote • $songTag".take(120)
        } else {
            songTag.take(120)
        }
        updatePresenceStatus(PresenceStatus.LISTENING, updatedNote)
        snackbarFlow.value = "Synced \"${track.title}\" to your Note!"
    }

    fun loadNoteSongSuggestions() {
        val spRecent = _spotifyAuthState.value.recentTracks
        if (spRecent.isNotEmpty()) {
            _noteMusicPickerState.update { it.copy(suggestions = spRecent, isLoadingSuggestions = false) }
            return
        }
        if (_noteMusicPickerState.value.suggestions.isNotEmpty() || _noteMusicPickerState.value.isLoadingSuggestions) return
        _noteMusicPickerState.update { it.copy(isLoadingSuggestions = true) }
        viewModelScope.launch {
            val hits = musicRepository.fetchTopHits("us", limit = 10).getOrNull()?.map { it.track }.orEmpty()
            _noteMusicPickerState.update { it.copy(isLoadingSuggestions = false, suggestions = hits) }
        }
    }

    fun searchNoteSongs(query: String) {
        _noteMusicPickerState.update { it.copy(query = query, isSearching = query.isNotBlank()) }
        if (query.isBlank()) {
            _noteMusicPickerState.update { it.copy(isSearching = false, results = emptyList()) }
            return
        }
        viewModelScope.launch {
            delay(220L)
            if (_noteMusicPickerState.value.query != query) return@launch
            val token = ensureValidSpotifyToken()
            val spResults = if (token != null) {
                spotifyAuthService.searchTracks(token, query, limit = 8).getOrNull().orEmpty()
            } else emptyList()
            val itunesResults = musicRepository.searchSongs(query, limit = 10).getOrNull().orEmpty()
            val merged = if (spResults.isNotEmpty()) {
                spResults.map { sp ->
                    if (!sp.previewUrl.isNullOrBlank()) sp
                    else {
                        val match = itunesResults.firstOrNull {
                            it.title.equals(sp.title, ignoreCase = true)
                        }
                        if (match?.previewUrl != null) sp.copy(previewUrl = match.previewUrl) else sp
                    }
                }
            } else {
                itunesResults
            }
            _noteMusicPickerState.update { state ->
                if (state.query == query) state.copy(isSearching = false, results = merged) else state
            }
        }
    }

    fun toggleNoteSongPreview(track: MusicSearchResult) {
        val trackId = "note_${track.id}"
        val active = audioPlayerState.value
        if (active.activeTrackId == trackId && (active.isPlaying || active.isBuffering)) {
            stopAudioPreview()
            return
        }
        val directUrl = track.previewUrl
        if (!directUrl.isNullOrBlank()) {
            _activeAudioMeta.value = ActiveAudioMeta(track.title, track.artist, track.artworkUrl)
            audioPlayer.playPreview(trackId, directUrl, toggleIfSame = false)
            return
        }
        viewModelScope.launch {
            val resolved = musicRepository.resolveBestMatch(track.title, track.artist)
            val url = resolved?.previewUrl
            if (url != null) {
                _activeAudioMeta.value = ActiveAudioMeta(track.title, track.artist, track.artworkUrl ?: resolved.artworkUrl)
                audioPlayer.playPreview(trackId, url, toggleIfSame = false)
            } else {
                snackbarFlow.value = "No 30s preview available for \"${track.title}\""
            }
        }
    }

    fun sharePlaylistToChat() {
        val state = uiState.value
        if (state.jamTracks.isEmpty()) {
            snackbarFlow.value = "Add a song to Soundtrip first!"
            return
        }
        val summary = CrewShareHelper.formatSoundtripChatSummary(state.settings.crewName, state.jamTracks)
        postSoundtripChat(summary, "Playlist", "Shared Soundtrip playlist in Crew Chat!")
    }

    fun shareMusicTasteToChat() {
        val state = uiState.value
        val tasteText = CrewShareHelper.formatMusicTasteText(
            name = state.settings.myName,
            emoji = state.settings.myEmoji,
            settings = state.settings
        )
        if (tasteText.lines().size <= 1) {
            snackbarFlow.value = "Add your favorite vibes, artists, or Spotify/YouTube first!"
            return
        }
        postSoundtripChat(tasteText, "Music Taste", "Shared your Music Taste in Crew Chat!")
    }

    private fun postSoundtripChat(content: String, refLabel: String, successMessage: String) {
        val s = uiState.value.settings
        guestStore?.let {
            it.postChat(s.myName, s.myEmoji, content, ChatKind.JAM, refLabel)
            snackbarFlow.value = successMessage
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.postChatMessage(crewId, s.myName, s.myEmoji, content, ChatKind.JAM, refLabel),
                successMessage
            )
        }
    }

    fun stopAudioPreview() {
        audioPlayer.stop()
        _activeAudioMeta.value = null
    }

    fun consumeSnackbar() {
        snackbarFlow.value = null
    }

    fun consumeError() {
        errorFlow.value = null
    }

    private fun activeCrewIdOrWarn(): String? {
        val id = uiState.value.activeCrew?.id
        if (id.isNullOrBlank()) {
            snackbarFlow.value = "Create or join a crew in the Crew tab first"
            return null
        }
        return id
    }

    private fun reportResult(result: Result<*>, successMessage: String? = null) {
        result.onSuccess {
            if (successMessage != null) snackbarFlow.value = successMessage
        }.onFailure { err ->
            errorFlow.value = err.localizedMessage ?: "Something went wrong. Please try again."
        }
    }

    // ---- Crews & Profile ----
    fun createCrew(name: String, currencySymbol: String) {
        if (name.isBlank()) return
        guestStore?.let { store ->
            val crew = store.createCrew(name, currencySymbol.ifBlank { defaultCurrency })
            selectedCrewIdFlow.value = crew.id
            snackbarFlow.value = "Created \"${crew.name}\" (local preview)"
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            val res = repo.createCrew(name, currencySymbol.ifBlank { defaultCurrency })
            res.onSuccess { crew ->
                selectedCrewIdFlow.value = crew.id
                snackbarFlow.value = "Created \"${crew.name}\" • Code: ${crew.inviteCode}"
            }.onFailure { err ->
                errorFlow.value = err.localizedMessage ?: "Could not create crew"
            }
        }
    }

    fun joinCrewByCode(code: String) {
        if (code.isBlank()) return
        if (guestStore != null) {
            snackbarFlow.value = "Sign in with Google to join a live crew by invite code"
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            val res = repo.joinCrewByInviteCode(code)
            res.onSuccess { joined ->
                selectedCrewIdFlow.value = joined.crewId
                syncPublicProfileSnapshot(isOnline = isAppForeground)
                snackbarFlow.value = if (joined.alreadyMember) {
                    "Switched to \"${joined.crewName}\" (already a member)"
                } else {
                    "Joined \"${joined.crewName}\"!"
                }
            }.onFailure { err ->
                errorFlow.value = err.localizedMessage ?: "Could not join crew"
            }
        }
    }

    fun selectCrew(crewId: String) {
        selectedCrewIdFlow.value = crewId
        guestStore?.let {
            it.selectCrew(crewId)
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.setActiveCrewId(crewId)
        }
    }

    fun leaveActiveCrew() {
        val crew = uiState.value.activeCrew ?: return
        if (crew.ownerId == currentUserId) {
            snackbarFlow.value = "Crew owners can't leave their own crew"
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.leaveCrew(crew.id), "Left \"${crew.name}\"")
            selectedCrewIdFlow.value = null
        }
    }

    fun updateCrewSettings(crewName: String, myName: String, myEmoji: String, currency: String) {
        guestStore?.let { store ->
            store.updateProfile(myName, myEmoji)
            uiState.value.activeCrew?.id?.let { store.updateCrewSettings(it, crewName, currency) }
            snackbarFlow.value = "Profile saved locally"
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.updateUserProfile(myName, myEmoji), null)
            val crewId = uiState.value.activeCrew?.id
            if (crewId != null && uiState.value.isCrewAdmin) {
                reportResult(repo.updateCrewSettings(crewId, crewName, currency), "Crew profile saved")
            } else {
                snackbarFlow.value = "Profile saved"
            }
        }
    }

    fun saveCrewServerConfig(crewName: String, currency: String) {
        val crew = uiState.value.activeCrew ?: return
        if (!uiState.value.isCrewAdmin) {
            snackbarFlow.value = "Only crew admins can edit server settings"
            return
        }
        guestStore?.let { store ->
            store.updateCrewSettings(crew.id, crewName, currency)
            snackbarFlow.value = "Server settings saved"
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.updateCrewSettings(crew.id, crewName, currency), "Server settings saved")
        }
    }

    fun regenerateInviteCode() {
        val crew = uiState.value.activeCrew ?: return
        if (!uiState.value.isCrewAdmin) {
            snackbarFlow.value = "Only crew admins can rotate invite codes"
            return
        }
        guestStore?.let { store ->
            val newCode = store.regenerateInviteCode(crew.id)
            snackbarFlow.value = "New invite code: $newCode"
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.regenerateInviteCode(crew.id, crew.inviteCode, crew.name, crew.ownerId)
                .onSuccess { newCode -> snackbarFlow.value = "New invite code: $newCode" }
                .onFailure { err -> errorFlow.value = err.localizedMessage ?: "Couldn't rotate invite code" }
        }
    }

    fun deleteActiveCrew() {
        val crew = uiState.value.activeCrew ?: return
        if (!uiState.value.isCrewOwner) {
            snackbarFlow.value = "Only the crew creator can delete this server"
            return
        }
        guestStore?.let { store ->
            store.deleteCrew(crew.id)
            selectedCrewIdFlow.value = null
            snackbarFlow.value = "Deleted \"${crew.name}\""
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.deleteCrew(crew.id, crew.inviteCode), "Deleted \"${crew.name}\"")
            selectedCrewIdFlow.value = null
        }
    }

    fun kickMember(targetId: String, displayName: String, isFriendRoster: Boolean) {
        val crew = uiState.value.activeCrew ?: return
        if (!uiState.value.isCrewAdmin) return
        if (!isFriendRoster && targetId == crew.ownerId) {
            snackbarFlow.value = "Crew creator cannot be kicked"
            return
        }
        guestStore?.let { store ->
            store.kickMemberOrFriend(crew.id, targetId, isFriendRoster)
            snackbarFlow.value = "Removed $displayName from ${crew.name}"
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            if (isFriendRoster) {
                reportResult(repo.deleteFriend(crew.id, targetId), "Removed $displayName from roster")
            } else {
                reportResult(
                    repo.kickMember(crew.id, targetId, removeFromAdmins = uiState.value.isCrewOwner),
                    "Kicked $displayName from ${crew.name}"
                )
            }
        }
    }

    fun banMember(targetId: String, displayName: String, isFriendRoster: Boolean) {
        val crew = uiState.value.activeCrew ?: return
        if (!uiState.value.isCrewAdmin) return
        if (!isFriendRoster && targetId == crew.ownerId) {
            snackbarFlow.value = "Crew creator cannot be banned"
            return
        }
        guestStore?.let { store ->
            store.banMemberOrFriend(crew.id, targetId, displayName, isFriendRoster)
            snackbarFlow.value = "Banned $displayName from ${crew.name}"
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            if (isFriendRoster) {
                reportResult(repo.deleteFriend(crew.id, targetId), "Removed $displayName from roster")
            } else {
                reportResult(
                    repo.banMember(crew.id, targetId, removeFromAdmins = uiState.value.isCrewOwner),
                    "Banned $displayName from ${crew.name}"
                )
            }
        }
    }

    fun unbanMember(bannedEntry: String) {
        val crew = uiState.value.activeCrew ?: return
        if (!uiState.value.isCrewAdmin) return
        guestStore?.let { store ->
            store.unbanMemberOrFriend(crew.id, bannedEntry)
            snackbarFlow.value = "Unbanned ${bannedEntry.removePrefix("LOCAL_BAN:")}"
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.unbanMember(crew.id, bannedEntry), "Unbanned user")
        }
    }

    fun toggleAdminRole(targetId: String, displayName: String, isFriendRoster: Boolean, makeAdmin: Boolean) {
        val crew = uiState.value.activeCrew ?: return
        if (!uiState.value.isCrewOwner) {
            snackbarFlow.value = "Only the crew creator can manage admin roles"
            return
        }
        if (!isFriendRoster && targetId == crew.ownerId) return
        guestStore?.let { store ->
            store.toggleMemberAdmin(crew.id, targetId, isFriendRoster, makeAdmin)
            snackbarFlow.value = if (makeAdmin) "$displayName is now a crew admin" else "Removed admin from $displayName"
            return
        }
        val repo = repository ?: return
        if (isFriendRoster) {
            snackbarFlow.value = "Roster-only entries can't hold Firestore roles"
            return
        }
        viewModelScope.launch {
            reportResult(
                repo.setMemberAdmin(crew.id, targetId, makeAdmin),
                if (makeAdmin) "$displayName promoted to admin" else "$displayName demoted"
            )
        }
    }

    fun clearActiveCrewChat() {
        val crew = uiState.value.activeCrew ?: return
        if (!uiState.value.isCrewAdmin) {
            snackbarFlow.value = "Only crew admins can clear chat"
            return
        }
        guestStore?.let { store ->
            store.clearCrewChatMessages()
            snackbarFlow.value = "Cleared crew chat messages"
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.clearCrewChatMessages(crew.id), "Cleared crew chat messages")
        }
    }

    fun addFriend(name: String, nickname: String, emoji: String, roleTag: String, colorIndex: Int) {
        if (name.isBlank()) return
        guestStore?.let {
            it.addFriend(name, nickname, emoji, roleTag, colorIndex)
            snackbarFlow.value = "Added ${name.trim()} to your crew"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.addFriend(crewId, name, nickname, emoji, roleTag, colorIndex),
                "Added ${name.trim()} to your crew"
            )
        }
    }

    fun deleteFriend(id: String) {
        guestStore?.let { it.deleteFriend(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deleteFriend(crewId, id)) }
    }

    // ---- Map & Pings ----
    fun startLiveOut(statusText: String, durationMinutes: Int?, lat: Double?, lng: Double?) {
        val s = uiState.value.settings
        val (x, y) = CrewShareHelper.projectToMap(lat, lng, statusText + System.currentTimeMillis())
        val spotMsg = durationMinutes?.let { "Shared your spot for $it min" } ?: "Shared your spot until off"
        guestStore?.let {
            it.startLiveOut(s.myName, s.myEmoji, statusText, durationMinutes, x.toDouble(), y.toDouble())
            snackbarFlow.value = "$spotMsg (local preview)"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.startLiveOut(crewId, s.myName, s.myEmoji, statusText, durationMinutes, lat, lng, x, y),
                spotMsg
            )
        }
    }

    fun stopLiveOut() {
        guestStore?.let {
            it.stopLiveOut()
            snackbarFlow.value = "Location sharing turned off"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.stopLiveOut(crewId), "Location sharing turned off")
        }
    }

    fun dropComeThrough(placeText: String, durationMinutes: Int, lat: Double?, lng: Double?) {
        val s = uiState.value.settings
        val (x, y) = CrewShareHelper.projectToMap(lat, lng, placeText)
        guestStore?.let {
            it.dropComeThrough(s.myName, s.myEmoji, placeText, durationMinutes, x.toDouble(), y.toDouble())
            snackbarFlow.value = "Dropped a Come Through pin!"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.dropComeThroughPing(crewId, s.myName, s.myEmoji, placeText, durationMinutes, lat, lng, x, y),
                "Dropped a Come Through pin!"
            )
        }
    }

    fun checkInHomeSafe(note: String = "Made it home safe!") {
        val s = uiState.value.settings
        guestStore?.let {
            it.checkInHomeSafe(s.myName, s.myEmoji, note)
            snackbarFlow.value = "Checked in: Home Safe"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.checkInHomeSafe(crewId, s.myName, s.myEmoji, note),
                "Checked in: Home Safe"
            )
        }
    }

    fun deletePing(id: String) {
        guestStore?.let { it.deletePing(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deletePing(crewId, id)) }
    }

    fun addSpot(name: String, category: SpotCategory, note: String, rating: Int, lat: Double?, lng: Double?) {
        if (name.isBlank()) return
        val s = uiState.value.settings
        val (x, y) = CrewShareHelper.projectToMap(lat, lng, name)
        guestStore?.let {
            it.addSpot(name, category, note, rating, s.myName, x.toDouble(), y.toDouble())
            snackbarFlow.value = "Saved \"$name\" to Our Spots"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.addSpot(crewId, name, category, note, rating, s.myName, lat, lng, x, y),
                "Saved \"$name\" to Our Spots"
            )
        }
    }

    fun deleteSpot(id: String) {
        guestStore?.let { it.deleteSpot(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deleteSpot(crewId, id)) }
    }

    // ---- Vault ----
    suspend fun addMemoryWithUpload(
        context: Context,
        title: String,
        story: String,
        photoUri: String?,
        locationLabel: String,
        tag: String,
        lat: Double?,
        lng: Double?
    ): Result<Unit> {
        if (title.isBlank()) return Result.failure(IllegalArgumentException("Enter a title."))
        val s = uiState.value.settings
        val (x, y) = CrewShareHelper.projectToMap(lat, lng, locationLabel.ifBlank { title })
        var finalPhotoUrl = photoUri?.trim()?.takeIf { it.isNotBlank() }
        var finalThumbUrl: String? = null

        if (guestStore != null) {
            if (finalPhotoUrl != null && !finalPhotoUrl.startsWith("https://")) {
                val localRes = CrewMediaUploader.saveCompressedLocalMedia(
                    context,
                    finalPhotoUrl,
                    "mem",
                    isGifHint = isGifMediaHint(finalPhotoUrl)
                )
                localRes.onSuccess {
                    finalPhotoUrl = it.downloadUrl
                    finalThumbUrl = if (it.isGif) null else it.thumbUrl
                }.onFailure { return Result.failure(it) }
            }
            guestStore.addMemory(title, story, finalPhotoUrl, finalThumbUrl, locationLabel, tag, s.myName, s.myEmoji, x.toDouble(), y.toDouble())
            snackbarFlow.value = "Memory pinned to vault & map"
            return Result.success(Unit)
        }

        val crewId = activeCrewIdOrWarn()
            ?: return Result.failure(IllegalStateException("Join or create a crew first."))
        val repo = repository ?: return Result.failure(IllegalStateException("Repository unavailable."))

        var usedInlineFallback = false
        if (finalPhotoUrl != null && !finalPhotoUrl.startsWith("https://")) {
            val uploaded = CrewMediaUploader.uploadCrewImage(
                context = context,
                crewId = crewId,
                folder = "memories",
                sourceUriString = finalPhotoUrl,
                isGifHint = isGifMediaHint(finalPhotoUrl)
            ).getOrElse { err ->
                return Result.failure(err)
            }
            usedInlineFallback = uploaded.usedInlineFallback
            finalPhotoUrl = uploaded.downloadUrl
            finalThumbUrl = if (uploaded.isGif) null else uploaded.thumbUrl
        }

        val res = repo.addMemory(
            crewId = crewId,
            title = title,
            story = story,
            photoUri = finalPhotoUrl,
            thumbUri = finalThumbUrl,
            locationLabel = locationLabel,
            tag = tag,
            addedBy = s.myName,
            addedByEmoji = s.myEmoji,
            latitude = lat,
            longitude = lng,
            mapX = x,
            mapY = y
        )
        return res.map {
            snackbarFlow.value = if (usedInlineFallback) {
                "Cloudinary is not configured — memory saved with compact fallback."
            } else {
                "Memory pinned to vault & map"
            }
        }.onFailure { err ->
            errorFlow.value = err.message
        }
    }

    fun addMemory(
        title: String,
        story: String,
        photoUri: String?,
        locationLabel: String,
        tag: String,
        lat: Double?,
        lng: Double?
    ) {
        if (title.isBlank()) return
        val s = uiState.value.settings
        val (x, y) = CrewShareHelper.projectToMap(lat, lng, locationLabel.ifBlank { title })
        guestStore?.let {
            it.addMemory(title, story, photoUri, null, locationLabel, tag, s.myName, s.myEmoji, x.toDouble(), y.toDouble())
            snackbarFlow.value = "Memory pinned to vault & map"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.addMemory(crewId, title, story, photoUri, null, locationLabel, tag, s.myName, s.myEmoji, lat, lng, x, y),
                "Memory pinned to vault & map"
            )
        }
    }

    fun deleteMemory(id: String) {
        guestStore?.let { it.deleteMemory(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deleteMemory(crewId, id)) }
    }

    fun addQuote(quoteText: String, speakerName: String, contextNote: String, locationLabel: String) {
        if (quoteText.isBlank()) return
        guestStore?.let {
            it.addQuote(quoteText, speakerName, contextNote, locationLabel)
            snackbarFlow.value = "Quote saved to hall of fame"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.addQuote(crewId, quoteText, speakerName, contextNote, locationLabel),
                "Quote saved to hall of fame"
            )
        }
    }

    fun deleteQuote(id: String) {
        guestStore?.let { it.deleteQuote(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deleteQuote(crewId, id)) }
    }

    suspend fun addMemeWithUpload(
        context: Context,
        title: String,
        modeKind: String, // "STICKER", "PHOTO", "GIF", "PLAIN"
        localMediaUri: String?,
        externalGifUrl: String?,
        stickerEmoji: String,
        stickerTag: String,
        caption: String,
        startedBy: String
    ): Result<Unit> {
        if (title.isBlank()) return Result.failure(IllegalArgumentException("Enter a title."))
        var finalBackstory = caption.trim()
        var finalThumbUrl: String? = null

        val isPhoto = modeKind == "PHOTO"
        val isGif = modeKind == "GIF"

        if (guestStore != null) {
            when (modeKind) {
                "STICKER" -> {
                    finalBackstory = "[MEME_STICKER:${stickerEmoji.trim()}|${stickerTag.trim()}|${caption.trim()}]"
                }
                "PHOTO" -> {
                    val src = localMediaUri?.trim().takeIf { !it.isNullOrBlank() }
                    if (src != null) {
                        val saved = CrewMediaUploader.saveCompressedLocalMedia(
                            context,
                            src,
                            "meme",
                            isGifHint = isGifMediaHint(src)
                        ).getOrElse { return Result.failure(it) }
                        if (saved.isGif) {
                            finalThumbUrl = null
                            finalBackstory = "[MEME_GIF:${saved.downloadUrl}|${caption.trim()}]"
                        } else {
                            finalThumbUrl = saved.thumbUrl
                            finalBackstory = "[MEME_PHOTO:${saved.downloadUrl}|${caption.trim()}]"
                        }
                    }
                }
                "GIF" -> {
                    val src = localMediaUri?.trim().takeIf { !it.isNullOrBlank() }
                    if (src != null) {
                        val saved = CrewMediaUploader.saveCompressedLocalMedia(context, src, "meme", true)
                            .getOrElse { return Result.failure(it) }
                        finalThumbUrl = null
                        finalBackstory = "[MEME_GIF:${saved.downloadUrl}|${caption.trim()}]"
                    } else if (!externalGifUrl.isNullOrBlank()) {
                        val resolved = CrewMediaUploader.resolveAndValidateExternalGifUrl(externalGifUrl)
                            .getOrElse { return Result.failure(it) }
                        finalBackstory = "[MEME_GIF:$resolved|${caption.trim()}]"
                    }
                }
            }
            guestStore.addJoke(title, finalBackstory, startedBy, finalThumbUrl)
            snackbarFlow.value = "Inside joke added"
            return Result.success(Unit)
        }

        val crewId = activeCrewIdOrWarn()
            ?: return Result.failure(IllegalStateException("Join or create a crew first."))
        val repo = repository ?: return Result.failure(IllegalStateException("Repository unavailable."))

        var usedInlineFallback = false
        when (modeKind) {
            "STICKER" -> {
                finalBackstory = "[MEME_STICKER:${stickerEmoji.trim()}|${stickerTag.trim()}|${caption.trim()}]"
            }
            "PHOTO" -> {
                val src = localMediaUri?.trim().takeIf { !it.isNullOrBlank() }
                if (src != null) {
                    val uploaded = CrewMediaUploader.uploadCrewImage(
                        context = context,
                        crewId = crewId,
                        folder = "memes",
                        sourceUriString = src,
                        isGifHint = isGifMediaHint(src)
                    ).getOrElse { return Result.failure(it) }
                    usedInlineFallback = uploaded.usedInlineFallback
                    if (uploaded.isGif) {
                        finalThumbUrl = null
                        finalBackstory = "[MEME_GIF:${uploaded.downloadUrl}|${caption.trim()}]"
                    } else {
                        finalThumbUrl = uploaded.thumbUrl
                        finalBackstory = "[MEME_PHOTO:${uploaded.downloadUrl}|${caption.trim()}]"
                    }
                }
            }
            "GIF" -> {
                val src = localMediaUri?.trim().takeIf { !it.isNullOrBlank() }
                if (src != null) {
                    val uploaded = CrewMediaUploader.uploadCrewImage(
                        context = context,
                        crewId = crewId,
                        folder = "memes",
                        sourceUriString = src,
                        isGifHint = true
                    ).getOrElse { return Result.failure(it) }
                    usedInlineFallback = uploaded.usedInlineFallback
                    finalThumbUrl = null
                    finalBackstory = "[MEME_GIF:${uploaded.downloadUrl}|${caption.trim()}]"
                } else if (!externalGifUrl.isNullOrBlank()) {
                    val resolved = CrewMediaUploader.resolveAndValidateExternalGifUrl(externalGifUrl)
                        .getOrElse { return Result.failure(it) }
                    finalBackstory = "[MEME_GIF:$resolved|${caption.trim()}]"
                }
            }
        }

        val res = repo.addJoke(crewId, title, finalBackstory, startedBy, finalThumbUrl)
        return res.map {
            snackbarFlow.value = if (usedInlineFallback) {
                "Cloudinary is not configured — inside joke saved with compact fallback."
            } else {
                "Inside joke added"
            }
        }.onFailure { err ->
            errorFlow.value = err.message
        }
    }

    fun addJoke(title: String, backstory: String, startedBy: String) {
        if (title.isBlank()) return
        guestStore?.let {
            it.addJoke(title, backstory, startedBy)
            snackbarFlow.value = "Inside joke added"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.addJoke(crewId, title, backstory, startedBy), "Inside joke added")
        }
    }

    fun incrementJoke(id: String) {
        guestStore?.let { it.incrementJoke(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.incrementJokeCount(crewId, id)) }
    }

    fun deleteJoke(id: String) {
        guestStore?.let { it.deleteJoke(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deleteJoke(crewId, id)) }
    }

    suspend fun addCapsuleWithUpload(
        context: Context,
        title: String,
        message: String,
        photoUri: String?,
        unlockAtMs: Long
    ): Result<Unit> {
        if (title.isBlank() || message.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a title and secret message."))
        }
        val s = uiState.value.settings
        var finalPhotoUrl = photoUri?.trim()?.takeIf { it.isNotBlank() }
        var finalThumbUrl: String? = null

        if (guestStore != null) {
            if (finalPhotoUrl != null && !finalPhotoUrl.startsWith("https://")) {
                val saved = CrewMediaUploader.saveCompressedLocalMedia(
                    context,
                    finalPhotoUrl,
                    "cap",
                    isGifHint = isGifMediaHint(finalPhotoUrl)
                ).getOrElse { return Result.failure(it) }
                finalPhotoUrl = saved.downloadUrl
                finalThumbUrl = if (saved.isGif) null else saved.thumbUrl
            }
            guestStore.addCapsule(title, message, finalPhotoUrl, finalThumbUrl, s.myName, unlockAtMs)
            snackbarFlow.value = "Time capsule sealed!"
            return Result.success(Unit)
        }

        val crewId = activeCrewIdOrWarn()
            ?: return Result.failure(IllegalStateException("Join or create a crew first."))
        val repo = repository ?: return Result.failure(IllegalStateException("Repository unavailable."))

        var usedInlineFallback = false
        if (finalPhotoUrl != null && !finalPhotoUrl.startsWith("https://")) {
            val uploaded = CrewMediaUploader.uploadCrewImage(
                context = context,
                crewId = crewId,
                folder = "capsules",
                sourceUriString = finalPhotoUrl,
                isGifHint = isGifMediaHint(finalPhotoUrl)
            ).getOrElse { return Result.failure(it) }
            usedInlineFallback = uploaded.usedInlineFallback
            finalPhotoUrl = uploaded.downloadUrl
            finalThumbUrl = if (uploaded.isGif) null else uploaded.thumbUrl
        }

        val res = repo.addCapsule(crewId, title, message, finalPhotoUrl, finalThumbUrl, s.myName, unlockAtMs)
        return res.map {
            snackbarFlow.value = if (usedInlineFallback) {
                "Cloudinary is not configured — capsule sealed with compact fallback."
            } else {
                "Time capsule sealed!"
            }
        }.onFailure { err ->
            errorFlow.value = err.message
        }
    }

    fun addCapsule(title: String, message: String, photoUri: String?, unlockAtMs: Long) {
        if (title.isBlank() || message.isBlank()) return
        val s = uiState.value.settings
        guestStore?.let {
            it.addCapsule(title, message, photoUri, null, s.myName, unlockAtMs)
            snackbarFlow.value = "Time capsule sealed!"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.addCapsule(crewId, title, message, photoUri, null, s.myName, unlockAtMs), "Time capsule sealed!")
        }
    }

    fun openCapsule(capsule: TimeCapsuleEntity) {
        guestStore?.let {
            it.openCapsule(capsule.id)
            snackbarFlow.value = "Capsule unlocked!"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.openCapsule(crewId, capsule), "Capsule unlocked!")
        }
    }

    fun deleteCapsule(id: String) {
        guestStore?.let { it.deleteCapsule(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deleteCapsule(crewId, id)) }
    }

    // ---- Hangout: Jams, Movies, Polls, Countdowns ----
    fun addJamTrack(title: String, artist: String, mood: String, linkUrl: String, addedBy: String) {
        if (title.isBlank()) return
        val sender = addedBy.ifBlank { uiState.value.settings.myName }
        guestStore?.let {
            it.addJamTrack(title, artist, sender, emojiForMember(sender), mood, linkUrl)
            snackbarFlow.value = "Added \"${title.trim()}\" to Jam queue"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.addJamTrack(crewId, title, artist, sender, emojiForMember(sender), mood, linkUrl),
                "Added \"${title.trim()}\" to Jam queue"
            )
        }
    }

    fun voteJamTrack(id: String) {
        guestStore?.let { it.voteJamTrack(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.voteJamTrack(crewId, id)) }
    }

    fun playJamTrack(id: String) {
        guestStore?.let { it.playJamTrack(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.setNowPlaying(crewId, id)) }
    }

    fun stopJamTrack() {
        guestStore?.let { it.stopJamTrack(); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.stopNowPlaying(crewId)) }
    }

    fun deleteJamTrack(id: String) {
        guestStore?.let { it.deleteJamTrack(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deleteJamTrack(crewId, id)) }
    }

    fun addMovie(title: String, genre: String, platform: String, suggestedBy: String, scheduledAtMs: Long?) {
        if (title.isBlank()) return
        val sender = suggestedBy.ifBlank { uiState.value.settings.myName }
        guestStore?.let {
            it.addMovie(title, genre, platform, sender, emojiForMember(sender), scheduledAtMs)
            snackbarFlow.value = "Added \"${title.trim()}\" to Movie Nights"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.addMovie(crewId, title, genre, platform, sender, emojiForMember(sender), scheduledAtMs),
                "Added \"${title.trim()}\" to Movie Nights"
            )
        }
    }

    fun voteMovie(id: String) {
        guestStore?.let { it.voteMovie(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.voteMovie(crewId, id)) }
    }

    fun markMovieWatched(id: String, rating: Int, review: String) {
        guestStore?.let {
            it.markMovieWatched(id, rating, review)
            snackbarFlow.value = "Marked watched!"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.markMovieWatched(crewId, id, rating, review), "Marked watched!")
        }
    }

    fun deleteMovie(id: String) {
        guestStore?.let { it.deleteMovie(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deleteMovie(crewId, id)) }
    }

    fun addPoll(question: String, options: List<String>) {
        if (question.isBlank() || options.count { it.isNotBlank() } < 2) return
        guestStore?.let {
            it.addPoll(question, options, uiState.value.settings.myName)
            snackbarFlow.value = "Poll posted"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.addPoll(crewId, question, options, uiState.value.settings.myName), "Poll posted")
        }
    }

    fun votePoll(poll: PollEntity, optionIndex: Int) {
        guestStore?.let { it.votePoll(poll.id, optionIndex); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.votePoll(crewId, poll, optionIndex)) }
    }

    fun deletePoll(id: String) {
        guestStore?.let { it.deletePoll(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deletePoll(crewId, id)) }
    }

    fun addCountdown(title: String, emoji: String, targetAtMs: Long) {
        if (title.isBlank()) return
        guestStore?.let {
            it.addCountdown(title, emoji, targetAtMs)
            snackbarFlow.value = "Countdown added"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.addCountdown(crewId, title, emoji, targetAtMs), "Countdown added")
        }
    }

    fun deleteCountdown(id: String) {
        guestStore?.let { it.deleteCountdown(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deleteCountdown(crewId, id)) }
    }

    // ---- Chat & Expenses ----
    fun setAppOnline(online: Boolean, context: Context) {
        isAppOnline = online
        _isDeviceOnline.value = online
        if (!online) {
            wasPreviouslyOffline = true
            presenceHeartbeatJob?.cancel()
            presenceHeartbeatJob = null
            return
        }
        restartPresenceHeartbeat()
        if (isAppForeground) {
            syncPublicProfileSnapshot(isOnline = true)
        }
        if (wasPreviouslyOffline) {
            wasPreviouslyOffline = false
            val hasPending = _pendingChatMessages.value.isNotEmpty() ||
                _pendingChatUploads.value.any { !it.errorMessage.isNullOrBlank() }
            if (hasPending) {
                retryAllPendingSends(context.applicationContext)
            }
        }
    }

    fun sendChat(
        content: String,
        senderName: String,
        replyToId: String? = null,
        replyToSender: String? = null,
        replyToPreview: String? = null,
        refLabel: String = ""
    ) {
        if (content.isBlank()) return
        clearTypingStatus()
        val sender = senderName.ifBlank { uiState.value.settings.myName }
        guestStore?.let {
            it.postChat(
                senderName = sender,
                senderEmoji = emojiForMember(sender),
                content = content,
                refLabel = refLabel,
                replyToId = replyToId,
                replyToSender = replyToSender,
                replyToPreview = replyToPreview
            )
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        val pendingId = "pmsg_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}"
        val queued = PendingChatMessage(
            id = pendingId,
            crewId = crewId,
            content = content,
            senderName = sender,
            replyToId = replyToId,
            replyToSender = replyToSender,
            replyToPreview = replyToPreview,
            refLabel = refLabel,
            statusText = if (isAppOnline) "Sending..." else "Waiting for connection...",
            isFailed = false
        )
        if (!isAppOnline) {
            _pendingChatMessages.update { it + queued }
            snackbarFlow.value = "Queued offline — will send when back online"
            return
        }
        _pendingChatMessages.update { it + queued }
        dispatchPendingChatMessage(repo, queued)
    }

    fun postThisOrThat(optionA: String, optionB: String, senderName: String) {
        val cleanA = optionA.trim().take(60)
        val cleanB = optionB.trim().take(60)
        if (cleanA.isBlank() || cleanB.isBlank()) return
        val sender = senderName.ifBlank { uiState.value.settings.myName }
        val question = "$cleanA or $cleanB?"
        guestStore?.let { store ->
            store.addPoll(question, listOf(cleanA, cleanB), sender)
            val createdId = store.polls.value.firstOrNull()?.id.orEmpty()
            store.postChat(
                senderName = sender,
                senderEmoji = emojiForMember(sender),
                content = question,
                refLabel = if (createdId.isNotBlank()) "${com.example.ui.screens.TOT_REF_PREFIX}$createdId" else ""
            )
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            repo.addPoll(crewId, question, listOf(cleanA, cleanB), sender)
                .onSuccess { pollId ->
                    repo.postChatMessage(
                        crewId = crewId,
                        senderName = sender,
                        senderEmoji = emojiForMember(sender),
                        content = question,
                        kind = ChatKind.TEXT,
                        refLabel = "${com.example.ui.screens.TOT_REF_PREFIX}$pollId"
                    )
                }
                .onFailure { err ->
                    errorFlow.value = err.message ?: "Could not post This or That"
                }
        }
    }

    private fun dispatchPendingChatMessage(repo: com.example.data.repository.CrewPinRepository, msg: PendingChatMessage) {
        viewModelScope.launch {
            val res = repo.postChatMessage(
                crewId = msg.crewId,
                senderName = msg.senderName,
                senderEmoji = emojiForMember(msg.senderName),
                content = msg.content,
                kind = ChatKind.TEXT,
                refLabel = msg.refLabel,
                replyToId = msg.replyToId,
                replyToSender = msg.replyToSender,
                replyToPreview = msg.replyToPreview
            )
            res.onSuccess {
                _pendingChatMessages.update { list -> list.filterNot { it.id == msg.id } }
            }.onFailure { err ->
                val detail = err.message ?: "Failed to send"
                _pendingChatMessages.update { list ->
                    list.map {
                        if (it.id == msg.id) it.copy(
                            statusText = if (isAppOnline) "Failed to send · Tap to retry" else "Waiting for connection...",
                            errorMessage = detail,
                            isFailed = true
                        ) else it
                    }
                }
            }
        }
    }

    fun retryPendingChatMessage(messageId: String) {
        val pending = _pendingChatMessages.value.firstOrNull { it.id == messageId } ?: return
        val repo = repository ?: return
        val updated = pending.copy(statusText = "Retrying...", errorMessage = null, isFailed = false)
        _pendingChatMessages.update { list -> list.map { if (it.id == messageId) updated else it } }
        dispatchPendingChatMessage(repo, updated)
    }

    fun dismissPendingChatMessage(messageId: String) {
        _pendingChatMessages.update { list -> list.filterNot { it.id == messageId } }
    }

    fun retryAllPendingSends(context: Context) {
        val failedMessages = _pendingChatMessages.value.toList()
        val failedUploads = _pendingChatUploads.value.filter { !it.errorMessage.isNullOrBlank() }
        if (failedMessages.isEmpty() && failedUploads.isEmpty()) return
        val repo = repository
        if (repo != null) {
            failedMessages.forEach { msg -> retryPendingChatMessage(msg.id) }
        }
        failedUploads.forEach { upload -> retryPendingChatUpload(context.applicationContext, upload.id) }
        if (failedMessages.isNotEmpty() || failedUploads.isNotEmpty()) {
            snackbarFlow.value = "Back online — retrying ${failedMessages.size + failedUploads.size} pending item(s)"
        }
    }

    fun sendChatMedia(
        type: ChatMediaType,
        label: String,
        uriString: String,
        senderName: String,
        sizeBytes: Long = 0L,
        durationSec: Int = 0,
        thumbUri: String? = null
    ) {
        if (uriString.isBlank()) return
        val sender = senderName.ifBlank { uiState.value.settings.myName }
        val (refLabel, content) = encodeChatMedia(type, label, uriString, sizeBytes, durationSec)
        guestStore?.let {
            it.postChat(sender, emojiForMember(sender), content, ChatKind.TEXT, refLabel, thumbUri)
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.postChatMessage(crewId, sender, emojiForMember(sender), content, ChatKind.TEXT, refLabel, thumbUri))
        }
    }

    /**
     * Compresses/prepares media, shows a visible "Sending..." bubble in Chat, waits for Firebase Storage
     * upload + getDownloadURL() to finish, and only then creates the Firestore message document.
     * On upload failure, never creates the message document and exposes Retry / Dismiss.
     */
    fun sendChatMediaFromUri(
        context: Context,
        type: ChatMediaType,
        label: String,
        sourceUriString: String,
        senderName: String,
        extensionHint: String = "jpg",
        mimeTypeHint: String = "image/jpeg",
        sizeBytes: Long = 0L,
        durationSec: Int = 0,
        replyToId: String? = null,
        replyToSender: String? = null,
        replyToPreview: String? = null
    ) {
        if (sourceUriString.isBlank()) return
        val sender = senderName.ifBlank { uiState.value.settings.myName }
        val uploadId = "up_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}"
        val isImageType = type == ChatMediaType.IMAGE || type == ChatMediaType.CAMERA

        _pendingChatUploads.update {
            it + PendingChatUpload(
                id = uploadId,
                type = type,
                label = label,
                localPreviewUri = sourceUriString,
                senderName = sender,
                extensionHint = extensionHint,
                mimeTypeHint = mimeTypeHint,
                sizeBytes = sizeBytes,
                durationSec = durationSec,
                statusText = "Sending...",
                errorMessage = null,
                replyToId = replyToId,
                replyToSender = replyToSender,
                replyToPreview = replyToPreview
            )
        }

        viewModelScope.launch {
            if (guestStore != null) {
                val localResult = if (isImageType) {
                    CrewMediaUploader.saveCompressedLocalMedia(
                        context = context,
                        sourceUriString = sourceUriString,
                        prefix = if (type == ChatMediaType.CAMERA) "cam" else "img",
                        isGifHint = isGifMediaHint(sourceUriString, label, extensionHint, mimeTypeHint)
                    )
                } else {
                    com.example.data.media.ChatMediaHelper.copyUriToInternalMedia(
                        context = context,
                        sourceUri = Uri.parse(sourceUriString),
                        prefix = if (type == ChatMediaType.VOICE) "voice" else "file",
                        fallbackExt = extensionHint
                    ).map { copied ->
                        com.example.data.media.UploadedMediaUrls(
                            downloadUrl = copied.internalUriString,
                            thumbUrl = null,
                            isGif = false,
                            sizeBytes = copied.sizeBytes
                        )
                    }
                }
                localResult.onSuccess { media ->
                    val (refLabel, content) = encodeChatMedia(type, label, media.downloadUrl, media.sizeBytes.coerceAtLeast(sizeBytes), durationSec)
                    guestStore.postChat(
                        senderName = sender,
                        senderEmoji = emojiForMember(sender),
                        content = content,
                        kind = ChatKind.TEXT,
                        refLabel = refLabel,
                        thumbUri = media.thumbUrl,
                        replyToId = replyToId,
                        replyToSender = replyToSender,
                        replyToPreview = replyToPreview
                    )
                    _pendingChatUploads.update { list -> list.filterNot { it.id == uploadId } }
                }.onFailure { err ->
                    val msg = err.message ?: "Failed to attach media"
                    _pendingChatUploads.update { list ->
                        list.map { if (it.id == uploadId) it.copy(statusText = "Failed to send. Tap to retry.", errorMessage = msg) else it }
                    }
                    snackbarFlow.value = msg
                }
                return@launch
            }

            val crewId = activeCrewIdOrWarn()
            val repo = repository
            if (crewId == null || repo == null) {
                val errMsg = "Join or select a crew before sending media."
                _pendingChatUploads.update { list ->
                    list.map { if (it.id == uploadId) it.copy(statusText = "Failed to send. Tap to retry.", errorMessage = errMsg) else it }
                }
                return@launch
            }

            val uploadResult = if (isImageType) {
                CrewMediaUploader.uploadCrewImage(
                    context = context,
                    crewId = crewId,
                    folder = "chat",
                    sourceUriString = sourceUriString,
                    isGifHint = isGifMediaHint(sourceUriString, label, extensionHint, mimeTypeHint)
                )
            } else {
                CrewMediaUploader.uploadCrewBinaryFile(
                    context = context,
                    crewId = crewId,
                    folder = "chat",
                    sourceUriString = sourceUriString,
                    extension = extensionHint,
                    mimeType = mimeTypeHint
                )
            }

            uploadResult.onSuccess { uploaded ->
                val (refLabel, content) = encodeChatMedia(
                    type = type,
                    label = label,
                    uriString = uploaded.downloadUrl,
                    sizeBytes = uploaded.sizeBytes.coerceAtLeast(sizeBytes),
                    durationSec = durationSec
                )
                val postRes = repo.postChatMessage(
                    crewId = crewId,
                    senderName = sender,
                    senderEmoji = emojiForMember(sender),
                    content = content,
                    kind = ChatKind.TEXT,
                    refLabel = refLabel,
                    thumbUri = uploaded.thumbUrl,
                    replyToId = replyToId,
                    replyToSender = replyToSender,
                    replyToPreview = replyToPreview
                )
                postRes.onSuccess {
                    _pendingChatUploads.update { list -> list.filterNot { it.id == uploadId } }
                    if (uploaded.usedInlineFallback) {
                        snackbarFlow.value = if (type == ChatMediaType.VOICE) {
                            "Cloudinary is not configured — voice note sent via inline fallback."
                        } else {
                            "Cloudinary is not configured — photo sent via compact fallback."
                        }
                    }
                }.onFailure { err ->
                    val msg = err.message ?: "Failed to save message"
                    _pendingChatUploads.update { list ->
                        list.map { if (it.id == uploadId) it.copy(statusText = "Failed to send. Tap to retry.", errorMessage = msg) else it }
                    }
                    errorFlow.value = msg
                }
            }.onFailure { err ->
                // Upload failed: DO NOT create Firestore message!
                val msg = err.message ?: "Upload failed"
                _pendingChatUploads.update { list ->
                    list.map { if (it.id == uploadId) it.copy(statusText = "Failed to send. Tap to retry.", errorMessage = msg) else it }
                }
                snackbarFlow.value = msg
            }
        }
    }

    fun retryPendingChatUpload(context: Context, uploadId: String) {
        val pending = _pendingChatUploads.value.firstOrNull { it.id == uploadId } ?: return
        _pendingChatUploads.update { list -> list.filterNot { it.id == uploadId } }
        sendChatMediaFromUri(
            context = context,
            type = pending.type,
            label = pending.label,
            sourceUriString = pending.localPreviewUri,
            senderName = pending.senderName,
            extensionHint = pending.extensionHint,
            mimeTypeHint = pending.mimeTypeHint,
            sizeBytes = pending.sizeBytes,
            durationSec = pending.durationSec,
            replyToId = pending.replyToId,
            replyToSender = pending.replyToSender,
            replyToPreview = pending.replyToPreview
        )
    }

    fun dismissPendingChatUpload(uploadId: String) {
        _pendingChatUploads.update { list -> list.filterNot { it.id == uploadId } }
    }

    fun toggleReaction(message: CrewMessageEntity, emoji: String) {
        guestStore?.let { it.toggleReaction(message.id, emoji); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.toggleReaction(crewId, message, emoji)) }
    }

    fun togglePinMessage(message: CrewMessageEntity) {
        val nextPinned = !message.pinned
        val pinner = uiState.value.settings.myName.ifBlank { "Member" }
        guestStore?.let {
            it.setMessagePinned(message.id, nextPinned, pinner)
            snackbarFlow.value = if (nextPinned) "Message pinned" else "Message unpinned"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.setMessagePinned(crewId, message.id, nextPinned, pinner),
                if (nextPinned) "Message pinned" else "Message unpinned"
            )
        }
    }

    fun onChatDraftChanged(draft: String) {
        val repo = repository ?: return
        val crewId = uiState.value.activeCrew?.id ?: return
        val displayName = uiState.value.settings.myName.ifBlank { "Member" }
        if (draft.isBlank()) {
            clearTypingStatus()
            return
        }
        val now = System.currentTimeMillis()
        if (lastTypingCrewId != crewId || now - lastTypingWriteMs >= 2_500L) {
            lastTypingWriteMs = now
            lastTypingCrewId = crewId
            viewModelScope.launch {
                repo.setTypingStatus(crewId, displayName, isTyping = true)
            }
        }
        typingAutoClearJob?.cancel()
        typingAutoClearJob = viewModelScope.launch {
            delay(5_000L)
            clearTypingStatus()
        }
    }

    fun clearTypingStatus() {
        typingAutoClearJob?.cancel()
        typingAutoClearJob = null
        val repo = repository ?: return
        val crewId = lastTypingCrewId ?: uiState.value.activeCrew?.id ?: return
        if (lastTypingWriteMs == 0L) return
        lastTypingWriteMs = 0L
        lastTypingCrewId = null
        val displayName = uiState.value.settings.myName.ifBlank { "Member" }
        viewModelScope.launch {
            repo.setTypingStatus(crewId, displayName, isTyping = false)
        }
    }

    private var lastReceiptCrewId: String? = null
    private var lastReceiptAtMs: Long = 0L

    fun markChatReadReceipt(messageTimestampMs: Long) {
        val repo = repository ?: return
        val crewId = uiState.value.activeCrew?.id ?: return
        if (messageTimestampMs <= 0L) return
        if (lastReceiptCrewId == crewId && messageTimestampMs <= lastReceiptAtMs) return
        lastReceiptCrewId = crewId
        lastReceiptAtMs = messageTimestampMs
        val displayName = uiState.value.settings.myName.ifBlank { "Member" }
        viewModelScope.launch {
            repo.setReadReceipt(crewId, displayName, messageTimestampMs)
        }
    }

    fun recordArcadeReflexScore(reactionMs: Long) {
        val safeMs = reactionMs.coerceIn(1L, 60_000L)
        val uid = currentUserId.ifBlank { return }
        val displayName = uiState.value.settings.myName.trim().ifBlank { "Member" }.take(50)
        val existing = uiState.value.arcadeScores.firstOrNull { it.userId == uid }
        val currentBest = existing?.bestReflexMs ?: 0L
        if (currentBest in 1L..safeMs) return
        val moves = existing?.bestMatchMoves ?: 0
        val seconds = existing?.bestMatchSeconds ?: 0
        if (guestStore != null) {
            val next = ArcadeScoreDoc(
                id = uid,
                userId = uid,
                displayName = displayName,
                bestReflexMs = safeMs,
                bestMatchMoves = moves,
                bestMatchSeconds = seconds
            )
            localArcadeScores.value = localArcadeScores.value.filterNot { it.userId == uid } + next
            return
        }
        val crewId = uiState.value.activeCrew?.id ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            repo.upsertArcadeScore(crewId, displayName, safeMs, moves, seconds)
        }
    }

    fun resetMyArcadeReflexScore() {
        val uid = currentUserId.ifBlank { return }
        val displayName = uiState.value.settings.myName.trim().ifBlank { "Member" }.take(50)
        val existing = uiState.value.arcadeScores.firstOrNull { it.userId == uid } ?: return
        val moves = existing.bestMatchMoves
        val seconds = existing.bestMatchSeconds
        if (guestStore != null) {
            val next = existing.copy(bestReflexMs = 0L)
            localArcadeScores.value = localArcadeScores.value.filterNot { it.userId == uid } + next
            return
        }
        val crewId = uiState.value.activeCrew?.id ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            repo.upsertArcadeScore(crewId, displayName, 0L, moves, seconds)
        }
    }

    fun recordArcadeMatchScore(moves: Int, seconds: Int) {
        val safeMoves = moves.coerceIn(1, 10_000)
        val safeSeconds = seconds.coerceIn(0, 86_400)
        val uid = currentUserId.ifBlank { return }
        val displayName = uiState.value.settings.myName.trim().ifBlank { "Member" }.take(50)
        val existing = uiState.value.arcadeScores.firstOrNull { it.userId == uid }
        val oldMoves = existing?.bestMatchMoves ?: 0
        val oldSeconds = existing?.bestMatchSeconds ?: 0
        val isBetter = oldMoves == 0 ||
            safeMoves < oldMoves ||
            (safeMoves == oldMoves && safeSeconds < oldSeconds)
        if (!isBetter) return
        val reflex = existing?.bestReflexMs ?: 0L
        if (guestStore != null) {
            val next = ArcadeScoreDoc(
                id = uid,
                userId = uid,
                displayName = displayName,
                bestReflexMs = reflex,
                bestMatchMoves = safeMoves,
                bestMatchSeconds = safeSeconds
            )
            localArcadeScores.value = localArcadeScores.value.filterNot { it.userId == uid } + next
            return
        }
        val crewId = uiState.value.activeCrew?.id ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            repo.upsertArcadeScore(crewId, displayName, reflex, safeMoves, safeSeconds)
        }
    }

    fun castArcadeMostLikelyVote(roundId: Int, targetName: String) {
        val uid = currentUserId.ifBlank { return }
        val cleanTarget = targetName.trim().ifBlank { return }.take(50)
        if (guestStore != null) {
            val vote = ArcadeVoteDoc(
                id = uid,
                userId = uid,
                roundId = roundId,
                targetName = cleanTarget
            )
            localArcadeVotes.value = localArcadeVotes.value.filterNot { it.userId == uid } + vote
            return
        }
        val crewId = uiState.value.activeCrew?.id ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            repo.castArcadeMostLikelyVote(crewId, roundId, cleanTarget)
        }
    }

    fun updateArcadeMostLikelyRound(
        roundId: Int,
        promptIndex: Int,
        deckSeed: Long,
        revealed: Boolean,
        promptId: String = "",
        promptText: String = ""
    ) {
        val uid = currentUserId.ifBlank { return }
        val safeRound = roundId.coerceIn(0, 1_000_000)
        val safePrompt = promptIndex.coerceIn(0, 1_000)
        val safeSeed = deckSeed.coerceAtLeast(0L)
        val cleanPromptId = promptId.trim().take(128)
        val cleanPromptText = promptText.trim().take(200)
        if (guestStore != null) {
            localArcadeRound.value = ArcadeRoundDoc(
                id = "mostLikely",
                roundId = safeRound,
                promptIndex = safePrompt,
                deckSeed = safeSeed,
                revealed = revealed,
                promptId = cleanPromptId,
                promptText = cleanPromptText,
                updatedBy = uid
            )
            return
        }
        val crewId = uiState.value.activeCrew?.id ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            repo.saveArcadeMostLikelyRound(
                crewId,
                safeRound,
                safePrompt,
                safeSeed,
                revealed,
                cleanPromptId,
                cleanPromptText
            )
        }
    }

    fun addMostLikelyQuestion(text: String) {
        val clean = text.trim().take(200)
        if (clean.isBlank()) return
        if (uiState.value.mostLikelyQuestions.size >= 50) {
            snackbarFlow.value = "Limit reached: up to 50 questions."
            return
        }
        val uid = currentUserId.ifBlank { return }
        if (guestStore != null) {
            localMostLikelyQuestions.value = localMostLikelyQuestions.value + MostLikelyQuestionDoc(
                id = java.util.UUID.randomUUID().toString(),
                text = clean,
                createdBy = uid,
                updatedBy = uid
            )
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.addMostLikelyQuestion(crewId, clean), "Question added")
        }
    }

    fun updateMostLikelyQuestion(id: String, text: String) {
        val clean = text.trim().take(200)
        if (id.isBlank() || clean.isBlank()) return
        val uid = currentUserId.ifBlank { return }
        if (guestStore != null) {
            localMostLikelyQuestions.value = localMostLikelyQuestions.value.map {
                if (it.id == id) it.copy(text = clean, updatedBy = uid) else it
            }
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.updateMostLikelyQuestion(crewId, id, clean), "Question updated")
        }
    }

    fun deleteMostLikelyQuestion(id: String) {
        if (id.isBlank()) return
        if (guestStore != null) {
            localMostLikelyQuestions.value = localMostLikelyQuestions.value.filterNot { it.id == id }
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.deleteMostLikelyQuestion(crewId, id), "Question deleted")
        }
    }

    fun addPickWheelChoice(tab: String, label: String, emoji: String) {
        val cleanTab = if (tab == "do") "do" else "eat"
        val cleanLabel = label.trim().take(60)
        val cleanEmoji = emoji.trim().take(12)
        if (cleanLabel.isBlank()) return
        val tabCount = uiState.value.pickWheelChoices.count { it.tab == cleanTab }
        if (tabCount >= 12) {
            snackbarFlow.value = "Limit reached: up to 12 choices per tab."
            return
        }
        val uid = currentUserId.ifBlank { return }
        if (guestStore != null) {
            localPickWheelChoices.value = localPickWheelChoices.value + PickWheelChoiceDoc(
                id = java.util.UUID.randomUUID().toString(),
                tab = cleanTab,
                label = cleanLabel,
                emoji = cleanEmoji,
                createdBy = uid,
                updatedBy = uid
            )
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.addPickWheelChoice(crewId, cleanTab, cleanLabel, cleanEmoji), "Choice added")
        }
    }

    fun updatePickWheelChoice(id: String, label: String, emoji: String) {
        val cleanLabel = label.trim().take(60)
        val cleanEmoji = emoji.trim().take(12)
        if (id.isBlank() || cleanLabel.isBlank()) return
        val uid = currentUserId.ifBlank { return }
        if (guestStore != null) {
            localPickWheelChoices.value = localPickWheelChoices.value.map {
                if (it.id == id) it.copy(label = cleanLabel, emoji = cleanEmoji, updatedBy = uid) else it
            }
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.updatePickWheelChoice(crewId, id, cleanLabel, cleanEmoji), "Choice updated")
        }
    }

    fun deletePickWheelChoice(id: String) {
        if (id.isBlank()) return
        if (guestStore != null) {
            localPickWheelChoices.value = localPickWheelChoices.value.filterNot { it.id == id }
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.deletePickWheelChoice(crewId, id), "Choice deleted")
        }
    }

    fun editChatMessage(id: String, newContent: String) {
        val clean = newContent.trim()
        if (clean.isBlank()) return
        guestStore?.let {
            it.editChatMessage(id, clean)
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.editChatMessage(crewId, id, clean))
        }
    }

    fun deleteChatMessage(id: String) {
        val snapshot = uiState.value.chatMessages.firstOrNull { it.id == id }
        if (snapshot != null) {
            _pendingUndoMessage.value = snapshot
        }
        guestStore?.let {
            it.deleteChatMessage(id)
            snackbarFlow.value = "Message deleted"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deleteChatMessage(crewId, id), "Message deleted") }
    }

    fun undoDeleteChatMessage() {
        val msg = _pendingUndoMessage.value ?: return
        _pendingUndoMessage.value = null
        guestStore?.let {
            it.restoreChatMessage(msg)
            snackbarFlow.value = "Restored"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        val kind = ChatKind.entries.firstOrNull { it.name == msg.kind } ?: ChatKind.TEXT
        viewModelScope.launch {
            reportResult(
                repo.postChatMessage(crewId, msg.senderName, msg.senderEmoji, msg.content, kind, msg.refLabel),
                "Restored"
            )
        }
    }

    fun clearPendingUndo() {
        _pendingUndoMessage.value = null
    }

    fun addExpense(title: String, paidBy: String, amount: Double, splitAmong: List<String>, linkedPlace: String) {
        if (title.isBlank() || amount <= 0.0) return
        val payer = paidBy.ifBlank { uiState.value.settings.myName }
        guestStore?.let {
            it.addExpense(
                title = title,
                paidBy = payer,
                paidByEmoji = emojiForMember(payer),
                amount = amount,
                splitAmong = splitAmong,
                linkedPlace = linkedPlace,
                currencySymbol = uiState.value.settings.currencySymbol
            )
            snackbarFlow.value = "Logged expense for ${title.trim()}"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.addExpense(
                    crewId = crewId,
                    title = title,
                    paidBy = payer,
                    paidByEmoji = emojiForMember(payer),
                    amount = amount,
                    splitAmong = splitAmong,
                    linkedPlace = linkedPlace,
                    currencySymbol = uiState.value.settings.currencySymbol
                ),
                "Logged expense for ${title.trim()}"
            )
        }
    }

    fun settleTransfer(fromName: String, toName: String, amount: Double) {
        val cleanFrom = fromName.trim()
        val cleanTo = toName.trim()
        if (cleanFrom.isBlank() || cleanTo.isBlank() || amount <= 0.0) return
        val title = "Settled up with $cleanTo"
        guestStore?.let {
            it.addExpense(
                title = title,
                paidBy = cleanFrom,
                paidByEmoji = emojiForMember(cleanFrom),
                amount = amount,
                splitAmong = listOf(cleanTo),
                linkedPlace = "SETTLEMENT",
                currencySymbol = uiState.value.settings.currencySymbol
            )
            snackbarFlow.value = "Marked $cleanFrom → $cleanTo settled!"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.addExpense(
                    crewId = crewId,
                    title = title,
                    paidBy = cleanFrom,
                    paidByEmoji = emojiForMember(cleanFrom),
                    amount = amount,
                    splitAmong = listOf(cleanTo),
                    linkedPlace = "SETTLEMENT",
                    currencySymbol = uiState.value.settings.currencySymbol
                ),
                "Marked $cleanFrom → $cleanTo settled!"
            )
        }
    }

    fun deleteExpense(id: String) {
        guestStore?.let { it.deleteExpense(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deleteExpense(crewId, id)) }
    }

    private fun emojiForMember(name: String): String {
        val state = uiState.value
        if (name == state.settings.myName) return state.settings.myEmoji
        return state.friends.firstOrNull { it.name == name }?.emoji ?: "😄"
    }

    private fun trackCacheKey(title: String, artist: String): String =
        "${title.trim().lowercase()}|${artist.trim().lowercase()}"

    private data class MusicProfileSlice(
        val spotifyAccount: String = "",
        val youtubeAccount: String = "",
        val favoriteGenres: String = "Pop, R&B, Chill",
        val favoriteArtists: String = "",
        val signatureAnthem: String = ""
    )

    fun openMemberProfile(target: MemberProfileTarget) {
        _memberProfileTarget.value = target
    }

    fun closeMemberProfile() {
        _memberProfileTarget.value = null
    }

    fun requestFocusMemberOnMap(userId: String) {
        _focusedMapMemberUid.value = userId
    }

    fun consumeFocusedMapMember() {
        _focusedMapMemberUid.value = null
    }

    fun requestDraftChatMention(displayName: String) {
        _draftChatMention.value = displayName
    }

    fun consumeDraftChatMention() {
        _draftChatMention.value = null
    }

    suspend fun checkUsernameAvailability(rawUsername: String, myCurrentUsername: String = ""): Result<Boolean> {
        val clean = normalizeUsernameInput(rawUsername)
        if (!isValidUsername(clean)) return Result.success(false)
        if (guestStore != null) {
            val takenByOther = guestStore.publicProfiles.value.any {
                it.username.equals(clean, ignoreCase = true) && !clean.equals(myCurrentUsername, ignoreCase = true)
            }
            return Result.success(!takenByOther)
        }
        val repo = repository ?: return Result.success(true)
        return repo.checkUsernameAvailable(clean, myCurrentUsername)
    }

    fun completeProfileSetup(
        username: String,
        displayName: String,
        gender: UserGender?,
        avatarChoice: AvatarChoice,
        initialCrewName: String = "",
        joinInviteCode: String = "",
        onComplete: () -> Unit = {}
    ) {
        if (_profileSaveInProgress.value) return
        val cleanHandle = normalizeUsernameInput(username)
        val cleanName = displayName.trim().take(MAX_DISPLAY_NAME_LENGTH)
        val cleanJoinCode = CrewShareHelper.extractInviteCode(joinInviteCode)
        val cleanCrewName = initialCrewName.trim()
        val state = uiState.value
        val visiblePeers = state.crews.flatMap { it.memberUids }.filter { it != currentUserId }.distinct()
        val crewIds = state.crews.map { it.id }.distinct()
        _profileSaveInProgress.value = true
        viewModelScope.launch {
            if (guestStore != null) {
                guestStore.updateFullProfile(
                    username = cleanHandle,
                    displayName = cleanName,
                    bio = state.settings.bio,
                    gender = gender?.storageKey,
                    showGender = false,
                    avatarChoice = avatarChoice.key,
                    photoUrl = initialGooglePhotoUrl
                )
                prefsRepo?.syncProfileExtras(cleanHandle, cleanName, state.settings.bio, gender?.storageKey, false, avatarChoice.key, initialGooglePhotoUrl)
                _profileSetupCompletedOnce.value = true
                _profileSaveInProgress.value = false
                onComplete()
                return@launch
            }
            val repo = repository ?: run {
                _profileSaveInProgress.value = false
                return@launch
            }
            val res = repo.completeProfileSetup(
                rawUsername = cleanHandle,
                displayName = cleanName,
                gender = gender,
                avatarChoice = avatarChoice,
                googlePhotoUrl = initialGooglePhotoUrl,
                email = userEmail,
                visibleToUids = visiblePeers,
                crewIds = crewIds,
                theme = if (appSettingsFlow.value.isSunny) "sunny" else "midnight",
                themeTransition = appSettingsFlow.value.transitionMode
            )
            res.onSuccess {
                prefsRepo?.syncProfileExtras(cleanHandle, cleanName, "", gender?.storageKey, false, avatarChoice.key, initialGooglePhotoUrl)
                var welcomeBanner = "Welcome, @$cleanHandle!"
                when {
                    cleanJoinCode.isNotBlank() -> {
                        repo.joinCrewByInviteCode(cleanJoinCode)
                            .onSuccess { joined ->
                                selectedCrewIdFlow.value = joined.crewId
                                welcomeBanner = "Welcome, @$cleanHandle! Joined \"${joined.crewName}\"."
                            }
                            .onFailure { joinErr ->
                                errorFlow.value = joinErr.localizedMessage ?: "Profile saved, but couldn't join crew."
                            }
                    }
                    cleanCrewName.isNotBlank() -> {
                        repo.createCrew(cleanCrewName, defaultCurrency)
                            .onSuccess { created ->
                                selectedCrewIdFlow.value = created.id
                                welcomeBanner = "Welcome, @$cleanHandle! Crew \"${created.name}\" ready (${created.inviteCode})."
                            }
                            .onFailure { createErr ->
                                errorFlow.value = createErr.localizedMessage ?: "Profile saved, but couldn't create crew."
                            }
                    }
                }
                _profileSetupCompletedOnce.value = true
                _profileSaveInProgress.value = false
                syncPublicProfileSnapshot(isOnline = isAppForeground)
                snackbarFlow.value = welcomeBanner
                onComplete()
            }.onFailure { err ->
                _profileSaveInProgress.value = false
                errorFlow.value = err.message ?: "Couldn't finish profile setup."
            }
        }
    }

    fun saveProfileChanges(
        username: String,
        displayName: String,
        bio: String,
        gender: UserGender?,
        showGender: Boolean,
        avatarChoice: AvatarChoice,
        onSaved: () -> Unit = {}
    ) {
        if (_profileSaveInProgress.value) return
        val state = uiState.value
        val oldUsername = state.profile?.username?.ifBlank { state.settings.myUsername } ?: state.settings.myUsername
        val visiblePeers = state.crews.flatMap { it.memberUids }.filter { it != currentUserId }.distinct()
        val crewIds = state.crews.map { it.id }.distinct()
        val resolvedPhoto = initialGooglePhotoUrl ?: state.profile?.photoUrl
        _profileSaveInProgress.value = true
        viewModelScope.launch {
            if (guestStore != null) {
                guestStore.updateFullProfile(
                    username = normalizeUsernameInput(username),
                    displayName = displayName.trim().take(MAX_DISPLAY_NAME_LENGTH),
                    bio = bio.trim().take(MAX_BIO_LENGTH),
                    gender = gender?.storageKey,
                    showGender = showGender,
                    avatarChoice = avatarChoice.key,
                    photoUrl = if (avatarChoice == AvatarChoice.GOOGLE) resolvedPhoto else null
                )
                prefsRepo?.syncProfileExtras(
                    normalizeUsernameInput(username),
                    displayName.trim(),
                    bio.trim(),
                    gender?.storageKey,
                    showGender,
                    avatarChoice.key,
                    resolvedPhoto
                )
                _profileSaveInProgress.value = false
                snackbarFlow.value = "Profile saved"
                onSaved()
                return@launch
            }
            val repo = repository ?: run {
                _profileSaveInProgress.value = false
                return@launch
            }
            val res = repo.saveProfileChanges(
                oldUsername = oldUsername,
                newUsernameRaw = username,
                displayName = displayName,
                bio = bio,
                gender = gender,
                showGender = showGender,
                avatarChoice = avatarChoice,
                googlePhotoUrl = resolvedPhoto,
                visibleToUids = visiblePeers,
                crewIds = crewIds,
                streakCount = state.settings.streakCount.toLong()
            )
            _profileSaveInProgress.value = false
            res.onSuccess {
                prefsRepo?.syncProfileExtras(
                    normalizeUsernameInput(username),
                    displayName.trim(),
                    bio.trim(),
                    gender?.storageKey,
                    showGender,
                    avatarChoice.key,
                    resolvedPhoto
                )
                snackbarFlow.value = "Profile saved"
                onSaved()
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Couldn't save profile changes."
            }
        }
    }

    private fun restartPresenceHeartbeat() {
        presenceHeartbeatJob?.cancel()
        presenceHeartbeatJob = null
        val repo = repository ?: return
        if (!isAppForeground || !isAppOnline) return
        presenceHeartbeatJob = viewModelScope.launch {
            while (isActive && isAppForeground && isAppOnline) {
                delay(60_000L)
                val state = uiState.value
                val profile = state.profile ?: continue
                if (profile.username.isBlank()) continue
                val effectiveOnline = state.settings.presenceStatus != PresenceStatus.OFFLINE
                repo.updatePublicProfilePresenceHeartbeat(
                    isOnline = effectiveOnline,
                    statusText = if (effectiveOnline) "online now" else "offline"
                )
            }
        }
    }

    fun syncPublicProfileSnapshot(isOnline: Boolean = true) {
        val repo = repository ?: return
        val state = uiState.value
        val profile = state.profile ?: return
        if (profile.username.isBlank()) return
        val effectiveOnline = isOnline && isAppOnline && state.settings.presenceStatus != PresenceStatus.OFFLINE
        val visiblePeers = state.crews.flatMap { it.memberUids }.filter { it != currentUserId }.distinct()
        val crewIds = state.crews.map { it.id }.distinct()
        val livePin = state.activeLiveOut
        val spotify = _spotifyAuthState.value
        val activeTrack = spotify.currentlyPlaying?.takeIf { spotify.autoStreamSync && !spotify.isLastPlayedDimmed }
        viewModelScope.launch {
            repo.syncPublicProfilePresence(
                profile = profile,
                visibleToUids = visiblePeers,
                crewIds = crewIds,
                isOnline = effectiveOnline,
                statusText = if (effectiveOnline) "online now" else "offline",
                streakCount = state.settings.streakCount.toLong(),
                listeningTrack = activeTrack?.title,
                listeningArtist = activeTrack?.artist,
                listeningArtworkUrl = activeTrack?.artworkUrl,
                listeningActive = activeTrack != null,
                sharingLocation = livePin != null,
                locationExpiresAtMs = livePin?.expiresAtMs
            )
        }
    }

    fun toggleBlockMember(targetUid: String, displayName: String) {
        if (targetUid.isBlank() || targetUid == currentUserId) return
        val currentlyBlocked = targetUid in uiState.value.myBlockedUids
        val nextBlock = !currentlyBlocked
        guestStore?.let {
            it.setBlocked(targetUid, nextBlock)
            snackbarFlow.value = if (nextBlock) "Blocked $displayName" else "Unblocked $displayName"
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.setUserBlocked(targetUid, nextBlock),
                if (nextBlock) "Blocked $displayName" else "Unblocked $displayName"
            )
        }
    }

    fun toggleMuteMember(targetUid: String, displayName: String) {
        if (targetUid.isBlank() || targetUid == currentUserId) return
        val currentlyMuted = targetUid in uiState.value.myMutedUids
        val nextMute = !currentlyMuted
        guestStore?.let {
            it.setMuted(targetUid, nextMute)
            snackbarFlow.value = if (nextMute) "Muted notifications from $displayName" else "Unmuted $displayName"
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.setUserMuted(targetUid, nextMute),
                if (nextMute) "Muted notifications from $displayName" else "Unmuted $displayName"
            )
        }
    }

    fun reportMember(targetUid: String, displayName: String, reason: String) {
        if (targetUid.isBlank() || reason.isBlank()) return
        if (guestStore != null) {
            snackbarFlow.value = "Report submitted for $displayName"
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.submitReport(targetUid, reason, uiState.value.activeCrew?.id),
                "Report submitted. Thank you."
            )
        }
    }

    fun deleteAccount(
        context: Context,
        onReauthRequired: () -> Unit = {},
        onDeleted: () -> Unit = {}
    ) {
        val state = uiState.value
        val username = state.profile?.username?.ifBlank { state.settings.myUsername } ?: state.settings.myUsername
        val crewIds = state.crews.map { it.id }.distinct()
        viewModelScope.launch {
            if (guestStore != null) {
                prefsRepo?.clearAllUserData()
                spotifyTokenVault?.clearSession()
                snackbarFlow.value = "Preview data cleared"
                onDeleted()
                return@launch
            }
            val authUser = com.google.firebase.Firebase.auth.currentUser
            if (authUser == null) {
                errorFlow.value = "You are not signed in."
                return@launch
            }
            val repo = repository
            // Delete Firestore profile/username/notes/location first while auth token is valid
            if (repo != null) {
                repo.deleteUserAccountData(username, crewIds)
            }
            val deleteRes = runCatching { authUser.delete().await() }
            if (deleteRes.isSuccess) {
                runCatching { prefsRepo?.clearAllUserData() }
                runCatching { spotifyTokenVault?.clearSession() }
                runCatching {
                    androidx.credentials.CredentialManager.create(context)
                        .clearCredentialState(androidx.credentials.ClearCredentialStateRequest())
                }
                onDeleted()
            } else {
                val err = deleteRes.exceptionOrNull()
                if (err is com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException) {
                    val credManager = androidx.credentials.CredentialManager.create(context)
                    val reauth = com.example.data.firebase.reauthenticateWithGoogle(context, credManager)
                    if (reauth.isSuccess) {
                        val retry = runCatching { authUser.delete().await() }
                        if (retry.isSuccess) {
                            runCatching { prefsRepo?.clearAllUserData() }
                            runCatching { spotifyTokenVault?.clearSession() }
                            onDeleted()
                        } else {
                            errorFlow.value = retry.exceptionOrNull()?.localizedMessage ?: "Couldn't delete account."
                        }
                    } else {
                        onReauthRequired()
                        errorFlow.value = reauth.exceptionOrNull()?.message ?: "Please sign in again to delete your account."
                    }
                } else {
                    errorFlow.value = err?.localizedMessage ?: "Couldn't delete account."
                }
            }
        }
    }

    private data class DirectorySlice(
        val publicProfiles: List<PublicProfileDoc> = emptyList(),
        val blockedByUids: Set<String> = emptySet(),
        val setupDone: Boolean = false,
        val isDeviceOnline: Boolean = true
    )

    private data class AppSettingsSlice(
        val myUsername: String = "",
        val myGender: String = "",
        val myShowGender: Boolean = false,
        val profilePhotoUri: String = "",
        val defaultAvatarChoice: String = "",
        val bio: String = "",
        val statusLine: String = "Down to hang!",
        val presenceStatus: PresenceStatus = PresenceStatus.ONLINE,
        val noteBubble: String = "",
        val themeMode: AppThemeMode = AppThemeMode.DARK,
        val backgroundStyle: AppBackgroundStyle = AppBackgroundStyle.SPOTIFY_DARK,
        val uiScale: Float = 1.0f,
        val fontScale: Float = 1.0f,
        val chatBgPreset: Int = 0,
        val preferredHitsRegion: String = "us",
        val compactCards: Boolean = false,
        val navOrderCsv: String = "crew_chat,crew_map,crew_hangout,crew_vault,crew_roster",
        val startRoute: String = "crew_chat",
        val showNavLabels: Boolean = true,
        val hiddenNavRoutesCsv: String = "",
        val accentColorIndex: Int = 0,
        val isSunny: Boolean = true,
        val transitionMode: String = "ripple",
        val welcomeBannerShown: Boolean = false,
        val themePicked: Boolean = false,
        val streakCount: Int = 0,
        val lastCheckInDay: String = "",
        val bingoCheckedCsv: String = "",
        val lastReadChatMsByCrewCsv: String = "",
        val lastSeenMapMsByCrewCsv: String = "",
        val lastSeenBillsMsByCrewCsv: String = "",
        val mutedCrewIdsCsv: String = "",
        val chatThemeByCrewCsv: String = ""
    )

    private data class LocalPrefsSlice(
        val petKind: CrewPetKind,
        val showGuide: Boolean,
        val musicProfile: MusicProfileSlice,
        val appExtra: AppSettingsSlice
    )

    private data class MetaSlice(
        val profile: UserProfileDoc?,
        val crews: List<CrewDoc>,
        val activeCrew: CrewDoc?,
        val bootstrapping: Boolean,
        val petKind: CrewPetKind,
        val showGuide: Boolean,
        val musicProfile: MusicProfileSlice,
        val appExtra: AppSettingsSlice
    )

    private data class SocialSlice(
        val friends: List<FriendEntity>,
        val pings: List<LocationPingEntity>,
        val spots: List<SpotEntity>
    )

    private data class VaultSlice(
        val memories: List<MemoryEntity>,
        val quotes: List<QuoteEntity>,
        val jokes: List<InsideJokeEntity>,
        val capsules: List<TimeCapsuleEntity>
    )

    private data class HangoutSlice(
        val tracks: List<JamTrackEntity>,
        val movies: List<MovieNightEntity>,
        val polls: List<PollEntity>,
        val countdowns: List<CountdownEntity>
    )

    private data class CommSlice(
        val messages: List<CrewMessageEntity>,
        val expenses: List<ExpenseEntity>,
        val typingStatuses: List<TypingStatusDoc>,
        val readReceipts: List<ReadReceiptDoc>,
        val snackbar: String?,
        val error: String?
    )

    private data class ArcadeSlice(
        val scores: List<ArcadeScoreDoc>,
        val round: ArcadeRoundDoc?,
        val votes: List<ArcadeVoteDoc>,
        val questions: List<MostLikelyQuestionDoc>,
        val choices: List<PickWheelChoiceDoc>
    )
}
