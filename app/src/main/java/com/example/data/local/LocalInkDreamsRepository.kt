package com.example.data.local

import android.content.Context
import com.example.data.model.ChatMessage
import com.example.data.model.FurnitureKind
import com.example.data.model.LiteraryBackground
import com.example.data.model.LocalAccountSummary
import com.example.data.model.Manuscript
import com.example.data.model.PlacedFurniture
import com.example.data.model.PlayerPresence
import com.example.data.model.PlayerProfile
import com.example.data.model.SIGNABLE_AUTHORS
import com.example.data.model.ShowcaseBook
import com.example.data.model.SocialEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

class LocalInkDreamsRepository(
    private val dao: InkDreamsDao
) {
    constructor(context: Context) : this(InkDreamsDatabase.getInstance(context).dao())

    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // --- Session & In-Game Accounts ---

    fun observeActiveUserId(): Flow<String?> = dao.observeActiveUserId()

    fun observeSavedAccounts(): Flow<List<LocalAccountSummary>> =
        combine(dao.observeAccounts(), dao.observeAllProfiles()) { accounts, profiles ->
            val profileByUid = profiles.associateBy { it.userId }
            accounts.map { acc ->
                val p = profileByUid[acc.userId]
                val bgLabel = p?.let {
                    LiteraryBackground.entries.firstOrNull { bg -> bg.name == it.background }?.label ?: ""
                } ?: ""
                LocalAccountSummary(
                    userId = acc.userId,
                    username = acc.username,
                    displayName = acc.displayName,
                    penName = p?.penName ?: acc.displayName,
                    backgroundLabel = bgLabel,
                    money = p?.money ?: 0L,
                    reputation = p?.reputation ?: 0,
                    hasProfile = p != null,
                    isQuickGuest = acc.isQuickGuest
                )
            }
        }

    suspend fun loginInGame(username: String, password: String): Result<String> {
        return try {
            ensureWorldSeeded()
            val cleanUser = normalizeUsername(username)
            if (cleanUser.length < 3) {
                return Result.failure(IllegalArgumentException("Kullanıcı adı en az 3 karakter olmalıdır."))
            }
            val account = dao.getAccountByUsername(cleanUser)
                ?: return Result.failure(IllegalArgumentException("Bu kullanıcı adıyla kayıtlı bir yazar bulunamadı."))

            if (!account.isQuickGuest) {
                if (password.isBlank()) {
                    return Result.failure(IllegalArgumentException("Lütfen şifreni gir."))
                }
                val candidateHash = hashPassword(password, account.salt)
                if (candidateHash != account.passwordHash) {
                    return Result.failure(IllegalArgumentException("Şifre hatalı. Tekrar dene."))
                }
            }
            dao.setActiveSession(ActiveSessionEntity(id = 1, activeUserId = account.userId))
            Result.success(account.userId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registerInGame(
        username: String,
        displayName: String,
        password: String
    ): Result<String> {
        return try {
            ensureWorldSeeded()
            val cleanUser = normalizeUsername(username)
            if (cleanUser.length < 3) {
                return Result.failure(IllegalArgumentException("Kullanıcı adı en az 3 karakter olmalıdır."))
            }
            if (password.length < 4) {
                return Result.failure(IllegalArgumentException("Şifre en az 4 karakter olmalıdır."))
            }
            val existing = dao.getAccountByUsername(cleanUser)
            if (existing != null) {
                return Result.failure(IllegalArgumentException("Bu kullanıcı adı zaten alınmış. Giriş sekmesini kullan."))
            }
            val uid = "usr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val salt = generateSalt()
            val account = LocalAccountEntity(
                userId = uid,
                username = cleanUser,
                displayName = displayName.trim().take(40).ifBlank { username.trim().take(40) },
                passwordHash = hashPassword(password, salt),
                salt = salt,
                isQuickGuest = false,
                createdAtMs = System.currentTimeMillis()
            )
            dao.upsertAccount(account)
            dao.setActiveSession(ActiveSessionEntity(id = 1, activeUserId = uid))
            Result.success(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun quickStartGuest(): Result<String> {
        return try {
            ensureWorldSeeded()
            val suffix = (100..999).random()
            val username = "yazar$suffix"
            val uid = "gst_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val account = LocalAccountEntity(
                userId = uid,
                username = username,
                displayName = "Moda Yazarı",
                passwordHash = "",
                salt = "",
                isQuickGuest = true,
                createdAtMs = System.currentTimeMillis()
            )
            dao.upsertAccount(account)
            dao.setActiveSession(ActiveSessionEntity(id = 1, activeUserId = uid))
            Result.success(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginQuickSavedAccount(userId: String): Result<String> {
        return try {
            ensureWorldSeeded()
            val account = dao.getAccountById(userId)
                ?: return Result.failure(IllegalArgumentException("Kayıtlı hesap bulunamadı."))
            dao.setActiveSession(ActiveSessionEntity(id = 1, activeUserId = account.userId))
            Result.success(account.userId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signOut() {
        dao.setActiveSession(ActiveSessionEntity(id = 1, activeUserId = null))
    }

    // --- World Seeding (Local Istanbul Authors, Chat, Showcase) ---

    suspend fun ensureWorldSeeded() {
        val now = System.currentTimeMillis()
        if (dao.countPresences() == 0) {
            val npcPresences = listOf(
                PlayerPresenceEntity(
                    userId = "npc_defne",
                    penName = "Defne Karahan",
                    onlineActive = true,
                    posX = 13.8,
                    posZ = -7.4,
                    facing = 0.2,
                    venueName = "Bahariye Kahve Evi",
                    seatedTyping = true,
                    skinTone = "#F2D2B6",
                    hairStyle = "LONG",
                    hairColor = "#3B281E",
                    outfitStyle = "TRENCH",
                    outfitColor = "#2F6E7E",
                    glassesOn = true,
                    spouseName = "",
                    updatedAtMs = now
                ),
                PlayerPresenceEntity(
                    userId = "npc_mert",
                    penName = "Mert Özdemir",
                    onlineActive = true,
                    posX = -6.8,
                    posZ = -7.8,
                    facing = 2.9,
                    venueName = "Moda Halk Kütüphanesi",
                    seatedTyping = true,
                    skinTone = "#E4B896",
                    hairStyle = "SHORT",
                    hairColor = "#1E1A18",
                    outfitStyle = "SWEATER",
                    outfitColor = "#A84A35",
                    glassesOn = false,
                    spouseName = "",
                    updatedAtMs = now
                ),
                PlayerPresenceEntity(
                    userId = "npc_zeynep",
                    penName = "Zeynep Arslan",
                    onlineActive = true,
                    posX = -0.8,
                    posZ = 18.5,
                    facing = 0.0,
                    venueName = "Evlilik İskelesi",
                    seatedTyping = false,
                    skinTone = "#F2D2B6",
                    hairStyle = "BUN",
                    hairColor = "#6B432A",
                    outfitStyle = "BLAZER",
                    outfitColor = "#4F6F61",
                    glassesOn = true,
                    spouseName = "",
                    updatedAtMs = now
                ),
                PlayerPresenceEntity(
                    userId = "npc_caner",
                    penName = "Caner Demirtaş",
                    onlineActive = true,
                    posX = 25.4,
                    posZ = -25.8,
                    facing = -0.4,
                    venueName = "Aslıhan Sahaflar Çarşısı",
                    seatedTyping = false,
                    skinTone = "#D29B72",
                    hairStyle = "CURLY",
                    hairColor = "#2C1E1A",
                    outfitStyle = "JACKET",
                    outfitColor = "#8E5C3E",
                    glassesOn = false,
                    spouseName = "",
                    updatedAtMs = now
                )
            )
            npcPresences.forEach { dao.upsertPresence(it) }
        }

        if (dao.countChatMessages() == 0) {
            dao.insertChatMessage(
                ChatMessageEntity(
                    id = "seed_msg_1",
                    channelId = "moda_square",
                    senderId = "npc_defne",
                    senderName = "Defne Karahan",
                    text = "Bahariye Kahve Evi'nde filtre kahve taze demlendi, yeni bölüm yazan var mı?",
                    messageKind = "CHAT",
                    createdAtMs = now - 180_000L
                )
            )
            dao.insertChatMessage(
                ChatMessageEntity(
                    id = "seed_msg_2",
                    channelId = "moda_square",
                    senderId = "npc_caner",
                    senderName = "Caner Demirtaş",
                    text = "Cağaloğlu Matbaası'ndan sıcak baskı kokusu geliyor; bugün yeni kitaplar bandrol alıyor.",
                    messageKind = "CHAT",
                    createdAtMs = now - 95_000L
                )
            )
            dao.insertChatMessage(
                ChatMessageEntity(
                    id = "seed_msg_3",
                    channelId = "moda_square",
                    senderId = "npc_zeynep",
                    senderName = "Zeynep Arslan",
                    text = "Kadıköy İskelesi'nde akşam güneşi harika, ilham arayanlara duyurulur.",
                    messageKind = "CHAT",
                    createdAtMs = now - 35_000L
                )
            )
        }

        if (dao.countShowcaseBooks() == 0) {
            SIGNABLE_AUTHORS.forEachIndexed { idx, author ->
                dao.upsertShowcaseBook(
                    ShowcaseBookEntity(
                        id = "seed_book_$idx",
                        userId = "npc_seed_$idx",
                        title = author.bookTitle,
                        authorName = author.name,
                        publisherName = "Pera Edebiyat",
                        genre = author.genre,
                        synopsis = author.synopsis,
                        isbn = "978-625-412-0${idx + 1}-${idx + 3}",
                        quality = author.quality,
                        unitPrice = 215 + idx * 15,
                        copiesSold = 480 - idx * 70,
                        listedActive = true,
                        coverHex = author.coverHex,
                        createdAtMs = now - 500_000L,
                        updatedAtMs = now
                    )
                )
            }
        }
    }

    // --- Profile ---

    fun observeProfile(userId: String): Flow<PlayerProfile?> =
        dao.observeProfile(userId).map { it?.toModel() }

    suspend fun createProfile(profile: PlayerProfile): Result<Unit> {
        return try {
            ensureWorldSeeded()
            val now = System.currentTimeMillis()
            val sanitized = profile.copy(
                id = profile.userId,
                fullName = profile.fullName.trim().take(50).ifBlank { "Yazar" },
                penName = profile.penName.trim().take(50).ifBlank { "Kalem" },
                lastSeenMs = now,
                createdAtMs = now,
                updatedAtMs = now
            )
            dao.upsertProfile(sanitized.toEntity(now))
            ensureStarterHomeSeeded(sanitized.userId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ensureStarterHomeSeeded(userId: String) {
        if (dao.countHomeFurniture(userId) > 0) return
        val now = System.currentTimeMillis()
        val starters = listOf(
            PlacedFurniture("home_desk_$userId", userId, FurnitureKind.DESK, gridX = 1, gridZ = 0, rotationQuarter = 0),
            PlacedFurniture("home_bed_$userId", userId, FurnitureKind.BED, gridX = 4, gridZ = 0, rotationQuarter = 0),
            PlacedFurniture("home_lamp_$userId", userId, FurnitureKind.LAMP, gridX = 0, gridZ = 0, rotationQuarter = 0),
            PlacedFurniture("home_plant_$userId", userId, FurnitureKind.PLANT, gridX = 5, gridZ = 2, rotationQuarter = 0)
        )
        starters.forEach { dao.upsertHomeFurniture(it.toEntity(now)) }
    }

    fun observeHomeFurniture(userId: String): Flow<List<PlacedFurniture>> =
        dao.observeHomeFurniture(userId).map { list -> list.map { it.toModel() } }

    suspend fun upsertHomeFurniture(item: PlacedFurniture): Result<Unit> {
        return try {
            dao.upsertHomeFurniture(item.toEntity())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteHomeFurniture(itemId: String): Result<Unit> {
        return try {
            dao.deleteHomeFurniture(itemId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(userId: String, fields: Map<String, Any>): Result<Unit> {
        return try {
            val current = dao.getProfile(userId)
                ?: return Result.failure(IllegalStateException("Yazar profili bulunamadı."))
            val now = System.currentTimeMillis()
            val updated = current.copy(
                money = (fields["money"] as? Number)?.toLong()?.coerceIn(0L, 100_000_000L) ?: current.money,
                energy = (fields["energy"] as? Number)?.toInt()?.coerceIn(0, 100) ?: current.energy,
                inspiration = (fields["inspiration"] as? Number)?.toInt()?.coerceIn(0, 100) ?: current.inspiration,
                hygiene = (fields["hygiene"] as? Number)?.toInt()?.coerceIn(0, 100) ?: current.hygiene,
                funNeed = (fields["funNeed"] as? Number)?.toInt()?.coerceIn(0, 100) ?: current.funNeed,
                socialNeed = (fields["socialNeed"] as? Number)?.toInt()?.coerceIn(0, 100) ?: current.socialNeed,
                reputation = (fields["reputation"] as? Number)?.toInt()?.coerceIn(0, 1_000_000) ?: current.reputation,
                readers = (fields["readers"] as? Number)?.toInt()?.coerceIn(0, 100_000_000) ?: current.readers,
                ownedRing = (fields["ownedRing"] as? String)?.take(60) ?: current.ownedRing,
                spouseName = (fields["spouseName"] as? String)?.take(50) ?: current.spouseName,
                spouseUid = (fields["spouseUid"] as? String)?.take(128) ?: current.spouseUid,
                weddingVenue = (fields["weddingVenue"] as? String)?.take(60) ?: current.weddingVenue,
                homeFloorStyle = (fields["homeFloorStyle"] as? String)?.take(40) ?: current.homeFloorStyle,
                homeWallStyle = (fields["homeWallStyle"] as? String)?.take(40) ?: current.homeWallStyle,
                homeTier = (fields["homeTier"] as? Number)?.toInt()?.coerceIn(1, 3) ?: current.homeTier,
                posX = (fields["posX"] as? Number)?.toDouble() ?: current.posX,
                posZ = (fields["posZ"] as? Number)?.toDouble() ?: current.posZ,
                facing = (fields["facing"] as? Number)?.toDouble() ?: current.facing,
                lastSeenMs = now,
                updatedAtMs = now
            )
            dao.upsertProfile(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Manuscripts ---

    fun observeManuscripts(userId: String): Flow<List<Manuscript>> =
        dao.observeManuscripts(userId).map { list -> list.map { it.toModel() } }

    suspend fun createManuscript(ms: Manuscript): Result<String> {
        return try {
            val docId = "ms_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
            val now = System.currentTimeMillis()
            dao.upsertManuscript(ms.toEntity(docId = docId, uid = ms.userId, now = now))
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateManuscript(manuscriptId: String, fields: Map<String, Any>): Result<Unit> {
        return try {
            val current = dao.getManuscript(manuscriptId)
                ?: return Result.failure(IllegalArgumentException("Taslak bulunamadı."))
            val now = System.currentTimeMillis()
            val updated = current.copy(
                title = (fields["title"] as? String)?.trim()?.take(120)?.ifBlank { current.title } ?: current.title,
                chapterText = (fields["chapterText"] as? String)?.take(25000) ?: current.chapterText,
                wordCount = (fields["wordCount"] as? Number)?.toInt()?.coerceIn(0, 500_000) ?: current.wordCount,
                quality = (fields["quality"] as? Number)?.toInt()?.coerceIn(0, 100) ?: current.quality,
                venueBonus = (fields["venueBonus"] as? Number)?.toInt()?.coerceIn(0, 50) ?: current.venueBonus,
                publisherMode = (fields["publisherMode"] as? String) ?: current.publisherMode,
                publisherName = (fields["publisherName"] as? String)?.take(80) ?: current.publisherName,
                royaltyRate = (fields["royaltyRate"] as? Number)?.toInt()?.coerceIn(0, 100) ?: current.royaltyRate,
                advanceAmount = (fields["advanceAmount"] as? Number)?.toInt()?.coerceAtLeast(0) ?: current.advanceAmount,
                paperType = (fields["paperType"] as? String)?.take(40) ?: current.paperType,
                bindingType = (fields["bindingType"] as? String)?.take(40) ?: current.bindingType,
                printRun = (fields["printRun"] as? Number)?.toInt()?.coerceIn(0, 500_000) ?: current.printRun,
                unitPrice = (fields["unitPrice"] as? Number)?.toInt()?.coerceIn(0, 10_000) ?: current.unitPrice,
                isbn = (fields["isbn"] as? String)?.take(40) ?: current.isbn,
                bandrolCode = (fields["bandrolCode"] as? String)?.take(40) ?: current.bandrolCode,
                stage = (fields["stage"] as? String) ?: current.stage,
                stageProgress = (fields["stageProgress"] as? Number)?.toInt()?.coerceIn(0, 100) ?: current.stageProgress,
                copiesSold = (fields["copiesSold"] as? Number)?.toInt()?.coerceAtLeast(0) ?: current.copiesSold,
                totalRevenue = (fields["totalRevenue"] as? Number)?.toInt()?.coerceAtLeast(0) ?: current.totalRevenue,
                updatedAtMs = now
            )
            dao.upsertManuscript(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Presence ---

    fun observeOnlinePresence(): Flow<List<PlayerPresence>> =
        dao.observeOnlinePresences().map { list -> list.map { it.toModel() } }

    suspend fun upsertPresence(presence: PlayerPresence): Result<Unit> {
        return try {
            dao.upsertPresence(presence.toEntity())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Chat ---

    fun observeChatMessages(): Flow<List<ChatMessage>> =
        dao.observeChatMessages("moda_square").map { list -> list.map { it.toModel() }.takeLast(45) }

    suspend fun sendChatMessage(
        senderId: String,
        senderName: String,
        text: String,
        kind: String = "CHAT"
    ): Result<Unit> {
        return try {
            val trimmed = text.trim().take(280)
            require(trimmed.isNotEmpty()) { "Mesaj boş olamaz." }
            val now = System.currentTimeMillis()
            val msgId = "msg_${now}_${UUID.randomUUID().toString().take(6)}"
            dao.insertChatMessage(
                ChatMessageEntity(
                    id = msgId,
                    channelId = "moda_square",
                    senderId = senderId,
                    senderName = senderName.trim().take(50).ifBlank { "Yazar" },
                    text = trimmed,
                    messageKind = kind,
                    createdAtMs = now
                )
            )
            if (kind == "CHAT") {
                scheduleNpcChatReply(senderName, trimmed)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun scheduleNpcChatReply(playerName: String, message: String) {
        backgroundScope.launch {
            delay(1300L)
            val lower = message.lowercase()
            val (npcId, npcName, reply) = when {
                lower.contains("kahve") || lower.contains("çay") || lower.contains("bahariye") ->
                    Triple("npc_defne", "Defne Karahan", "$playerName, Bahariye'de pencere kenarında bir masa boşaldı; kalemini kap gel!")
                lower.contains("kitap") || lower.contains("baskı") || lower.contains("roman") || lower.contains("taslak") ->
                    Triple("npc_mert", "Mert Özdemir", "Harika ilerliyor $playerName! Taslağını tamamladığında Cağaloğlu'nda kapağına mutlaka bakalım.")
                lower.contains("galata") || lower.contains("sahaf") || lower.contains("vapur") ->
                    Triple("npc_caner", "Caner Demirtaş", "Vapur iskelesinden Galata'ya geçerken Aslıhan Sahaflar'a uğramayı unutma $playerName.")
                else ->
                    Triple("npc_zeynep", "Zeynep Arslan", "Hoş sohbetler $playerName! Moda sokaklarında bugün ilham çok yüksek.")
            }
            val now = System.currentTimeMillis()
            dao.insertChatMessage(
                ChatMessageEntity(
                    id = "npc_msg_${now}_${UUID.randomUUID().toString().take(4)}",
                    channelId = "moda_square",
                    senderId = npcId,
                    senderName = npcName,
                    text = reply,
                    messageKind = "CHAT",
                    createdAtMs = now
                )
            )
        }
    }

    // --- Social Events (Friends, Coffee, Marriage) ---

    fun observeSocialEvents(userId: String): Flow<List<SocialEvent>> =
        dao.observeSocialEvents(userId).map { list -> list.map { it.toModel() } }

    suspend fun createSocialEvent(
        fromUid: String,
        fromName: String,
        toUid: String,
        toName: String,
        eventType: String,
        ringName: String = "",
        venueName: String = "",
        note: String = ""
    ): Result<Unit> {
        return try {
            require(toUid.isNotBlank() && toUid != fromUid) { "Geçerli bir yazar seçmelisin." }
            val now = System.currentTimeMillis()
            val evId = "ev_${now}_${UUID.randomUUID().toString().take(6)}"
            val event = SocialEventEntity(
                id = evId,
                fromUid = fromUid,
                fromName = fromName.trim().take(50).ifBlank { "Yazar" },
                toUid = toUid,
                toName = toName.trim().take(50).ifBlank { "Yazar" },
                eventType = eventType,
                status = "PENDING",
                ringName = ringName.take(60),
                venueName = venueName.take(60),
                note = note.take(200),
                createdAtMs = now,
                updatedAtMs = now
            )
            dao.upsertSocialEvent(event)

            if (toUid.startsWith("npc_")) {
                scheduleNpcSocialResponse(event)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun scheduleNpcSocialResponse(ev: SocialEventEntity) {
        backgroundScope.launch {
            delay(1400L)
            val now = System.currentTimeMillis()
            dao.upsertSocialEvent(ev.copy(status = "ACCEPTED", updatedAtMs = now))

            when (ev.eventType) {
                "FRIEND_REQUEST" -> {
                    dao.insertChatMessage(
                        ChatMessageEntity(
                            id = "npc_soc_${now}_${UUID.randomUUID().toString().take(4)}",
                            channelId = "moda_square",
                            senderId = ev.toUid,
                            senderName = ev.toName,
                            text = "${ev.fromName} ile artık edebiyat dostuyuz! Moda'da buluşalım.",
                            messageKind = "CHAT",
                            createdAtMs = now
                        )
                    )
                }
                "COFFEE_GIFT" -> {
                    dao.insertChatMessage(
                        ChatMessageEntity(
                            id = "npc_soc_${now}_${UUID.randomUUID().toString().take(4)}",
                            channelId = "moda_square",
                            senderId = ev.toUid,
                            senderName = ev.toName,
                            text = "Kahve için çok teşekkürler ${ev.fromName}! ☕ İlhamım yerine geldi.",
                            messageKind = "COFFEE",
                            createdAtMs = now
                        )
                    )
                }
                "MARRIAGE_PROPOSAL" -> {
                    val profile = dao.getProfile(ev.fromUid)
                    if (profile != null && profile.spouseName.isBlank()) {
                        dao.upsertProfile(
                            profile.copy(
                                spouseName = ev.toName,
                                spouseUid = ev.toUid,
                                weddingVenue = ev.venueName,
                                reputation = profile.reputation + 15,
                                updatedAtMs = now
                            )
                        )
                    }
                    dao.getPresence(ev.toUid)?.let { npcPresence ->
                        dao.upsertPresence(
                            npcPresence.copy(
                                spouseName = ev.fromName,
                                updatedAtMs = now
                            )
                        )
                    }
                    dao.insertChatMessage(
                        ChatMessageEntity(
                            id = "npc_wed_${now}_${UUID.randomUUID().toString().take(4)}",
                            channelId = "moda_square",
                            senderId = ev.toUid,
                            senderName = ev.toName,
                            text = "Evet! ${ev.fromName} ile ${ev.venueName} önünde hayatlarımızı birleştirdik! 💍💐",
                            messageKind = "WEDDING",
                            createdAtMs = now
                        )
                    )
                }
            }
        }
    }

    suspend fun respondToSocialEvent(eventId: String, accept: Boolean): Result<Unit> {
        return try {
            val current = dao.getSocialEvent(eventId)
                ?: return Result.failure(IllegalArgumentException("Etkinlik bulunamadı."))
            val newStatus = if (accept) "ACCEPTED" else "DECLINED"
            dao.upsertSocialEvent(
                current.copy(status = newStatus, updatedAtMs = System.currentTimeMillis())
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Showcase Books ---

    fun observeShowcaseBooks(): Flow<List<ShowcaseBook>> =
        dao.observeShowcaseBooks().map { list -> list.map { it.toModel() } }

    suspend fun publishToShowcase(ms: Manuscript): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val bookId = "bk_${ms.id}"
            dao.upsertShowcaseBook(
                ShowcaseBookEntity(
                    id = bookId,
                    userId = ms.userId,
                    title = ms.title.trim().take(120).ifBlank { "Yeni Kitap" },
                    authorName = ms.authorName.trim().take(60).ifBlank { "Yazar" },
                    publisherName = ms.publisherName.trim().take(80).ifBlank { "Bağımsız Basım" },
                    genre = ms.genre.take(40).ifBlank { "Roman" },
                    synopsis = ms.synopsis.take(500),
                    isbn = ms.isbn.take(40),
                    quality = ms.quality.coerceIn(0, 100),
                    unitPrice = ms.unitPrice.coerceIn(0, 10_000),
                    copiesSold = ms.copiesSold.coerceAtLeast(0),
                    listedActive = true,
                    coverHex = ms.coverHex.take(12),
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Helpers ---

    private fun normalizeUsername(raw: String): String =
        raw.trim().lowercase().replace(Regex("\\s+"), "_")

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }
}
