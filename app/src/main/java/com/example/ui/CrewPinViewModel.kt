package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.local.*
import com.example.data.music.MusicSearchRepository
import com.example.data.music.MusicSearchResult
import com.example.data.music.PreviewPlayerState
import com.example.data.music.SoundtripAudioPlayer
import com.example.data.prefs.CrewPetKind
import com.example.data.prefs.CrewPreferencesRepository
import com.example.data.prefs.CrewSettings
import com.example.data.repository.CrewAward
import com.example.data.repository.CrewPinRepository
import com.example.data.repository.GuestCrewPinStore
import com.example.data.repository.SettlementTransfer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Currency
import java.util.Locale

data class CrewPinUiState(
    val isLoading: Boolean = true,
    val isGuestMode: Boolean = false,
    val currentUserId: String = "",
    val profile: UserProfileDoc? = null,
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
    val expenses: List<ExpenseEntity> = emptyList(),
    val snackbarMessage: String? = null,
    val errorMessage: String? = null
) {
    val activeLiveOut: LocationPingEntity?
        get() = pings.firstOrNull {
            it.active && it.pingKind == PingKind.LIVE_OUT &&
                it.userId == currentUserId &&
                (it.expiresAtMs == null || it.expiresAtMs > System.currentTimeMillis())
        }

    val activeComeThroughs: List<LocationPingEntity>
        get() = pings.filter {
            it.active && (it.pingKind == PingKind.COME_THROUGH || it.pingKind == PingKind.LIVE_OUT) &&
                (it.expiresAtMs == null || it.expiresAtMs > System.currentTimeMillis())
        }

    val recentHomeSafe: List<LocationPingEntity>
        get() = pings.filter { it.pingKind == PingKind.HOME_SAFE }.take(5)

    val nowPlaying: JamTrackEntity?
        get() = jamTracks.firstOrNull { it.playing }

    val memberNames: List<String>
        get() {
            val fromFriends = friends.map { it.name }.filter { it.isNotBlank() }
            return if (settings.myName in fromFriends) fromFriends else listOf(settings.myName) + fromFriends
        }

    val settlements: List<SettlementTransfer>
        get() = CrewPinRepository.calculateSettlements(expenses)

    val awards: List<CrewAward>
        get() = CrewPinRepository.calculateAwards(quotes, memories, jamTracks, pings, expenses)

    val unlockedCapsuleCount: Int
        get() = capsules.count { !it.opened && System.currentTimeMillis() >= it.unlockAtMs }

    val isCrewOwner: Boolean
        get() = activeCrew?.ownerId == currentUserId
}

