package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.Manuscript
import com.example.data.model.PlayerPresence
import com.example.data.model.PlayerProfile
import com.example.data.model.ShowcaseBook
import com.example.data.model.SocialEvent
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class InkDreamsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Devam etmek için Google ile giriş yapmalısın.")
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(120).ifBlank { UUID.randomUUID().toString().replace("-", "") }
    }

    // --- Profile ---

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            PlayerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun createProfile(profile: PlayerProfile): Result<Unit> {
        val uid = auth.currentUser?.uid
        val docPath = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val payload = mapOf(
                "userId" to verifiedUid,
                "fullName" to profile.fullName.trim().take(50).ifBlank { "Yazar" },
                "penName" to profile.penName.trim().take(50).ifBlank { "Kalem" },
                "background" to profile.background.take(40),
                "money" to profile.money.coerceIn(0L, 100_000_000L),
                "energy" to profile.energy.coerceIn(0, 100),
                "inspiration" to profile.inspiration.coerceIn(0, 100),
                "reputation" to profile.reputation.coerceIn(0, 1_000_000),
                "readers" to profile.readers.coerceIn(0, 100_000_000),
                "posX" to profile.posX.coerceIn(-100.0, 100.0),
                "posZ" to profile.posZ.coerceIn(-100.0, 100.0),
                "facing" to profile.facing,
                "skinTone" to profile.skinTone.take(20),
                "hairStyle" to profile.hairStyle.take(30),
                "hairColor" to profile.hairColor.take(20),
                "eyeColor" to profile.eyeColor.take(20),
                "outfitStyle" to profile.outfitStyle.take(30),
                "outfitColor" to profile.outfitColor.take(20),
                "glassesOn" to profile.glassesOn,
                "ownedRing" to profile.ownedRing.take(60),
                "spouseName" to profile.spouseName.take(50),
                "spouseUid" to profile.spouseUid.take(128),
                "weddingVenue" to profile.weddingVenue.take(60),
                "lastSeenMs" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(verifiedUid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> {
        val uid = auth.currentUser?.uid
        val docPath = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val payload = fields.toMutableMap().apply {
                put("lastSeenMs", System.currentTimeMillis())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(verifiedUid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Manuscripts ---

    fun observeManuscripts(userId: String): Flow<List<Manuscript>> = flow {
        val path = "users/$userId/manuscripts"
        emitAll(
            db.collection("users").document(userId).collection("manuscripts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Manuscript::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun createManuscript(ms: Manuscript): Result<String> {
        val uid = auth.currentUser?.uid
        var docPath = "users/${uid ?: "unauthenticated"}/manuscripts"
        return try {
            val verifiedUid = requireUserId()
            val docId = sanitizeDocId("ms_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}")
            val docRef = db.collection("users").document(verifiedUid)
                .collection("manuscripts").document(docId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to verifiedUid,
                "title" to ms.title.trim().take(120).ifBlank { "İsimsiz Taslak" },
                "genre" to ms.genre.take(40).ifBlank { "Roman" },
                "synopsis" to ms.synopsis.take(1500),
                "chapterText" to ms.chapterText.take(25000),
                "wordCount" to ms.wordCount.coerceIn(0, 500_000),
                "quality" to ms.quality.coerceIn(0, 100),
                "stage" to ms.stage,
                "stageProgress" to ms.stageProgress.coerceIn(0, 100),
                "publisherMode" to ms.publisherMode,
                "publisherName" to ms.publisherName.take(80),
                "authorName" to ms.authorName.take(60).ifBlank { "Yazar" },
                "royaltyRate" to ms.royaltyRate.coerceIn(0, 100),
                "advanceAmount" to ms.advanceAmount.coerceAtLeast(0),
                "paperType" to ms.paperType.take(40),
                "bindingType" to ms.bindingType.take(40),
                "printRun" to ms.printRun.coerceIn(0, 500_000),
                "unitPrice" to ms.unitPrice.coerceIn(0, 10_000),
                "isbn" to ms.isbn.take(40),
                "bandrolCode" to ms.bandrolCode.take(40),
                "copiesSold" to ms.copiesSold.coerceAtLeast(0),
                "totalRevenue" to ms.totalRevenue.coerceAtLeast(0),
                "venueBonus" to ms.venueBonus.coerceIn(0, 50),
                "coverHex" to ms.coverHex.take(12),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateManuscript(manuscriptId: String, fields: Map<String, Any>): Result<Unit> {
        val uid = auth.currentUser?.uid
        val docPath = "users/${uid ?: "unauthenticated"}/manuscripts/$manuscriptId"
        return try {
            val verifiedUid = requireUserId()
            require(manuscriptId.isNotBlank()) { "Manuscript ID boş olamaz." }
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(verifiedUid)
                .collection("manuscripts").document(manuscriptId)
                .update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Live Online Presence ---

    fun observeOnlinePresence(currentUid: String): Flow<List<PlayerPresence>> = flow {
        val path = "presence"
        emitAll(
            db.collection("presence")
                .whereEqualTo("onlineActive", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PlayerPresence::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, currentUid)
                    throw error
                }
        )
    }

    suspend fun upsertPresence(presence: PlayerPresence): Result<Unit> {
        val uid = auth.currentUser?.uid
        val docPath = "presence/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val payload = mapOf(
                "userId" to verifiedUid,
                "penName" to presence.penName.trim().take(50).ifBlank { "Yazar" },
                "onlineActive" to presence.onlineActive,
                "posX" to presence.posX.coerceIn(-100.0, 100.0),
                "posZ" to presence.posZ.coerceIn(-100.0, 100.0),
                "facing" to presence.facing,
                "venueName" to presence.venueName.take(60),
                "seatedTyping" to presence.seatedTyping,
                "skinTone" to presence.skinTone.take(20),
                "hairStyle" to presence.hairStyle.take(30),
                "hairColor" to presence.hairColor.take(20),
                "outfitStyle" to presence.outfitStyle.take(30),
                "outfitColor" to presence.outfitColor.take(20),
                "glassesOn" to presence.glassesOn,
                "spouseName" to presence.spouseName.take(50),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("presence").document(verifiedUid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Public District Chat ---

    fun observeChatMessages(currentUid: String): Flow<List<ChatMessage>> = flow {
        val path = "chat_messages"
        emitAll(
            db.collection("chat_messages")
                .whereEqualTo("channelId", "moda_square")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.seconds ?: 0L }.takeLast(45)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, currentUid)
                    throw error
                }
        )
    }

    suspend fun sendChatMessage(senderName: String, text: String, kind: String = "CHAT"): Result<Unit> {
        val docPath = "chat_messages"
        return try {
            val verifiedUid = requireUserId()
            val trimmed = text.trim().take(280)
            require(trimmed.isNotEmpty()) { "Mesaj boş olamaz." }
            val docId = sanitizeDocId("msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}")
            val payload = mapOf(
                "channelId" to "moda_square",
                "senderId" to verifiedUid,
                "senderName" to senderName.trim().take(50).ifBlank { "Yazar" },
                "text" to trimmed,
                "messageKind" to kind,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("chat_messages").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- Social Events (Friends, Coffee, Marriage) ---

    fun observeSocialEvents(userId: String): Flow<List<SocialEvent>> = flow {
        val path = "social_events"
        emitAll(
            db.collection("social_events")
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SocialEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun createSocialEvent(
        fromName: String,
        toUid: String,
        toName: String,
        eventType: String,
        ringName: String = "",
        venueName: String = "",
        note: String = ""
    ): Result<Unit> {
        val docPath = "social_events"
        return try {
            val verifiedUid = requireUserId()
            require(toUid.isNotBlank() && toUid != verifiedUid) { "Geçerli bir oyuncu seçmelisin." }
            val docId = sanitizeDocId("ev_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}")
            val payload = mapOf(
                "fromUid" to verifiedUid,
                "fromName" to fromName.trim().take(50).ifBlank { "Yazar" },
                "toUid" to toUid.take(128),
                "toName" to toName.trim().take(50).ifBlank { "Yazar" },
                "participantUids" to listOf(verifiedUid, toUid.take(128)),
                "eventType" to eventType,
                "status" to "PENDING",
                "ringName" to ringName.take(60),
                "venueName" to venueName.take(60),
                "note" to note.take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("social_events").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun respondToSocialEvent(eventId: String, accept: Boolean): Result<Unit> {
        val docPath = "social_events/$eventId"
        return try {
            requireUserId()
            require(eventId.isNotBlank())
            val newStatus = if (accept) "ACCEPTED" else "DECLINED"
            db.collection("social_events").document(eventId)
                .update(
                    mapOf(
                        "status" to newStatus,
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

    // --- Online Bookstore Showcase ---

    fun observeShowcaseBooks(currentUid: String): Flow<List<ShowcaseBook>> = flow {
        val path = "showcase_books"
        emitAll(
            db.collection("showcase_books")
                .whereEqualTo("listedActive", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ShowcaseBook::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.copiesSold }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, currentUid)
                    throw error
                }
        )
    }

    suspend fun publishToShowcase(ms: Manuscript): Result<Unit> {
        val docPath = "showcase_books/${ms.id}"
        return try {
            val verifiedUid = requireUserId()
            val bookId = sanitizeDocId("bk_${ms.id}")
            val payload = mapOf(
                "userId" to verifiedUid,
                "title" to ms.title.trim().take(120).ifBlank { "Yeni Kitap" },
                "authorName" to ms.authorName.trim().take(60).ifBlank { "Yazar" },
                "publisherName" to ms.publisherName.trim().take(80).ifBlank { "Bağımsız Basım" },
                "genre" to ms.genre.take(40).ifBlank { "Roman" },
                "synopsis" to ms.synopsis.take(500),
                "isbn" to ms.isbn.take(40),
                "quality" to ms.quality.coerceIn(0, 100),
                "unitPrice" to ms.unitPrice.coerceIn(0, 10_000),
                "copiesSold" to ms.copiesSold.coerceAtLeast(0),
                "listedActive" to true,
                "coverHex" to ms.coverHex.take(12),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("showcase_books").document(bookId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
