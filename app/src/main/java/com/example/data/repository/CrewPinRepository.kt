package com.example.data.repository

import kotlinx.coroutines.flow.combine
import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.local.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

data class SettlementTransfer(
    val fromName: String,
    val toName: String,
    val amount: Double
)

data class CrewAward(
    val title: String,
    val emoji: String,
    val winnerName: String,
    val statLabel: String
)

class CrewPinRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun crewCol(crewId: String, name: String) =
        db.collection("crews").document(crewId).collection(name)

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        return "CREW-$suffix"
    }

    private fun <T> safeSnapshotFlow(
        path: String,
        query: Query,
        clazz: Class<T>,
        expectedUid: String
    ): Flow<List<T>> = query.snapshots()
        .map { snapshot ->
            snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw error
        }

    // ---- User Profile ----
    fun observeUserProfile(uid: String): Flow<UserProfileDoc?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String?,
        defaultCurrency: String
    ): Result<UserProfileDoc> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                val profile = snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfileDoc(id = uid, userId = uid, displayName = displayName.take(50).ifBlank { "You" })
                Result.success(profile)
            } else {
                val cleanName = displayName.trim().ifBlank { "You" }.take(50)
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "emoji" to "😎",
                    "email" to email?.trim()?.takeIf { it.isNotBlank() }?.take(160),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
                Result.success(
                    UserProfileDoc(
                        id = uid,
                        userId = uid,
                        displayName = cleanName,
                        emoji = "😎",
                        email = email
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        emoji: String,
        activeCrewId: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>(
                "displayName" to displayName.trim().ifBlank { "You" }.take(50),
                "emoji" to emoji.trim().ifBlank { "😎" }.take(12),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!activeCrewId.isNullOrBlank()) {
                updates["activeCrewId"] = activeCrewId.take(128)
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setActiveCrewId(crewId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "activeCrewId" to crewId.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ---- Crews ----
    fun observeMyCrews(uid: String): Flow<List<CrewDoc>> = safeSnapshotFlow(
        path = "crews",
        query = db.collection("crews").whereArrayContains("memberUids", uid),
        clazz = CrewDoc::class.java,
        expectedUid = uid
    )

    suspend fun createCrew(
        name: String,
        currencySymbol: String
    ): Result<CrewDoc> {
        var docPath = "crews"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().ifBlank { "My Crew" }.take(60)
            val cleanCurrency = currencySymbol.trim().ifBlank { "$" }.take(4)
            val crewRef = db.collection("crews").document()
            docPath = crewRef.path
            val inviteCode = generateInviteCode()
            val inviteRef = db.collection("crewInvites").document(inviteCode)

            val batch = db.batch()
            batch.set(
                crewRef,
                mapOf(
                    "ownerId" to uid,
                    "name" to cleanName,
                    "inviteCode" to inviteCode,
                    "currencySymbol" to cleanCurrency,
                    "memberUids" to listOf(uid),
                    "adminUids" to listOf(uid),
                    "bannedUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                inviteRef,
                mapOf(
                    "crewId" to crewRef.id,
                    "crewName" to cleanName,
                    "ownerId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            setActiveCrewId(crewRef.id)
            Result.success(
                CrewDoc(
                    id = crewRef.id,
                    ownerId = uid,
                    name = cleanName,
                    inviteCode = inviteCode,
                    currencySymbol = cleanCurrency,
                    memberUids = listOf(uid),
                    adminUids = listOf(uid)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    data class JoinedCrewResult(
        val crewId: String,
        val crewName: String,
        val alreadyMember: Boolean = false
    )

    suspend fun joinCrewByInviteCode(rawCode: String): Result<JoinedCrewResult> {
        val code = com.example.ui.CrewShareHelper.extractInviteCode(rawCode)
        if (!code.matches(Regex("^[A-Z0-9\\-]{4,16}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid invite code or link (like CREW-AB12CD)."))
        }
        var docPath = "crewInvites/$code"
        return try {
            val uid = requireUserId()
            val inviteSnap = db.collection("crewInvites").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("Invite code not found. Double-check with your friend."))
            }
            val crewId = inviteSnap.getString("crewId")
                ?: return Result.failure(IllegalStateException("Invite is missing crew info."))
            val crewName = inviteSnap.getString("crewName") ?: "Crew"
            docPath = "crews/$crewId"

            val crewRef = db.collection("crews").document(crewId)
            val existingCrewSnap = runCatching { crewRef.get().await() }.getOrNull()
            if (existingCrewSnap != null && existingCrewSnap.exists()) {
                val existingMembers = (existingCrewSnap.get("memberUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                if (uid in existingMembers) {
                    setActiveCrewId(crewId)
                    val resolvedName = existingCrewSnap.getString("name")?.takeIf { it.isNotBlank() } ?: crewName
                    return Result.success(JoinedCrewResult(crewId = crewId, crewName = resolvedName, alreadyMember = true))
                }
            }

            val claimRef = crewRef.collection("joinClaims").document(uid)
            // Rules forbid updating an existing joinClaim; delete any stale claim from a previous membership before creating.
            val existingClaimSnap = runCatching { claimRef.get().await() }.getOrNull()
            if (existingClaimSnap != null && existingClaimSnap.exists()) {
                runCatching { claimRef.delete().await() }
            }

            val batch = db.batch()
            batch.set(
                claimRef,
                mapOf(
                    "userId" to uid,
                    "code" to code,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                crewRef,
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            setActiveCrewId(crewId)
            Result.success(JoinedCrewResult(crewId = crewId, crewName = crewName, alreadyMember = false))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCrewSettings(crewId: String, name: String, currencySymbol: String): Result<Unit> {
        val docPath = "crews/$crewId"
        return try {
            requireUserId()
            db.collection("crews").document(crewId).update(
                mapOf(
                    "name" to name.trim().ifBlank { "My Crew" }.take(60),
                    "currencySymbol" to currencySymbol.trim().ifBlank { "$" }.take(4),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun leaveCrew(crewId: String): Result<Unit> {
        val docPath = "crews/$crewId"
        return try {
            val uid = requireUserId()
            db.collection("crews").document(crewId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(uid),
                    "adminUids" to FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCrew(crewId: String, inviteCode: String): Result<Unit> {
        val docPath = "crews/$crewId"
        return try {
            requireUserId()
            if (inviteCode.isNotBlank()) {
                runCatching {
                    db.collection("crewInvites").document(inviteCode).delete().await()
                }
            }
            db.collection("crews").document(crewId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun regenerateInviteCode(
        crewId: String,
        oldInviteCode: String,
        crewName: String,
        ownerId: String
    ): Result<String> {
        val docPath = "crews/$crewId"
        return try {
            requireUserId()
            val newCode = generateInviteCode()
            val crewRef = db.collection("crews").document(crewId)
            val batch = db.batch()
            if (oldInviteCode.isNotBlank() && oldInviteCode != newCode) {
                batch.delete(db.collection("crewInvites").document(oldInviteCode))
            }
            batch.set(
                db.collection("crewInvites").document(newCode),
                mapOf(
                    "crewId" to crewId,
                    "crewName" to crewName.trim().ifBlank { "My Crew" }.take(60),
                    "ownerId" to ownerId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                crewRef,
                mapOf(
                    "inviteCode" to newCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(newCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun kickMember(
        crewId: String,
        targetUid: String,
        removeFromAdmins: Boolean
    ): Result<Unit> {
        val docPath = "crews/$crewId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "memberUids" to FieldValue.arrayRemove(targetUid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (removeFromAdmins) {
                updates["adminUids"] = FieldValue.arrayRemove(targetUid)
            }
            db.collection("crews").document(crewId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun banMember(
        crewId: String,
        targetUid: String,
        removeFromAdmins: Boolean
    ): Result<Unit> {
        val docPath = "crews/$crewId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "memberUids" to FieldValue.arrayRemove(targetUid),
                "bannedUids" to FieldValue.arrayUnion(targetUid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (removeFromAdmins) {
                updates["adminUids"] = FieldValue.arrayRemove(targetUid)
            }
            db.collection("crews").document(crewId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unbanMember(crewId: String, targetUid: String): Result<Unit> {
        val docPath = "crews/$crewId"
        return try {
            requireUserId()
            db.collection("crews").document(crewId).update(
                mapOf(
                    "bannedUids" to FieldValue.arrayRemove(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setMemberAdmin(crewId: String, targetUid: String, makeAdmin: Boolean): Result<Unit> {
        val docPath = "crews/$crewId"
        return try {
            requireUserId()
            db.collection("crews").document(crewId).update(
                mapOf(
                    "adminUids" to if (makeAdmin) FieldValue.arrayUnion(targetUid) else FieldValue.arrayRemove(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearCrewChatMessages(crewId: String): Result<Unit> {
        val docPath = "crews/$crewId/messages"
        return try {
            requireUserId()
            val snap = crewCol(crewId, "messages").get().await()
            if (!snap.isEmpty) {
                for (chunk in snap.documents.chunked(400)) {
                    val batch = db.batch()
                    for (doc in chunk) {
                        batch.delete(doc.reference)
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- Observation Flows (crew-scoped) ----
    fun observeFriends(crewId: String, uid: String): Flow<List<FriendEntity>> =
        safeSnapshotFlow("crews/$crewId/friends", crewCol(crewId, "friends"), FriendEntity::class.java, uid)
            .map { list -> list.sortedBy { it.name.lowercase(Locale.getDefault()) } }

    fun observePings(crewId: String, uid: String): Flow<List<LocationPingEntity>> =
        safeSnapshotFlow("crews/$crewId/pings", crewCol(crewId, "pings"), LocationPingEntity::class.java, uid)
            .map { list -> list.sortedByDescending { it.createdAtMs } }

    fun observeSpots(crewId: String, uid: String): Flow<List<SpotEntity>> =
        safeSnapshotFlow("crews/$crewId/spots", crewCol(crewId, "spots"), SpotEntity::class.java, uid)
            .map { list -> list.sortedByDescending { it.createdAtMs } }

    fun observeMemories(crewId: String, uid: String): Flow<List<MemoryEntity>> =
        safeSnapshotFlow("crews/$crewId/memories", crewCol(crewId, "memories"), MemoryEntity::class.java, uid)
            .map { list -> list.sortedByDescending { it.createdAtMs } }

    fun observeQuotes(crewId: String, uid: String): Flow<List<QuoteEntity>> =
        safeSnapshotFlow("crews/$crewId/quotes", crewCol(crewId, "quotes"), QuoteEntity::class.java, uid)
            .map { list -> list.sortedByDescending { it.createdAtMs } }

    fun observeJokes(crewId: String, uid: String): Flow<List<InsideJokeEntity>> =
        safeSnapshotFlow("crews/$crewId/jokes", crewCol(crewId, "jokes"), InsideJokeEntity::class.java, uid)
            .map { list -> list.sortedByDescending { it.useCount } }

    fun observeCapsules(crewId: String, uid: String): Flow<List<TimeCapsuleEntity>> =
        safeSnapshotFlow("crews/$crewId/capsules", crewCol(crewId, "capsules"), TimeCapsuleEntity::class.java, uid)
            .map { list -> list.sortedBy { it.unlockAtMs } }

    fun observeJamTracks(crewId: String, uid: String): Flow<List<JamTrackEntity>> =
        safeSnapshotFlow("crews/$crewId/jamTracks", crewCol(crewId, "jamTracks"), JamTrackEntity::class.java, uid)
            .map { list -> list.sortedWith(compareByDescending<JamTrackEntity> { it.playing }.thenByDescending { it.votes }.thenByDescending { it.createdAtMs }) }

    fun observeMovies(crewId: String, uid: String): Flow<List<MovieNightEntity>> =
        safeSnapshotFlow("crews/$crewId/movies", crewCol(crewId, "movies"), MovieNightEntity::class.java, uid)
            .map { list -> list.sortedWith(compareBy<MovieNightEntity> { it.watched }.thenByDescending { it.votes }.thenByDescending { it.createdAtMs }) }

    fun observePolls(crewId: String, uid: String): Flow<List<PollEntity>> =
        safeSnapshotFlow("crews/$crewId/polls", crewCol(crewId, "polls"), PollEntity::class.java, uid)
            .map { list -> list.sortedByDescending { it.createdAtMs } }

    fun observeCountdowns(crewId: String, uid: String): Flow<List<CountdownEntity>> =
        safeSnapshotFlow("crews/$crewId/countdowns", crewCol(crewId, "countdowns"), CountdownEntity::class.java, uid)
            .map { list -> list.sortedBy { it.targetAtMs } }

    // Only the newest 300 messages (plus pinned ones) are kept live, so long chats stay fast
    fun observeMessages(crewId: String, uid: String): Flow<List<CrewMessageEntity>> {
        val path = "crews/$crewId/messages"
        val messages = crewCol(crewId, "messages")
        val recent = safeSnapshotFlow(
            path,
            messages.orderBy("createdAt", Query.Direction.DESCENDING).limit(300L),
            CrewMessageEntity::class.java,
            uid
        )
        val pinned = safeSnapshotFlow(path, messages.whereEqualTo("pinned", true), CrewMessageEntity::class.java, uid)
        return combine(recent, pinned) { newest, saved ->
            (newest + saved).distinctBy { it.id }.sortedBy { it.createdAtMs }
        }
    }

    fun observeTypingStatuses(crewId: String, uid: String): Flow<List<TypingStatusDoc>> =
        safeSnapshotFlow("crews/$crewId/typing", crewCol(crewId, "typing"), TypingStatusDoc::class.java, uid)

    fun observeReadReceipts(crewId: String, uid: String): Flow<List<ReadReceiptDoc>> =
        safeSnapshotFlow("crews/$crewId/readReceipts", crewCol(crewId, "readReceipts"), ReadReceiptDoc::class.java, uid)

    fun observeArcadeScores(crewId: String, uid: String): Flow<List<ArcadeScoreDoc>> =
        safeSnapshotFlow("crews/$crewId/arcadeScores", crewCol(crewId, "arcadeScores"), ArcadeScoreDoc::class.java, uid)

    fun observeArcadeRounds(crewId: String, uid: String): Flow<List<ArcadeRoundDoc>> =
        safeSnapshotFlow("crews/$crewId/arcadeRounds", crewCol(crewId, "arcadeRounds"), ArcadeRoundDoc::class.java, uid)

    fun observeArcadeVotes(crewId: String, uid: String): Flow<List<ArcadeVoteDoc>> =
        safeSnapshotFlow("crews/$crewId/arcadeVotes", crewCol(crewId, "arcadeVotes"), ArcadeVoteDoc::class.java, uid)

    fun observeMostLikelyQuestions(crewId: String, uid: String): Flow<List<MostLikelyQuestionDoc>> =
        safeSnapshotFlow(
            "crews/$crewId/mostLikelyQuestions",
            crewCol(crewId, "mostLikelyQuestions"),
            MostLikelyQuestionDoc::class.java,
            uid
        ).map { list -> list.sortedWith(compareBy<MostLikelyQuestionDoc> { it.createdAtMs }.thenBy { it.id }) }

    fun observePickWheelChoices(crewId: String, uid: String): Flow<List<PickWheelChoiceDoc>> =
        safeSnapshotFlow(
            "crews/$crewId/pickWheelChoices",
            crewCol(crewId, "pickWheelChoices"),
            PickWheelChoiceDoc::class.java,
            uid
        ).map { list -> list.sortedWith(compareBy<PickWheelChoiceDoc> { it.createdAtMs }.thenBy { it.id }) }

    fun observeExpenses(crewId: String, uid: String): Flow<List<ExpenseEntity>> =
        safeSnapshotFlow("crews/$crewId/expenses", crewCol(crewId, "expenses"), ExpenseEntity::class.java, uid)
            .map { list -> list.sortedByDescending { it.createdAtMs } }

    // ---- Generic Safe Helpers ----
    private suspend fun createDoc(crewId: String, collection: String, fields: Map<String, Any?>): Result<String> {
        var docPath = "crews/$crewId/$collection"
        return try {
            val uid = requireUserId()
            val ref = crewCol(crewId, collection).document()
            docPath = ref.path
            val payload = fields.toMutableMap().apply {
                put("userId", uid)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun updateDoc(crewId: String, collection: String, id: String, fields: Map<String, Any?>): Result<Unit> {
        val docPath = "crews/$crewId/$collection/$id"
        return try {
            requireUserId()
            require(id.isNotBlank()) { "Document ID cannot be blank" }
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }
            crewCol(crewId, collection).document(id).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun deleteDoc(crewId: String, collection: String, id: String): Result<Unit> {
        val docPath = "crews/$crewId/$collection/$id"
        return try {
            requireUserId()
            require(id.isNotBlank()) { "Document ID cannot be blank" }
            crewCol(crewId, collection).document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- Friends ----
    suspend fun addFriend(
        crewId: String,
        name: String,
        nickname: String,
        emoji: String,
        roleTag: String,
        colorIndex: Int,
        selfFlag: Boolean = false
    ): Result<String> = createDoc(
        crewId, "friends",
        mapOf(
            "name" to name.trim().take(50),
            "nickname" to nickname.trim().take(40),
            "emoji" to emoji.trim().ifBlank { "😄" }.take(12),
            "roleTag" to roleTag.trim().ifBlank { "Crew" }.take(30),
            "colorIndex" to colorIndex.coerceIn(0, 5),
            "selfFlag" to selfFlag
        )
    )

    suspend fun deleteFriend(crewId: String, id: String): Result<Unit> = deleteDoc(crewId, "friends", id)

    // ---- Location Pings ----
    private suspend fun deactivateMyLiveOut(crewId: String, uid: String) {
        try {
            val snap = crewCol(crewId, "pings")
                .whereEqualTo("kind", PingKind.LIVE_OUT.name)
                .whereEqualTo("userId", uid)
                .get()
                .await()
            val batch = db.batch()
            var hasChanges = false
            for (doc in snap.documents) {
                if (doc.getBoolean("active") == true) {
                    batch.update(doc.reference, mapOf("active" to false, "updatedAt" to FieldValue.serverTimestamp()))
                    hasChanges = true
                }
            }
            if (hasChanges) batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "crews/$crewId/pings")
        }
    }

    suspend fun startLiveOut(
        crewId: String,
        friendName: String,
        emoji: String,
        statusText: String,
        durationMinutes: Int?,
        latitude: Double?,
        longitude: Double?,
        mapX: Float,
        mapY: Float
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        deactivateMyLiveOut(crewId, uid)
        val cleanStatus = statusText.trim().ifBlank { "Out & about" }.take(120)
        val expires = durationMinutes?.let { System.currentTimeMillis() + it * 60_000L }
        val res = createDoc(
            crewId, "pings",
            mapOf(
                "friendName" to friendName.trim().ifBlank { "You" }.take(50),
                "emoji" to emoji.trim().ifBlank { "📍" }.take(12),
                "statusText" to cleanStatus,
                "latitude" to latitude?.coerceIn(-90.0, 90.0),
                "longitude" to longitude?.coerceIn(-180.0, 180.0),
                "mapX" to mapX.toDouble().coerceIn(0.08, 0.92),
                "mapY" to mapY.toDouble().coerceIn(0.10, 0.90),
                "kind" to PingKind.LIVE_OUT.name,
                "expiresAtMs" to expires,
                "active" to true
            )
        )
        if (res.isSuccess) {
            val spotText = durationMinutes?.let { "Shared your spot for $it min" } ?: "Shared your spot until off"
            postChatMessage(
                crewId, friendName, emoji,
                "$spotText: $cleanStatus",
                ChatKind.COME_THROUGH, "Shared Spot"
            )
        }
        return res
    }

    suspend fun stopLiveOut(crewId: String): Result<Unit> = try {
        val uid = requireUserId()
        deactivateMyLiveOut(crewId, uid)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "crews/$crewId/pings")
        Result.failure(e)
    }

    suspend fun dropComeThroughPing(
        crewId: String,
        friendName: String,
        emoji: String,
        placeText: String,
        durationMinutes: Int,
        latitude: Double?,
        longitude: Double?,
        mapX: Float,
        mapY: Float
    ): Result<String> {
        val cleanPlace = placeText.trim().ifBlank { "Come through!" }.take(120)
        val expires = System.currentTimeMillis() + durationMinutes * 60_000L
        val res = createDoc(
            crewId, "pings",
            mapOf(
                "friendName" to friendName.trim().ifBlank { "You" }.take(50),
                "emoji" to emoji.trim().ifBlank { "📍" }.take(12),
                "statusText" to cleanPlace,
                "latitude" to latitude?.coerceIn(-90.0, 90.0),
                "longitude" to longitude?.coerceIn(-180.0, 180.0),
                "mapX" to mapX.toDouble().coerceIn(0.08, 0.92),
                "mapY" to mapY.toDouble().coerceIn(0.10, 0.90),
                "kind" to PingKind.COME_THROUGH.name,
                "expiresAtMs" to expires,
                "active" to true
            )
        )
        if (res.isSuccess) {
            postChatMessage(
                crewId, friendName, emoji,
                "Pull up! $cleanPlace (${durationMinutes}m)",
                ChatKind.COME_THROUGH, "Meetup Pin"
            )
        }
        return res
    }

    suspend fun checkInHomeSafe(
        crewId: String,
        friendName: String,
        emoji: String,
        note: String = "Made it home safe!"
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        deactivateMyLiveOut(crewId, uid)
        val cleanNote = note.trim().ifBlank { "Made it home safe!" }.take(120)
        val res = createDoc(
            crewId, "pings",
            mapOf(
                "friendName" to friendName.trim().ifBlank { "You" }.take(50),
                "emoji" to "✅",
                "statusText" to cleanNote,
                "mapX" to 0.5,
                "mapY" to 0.5,
                "kind" to PingKind.HOME_SAFE.name,
                "active" to false
            )
        )
        if (res.isSuccess) {
            postChatMessage(crewId, friendName, emoji, cleanNote, ChatKind.HOME_SAFE, "Home Safe")
        }
        return res
    }

    suspend fun deletePing(crewId: String, id: String): Result<Unit> = deleteDoc(crewId, "pings", id)

    // ---- Spots ----
    suspend fun addSpot(
        crewId: String,
        name: String,
        category: SpotCategory,
        note: String,
        rating: Int,
        addedBy: String,
        latitude: Double?,
        longitude: Double?,
        mapX: Float,
        mapY: Float
    ): Result<String> = createDoc(
        crewId, "spots",
        mapOf(
            "name" to name.trim().take(80),
            "category" to category.name,
            "note" to note.trim().take(300),
            "rating" to rating.coerceIn(1, 5),
            "addedBy" to addedBy.trim().ifBlank { "You" }.take(50),
            "latitude" to latitude?.coerceIn(-90.0, 90.0),
            "longitude" to longitude?.coerceIn(-180.0, 180.0),
            "mapX" to mapX.toDouble().coerceIn(0.08, 0.92),
            "mapY" to mapY.toDouble().coerceIn(0.10, 0.90)
        )
    )

    suspend fun deleteSpot(crewId: String, id: String): Result<Unit> = deleteDoc(crewId, "spots", id)

    // ---- Memories ----
    suspend fun addMemory(
        crewId: String,
        title: String,
        story: String,
        photoUri: String?,
        thumbUri: String? = null,
        locationLabel: String,
        tag: String,
        addedBy: String,
        addedByEmoji: String,
        latitude: Double?,
        longitude: Double?,
        mapX: Float,
        mapY: Float
    ): Result<String> {
        val cleanTitle = title.trim().take(80)
        val cleanTag = tag.trim().ifBlank { "#CoreMemory" }.take(40)
        val cleanLoc = locationLabel.trim().take(100)
        val res = createDoc(
            crewId, "memories",
            mapOf(
                "title" to cleanTitle,
                "story" to story.trim().take(1000),
                "photoUri" to photoUri?.trim()?.takeIf { it.isNotBlank() }?.take(800),
                "thumbUri" to thumbUri?.trim()?.takeIf { it.isNotBlank() }?.take(800),
                "locationLabel" to cleanLoc,
                "tag" to cleanTag,
                "addedBy" to addedBy.trim().ifBlank { "You" }.take(50),
                "latitude" to latitude?.coerceIn(-90.0, 90.0),
                "longitude" to longitude?.coerceIn(-180.0, 180.0),
                "mapX" to mapX.toDouble().coerceIn(0.08, 0.92),
                "mapY" to mapY.toDouble().coerceIn(0.10, 0.90)
            )
        )
        if (res.isSuccess) {
            postChatMessage(
                crewId, addedBy, addedByEmoji,
                "Pinned a memory: $cleanTitle" + if (cleanLoc.isNotBlank()) " @ $cleanLoc" else "",
                ChatKind.MEMORY, cleanTag
            )
        }
        return res
    }

    suspend fun deleteMemory(crewId: String, id: String): Result<Unit> = deleteDoc(crewId, "memories", id)

    // ---- Quotes ----
    suspend fun addQuote(
        crewId: String,
        quoteText: String,
        speakerName: String,
        contextNote: String,
        locationLabel: String
    ): Result<String> = createDoc(
        crewId, "quotes",
        mapOf(
            "quoteText" to quoteText.trim().take(400),
            "speakerName" to speakerName.trim().ifBlank { "Someone" }.take(50),
            "contextNote" to contextNote.trim().take(200),
            "locationLabel" to locationLabel.trim().take(100)
        )
    )

    suspend fun deleteQuote(crewId: String, id: String): Result<Unit> = deleteDoc(crewId, "quotes", id)

    // ---- Inside Jokes ----
    suspend fun addJoke(
        crewId: String,
        title: String,
        backstory: String,
        startedBy: String,
        thumbUri: String? = null
    ): Result<String> = createDoc(
        crewId, "jokes",
        mapOf(
            "title" to title.trim().take(80),
            "backstory" to backstory.trim().take(1200),
            "thumbUri" to thumbUri?.trim()?.takeIf { it.isNotBlank() }?.take(800),
            "startedBy" to startedBy.trim().ifBlank { "Crew" }.take(50),
            "useCount" to 1
        )
    )

    suspend fun incrementJokeCount(crewId: String, id: String): Result<Unit> =
        updateDoc(crewId, "jokes", id, mapOf("useCount" to FieldValue.increment(1)))

    suspend fun deleteJoke(crewId: String, id: String): Result<Unit> = deleteDoc(crewId, "jokes", id)

    // ---- Time Capsules ----
    suspend fun addCapsule(
        crewId: String,
        title: String,
        message: String,
        photoUri: String?,
        thumbUri: String? = null,
        createdBy: String,
        unlockAtMs: Long
    ): Result<String> = createDoc(
        crewId, "capsules",
        mapOf(
            "title" to title.trim().take(80),
            "message" to message.trim().take(1000),
            "photoUri" to photoUri?.trim()?.takeIf { it.isNotBlank() }?.take(800),
            "thumbUri" to thumbUri?.trim()?.takeIf { it.isNotBlank() }?.take(800),
            "createdBy" to createdBy.trim().ifBlank { "You" }.take(50),
            "unlockAtMs" to unlockAtMs,
            "opened" to false
        )
    )

    suspend fun openCapsule(crewId: String, capsule: TimeCapsuleEntity): Result<Unit> {
        if (System.currentTimeMillis() < capsule.unlockAtMs) {
            return Result.failure(IllegalStateException("This time capsule is still sealed."))
        }
        return updateDoc(crewId, "capsules", capsule.id, mapOf("opened" to true))
    }

    suspend fun deleteCapsule(crewId: String, id: String): Result<Unit> = deleteDoc(crewId, "capsules", id)

    // ---- Music Jams ----
    suspend fun addJamTrack(
        crewId: String,
        title: String,
        artist: String,
        addedBy: String,
        addedByEmoji: String,
        mood: String,
        linkUrl: String,
        sessionName: String = "Main Jam"
    ): Result<String> {
        val cleanTitle = title.trim().take(100)
        val cleanArtist = artist.trim().take(100)
        val cleanMood = mood.trim().ifBlank { "Chill" }.take(30)
        val res = createDoc(
            crewId, "jamTracks",
            mapOf(
                "title" to cleanTitle,
                "artist" to cleanArtist,
                "addedBy" to addedBy.trim().ifBlank { "You" }.take(50),
                "mood" to cleanMood,
                "linkUrl" to linkUrl.trim().take(300),
                "votes" to 1,
                "playing" to false,
                "sessionName" to sessionName.trim().ifBlank { "Main Jam" }.take(60)
            )
        )
        if (res.isSuccess) {
            postChatMessage(
                crewId, addedBy, addedByEmoji,
                "Queued \"$cleanTitle\" by ${cleanArtist.ifBlank { "Unknown" }}",
                ChatKind.JAM, cleanMood
            )
        }
        return res
    }

    suspend fun voteJamTrack(crewId: String, id: String): Result<Unit> =
        updateDoc(crewId, "jamTracks", id, mapOf("votes" to FieldValue.increment(1)))

    suspend fun setNowPlaying(crewId: String, id: String): Result<Unit> = try {
        requireUserId()
        val snap = crewCol(crewId, "jamTracks").get().await()
        val batch = db.batch()
        for (doc in snap.documents) {
            val shouldPlay = doc.id == id
            if ((doc.getBoolean("playing") == true) != shouldPlay) {
                batch.update(doc.reference, mapOf("playing" to shouldPlay, "updatedAt" to FieldValue.serverTimestamp()))
            }
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "crews/$crewId/jamTracks/$id")
        Result.failure(e)
    }

    suspend fun stopNowPlaying(crewId: String): Result<Unit> = try {
        requireUserId()
        val snap = crewCol(crewId, "jamTracks").get().await()
        val batch = db.batch()
        var hasChanges = false
        for (doc in snap.documents) {
            if (doc.getBoolean("playing") == true) {
                batch.update(doc.reference, mapOf("playing" to false, "updatedAt" to FieldValue.serverTimestamp()))
                hasChanges = true
            }
        }
        if (hasChanges) batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "crews/$crewId/jamTracks")
        Result.failure(e)
    }

    suspend fun deleteJamTrack(crewId: String, id: String): Result<Unit> = deleteDoc(crewId, "jamTracks", id)

    // ---- Movie Nights ----
    suspend fun addMovie(
        crewId: String,
        title: String,
        genre: String,
        platform: String,
        suggestedBy: String,
        suggestedByEmoji: String,
        scheduledAtMs: Long?
    ): Result<String> {
        val cleanTitle = title.trim().take(120)
        val cleanGenre = genre.trim().ifBlank { "Comedy" }.take(40)
        val cleanPlatform = platform.trim().ifBlank { "Netflix" }.take(40)
        val res = createDoc(
            crewId, "movies",
            mapOf(
                "title" to cleanTitle,
                "genre" to cleanGenre,
                "platform" to cleanPlatform,
                "suggestedBy" to suggestedBy.trim().ifBlank { "You" }.take(50),
                "votes" to 1,
                "scheduledAtMs" to scheduledAtMs,
                "watched" to false,
                "rating" to 0,
                "crewReview" to ""
            )
        )
        if (res.isSuccess) {
            postChatMessage(
                crewId, suggestedBy, suggestedByEmoji,
                "Suggested movie night: \"$cleanTitle\" ($cleanPlatform)",
                ChatKind.MOVIE, cleanGenre
            )
        }
        return res
    }

    suspend fun voteMovie(crewId: String, id: String): Result<Unit> =
        updateDoc(crewId, "movies", id, mapOf("votes" to FieldValue.increment(1)))

    suspend fun markMovieWatched(crewId: String, id: String, rating: Int, review: String): Result<Unit> =
        updateDoc(
            crewId, "movies", id,
            mapOf(
                "watched" to true,
                "rating" to rating.coerceIn(1, 5),
                "crewReview" to review.trim().take(500)
            )
        )

    suspend fun deleteMovie(crewId: String, id: String): Result<Unit> = deleteDoc(crewId, "movies", id)

    // ---- Polls ----
    suspend fun addPoll(
        crewId: String,
        question: String,
        options: List<String>,
        createdBy: String
    ): Result<String> {
        val clean = options.map { it.trim().take(80) }.filter { it.isNotBlank() }.distinct().take(8)
        if (clean.size < 2) {
            return Result.failure(IllegalArgumentException("Add at least 2 poll options."))
        }
        return createDoc(
            crewId, "polls",
            mapOf(
                "question" to question.trim().take(200),
                "options" to clean,
                "voteCounts" to List(clean.size) { 0 },
                "createdBy" to createdBy.trim().ifBlank { "You" }.take(50)
            )
        )
    }

    suspend fun votePoll(crewId: String, poll: PollEntity, optionIndex: Int): Result<Unit> {
        val counts = poll.safeVoteCounts.toMutableList()
        if (optionIndex !in counts.indices) return Result.success(Unit)
        counts[optionIndex] = counts[optionIndex] + 1
        return updateDoc(crewId, "polls", poll.id, mapOf("voteCounts" to counts))
    }

    suspend fun deletePoll(crewId: String, id: String): Result<Unit> = deleteDoc(crewId, "polls", id)

    // ---- Countdowns ----
    suspend fun addCountdown(crewId: String, title: String, emoji: String, targetAtMs: Long): Result<String> =
        createDoc(
            crewId, "countdowns",
            mapOf(
                "title" to title.trim().take(80),
                "emoji" to emoji.trim().ifBlank { "🎉" }.take(12),
                "targetAtMs" to targetAtMs
            )
        )

    suspend fun deleteCountdown(crewId: String, id: String): Result<Unit> = deleteDoc(crewId, "countdowns", id)

    // ---- Chat ----
    suspend fun postChatMessage(
        crewId: String,
        senderName: String,
        senderEmoji: String,
        content: String,
        kind: ChatKind = ChatKind.TEXT,
        refLabel: String = "",
        thumbUri: String? = null,
        replyToId: String? = null,
        replyToSender: String? = null,
        replyToPreview: String? = null
    ): Result<String> = createDoc(
        crewId, "messages",
        mapOf(
            "senderName" to senderName.trim().ifBlank { "You" }.take(50),
            "senderEmoji" to senderEmoji.trim().ifBlank { "😄" }.take(12),
            "content" to content.trim().take(1500),
            "thumbUri" to thumbUri?.trim()?.takeIf { it.isNotBlank() }?.take(800),
            "kind" to kind.name,
            "refLabel" to refLabel.trim().take(60),
            "reactions" to emptyList<String>(),
            "replyToId" to replyToId?.trim()?.takeIf { it.isNotBlank() }?.take(128),
            "replyToSender" to replyToSender?.trim()?.takeIf { it.isNotBlank() }?.take(50),
            "replyToPreview" to replyToPreview?.trim()?.takeIf { it.isNotBlank() }?.take(140)
        )
    )

    suspend fun toggleReaction(crewId: String, message: CrewMessageEntity, emoji: String): Result<Unit> {
        val current = message.reactions.toMutableList()
        if (emoji in current) current.remove(emoji) else if (current.size < 20) current.add(emoji)
        return updateDoc(crewId, "messages", message.id, mapOf("reactions" to current))
    }

    suspend fun editChatMessage(crewId: String, id: String, newContent: String): Result<Unit> {
        val clean = newContent.trim().take(1000)
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty."))
        }
        return updateDoc(crewId, "messages", id, mapOf("content" to clean))
    }

    suspend fun setMessagePinned(
        crewId: String,
        messageId: String,
        pinned: Boolean,
        pinnedBy: String
    ): Result<Unit> {
        val docPath = "crews/$crewId/messages/$messageId"
        return try {
            requireUserId()
            val payload = if (pinned) {
                mapOf(
                    "pinned" to true,
                    "pinnedBy" to pinnedBy.trim().ifBlank { "Member" }.take(50),
                    "pinnedAtMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "pinned" to false,
                    "pinnedBy" to FieldValue.delete(),
                    "pinnedAtMs" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            crewCol(crewId, "messages").document(messageId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setTypingStatus(
        crewId: String,
        displayName: String,
        isTyping: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val docRef = crewCol(crewId, "typing").document(uid)
        return try {
            if (!isTyping) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName.trim().ifBlank { "Member" }.take(50),
                        "isTyping" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Typing indicator is best-effort ephemeral UX; don't surface noisy snackbars.
            Result.failure(e)
        }
    }

    suspend fun setReadReceipt(
        crewId: String,
        displayName: String,
        lastReadAtMs: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val safeTs = lastReadAtMs.coerceAtLeast(0L)
        return try {
            crewCol(crewId, "readReceipts").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifBlank { "Member" }.take(50),
                    "lastReadAtMs" to safeTs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Read receipts are best-effort UX; avoid noisy snackbars if rules haven't deployed yet.
            Result.failure(e)
        }
    }

    // ---- Crew Arcade Live Multiplayer ----
    suspend fun upsertArcadeScore(
        crewId: String,
        displayName: String,
        bestReflexMs: Long,
        bestMatchMoves: Int,
        bestMatchSeconds: Int
    ): Result<Unit> {
        val docPath = "crews/$crewId/arcadeScores"
        return try {
            val uid = requireUserId()
            crewCol(crewId, "arcadeScores").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifBlank { "Member" }.take(50),
                    "bestReflexMs" to bestReflexMs.coerceIn(0L, 60_000L),
                    "bestMatchMoves" to bestMatchMoves.coerceIn(0, 10_000),
                    "bestMatchSeconds" to bestMatchSeconds.coerceIn(0, 86_400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveArcadeMostLikelyRound(
        crewId: String,
        roundId: Int,
        promptIndex: Int,
        deckSeed: Long,
        revealed: Boolean,
        promptId: String = "",
        promptText: String = ""
    ): Result<Unit> {
        val docPath = "crews/$crewId/arcadeRounds/mostLikely"
        return try {
            val uid = requireUserId()
            crewCol(crewId, "arcadeRounds").document("mostLikely").set(
                mapOf(
                    "roundId" to roundId.coerceIn(0, 1_000_000),
                    "promptIndex" to promptIndex.coerceIn(0, 1_000),
                    "deckSeed" to deckSeed.coerceAtLeast(0L),
                    "revealed" to revealed,
                    "promptId" to promptId.trim().take(128),
                    "promptText" to promptText.trim().take(200),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun castArcadeMostLikelyVote(
        crewId: String,
        roundId: Int,
        targetName: String
    ): Result<Unit> {
        val docPath = "crews/$crewId/arcadeVotes"
        return try {
            val uid = requireUserId()
            crewCol(crewId, "arcadeVotes").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "roundId" to roundId.coerceIn(0, 1_000_000),
                    "targetName" to targetName.trim().ifBlank { "Member" }.take(50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMostLikelyQuestion(crewId: String, text: String): Result<String> {
        val clean = text.trim().take(200)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Question cannot be blank"))
        var docPath = "crews/$crewId/mostLikelyQuestions"
        return try {
            val uid = requireUserId()
            val ref = crewCol(crewId, "mostLikelyQuestions").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "text" to clean,
                    "createdBy" to uid,
                    "updatedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMostLikelyQuestion(crewId: String, id: String, text: String): Result<Unit> {
        val clean = text.trim().take(200)
        if (id.isBlank() || clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Question cannot be blank"))
        }
        val docPath = "crews/$crewId/mostLikelyQuestions/$id"
        return try {
            val uid = requireUserId()
            crewCol(crewId, "mostLikelyQuestions").document(id).update(
                mapOf(
                    "text" to clean,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMostLikelyQuestion(crewId: String, id: String): Result<Unit> =
        deleteDoc(crewId, "mostLikelyQuestions", id)

    suspend fun addPickWheelChoice(
        crewId: String,
        tab: String,
        label: String,
        emoji: String
    ): Result<String> {
        val cleanTab = if (tab == "do") "do" else "eat"
        val cleanLabel = label.trim().take(60)
        val cleanEmoji = emoji.trim().take(12)
        if (cleanLabel.isBlank()) return Result.failure(IllegalArgumentException("Choice cannot be blank"))
        var docPath = "crews/$crewId/pickWheelChoices"
        return try {
            val uid = requireUserId()
            val ref = crewCol(crewId, "pickWheelChoices").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "tab" to cleanTab,
                    "label" to cleanLabel,
                    "emoji" to cleanEmoji,
                    "createdBy" to uid,
                    "updatedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePickWheelChoice(
        crewId: String,
        id: String,
        label: String,
        emoji: String
    ): Result<Unit> {
        val cleanLabel = label.trim().take(60)
        val cleanEmoji = emoji.trim().take(12)
        if (id.isBlank() || cleanLabel.isBlank()) {
            return Result.failure(IllegalArgumentException("Choice cannot be blank"))
        }
        val docPath = "crews/$crewId/pickWheelChoices/$id"
        return try {
            val uid = requireUserId()
            crewCol(crewId, "pickWheelChoices").document(id).update(
                mapOf(
                    "label" to cleanLabel,
                    "emoji" to cleanEmoji,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePickWheelChoice(crewId: String, id: String): Result<Unit> =
        deleteDoc(crewId, "pickWheelChoices", id)

    suspend fun deleteChatMessage(crewId: String, id: String): Result<Unit> = deleteDoc(crewId, "messages", id)

    // ---- Expenses ----
    suspend fun addExpense(
        crewId: String,
        title: String,
        paidBy: String,
        paidByEmoji: String,
        amount: Double,
        splitAmong: List<String>,
        linkedPlace: String,
        currencySymbol: String
    ): Result<String> {
        val cleanPayer = paidBy.trim().ifBlank { "You" }.take(50)
        val cleanSplit = splitAmong.map { it.trim().take(50) }.filter { it.isNotBlank() }.distinct()
            .ifEmpty { listOf(cleanPayer) }.take(50)
        val cleanAmount = amount.coerceIn(0.01, 10_000_000.0)
        val cleanTitle = title.trim().take(100)
        val res = createDoc(
            crewId, "expenses",
            mapOf(
                "title" to cleanTitle,
                "paidBy" to cleanPayer,
                "amount" to cleanAmount,
                "splitAmong" to cleanSplit,
                "linkedPlace" to linkedPlace.trim().take(100)
            )
        )
        if (res.isSuccess) {
            postChatMessage(
                crewId, cleanPayer, paidByEmoji,
                "$cleanPayer covered $currencySymbol${String.format(Locale.US, "%.2f", cleanAmount)} for $cleanTitle (split ${cleanSplit.size} ways)",
                ChatKind.EXPENSE, "Who Paid"
            )
        }
        return res
    }

    suspend fun deleteExpense(crewId: String, id: String): Result<Unit> = deleteDoc(crewId, "expenses", id)

    // ---- Usernames, Public Profiles, Privacy & Moderation ----

    suspend fun checkUsernameAvailable(rawUsername: String, myCurrentUsername: String = ""): Result<Boolean> {
        val clean = normalizeUsernameInput(rawUsername)
        if (clean.isEmpty()) return Result.success(false)
        if (clean == normalizeUsernameInput(myCurrentUsername)) return Result.success(true)
        if (!isValidUsername(clean)) return Result.success(false)
        return try {
            requireUserId()
            val snap = db.collection("usernames").document(clean).get().await()
            if (!snap.exists()) {
                Result.success(true)
            } else {
                val ownerUid = snap.getString("uid").orEmpty()
                Result.success(ownerUid == auth.currentUser?.uid)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun completeProfileSetup(
        rawUsername: String,
        displayName: String,
        gender: UserGender?,
        avatarChoice: AvatarChoice,
        googlePhotoUrl: String?,
        email: String?,
        visibleToUids: List<String> = emptyList(),
        crewIds: List<String> = emptyList(),
        theme: String = "sunny",
        themeTransition: String = "ripple"
    ): Result<UserProfileDoc> {
        val normalizedTheme = if (theme.equals("midnight", ignoreCase = true)) "midnight" else "sunny"
        val normalizedTransition = if (themeTransition.equals("fade", ignoreCase = true)) "fade" else "ripple"
        val cleanUsername = normalizeUsernameInput(rawUsername)
        val validation = validateUsername(cleanUsername)
        if (validation is UsernameValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(validation.message))
        }
        val cleanName = displayName.trim().take(MAX_DISPLAY_NAME_LENGTH)
        validateDisplayName(cleanName)?.let { return Result.failure(IllegalArgumentException(it)) }

        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("publicProfiles").document(uid)
            val usernameRef = db.collection("usernames").document(cleanUsername)
            docPath = userRef.path
            val nowMs = System.currentTimeMillis()
            val resolvedPhotoUrl = googlePhotoUrl?.trim()?.takeIf {
                it.startsWith("https://", ignoreCase = true)
            }?.take(500)
            val resolvedAvatar = if (avatarChoice == AvatarChoice.GOOGLE && resolvedPhotoUrl == null) {
                suggestAvatarForGender(gender)
            } else {
                avatarChoice
            }

            db.runTransaction { tx ->
                val takenSnap = tx.get(usernameRef)
                if (takenSnap.exists() && takenSnap.getString("uid") != uid) {
                    throw IllegalStateException("Already taken.")
                }
                val existingUserSnap = tx.get(userRef)
                val existingPublicSnap = tx.get(publicRef)

                if (!takenSnap.exists()) {
                    tx.set(
                        usernameRef,
                        mapOf(
                            "uid" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val userPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "username" to cleanUsername,
                    "usernameChangedAtMs" to nowMs,
                    "displayName" to cleanName,
                    "emoji" to (existingUserSnap.getString("emoji") ?: "😎"),
                    "bio" to (existingUserSnap.getString("bio") ?: ""),
                    "gender" to gender?.storageKey,
                    "showGender" to false,
                    "avatarChoice" to resolvedAvatar.key,
                    "photoUrl" to resolvedPhotoUrl,
                    "email" to email?.trim()?.takeIf { it.isNotBlank() }?.take(160),
                    "blockedUids" to emptyList<String>(),
                    "mutedUids" to emptyList<String>(),
                    "theme" to normalizedTheme,
                    "themeTransition" to normalizedTransition,
                    "themePicked" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userPayload["createdAt"] = if (existingUserSnap.exists()) {
                    existingUserSnap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
                } else {
                    FieldValue.serverTimestamp()
                }
                tx.set(userRef, userPayload.filterValues { it != null })

                // Gender is NEVER written to publicProfiles during setup because showGender defaults to false
                val publicPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "username" to cleanUsername,
                    "displayName" to cleanName,
                    "avatarChoice" to resolvedAvatar.key,
                    "photoUrl" to if (resolvedAvatar == AvatarChoice.GOOGLE) resolvedPhotoUrl else null,
                    "bio" to (existingUserSnap.getString("bio") ?: ""),
                    "showGender" to false,
                    "visibleToUids" to visibleToUids.filter { it.isNotBlank() && it != uid }.distinct().take(200),
                    "crewIds" to crewIds.filter { it.isNotBlank() }.distinct().take(50),
                    "statusText" to "online now",
                    "isOnline" to true,
                    "lastSeenAtMs" to nowMs,
                    "streakCount" to 0L,
                    "listeningActive" to false,
                    "sharingLocation" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                publicPayload["joinedAt"] = if (existingPublicSnap.exists()) {
                    existingPublicSnap.getTimestamp("joinedAt") ?: FieldValue.serverTimestamp()
                } else {
                    FieldValue.serverTimestamp()
                }
                tx.set(publicRef, publicPayload.filterValues { it != null })
            }.await()

            Result.success(
                UserProfileDoc(
                    id = uid,
                    userId = uid,
                    username = cleanUsername,
                    usernameChangedAtMs = nowMs,
                    displayName = cleanName,
                    emoji = "😎",
                    gender = gender?.storageKey,
                    showGender = false,
                    avatarChoice = resolvedAvatar.key,
                    photoUrl = resolvedPhotoUrl,
                    email = email
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateThemePreferences(
        theme: String? = null,
        themeTransition: String? = null,
        themePicked: Boolean? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val payload = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (theme != null) {
                payload["theme"] = if (theme.equals("midnight", ignoreCase = true)) "midnight" else "sunny"
            }
            if (themeTransition != null) {
                payload["themeTransition"] = if (themeTransition.equals("fade", ignoreCase = true)) "fade" else "ripple"
            }
            if (themePicked != null) {
                payload["themePicked"] = themePicked
            }
            userRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveProfileChanges(
        oldUsername: String,
        newUsernameRaw: String,
        displayName: String,
        bio: String,
        gender: UserGender?,
        showGender: Boolean,
        avatarChoice: AvatarChoice,
        googlePhotoUrl: String?,
        visibleToUids: List<String>,
        crewIds: List<String>,
        streakCount: Long
    ): Result<Unit> {
        val cleanOld = normalizeUsernameInput(oldUsername)
        val cleanNew = normalizeUsernameInput(newUsernameRaw)
        val usernameChanged = cleanNew != cleanOld
        if (usernameChanged) {
            val validation = validateUsername(cleanNew)
            if (validation is UsernameValidationResult.Invalid) {
                return Result.failure(IllegalArgumentException(validation.message))
            }
        }
        val cleanName = displayName.trim()
        validateDisplayName(cleanName)?.let { return Result.failure(IllegalArgumentException(it)) }
        validateBio(bio)?.let { return Result.failure(IllegalArgumentException(it)) }

        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("publicProfiles").document(uid)
            docPath = userRef.path
            val nowMs = System.currentTimeMillis()
            val resolvedPhotoUrl = googlePhotoUrl?.trim()?.takeIf {
                it.startsWith("https://", ignoreCase = true)
            }?.take(500)
            val resolvedAvatar = if (avatarChoice == AvatarChoice.GOOGLE && resolvedPhotoUrl == null) {
                AvatarChoice.BLUE
            } else {
                avatarChoice
            }

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val publicSnap = tx.get(publicRef)
                val lastChangedMs = userSnap.getLong("usernameChangedAtMs") ?: 0L

                if (usernameChanged) {
                    val daysLeft = daysUntilUsernameChange(lastChangedMs, nowMs)
                    if (cleanOld.isNotBlank() && daysLeft > 0) {
                        throw IllegalStateException("Can change username again in $daysLeft ${if (daysLeft == 1) "day" else "days"}.")
                    }
                    val newUsernameRef = db.collection("usernames").document(cleanNew)
                    val newSnap = tx.get(newUsernameRef)
                    if (newSnap.exists() && newSnap.getString("uid") != uid) {
                        throw IllegalStateException("Already taken.")
                    }
                    if (!newSnap.exists()) {
                        tx.set(
                            newUsernameRef,
                            mapOf(
                                "uid" to uid,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (cleanOld.isNotBlank() && cleanOld != cleanNew) {
                        val oldUsernameRef = db.collection("usernames").document(cleanOld)
                        val oldSnap = tx.get(oldUsernameRef)
                        if (oldSnap.exists() && oldSnap.getString("uid") == uid) {
                            tx.delete(oldUsernameRef)
                        }
                    }
                }

                val userUpdates = mutableMapOf<String, Any?>(
                    "displayName" to cleanName.take(MAX_DISPLAY_NAME_LENGTH),
                    "bio" to bio.trim().take(MAX_BIO_LENGTH),
                    "gender" to (gender?.storageKey ?: FieldValue.delete()),
                    "showGender" to showGender,
                    "avatarChoice" to resolvedAvatar.key,
                    "photoUrl" to (resolvedPhotoUrl ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (usernameChanged) {
                    userUpdates["username"] = cleanNew
                    userUpdates["usernameChangedAtMs"] = nowMs
                }
                tx.update(userRef, userUpdates.filterValues { it != null })

                val existingJoined = if (publicSnap.exists()) {
                    publicSnap.getTimestamp("joinedAt") ?: FieldValue.serverTimestamp()
                } else {
                    userSnap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
                }
                val publicPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "username" to if (usernameChanged) cleanNew else cleanOld,
                    "displayName" to cleanName.take(MAX_DISPLAY_NAME_LENGTH),
                    "avatarChoice" to resolvedAvatar.key,
                    "photoUrl" to if (resolvedAvatar == AvatarChoice.GOOGLE) resolvedPhotoUrl else null,
                    "bio" to bio.trim().take(MAX_BIO_LENGTH),
                    "showGender" to showGender,
                    "visibleToUids" to visibleToUids.filter { it.isNotBlank() && it != uid }.distinct().take(200),
                    "crewIds" to crewIds.filter { it.isNotBlank() }.distinct().take(50),
                    "streakCount" to streakCount.coerceAtLeast(0L),
                    "isOnline" to true,
                    "lastSeenAtMs" to nowMs,
                    "joinedAt" to existingJoined,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (publicSnap.exists()) {
                    listOf("statusText", "listeningTrack", "listeningArtist", "listeningArtworkUrl", "listeningActive", "sharingLocation", "locationExpiresAtMs").forEach { key ->
                        publicSnap.get(key)?.let { publicPayload[key] = it }
                    }
                }
                if (showGender && gender != null) {
                    publicPayload["gender"] = gender.storageKey
                }
                tx.set(publicRef, publicPayload.filterValues { it != null })
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncPublicProfilePresence(
        profile: UserProfileDoc,
        visibleToUids: List<String>,
        crewIds: List<String>,
        isOnline: Boolean,
        statusText: String,
        streakCount: Long,
        listeningTrack: String? = null,
        listeningArtist: String? = null,
        listeningArtworkUrl: String? = null,
        listeningActive: Boolean = false,
        sharingLocation: Boolean = false,
        locationExpiresAtMs: Long? = null
    ): Result<Unit> {
        var docPath = "publicProfiles/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("publicProfiles").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            val existingJoined = snap.getTimestamp("joinedAt") ?: profile.createdAt ?: FieldValue.serverTimestamp()
            val avatarKey = profile.avatarChoice.takeIf { it in listOf("blue", "purple", "google") } ?: "blue"
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "username" to profile.username,
                "displayName" to profile.displayName.ifBlank { "You" }.take(MAX_DISPLAY_NAME_LENGTH),
                "avatarChoice" to avatarKey,
                "photoUrl" to if (avatarKey == "google") profile.photoUrl else null,
                "bio" to profile.bio.take(MAX_BIO_LENGTH),
                "showGender" to profile.showGender,
                "visibleToUids" to visibleToUids.filter { it.isNotBlank() && it != uid }.distinct().take(200),
                "crewIds" to crewIds.filter { it.isNotBlank() }.distinct().take(50),
                "statusText" to statusText.take(120),
                "isOnline" to isOnline,
                "lastSeenAtMs" to System.currentTimeMillis(),
                "streakCount" to streakCount.coerceAtLeast(0L),
                "listeningTrack" to listeningTrack?.take(120),
                "listeningArtist" to listeningArtist?.take(120),
                "listeningArtworkUrl" to listeningArtworkUrl?.takeIf { it.startsWith("https://", ignoreCase = true) }?.take(500),
                "listeningActive" to listeningActive,
                "sharingLocation" to sharingLocation,
                "locationExpiresAtMs" to locationExpiresAtMs,
                "joinedAt" to existingJoined,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (profile.showGender && !profile.gender.isNullOrBlank()) {
                payload["gender"] = profile.gender
            }
            ref.set(payload.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePublicProfilePresenceHeartbeat(
        isOnline: Boolean,
        statusText: String
    ): Result<Unit> {
        var docPath = "publicProfiles/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("publicProfiles").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "isOnline" to isOnline,
                    "statusText" to statusText.take(120),
                    "lastSeenAtMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeCrewPublicProfiles(uid: String): Flow<List<PublicProfileDoc>> = safeSnapshotFlow(
        path = "publicProfiles",
        query = db.collection("publicProfiles").whereArrayContains("visibleToUids", uid),
        clazz = PublicProfileDoc::class.java,
        expectedUid = uid
    )

    fun observeBlockedByUids(uid: String): Flow<Set<String>> = flow {
        emitAll(
            db.collection("userBlocks").document(uid).collection("by").snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptySet())
                }
        )
    }

    suspend fun setUserBlocked(targetUid: String, block: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            if (targetUid.isBlank() || targetUid == uid) return Result.success(Unit)
            val userRef = db.collection("users").document(uid)
            val blockDocRef = userRef.collection("blocks").document(targetUid)
            val signalRef = db.collection("userBlocks").document(targetUid).collection("by").document(uid)
            docPath = userRef.path
            val batch = db.batch()
            if (block) {
                batch.update(
                    userRef,
                    mapOf(
                        "blockedUids" to FieldValue.arrayUnion(targetUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(blockDocRef, mapOf("targetUid" to targetUid, "createdAt" to FieldValue.serverTimestamp()))
                batch.set(signalRef, mapOf("blockerUid" to uid, "createdAt" to FieldValue.serverTimestamp()))
            } else {
                batch.update(
                    userRef,
                    mapOf(
                        "blockedUids" to FieldValue.arrayRemove(targetUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.delete(blockDocRef)
                batch.delete(signalRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setUserMuted(targetUid: String, mute: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            if (targetUid.isBlank() || targetUid == uid) return Result.success(Unit)
            val userRef = db.collection("users").document(uid)
            val muteDocRef = userRef.collection("mutes").document(targetUid)
            docPath = userRef.path
            val batch = db.batch()
            if (mute) {
                batch.update(
                    userRef,
                    mapOf(
                        "mutedUids" to FieldValue.arrayUnion(targetUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(muteDocRef, mapOf("targetUid" to targetUid, "createdAt" to FieldValue.serverTimestamp()))
            } else {
                batch.update(
                    userRef,
                    mapOf(
                        "mutedUids" to FieldValue.arrayRemove(targetUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.delete(muteDocRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitReport(targetUid: String, reason: String, crewId: String?): Result<Unit> {
        val cleanReason = reason.trim().take(300)
        if (cleanReason.isBlank()) return Result.failure(IllegalArgumentException("Please enter a reason."))
        val reportRef = db.collection("reports").document()
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any>(
                "reporterUid" to uid,
                "targetUid" to targetUid.take(128),
                "reason" to cleanReason,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (!crewId.isNullOrBlank()) payload["crewId"] = crewId.take(128)
            reportRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, reportRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccountData(username: String, crewIds: List<String>): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            crewIds.forEach { crewId ->
                runCatching {
                    val pingsSnap = crewCol(crewId, "pings").whereEqualTo("userId", uid).get().await()
                    pingsSnap.documents.forEach { it.reference.delete().await() }
                }
                runCatching {
                    val msgSnap = crewCol(crewId, "messages").whereEqualTo("userId", uid).get().await()
                    msgSnap.documents.forEach { doc ->
                        val ref = doc.getString("refLabel").orEmpty()
                        if (ref.startsWith("NOTE:") || ref.startsWith("STATUS:")) {
                            doc.reference.delete().await()
                        }
                    }
                }
                runCatching {
                    val crewSnap = db.collection("crews").document(crewId).get().await()
                    if (crewSnap.exists() && crewSnap.getString("ownerId") != uid) {
                        db.collection("crews").document(crewId).update(
                            mapOf(
                                "memberUids" to FieldValue.arrayRemove(uid),
                                "adminUids" to FieldValue.arrayRemove(uid),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            val cleanHandle = normalizeUsernameInput(username)
            if (cleanHandle.isNotBlank()) {
                runCatching { db.collection("usernames").document(cleanHandle).delete().await() }
            }
            runCatching { db.collection("publicProfiles").document(uid).delete().await() }
            runCatching { db.collection("users").document(uid).delete().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    companion object {
        fun calculateSettlements(expenses: List<ExpenseEntity>): List<SettlementTransfer> {
            val balances = mutableMapOf<String, Double>()
            for (expense in expenses) {
                val participants = expense.splitAmong
                if (participants.isEmpty()) continue
                val share = expense.amount / participants.size
                balances[expense.paidBy] = (balances[expense.paidBy] ?: 0.0) + expense.amount
                for (person in participants) {
                    balances[person] = (balances[person] ?: 0.0) - share
                }
            }
            val debtors = balances.filter { it.value < -0.01 }
                .map { it.key to -it.value }
                .toMutableList()
            val creditors = balances.filter { it.value > 0.01 }
                .map { it.key to it.value }
                .toMutableList()

            debtors.sortByDescending { it.second }
            creditors.sortByDescending { it.second }

            val transfers = mutableListOf<SettlementTransfer>()
            var i = 0
            var j = 0
            while (i < debtors.size && j < creditors.size) {
                val (debtor, debtAmt) = debtors[i]
                val (creditor, credAmt) = creditors[j]
                val settle = min(debtAmt, credAmt)
                if (settle >= 0.01) {
                    transfers.add(SettlementTransfer(debtor, creditor, settle))
                }
                val remDebt = debtAmt - settle
                val remCred = credAmt - settle
                debtors[i] = debtor to remDebt
                creditors[j] = creditor to remCred
                if (abs(remDebt) < 0.01) i++
                if (abs(remCred) < 0.01) j++
            }
            return transfers
        }

        fun calculateAwards(
            quotes: List<QuoteEntity>,
            memories: List<MemoryEntity>,
            tracks: List<JamTrackEntity>,
            pings: List<LocationPingEntity>,
            expenses: List<ExpenseEntity>
        ): List<CrewAward> {
            val awards = mutableListOf<CrewAward>()
            quotes.groupingBy { it.speakerName }.eachCount().maxByOrNull { it.value }?.let {
                awards.add(CrewAward("Most Quotable", "💬", it.key, "${it.value} quotes"))
            }
            memories.groupingBy { it.addedBy }.eachCount().maxByOrNull { it.value }?.let {
                awards.add(CrewAward("Memory Keeper", "📸", it.key, "${it.value} pinned"))
            }
            tracks.groupingBy { it.addedBy }.eachCount().maxByOrNull { it.value }?.let {
                awards.add(CrewAward("Crew DJ", "🎧", it.key, "${it.value} tracks"))
            }
            pings.filter { it.pingKind == PingKind.HOME_SAFE }
                .groupingBy { it.friendName }.eachCount().maxByOrNull { it.value }?.let {
                    awards.add(CrewAward("Safe & Sound", "🛡️", it.key, "${it.value} check-ins"))
                }
            expenses.groupBy { it.paidBy }
                .mapValues { e -> e.value.sumOf { it.amount } }
                .maxByOrNull { it.value }?.let {
                    awards.add(CrewAward("Snack Sponsor", "🍕", it.key, "${String.format(Locale.US, "%.0f", it.value)} fronted"))
                }
            return awards
        }
    }
}