data class MusicSearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<MusicSearchResult> = emptyList(),
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class CrewPinViewModel(
    private val repository: CrewPinRepository?,
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String?,
    private val guestStore: GuestCrewPinStore? = null,
    private val prefsRepo: CrewPreferencesRepository? = null,
    private val musicRepository: MusicSearchRepository = MusicSearchRepository(),
    private val audioPlayer: SoundtripAudioPlayer = SoundtripAudioPlayer()
) : ViewModel() {

    private val isGuestMode: Boolean = guestStore != null
    private val snackbarFlow = MutableStateFlow<String?>(null)
    private val errorFlow = MutableStateFlow<String?>(null)
    private val selectedCrewIdFlow = MutableStateFlow<String?>(null)
    private val isBootstrappingFlow = MutableStateFlow(!isGuestMode)
    private val selectedPetFlow = MutableStateFlow(CrewPetKind.CAT)
    private val showGuideFlow = MutableStateFlow(true)

    private val _musicSearchState = MutableStateFlow(MusicSearchUiState())
    val musicSearchState: StateFlow<MusicSearchUiState> = _musicSearchState.asStateFlow()

    val audioPlayerState: StateFlow<PreviewPlayerState> = audioPlayer.state

    private val _trackMediaCache = MutableStateFlow<Map<String, MusicSearchResult>>(emptyMap())
    val trackMediaCache: StateFlow<Map<String, MusicSearchResult>> = _trackMediaCache.asStateFlow()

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
        guestStore?.profile
            ?: requireNotNull(repository).observeUserProfile(currentUserId)
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    errorFlow.value = root.message ?: "Failed to load profile"
                    emit(null)
                }

    private val crewsFlow: Flow<List<CrewDoc>> =
        guestStore?.crews
            ?: requireNotNull(repository).observeMyCrews(currentUserId)
                .catchFirestore("Failed to load crews")

    private val activeCrewFlow: Flow<CrewDoc?> = combine(
        profileFlow,
        crewsFlow,
        selectedCrewIdFlow
    ) { profile, crews, selectedId ->
        crews.firstOrNull { it.id == selectedId }
            ?: crews.firstOrNull { it.id == profile?.activeCrewId }
            ?: crews.firstOrNull()
    }

    private fun <T> crewListFlow(loader: (String) -> Flow<List<T>>, label: String): Flow<List<T>> =
        activeCrewFlow.flatMapLatest { crew ->
            if (crew == null) flowOf(emptyList())
            else loader(crew.id).catchFirestore(label)
        }

    private val friendsFlow = guestStore?.friends ?: crewListFlow({ requireNotNull(repository).observeFriends(it, currentUserId) }, "Failed to load crew")
    private val pingsFlow = guestStore?.pings ?: crewListFlow({ requireNotNull(repository).observePings(it, currentUserId) }, "Failed to load map pins")
    private val spotsFlow = guestStore?.spots ?: crewListFlow({ requireNotNull(repository).observeSpots(it, currentUserId) }, "Failed to load spots")
    private val memoriesFlow = guestStore?.memories ?: crewListFlow({ requireNotNull(repository).observeMemories(it, currentUserId) }, "Failed to load memories")
    private val quotesFlow = guestStore?.quotes ?: crewListFlow({ requireNotNull(repository).observeQuotes(it, currentUserId) }, "Failed to load quotes")
    private val jokesFlow = guestStore?.jokes ?: crewListFlow({ requireNotNull(repository).observeJokes(it, currentUserId) }, "Failed to load jokes")
    private val capsulesFlow = guestStore?.capsules ?: crewListFlow({ requireNotNull(repository).observeCapsules(it, currentUserId) }, "Failed to load capsules")
    private val jamTracksFlow = guestStore?.jamTracks ?: crewListFlow({ requireNotNull(repository).observeJamTracks(it, currentUserId) }, "Failed to load jam queue")
    private val moviesFlow = guestStore?.movies ?: crewListFlow({ requireNotNull(repository).observeMovies(it, currentUserId) }, "Failed to load movies")
    private val pollsFlow = guestStore?.polls ?: crewListFlow({ requireNotNull(repository).observePolls(it, currentUserId) }, "Failed to load polls")
    private val countdownsFlow = guestStore?.countdowns ?: crewListFlow({ requireNotNull(repository).observeCountdowns(it, currentUserId) }, "Failed to load countdowns")
    private val messagesFlow = guestStore?.messages ?: crewListFlow({ requireNotNull(repository).observeMessages(it, currentUserId) }, "Failed to load chat")
    private val expensesFlow = guestStore?.expenses ?: crewListFlow({ requireNotNull(repository).observeExpenses(it, currentUserId) }, "Failed to load expenses")

    private val metaFlow = combine(
        profileFlow,
        crewsFlow,
        activeCrewFlow,
        isBootstrappingFlow,
        combine(selectedPetFlow, showGuideFlow) { pet, guide -> pet to guide }
    ) { profile, crews, activeCrew, bootstrapping, (pet, guide) ->
        MetaSlice(profile, crews, activeCrew, bootstrapping, pet, guide)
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

    private val commFlow = combine(messagesFlow, expensesFlow, snackbarFlow, errorFlow) { msg, exp, snack, err ->
        CommSlice(msg, exp, snack, err)
    }

    val uiState: StateFlow<CrewPinUiState> = combine(
        metaFlow,
        socialFlow,
        vaultFlow,
        hangoutFlow,
        commFlow
    ) { meta, social, vault, hangout, comm ->
        val crew = meta.activeCrew
        val profile = meta.profile
        val derivedSettings = CrewSettings(
            crewName = crew?.name ?: "My Crew",
            myName = profile?.displayName ?: initialDisplayName.ifBlank { "You" },
            myEmoji = profile?.emoji ?: "😎",
            currencySymbol = crew?.currencySymbol ?: defaultCurrency,
            inviteCode = crew?.inviteCode ?: "",
            petKind = meta.petKind,
            showBeginnerGuide = meta.showGuide
        )
        CrewPinUiState(
            isLoading = meta.bootstrapping,
            isGuestMode = isGuestMode,
            currentUserId = currentUserId,
            profile = profile,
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
            expenses = comm.expenses,
            snackbarMessage = comm.snackbar,
            errorMessage = comm.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = CrewPinUiState(isLoading = !isGuestMode, isGuestMode = isGuestMode, currentUserId = currentUserId)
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
        if (prefsRepo != null) {
            viewModelScope.launch {
                prefsRepo.settings.collect { prefs ->
                    selectedPetFlow.value = prefs.petKind
                    showGuideFlow.value = prefs.showBeginnerGuide
                }
            }
        }
        if (repository != null) {
            viewModelScope.launch {
                val res = repository.ensureUserProfile(
                    displayName = initialDisplayName,
                    email = initialEmail,
                    defaultCurrency = defaultCurrency
                )
                res.onFailure { errorFlow.value = it.localizedMessage ?: "Couldn't load profile" }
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
        val key = trackCacheKey(track.title, track.artist)
        if (_trackMediaCache.value.containsKey(key)) return
        viewModelScope.launch {
            val resolved = musicRepository.resolveBestMatch(track.title, track.artist)
            if (resolved != null) {
                _trackMediaCache.update { it + (key to resolved) }
            }
        }
    }

    fun toggleJamPreview(track: JamTrackEntity) {
        val current = audioPlayerState.value
        if (current.activeTrackId == track.id && (current.isPlaying || current.isBuffering)) {
            audioPlayer.stop()
            return
        }
        val key = trackCacheKey(track.title, track.artist)
        val cached = _trackMediaCache.value[key]
        if (cached?.previewUrl != null) {
            audioPlayer.playPreview(track.id, cached.previewUrl)
            return
        }
        viewModelScope.launch {
            val resolved = musicRepository.resolveBestMatch(track.title, track.artist)
            if (resolved != null) {
                _trackMediaCache.update { it + (key to resolved) }
            }
            val url = resolved?.previewUrl
            if (url != null) {
                audioPlayer.playPreview(track.id, url)
            } else {
                snackbarFlow.value = "No 30s audio preview found — tap Spotify or YouTube to listen!"
            }
        }
    }

    fun toggleSearchResultPreview(result: MusicSearchResult) {
        val url = result.previewUrl
        if (url.isNullOrBlank()) {
            snackbarFlow.value = "No 30s audio preview for this song — tap Spotify or YouTube!"
            return
        }
        audioPlayer.playPreview("search_${result.id}", url)
    }

    fun stopAudioPreview() {
        audioPlayer.stop()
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
            res.onSuccess { crewName ->
                snackbarFlow.value = "Joined \"$crewName\"!"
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
            if (crewId != null && uiState.value.isCrewOwner) {
                reportResult(repo.updateCrewSettings(crewId, crewName, currency), "Crew profile saved")
            } else {
                snackbarFlow.value = "Profile saved"
            }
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
        guestStore?.let {
            it.startLiveOut(s.myName, s.myEmoji, statusText, durationMinutes, x.toDouble(), y.toDouble())
            snackbarFlow.value = "I'm Out mode is live (local preview)"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.startLiveOut(crewId, s.myName, s.myEmoji, statusText, durationMinutes, lat, lng, x, y),
                "I'm Out mode is live for your crew"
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
            it.addMemory(title, story, photoUri, locationLabel, tag, s.myName, s.myEmoji, x.toDouble(), y.toDouble())
            snackbarFlow.value = "Memory pinned to vault & map"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(
                repo.addMemory(crewId, title, story, photoUri, locationLabel, tag, s.myName, s.myEmoji, lat, lng, x, y),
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

    fun addCapsule(title: String, message: String, photoUri: String?, unlockAtMs: Long) {
        if (title.isBlank() || message.isBlank()) return
        val s = uiState.value.settings
        guestStore?.let {
            it.addCapsule(title, message, photoUri, s.myName, unlockAtMs)
            snackbarFlow.value = "Time capsule sealed!"
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.addCapsule(crewId, title, message, photoUri, s.myName, unlockAtMs), "Time capsule sealed!")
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
    fun sendChat(content: String, senderName: String) {
        if (content.isBlank()) return
        val sender = senderName.ifBlank { uiState.value.settings.myName }
        guestStore?.let {
            it.postChat(sender, emojiForMember(sender), content)
            return
        }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            reportResult(repo.postChatMessage(crewId, sender, emojiForMember(sender), content, ChatKind.TEXT))
        }
    }

    fun toggleReaction(message: CrewMessageEntity, emoji: String) {
        guestStore?.let { it.toggleReaction(message.id, emoji); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.toggleReaction(crewId, message, emoji)) }
    }

    fun deleteChatMessage(id: String) {
        guestStore?.let { it.deleteChatMessage(id); return }
        val crewId = activeCrewIdOrWarn() ?: return
        val repo = repository ?: return
        viewModelScope.launch { reportResult(repo.deleteChatMessage(crewId, id)) }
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

    private data class MetaSlice(
        val profile: UserProfileDoc?,
        val crews: List<CrewDoc>,
        val activeCrew: CrewDoc?,
        val bootstrapping: Boolean,
        val petKind: CrewPetKind,
        val showGuide: Boolean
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
        val snackbar: String?,
        val error: String?
    )
}
