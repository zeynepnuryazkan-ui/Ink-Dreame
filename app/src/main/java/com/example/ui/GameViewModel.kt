package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalInkDreamsRepository
import com.example.data.model.ChatMessage
import com.example.data.model.FurnitureKind
import com.example.data.model.GameToast
import com.example.data.model.HOME_LOT_CENTER_X
import com.example.data.model.HOME_LOT_CENTER_Z
import com.example.data.model.HomeFloorStyle
import com.example.data.model.HomeWallStyle
import com.example.data.model.IstanbulDistrict
import com.example.data.model.LiteraryBackground
import com.example.data.model.Manuscript
import com.example.data.model.OfflineSummary
import com.example.data.model.PedestrianState
import com.example.data.model.PlacedFurniture
import com.example.data.model.PlayerPresence
import com.example.data.model.PlayerProfile
import com.example.data.model.PublisherHouse
import com.example.data.model.PublisherMode
import com.example.data.model.PublishingStage
import com.example.data.model.RingOption
import com.example.data.model.ShowcaseBook
import com.example.data.model.SignableAuthor
import com.example.data.model.SimSpeed
import com.example.data.model.SocialEvent
import com.example.data.model.TimeMood
import com.example.data.model.VehicleKind
import com.example.data.model.VehicleState
import com.example.data.model.VenueId
import com.example.data.model.WorldTapTarget
import com.example.data.model.districtAt
import com.example.data.model.homeGridToWorld
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data object NeedsCharacterCreation : ProfileUiState
    data class Ready(val profile: PlayerProfile) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}

enum class ActivePanel {
    NONE, WRITING_DESK, PUBLISHING, SOCIAL, MAP, SHOWCASE, JEWELER
}

class GameViewModel(
    private val repository: LocalInkDreamsRepository,
    val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<ProfileUiState> = repository.observeProfile(currentUserId)
        .map<PlayerProfile?, ProfileUiState> { profile ->
            if (profile == null) ProfileUiState.NeedsCharacterCreation
            else ProfileUiState.Ready(profile)
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Profile flow error", error)
            emit(ProfileUiState.Error(error.message ?: "Profil yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ProfileUiState.Loading)

    val manuscripts: StateFlow<List<Manuscript>> = repository.observeManuscripts(currentUserId)
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Manuscripts flow error", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val onlinePlayers: StateFlow<List<PlayerPresence>> = repository.observeOnlinePresence()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Presence flow error", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chatMessages: StateFlow<List<ChatMessage>> = repository.observeChatMessages()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Chat flow error", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val socialEvents: StateFlow<List<SocialEvent>> = repository.observeSocialEvents(currentUserId)
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Social flow error", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val showcaseBooks: StateFlow<List<ShowcaseBook>> = repository.observeShowcaseBooks()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Showcase flow error", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val homeFurniture: StateFlow<List<PlacedFurniture>> = repository.observeHomeFurniture(currentUserId)
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Furniture flow error", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isCreatingCharacter = MutableStateFlow(false)
    val isCreatingCharacter = _isCreatingCharacter.asStateFlow()

    private val _creatorError = MutableStateFlow<String?>(null)
    val creatorError = _creatorError.asStateFlow()

    // Live world state
    private val _playerX = MutableStateFlow(-16f)
    val playerX = _playerX.asStateFlow()

    private val _playerZ = MutableStateFlow(-5.5f)
    val playerZ = _playerZ.asStateFlow()

    private val _playerFacing = MutableStateFlow(0f)
    val playerFacing = _playerFacing.asStateFlow()

    private val _isMoving = MutableStateFlow(false)
    val isMoving = _isMoving.asStateFlow()

    private val _isSprinting = MutableStateFlow(false)
    val isSprinting = _isSprinting.asStateFlow()

    private val _isSeated = MutableStateFlow(false)
    val isSeated = _isSeated.asStateFlow()

    private val _typingPulse = MutableStateFlow(0f)
    val typingPulse = _typingPulse.asStateFlow()

    private val _cameraYaw = MutableStateFlow(0f)
    val cameraYaw = _cameraYaw.asStateFlow()

    private val _cameraZoom = MutableStateFlow(1.0f)
    val cameraZoom = _cameraZoom.asStateFlow()

    private val _worldTime = MutableStateFlow(0f)
    val worldTime = _worldTime.asStateFlow()

    private val _timeMood = MutableStateFlow(TimeMood.GOLDEN)
    val timeMood = _timeMood.asStateFlow()

    private val _currentDistrict = MutableStateFlow(IstanbulDistrict.MODA_BAHARIYE)
    val currentDistrict = _currentDistrict.asStateFlow()

    private val _districtBanner = MutableStateFlow<IstanbulDistrict?>(null)
    val districtBanner = _districtBanner.asStateFlow()

    private val _gpsTargetVenue = MutableStateFlow<VenueId?>(null)
    val gpsTargetVenue = _gpsTargetVenue.asStateFlow()

    private val _nearestVenue = MutableStateFlow<VenueId?>(VenueId.STUDIO)
    val nearestVenue = _nearestVenue.asStateFlow()

    private val _activePanel = MutableStateFlow(ActivePanel.NONE)
    val activePanel = _activePanel.asStateFlow()

    private val _publishingInitialTab = MutableStateFlow(0)
    val publishingInitialTab = _publishingInitialTab.asStateFlow()

    private val _activeDeskVenue = MutableStateFlow(VenueId.STUDIO)
    val activeDeskVenue = _activeDeskVenue.asStateFlow()

    private val _activeManuscript = MutableStateFlow<Manuscript?>(null)
    val activeManuscript = _activeManuscript.asStateFlow()

    private val _offlineSummary = MutableStateFlow<OfflineSummary?>(null)
    val offlineSummary = _offlineSummary.asStateFlow()

    private val _toast = MutableStateFlow<GameToast?>(null)
    val toast = _toast.asStateFlow()

    // Sims 4 Build/Buy, Needs, Speed & Pie-Menu states
    private val _simSpeed = MutableStateFlow(SimSpeed.NORMAL)
    val simSpeed = _simSpeed.asStateFlow()

    private val _isBuildMode = MutableStateFlow(false)
    val isBuildMode = _isBuildMode.asStateFlow()

    private val _selectedBuildKind = MutableStateFlow(FurnitureKind.SOFA)
    val selectedBuildKind = _selectedBuildKind.asStateFlow()

    private val _buildRotation = MutableStateFlow(0)
    val buildRotation = _buildRotation.asStateFlow()

    private val _selectedFurnitureId = MutableStateFlow<String?>(null)
    val selectedFurnitureId = _selectedFurnitureId.asStateFlow()

    private val _worldTapTarget = MutableStateFlow<WorldTapTarget?>(null)
    val worldTapTarget = _worldTapTarget.asStateFlow()

    private val _nearestFurniture = MutableStateFlow<PlacedFurniture?>(null)
    val nearestFurniture = _nearestFurniture.asStateFlow()

    private val _showNeedsPopover = MutableStateFlow(false)
    val showNeedsPopover = _showNeedsPopover.asStateFlow()

    val vehicles = listOf(
        VehicleState(1, VehicleKind.TAXI, -28f, -1.0f, -60f, 60f, 1f, 9.2f, "#F2BE22"),
        VehicleState(2, VehicleKind.TAXI, 24f, -3.2f, -60f, 60f, -1f, 10.6f, "#F2BE22"),
        VehicleState(3, VehicleKind.VAN, -4f, -0.8f, -60f, 60f, 1f, 7.0f, "#E6E9ED"),
        VehicleState(4, VehicleKind.TRAM, -38f, -21.0f, -62f, 62f, 1f, 6.2f, "#C0392B"),
        VehicleState(5, VehicleKind.FERRY, -16f, 32.5f, -72f, 72f, 1f, 3.6f, "#FAF6EE")
    )

    val pedestrians = listOf(
        PedestrianState(1, -24f, 2.2f, -46f, 18f, 1f, 2.1f, "#2C1E1A", "#4F6F61", "#E4B896"),
        PedestrianState(2, 8f, 3.6f, -18f, 36f, -1f, 1.8f, "#6B432A", "#2F6E7E", "#F2D2B6"),
        PedestrianState(3, -5f, -5.8f, -40f, 28f, 1f, 2.3f, "#1E1A18", "#A84A35", "#D29B72"),
        PedestrianState(4, 15f, -6.2f, -20f, 44f, -1f, 1.6f, "#B27A43", "#8A6D4F", "#F2D2B6"),
        PedestrianState(5, -18f, 11.2f, -42f, 26f, 1f, 1.5f, "#3B281E", "#7A4A5C", "#E4B896"),
        PedestrianState(6, 32f, 2.6f, 20f, 52f, 1f, 2.0f, "#1E1A18", "#2B3E50", "#D29B72"),
        PedestrianState(7, 42f, -6.0f, 22f, 52f, -1f, 1.9f, "#6B432A", "#6E3B33", "#E4B896"),
        PedestrianState(8, -22f, -25.0f, -42f, 12f, 1f, 2.1f, "#3B281E", "#C99A4E", "#F2D2B6"),
        PedestrianState(9, 18f, -25.2f, 8f, 46f, -1f, 1.7f, "#2C1E1A", "#7C3E4F", "#E4B896"),
        PedestrianState(10, -4f, -35.0f, -32f, 14f, 1f, 1.4f, "#7C7D82", "#3A5A6B", "#F2D2B6"),
        PedestrianState(11, -34f, 10.6f, -48f, -18f, 1f, 1.6f, "#1E1A18", "#567D5C", "#B87A52"),
        PedestrianState(12, 16f, 11.4f, -10f, 42f, -1f, 1.9f, "#B27A43", "#2F6E7E", "#E4B896"),
        PedestrianState(13, 28f, -17.5f, 10f, 50f, 1f, 2.2f, "#2C1E1A", "#8E5C3E", "#D29B72"),
        PedestrianState(14, -10f, -17.2f, -44f, 4f, -1f, 2.0f, "#3B281E", "#A84A35", "#F2D2B6")
    )

    private var joystickX = 0f
    private var joystickY = 0f
    private var walkTarget: Pair<Float, Float>? = null
    private var pendingFurnitureUse: PlacedFurniture? = null
    private var lastPositionSynced = false
    private var offlineChecked = false
    private var lastPresencePushMs = 0L
    private var lastPipelineTickMs = System.currentTimeMillis()
    private var lastNeedsDecayMs = System.currentTimeMillis()
    private var typingDecay = 0f

    init {
        viewModelScope.launch {
            repository.ensureWorldSeeded()
            repository.ensureStarterHomeSeeded(currentUserId)
        }
        startWorldLoop()
        observeInitialProfileLoad()
    }

    private fun observeInitialProfileLoad() {
        viewModelScope.launch {
            profileState.collect { state ->
                if (state is ProfileUiState.Ready) {
                    val p = state.profile
                    if (!lastPositionSynced) {
                        _playerX.value = p.posX.toFloat()
                        _playerZ.value = p.posZ.toFloat()
                        _playerFacing.value = p.facing.toFloat()
                        lastPositionSynced = true
                        pushPresence(p, force = true)
                    }
                    if (!offlineChecked && p.lastSeenMs > 0L) {
                        offlineChecked = true
                        computeOfflineProgression(p)
                    }
                }
            }
        }
    }

    private fun computeOfflineProgression(profile: PlayerProfile) {
        val elapsedMs = System.currentTimeMillis() - profile.lastSeenMs
        val elapsedMinutes = elapsedMs / 60_000L
        if (elapsedMinutes < 2L) return

        val clampedMin = elapsedMinutes.coerceAtMost(720L)
        val published = manuscripts.value.filter { it.stageEnum() == PublishingStage.PUBLISHED }
        val inProgress = manuscripts.value.filter {
            val s = it.stageEnum()
            s != PublishingStage.DRAFT && s != PublishingStage.PUBLISHED
        }

        var totalSold = 0
        var totalEarned = 0L
        val advanced = mutableListOf<String>()

        viewModelScope.launch {
            for (book in published) {
                val sold = ((book.quality / 18f) * (clampedMin / 4f)).roundToInt().coerceAtLeast(1)
                val earned = (sold * book.unitPrice * (book.royaltyRate / 100f)).roundToInt()
                totalSold += sold
                totalEarned += earned
                repository.updateManuscript(
                    book.id,
                    mapOf(
                        "copiesSold" to (book.copiesSold + sold),
                        "totalRevenue" to (book.totalRevenue + earned)
                    )
                )
            }
            for (ms in inProgress) {
                val newProg = (ms.stageProgress + (clampedMin * 12).toInt()).coerceAtMost(100)
                if (newProg > ms.stageProgress) {
                    repository.updateManuscript(ms.id, mapOf("stageProgress" to newProg))
                    if (newProg >= 100) {
                        advanced.add("${ms.title}: ${ms.stageEnum().label} tamamlandı!")
                    }
                }
            }
            val energyGain = (clampedMin * 3).toInt().coerceAtMost(100 - profile.energy)
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "money" to (profile.money + totalEarned),
                    "energy" to (profile.energy + energyGain).coerceAtMost(100),
                    "readers" to (profile.readers + totalSold)
                )
            )
            _offlineSummary.value = OfflineSummary(
                elapsedMinutes = clampedMin,
                copiesSold = totalSold,
                royaltyEarned = totalEarned,
                advancedStages = advanced,
                energyRestored = energyGain
            )
        }
    }

    private fun startWorldLoop() {
        viewModelScope.launch {
            var lastFrameMs = System.currentTimeMillis()
            while (true) {
                val now = System.currentTimeMillis()
                val rawDt = ((now - lastFrameMs) / 1000f).coerceIn(0.01f, 0.1f)
                lastFrameMs = now
                val speedMul = _simSpeed.value.multiplier
                val simDt = rawDt * speedMul
                _worldTime.value += rawDt

                if (speedMul > 0f) {
                    // Moving Istanbul traffic: taxis, van, red nostalgic tram & Marmara ferry
                    for (v in vehicles) {
                        v.x += v.dir * v.speed * simDt
                        if (v.dir > 0f && v.x > v.maxX) v.x = v.minX
                        if (v.dir < 0f && v.x < v.minX) v.x = v.maxX
                    }

                    // Moving ambient pedestrians
                    for (ped in pedestrians) {
                        ped.x += ped.dir * ped.speed * simDt
                        if (ped.x > ped.maxX) ped.dir = -1f
                        if (ped.x < ped.minX) ped.dir = 1f
                    }
                }

                // Player movement if not seated and not in build mode
                if (!_isSeated.value && !_isBuildMode.value) {
                    var mx = joystickX
                    var mz = joystickY
                    val target = walkTarget
                    if (hypot(mx, mz) < 0.08f && target != null) {
                        val dx = target.first - _playerX.value
                        val dz = target.second - _playerZ.value
                        val dist = hypot(dx, dz)
                        if (dist > 0.45f) {
                            mx = dx / dist
                            mz = dz / dist
                        } else {
                            walkTarget = null
                            pendingFurnitureUse?.let { item ->
                                pendingFurnitureUse = null
                                executeFurnitureEffect(item)
                            }
                        }
                    } else if (hypot(mx, mz) >= 0.08f) {
                        walkTarget = null
                        pendingFurnitureUse = null
                    }

                    val mag = hypot(mx, mz)
                    if (mag > 0.08f) {
                        val moveSpeed = (if (_isSprinting.value) 14.5f else 9.0f) * speedMul.coerceAtLeast(1f)
                        val nextX = (_playerX.value + mx * moveSpeed * rawDt).coerceIn(-54f, 54f)
                        val onMarriagePier = kotlin.math.abs(nextX) <= 3.6f
                        val onFerryPier = nextX in -30.0f..-22.0f
                        val maxZ = when {
                            onMarriagePier -> 27f
                            onFerryPier -> 25f
                            else -> 13.4f
                        }
                        val nextZ = (_playerZ.value + mz * moveSpeed * rawDt).coerceIn(-39f, maxZ)
                        _playerX.value = nextX
                        _playerZ.value = nextZ
                        _playerFacing.value = atan2(mx, mz)
                        _isMoving.value = true
                    } else {
                        _isMoving.value = false
                    }
                } else {
                    _isMoving.value = false
                }

                // Typing hands animation decay
                if (typingDecay > 0f) {
                    typingDecay = (typingDecay - rawDt).coerceAtLeast(0f)
                    _typingPulse.value = sin(_worldTime.value * 24f)
                } else {
                    _typingPulse.value = 0f
                }

                // District entry detection with cinematic banner
                val distNow = districtAt(_playerX.value, _playerZ.value)
                if (distNow != _currentDistrict.value) {
                    _currentDistrict.value = distNow
                    triggerDistrictBanner(distNow)
                }

                // Auto-clear GPS waypoint on arrival
                val gps = _gpsTargetVenue.value
                if (gps != null) {
                    val doorZ = if (gps == VenueId.PIER || gps == VenueId.FERRY_TERMINAL) gps.z - 2f else gps.z + gps.depth * 0.5f + 1.8f
                    if (hypot(_playerX.value - gps.x, _playerZ.value - doorZ) < 6.0f) {
                        _gpsTargetVenue.value = null
                        showToast("${gps.title} noktasına ulaştın!", gps.district.accentHex)
                    }
                }

                // Find nearest interactive home furniture when in/near home lot
                val insideHomeLot = kotlin.math.abs(_playerX.value - HOME_LOT_CENTER_X) <= 7.2f &&
                    kotlin.math.abs(_playerZ.value - HOME_LOT_CENTER_Z) <= 5.8f
                _nearestFurniture.value = if (insideHomeLot) {
                    homeFurniture.value.minByOrNull { item ->
                        val (fx, fz) = homeGridToWorld(item.gridX, item.gridZ)
                        hypot(_playerX.value - fx, _playerZ.value - fz)
                    }?.takeIf { item ->
                        val (fx, fz) = homeGridToWorld(item.gridX, item.gridZ)
                        hypot(_playerX.value - fx, _playerZ.value - fz) < 2.25f
                    }
                } else null

                // Find nearest interactive venue
                var closest: VenueId? = null
                var closestDist = 6.6f
                for (venue in VenueId.entries) {
                    val doorZ = if (venue == VenueId.PIER || venue == VenueId.FERRY_TERMINAL) venue.z - 2f else venue.z + venue.depth * 0.5f + 1.8f
                    val d = hypot(_playerX.value - venue.x, _playerZ.value - doorZ)
                    if (d < closestDist) {
                        closestDist = d
                        closest = venue
                    }
                }
                _nearestVenue.value = closest

                // Periodic online presence sync every 2.8s
                val currentProfile = (profileState.value as? ProfileUiState.Ready)?.profile
                if (currentProfile != null && now - lastPresencePushMs > 2800L) {
                    lastPresencePushMs = now
                    pushPresence(currentProfile, force = false)
                }

                // Real-time publishing stage progress tick (scaled by SimSpeed)
                val pipeInterval = (3500f / speedMul.coerceAtLeast(0.5f)).toLong()
                if (currentProfile != null && speedMul > 0f && now - lastPipelineTickMs > pipeInterval) {
                    lastPipelineTickMs = now
                    tickPublishingPipeline(currentProfile)
                }

                // Sims-style Needs tick (gentle decay + home comfort aura)
                val needsInterval = (14000f / speedMul.coerceAtLeast(0.5f)).toLong()
                if (currentProfile != null && speedMul > 0f && now - lastNeedsDecayMs > needsInterval) {
                    lastNeedsDecayMs = now
                    tickSimNeeds(currentProfile)
                }

                delay(32L)
            }
        }
    }

    private fun tickSimNeeds(profile: PlayerProfile) {
        viewModelScope.launch {
            val comfortBonus = if (kotlin.math.abs(_playerX.value - HOME_LOT_CENTER_X) <= 7f) 1 else 0
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "energy" to (profile.energy - 1).coerceIn(5, 100),
                    "hygiene" to (profile.hygiene - 1).coerceIn(5, 100),
                    "funNeed" to (profile.funNeed - 1 + comfortBonus).coerceIn(5, 100),
                    "socialNeed" to (profile.socialNeed - 1).coerceIn(5, 100)
                )
            )
        }
    }

    private fun tickPublishingPipeline(profile: PlayerProfile) {
        val activeList = manuscripts.value
        if (activeList.isEmpty()) return
        viewModelScope.launch {
            for (ms in activeList) {
                val stage = ms.stageEnum()
                if (stage != PublishingStage.DRAFT && stage != PublishingStage.PUBLISHED && ms.stageProgress < 100) {
                    val step = (350f / stage.durationSec.coerceAtLeast(10)).roundToInt().coerceIn(5, 28)
                    val newProgress = (ms.stageProgress + step).coerceAtMost(100)
                    repository.updateManuscript(ms.id, mapOf("stageProgress" to newProgress))
                    if (newProgress == 100) {
                        showToast("“${ms.title}” — ${stage.label} tamamlandı!", "#4F6F61")
                    }
                } else if (stage == PublishingStage.PUBLISHED && Random.nextFloat() < 0.35f) {
                    val sold = (1 + (ms.quality / 35)).coerceAtLeast(1)
                    val earned = (sold * ms.unitPrice * (ms.royaltyRate / 100f)).roundToInt().coerceAtLeast(20)
                    repository.updateManuscript(
                        ms.id,
                        mapOf(
                            "copiesSold" to (ms.copiesSold + sold),
                            "totalRevenue" to (ms.totalRevenue + earned)
                        )
                    )
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "money" to (profile.money + earned),
                            "readers" to (profile.readers + sold)
                        )
                    )
                }
            }
        }
    }

    private fun pushPresence(profile: PlayerProfile, force: Boolean) {
        if (!force && !_isMoving.value && !_isSeated.value) return
        viewModelScope.launch {
            repository.upsertPresence(
                PlayerPresence(
                    userId = currentUserId,
                    penName = profile.penName,
                    onlineActive = true,
                    posX = _playerX.value.toDouble(),
                    posZ = _playerZ.value.toDouble(),
                    facing = _playerFacing.value.toDouble(),
                    venueName = _nearestVenue.value?.title ?: "Moda Sahil",
                    seatedTyping = _isSeated.value,
                    skinTone = profile.skinTone,
                    hairStyle = profile.hairStyle,
                    hairColor = profile.hairColor,
                    outfitStyle = profile.outfitStyle,
                    outfitColor = profile.outfitColor,
                    glassesOn = profile.glassesOn,
                    spouseName = profile.spouseName
                )
            )
        }
    }

    // --- Input controls ---
    fun setJoystick(dx: Float, dy: Float) {
        joystickX = dx.coerceIn(-1f, 1f)
        joystickY = dy.coerceIn(-1f, 1f)
    }

    fun onGroundTap(gx: Float, gz: Float) {
        _worldTapTarget.value = null
        pendingFurnitureUse = null
        walkTarget = gx to gz
    }

    fun onNpcTap(npc: PlayerPresence) {
        _worldTapTarget.value = WorldTapTarget.NpcAuthor(npc)
    }

    fun onFurnitureTap(item: PlacedFurniture) {
        if (_isBuildMode.value) {
            _selectedFurnitureId.value = item.id
        } else {
            _worldTapTarget.value = WorldTapTarget.HomeFurniture(item)
        }
    }

    fun dismissTapTarget() {
        _worldTapTarget.value = null
    }

    fun toggleNeedsPopover() {
        _showNeedsPopover.value = !_showNeedsPopover.value
    }

    fun closeNeedsPopover() {
        _showNeedsPopover.value = false
    }

    fun cycleSimSpeed() {
        val all = SimSpeed.entries
        val next = all[(_simSpeed.value.ordinal + 1) % all.size]
        _simSpeed.value = next
        showToast("Simülasyon Hızı: ${next.label}", "#2F6E7E")
    }

    fun goHome() {
        _showNeedsPopover.value = false
        _worldTapTarget.value = null
        _isSeated.value = false
        _activePanel.value = ActivePanel.NONE
        _playerX.value = HOME_LOT_CENTER_X
        _playerZ.value = -5.4f
        walkTarget = null
        showToast("Moda Evim'e geldin!", "#4F6F61")
    }

    // --- Sims 4 Build / Buy Mode ---
    fun enterBuildMode(selectedItemId: String? = null) {
        _showNeedsPopover.value = false
        _worldTapTarget.value = null
        _isSeated.value = false
        _activePanel.value = ActivePanel.NONE
        _isBuildMode.value = true
        _selectedFurnitureId.value = selectedItemId
        _playerX.value = HOME_LOT_CENTER_X
        _playerZ.value = -5.4f
        walkTarget = null
    }

    fun exitBuildMode() {
        _isBuildMode.value = false
        _selectedFurnitureId.value = null
    }

    fun selectBuildKind(kind: FurnitureKind) {
        _selectedBuildKind.value = kind
    }

    fun rotateBuild() {
        _buildRotation.value = (_buildRotation.value + 1) % 4
    }

    fun clearSelectedFurniture() {
        _selectedFurnitureId.value = null
    }

    fun onHomeGridTap(gridX: Int, gridZ: Int) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        val existing = homeFurniture.value.firstOrNull { it.gridX == gridX && it.gridZ == gridZ }
        if (existing != null) {
            _selectedFurnitureId.value = existing.id
            return
        }
        val kind = _selectedBuildKind.value
        if (profile.money < kind.price) {
            showToast("${kind.label} için ${kind.price} ₺ gerekli.", "#A84A35")
            return
        }
        viewModelScope.launch {
            val newId = "furn_${System.currentTimeMillis()}_${Random.nextInt(100, 999)}"
            repository.updateProfileFields(currentUserId, mapOf("money" to (profile.money - kind.price)))
            repository.upsertHomeFurniture(
                PlacedFurniture(
                    id = newId,
                    userId = currentUserId,
                    kind = kind,
                    gridX = gridX,
                    gridZ = gridZ,
                    rotationQuarter = _buildRotation.value
                )
            )
            showToast("${kind.label} yerleştirildi!", "#4F6F61")
        }
    }

    fun rotateSelectedItem(item: PlacedFurniture) {
        viewModelScope.launch {
            repository.upsertHomeFurniture(item.copy(rotationQuarter = (item.rotationQuarter + 1) % 4))
        }
    }

    fun sellSelectedItem(item: PlacedFurniture) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        val refund = (item.kind.price * 0.7f).toLong()
        viewModelScope.launch {
            repository.deleteHomeFurniture(item.id)
            repository.updateProfileFields(currentUserId, mapOf("money" to (profile.money + refund)))
            _selectedFurnitureId.value = null
            showToast("${item.kind.label} satıldı (+${refund} ₺).", "#C99A4E")
        }
    }

    fun applyHomeFloor(style: HomeFloorStyle) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        if (profile.homeFloorStyle == style.name) return
        if (profile.money < style.price) {
            showToast("${style.label} için ${style.price} ₺ gerekli.", "#A84A35")
            return
        }
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "money" to (profile.money - style.price),
                    "homeFloorStyle" to style.name
                )
            )
            showToast("Zemin ${style.label} olarak güncellendi!", "#4F6F61")
        }
    }

    fun applyHomeWall(style: HomeWallStyle) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        if (profile.homeWallStyle == style.name) return
        if (profile.money < style.price) {
            showToast("${style.label} için ${style.price} ₺ gerekli.", "#A84A35")
            return
        }
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "money" to (profile.money - style.price),
                    "homeWallStyle" to style.name
                )
            )
            showToast("Duvar ${style.label} olarak boyandı!", "#4F6F61")
        }
    }

    fun upgradeHomeTier() {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        if (profile.homeTier >= 3) return
        val cost = if (profile.homeTier == 1) 2400L else 5500L
        if (profile.money < cost) {
            showToast("Ev yükseltmesi için $cost ₺ gerekli.", "#A84A35")
            return
        }
        val nextTier = profile.homeTier + 1
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "money" to (profile.money - cost),
                    "homeTier" to nextTier,
                    "reputation" to (profile.reputation + 18)
                )
            )
            showToast("Tebrikler! Evin Seviye $nextTier oldu! +18 Şöhret", "#C99A4E")
        }
    }

    // --- Sims 4 Furniture & NPC World Actions ---
    fun useFurniture(item: PlacedFurniture) {
        _worldTapTarget.value = null
        val (fx, fz) = homeGridToWorld(item.gridX, item.gridZ)
        val dist = hypot(_playerX.value - fx, _playerZ.value - fz)
        if (dist > 2.2f) {
            pendingFurnitureUse = item
            walkTarget = fx to (fz + 1.0f)
            showToast("${item.kind.label} yanına yürünüyor...", "#2F6E7E")
        } else {
            executeFurnitureEffect(item)
        }
    }

    private fun executeFurnitureEffect(item: PlacedFurniture) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        if (item.kind == FurnitureKind.DESK) {
            openWritingDesk(VenueId.STUDIO, null)
            return
        }
        viewModelScope.launch {
            when (item.kind) {
                FurnitureKind.BED -> {
                    repository.updateProfileFields(currentUserId, mapOf("energy" to (profile.energy + 48).coerceAtMost(100)))
                    showToast("Zzz... Mışıl mışıl uyudun! +48 Enerji", "#4F6F61")
                }
                FurnitureKind.SOFA -> {
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "energy" to (profile.energy + 24).coerceAtMost(100),
                            "funNeed" to (profile.funNeed + 20).coerceAtMost(100)
                        )
                    )
                    showToast("Kadife koltukta keyif! +24 Enerji, +20 Eğlence", "#4F6F61")
                }
                FurnitureKind.BOOKCASE -> {
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "inspiration" to (profile.inspiration + 26).coerceAtMost(100),
                            "funNeed" to (profile.funNeed + 18).coerceAtMost(100)
                        )
                    )
                    showToast("Klasiklerden bölümler okudun! +26 İlham, +18 Eğlence", "#2F6E7E")
                }
                FurnitureKind.ESPRESSO -> {
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "energy" to (profile.energy + 24).coerceAtMost(100),
                            "inspiration" to (profile.inspiration + 18).coerceAtMost(100)
                        )
                    )
                    showToast("Taze espresso! +24 Enerji, +18 İlham", "#C99A4E")
                }
                FurnitureKind.BATHTUB -> {
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "hygiene" to (profile.hygiene + 55).coerceAtMost(100),
                            "funNeed" to (profile.funNeed + 14).coerceAtMost(100)
                        )
                    )
                    showToast("Sıcak köpüklü banyo! +55 Hijyen, +14 Eğlence", "#4F93A8")
                }
                FurnitureKind.EASEL -> {
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "inspiration" to (profile.inspiration + 28).coerceAtMost(100),
                            "funNeed" to (profile.funNeed + 22).coerceAtMost(100),
                            "money" to (profile.money + 140L)
                        )
                    )
                    showToast("Tuval tablo satıldı (+140 ₺)! +28 İlham", "#C99A4E")
                }
                FurnitureKind.PIANO -> {
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "funNeed" to (profile.funNeed + 35).coerceAtMost(100),
                            "inspiration" to (profile.inspiration + 20).coerceAtMost(100),
                            "reputation" to (profile.reputation + 4)
                        )
                    )
                    showToast("Marmara'ya karşı piyano resitali! +35 Eğlence, +4 Şöhret", "#C99A4E")
                }
                FurnitureKind.PLANT -> {
                    repository.updateProfileFields(currentUserId, mapOf("inspiration" to (profile.inspiration + 12).coerceAtMost(100)))
                    showToast("Bitkileri suladın, içini ferahlık kapladı! +12 İlham", "#4F6F61")
                }
                FurnitureKind.LAMP -> {
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "funNeed" to (profile.funNeed + 10).coerceAtMost(100),
                            "inspiration" to (profile.inspiration + 10).coerceAtMost(100)
                        )
                    )
                    showToast("Sıcak lambader ışığı odayı sardı!", "#C99A4E")
                }
                FurnitureKind.DESK -> Unit
            }
        }
    }

    fun npcGreet(npc: PlayerPresence) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        _worldTapTarget.value = null
        walkTarget = (npc.posX.toFloat() - 1.4f) to npc.posZ.toFloat()
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("socialNeed" to (profile.socialNeed + 20).coerceAtMost(100)))
            showToast("${npc.penName} ile selamlaştın! +20 Sosyal", "#2F6E7E")
        }
    }

    fun npcDeepTalk(npc: PlayerPresence) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        _worldTapTarget.value = null
        walkTarget = (npc.posX.toFloat() - 1.4f) to npc.posZ.toFloat()
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "socialNeed" to (profile.socialNeed + 28).coerceAtMost(100),
                    "inspiration" to (profile.inspiration + 16).coerceAtMost(100)
                )
            )
            repository.sendChatMessage(currentUserId, profile.penName, "${npc.penName} ile yeni roman fikirleri üzerine sohbet etti.", "CHAT")
            showToast("${npc.penName} ile derin edebiyat sohbeti! +28 Sosyal, +16 İlham", "#4F6F61")
        }
    }

    fun npcJoke(npc: PlayerPresence) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        _worldTapTarget.value = null
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "funNeed" to (profile.funNeed + 26).coerceAtMost(100),
                    "socialNeed" to (profile.socialNeed + 16).coerceAtMost(100)
                )
            )
            showToast("${npc.penName} kahkahalarla güldü! +26 Eğlence, +16 Sosyal", "#C99A4E")
        }
    }

    fun rotateCamera(delta: Float) {
        _cameraYaw.value += delta
    }

    fun adjustZoom(delta: Float) {
        _cameraZoom.value = (_cameraZoom.value + delta).coerceIn(0.7f, 1.65f)
    }

    fun triggerTypingPulse() {
        typingDecay = 0.55f
    }

    fun toggleSprint() {
        _isSprinting.value = !_isSprinting.value
    }

    fun cycleTimeMood() {
        val next = _timeMood.value.next()
        _timeMood.value = next
        showToast("Saat: ${next.displayHour}:00 · ${next.label}", "#1B2A38")
    }

    fun setGpsTarget(venue: VenueId) {
        _gpsTargetVenue.value = venue
        _activePanel.value = ActivePanel.NONE
        showToast("GPS rota çizildi: ${venue.title}", "#C99A4E")
    }

    fun clearGpsTarget() {
        _gpsTargetVenue.value = null
    }

    private fun triggerDistrictBanner(district: IstanbulDistrict) {
        _districtBanner.value = district
        viewModelScope.launch {
            delay(3200L)
            if (_districtBanner.value == district) {
                _districtBanner.value = null
            }
        }
    }

    // --- Character Creator ---
    fun createProfile(profile: PlayerProfile) {
        viewModelScope.launch {
            _isCreatingCharacter.value = true
            _creatorError.value = null
            val res = repository.createProfile(profile)
            _isCreatingCharacter.value = false
            res.onFailure {
                _creatorError.value = it.localizedMessage ?: "Profil oluşturulamadı."
            }.onSuccess {
                showToast("Moda'ya hoş geldin, ${profile.penName}!", "#4F6F61")
                // Seed a starter manuscript so players can sit and write immediately
                repository.createManuscript(
                    Manuscript(
                        userId = currentUserId,
                        title = "Marmara'da İlk Taslak",
                        genre = "Roman",
                        synopsis = "Kadıköy'den Moda'ya yürüyen genç bir yazarın defteri.",
                        chapterText = "İskelede son vapur düdüğü yankılandığında, cebimdeki dolma kalemi çıkardım.\n\n\"Bu şehirde herkesin yarım kalmış bir cümlesi vardır,\" dedi çaycı.",
                        wordCount = 21,
                        quality = 56,
                        stage = PublishingStage.DRAFT.name,
                        stageProgress = 0,
                        publisherMode = PublisherMode.TRADITIONAL.name,
                        authorName = profile.penName,
                        coverHex = "#A84A35"
                    )
                )
            }
        }
    }

    // --- Venue Interactions ---
    fun fastTravelTo(venue: VenueId) {
        val doorZ = if (venue == VenueId.PIER || venue == VenueId.FERRY_TERMINAL) venue.z - 2f else venue.z + venue.depth * 0.5f + 2.2f
        _playerX.value = venue.x
        _playerZ.value = doorZ
        _playerFacing.value = 0f
        walkTarget = null
        _gpsTargetVenue.value = null
        _isSeated.value = false
        _activePanel.value = ActivePanel.NONE
        val distNow = districtAt(venue.x, doorZ)
        if (distNow != _currentDistrict.value) {
            _currentDistrict.value = distNow
            triggerDistrictBanner(distNow)
        }
        showToast("Taksi ile ${venue.title} önüne geldin.")
        (profileState.value as? ProfileUiState.Ready)?.profile?.let { pushPresence(it, force = true) }
    }

    fun interactWithNearestVenue() {
        val venue = _nearestVenue.value ?: return
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        when (venue) {
            VenueId.STUDIO, VenueId.LIBRARY, VenueId.COFFEE, VenueId.SAHAF_CARSI -> openWritingDesk(venue, null)
            VenueId.PUBLISHERS -> {
                _publishingInitialTab.value = 0
                _activePanel.value = ActivePanel.PUBLISHING
            }
            VenueId.PRINT_PRESS -> {
                _publishingInitialTab.value = 1
                _activePanel.value = ActivePanel.PUBLISHING
            }
            VenueId.AGENCY -> {
                _publishingInitialTab.value = 2
                _activePanel.value = ActivePanel.PUBLISHING
            }
            VenueId.BOOKSTALL -> {
                _activePanel.value = ActivePanel.SHOWCASE
            }
            VenueId.JEWELER -> {
                _activePanel.value = ActivePanel.JEWELER
            }
            VenueId.MARRIAGE_HALL, VenueId.PIER -> {
                _activePanel.value = ActivePanel.SOCIAL
            }
            VenueId.SIMIT -> {
                if (profile.money >= 35L) {
                    viewModelScope.launch {
                        repository.updateProfileFields(
                            currentUserId,
                            mapOf(
                                "money" to (profile.money - 35L),
                                "energy" to (profile.energy + 30).coerceAtMost(100),
                                "inspiration" to (profile.inspiration + 12).coerceAtMost(100)
                            )
                        )
                        showToast("Çıtır simit & çay! +30 enerji, +12 ilham.", "#C99A4E")
                    }
                } else showToast("Simit için 35 ₺ gerekli.", "#A84A35")
            }
            VenueId.MODA_PARK -> {
                viewModelScope.launch {
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "energy" to (profile.energy + 28).coerceAtMost(100),
                            "inspiration" to (profile.inspiration + 18).coerceAtMost(100)
                        )
                    )
                    showToast("Moda Çay Bahçesi'nde deniz havası! +28 enerji, +18 ilham.", "#4F6F61")
                }
            }
            VenueId.FERRY_TERMINAL -> {
                viewModelScope.launch {
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "inspiration" to (profile.inspiration + 20).coerceAtMost(100),
                            "energy" to (profile.energy + 12).coerceAtMost(100)
                        )
                    )
                    fastTravelTo(VenueId.GALATA_TOWER)
                    showToast("Vapur ile Galata & Karaköy'e geçtin! +20 ilham.", "#2F6E7E")
                }
            }
            VenueId.GALATA_TOWER -> {
                viewModelScope.launch {
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "reputation" to (profile.reputation + 16),
                            "inspiration" to (profile.inspiration + 28).coerceAtMost(100)
                        )
                    )
                    showToast("Galata'dan İstanbul manzarası! +16 itibar, +28 ilham.", "#C99A4E")
                }
            }
            VenueId.GALLERY -> {
                val hasPublished = manuscripts.value.any { it.stageEnum() == PublishingStage.PUBLISHED }
                viewModelScope.launch {
                    val repGain = if (hasPublished) 18 else 6
                    val inspGain = 22
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "reputation" to (profile.reputation + repGain),
                            "inspiration" to (profile.inspiration + inspGain).coerceAtMost(100)
                        )
                    )
                    showToast("Bahariye'de okuma akşamı! +$repGain itibar, +$inspGain ilham.", "#4F6F61")
                }
            }
        }
    }

    fun openWritingDesk(venue: VenueId, specific: Manuscript?) {
        val draft = specific
            ?: manuscripts.value.firstOrNull { it.stageEnum() == PublishingStage.DRAFT }
            ?: Manuscript(
                userId = currentUserId,
                title = "Yeni Taslak",
                genre = "Roman",
                authorName = (profileState.value as? ProfileUiState.Ready)?.profile?.penName ?: "Yazar"
            )
        _activeDeskVenue.value = venue
        _activeManuscript.value = draft
        _playerX.value = venue.x
        _playerZ.value = venue.z + venue.depth * 0.5f + 0.65f
        _playerFacing.value = PI.toFloat()
        _isSeated.value = true
        _activePanel.value = ActivePanel.WRITING_DESK
        (profileState.value as? ProfileUiState.Ready)?.profile?.let { pushPresence(it, force = true) }
    }

    fun standUpFromDesk() {
        _isSeated.value = false
        _activePanel.value = ActivePanel.NONE
        _playerZ.value += 1.6f
        (profileState.value as? ProfileUiState.Ready)?.profile?.let { pushPresence(it, force = true) }
    }

    fun saveManuscriptText(title: String, chapterText: String, wordCount: Int, quality: Int) {
        val current = _activeManuscript.value ?: return
        val venue = _activeDeskVenue.value
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        viewModelScope.launch {
            if (current.id.isBlank()) {
                val res = repository.createManuscript(
                    current.copy(
                        title = title,
                        chapterText = chapterText,
                        wordCount = wordCount,
                        quality = quality,
                        venueBonus = venue.qualityBonus,
                        authorName = profile.penName
                    )
                )
                res.onSuccess { newId ->
                    _activeManuscript.value = current.copy(id = newId, title = title, chapterText = chapterText, wordCount = wordCount, quality = quality)
                    showToast("Yeni taslak kaydedildi! Kalite: $quality", "#4F6F61")
                }.onFailure {
                    showToast(it.localizedMessage ?: "Kayıt hatası.", "#A84A35")
                }
            } else {
                val res = repository.updateManuscript(
                    current.id,
                    mapOf(
                        "title" to title,
                        "chapterText" to chapterText,
                        "wordCount" to wordCount,
                        "quality" to quality,
                        "venueBonus" to venue.qualityBonus
                    )
                )
                res.onSuccess {
                    _activeManuscript.value = current.copy(title = title, chapterText = chapterText, wordCount = wordCount, quality = quality)
                    showToast("Metin kaydedildi! Edebi kalite: $quality", "#4F6F61")
                }.onFailure {
                    showToast(it.localizedMessage ?: "Kayıt hatası.", "#A84A35")
                }
            }
        }
    }

    // --- Publishing Pipeline Actions ---
    fun createNewDraft(title: String, genre: String, synopsis: String, coverHex: String) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        viewModelScope.launch {
            repository.createManuscript(
                Manuscript(
                    userId = currentUserId,
                    title = title,
                    genre = genre,
                    synopsis = synopsis,
                    authorName = profile.penName,
                    stage = PublishingStage.DRAFT.name,
                    publisherMode = PublisherMode.TRADITIONAL.name,
                    coverHex = coverHex,
                    quality = 38
                )
            ).onSuccess { showToast("“$title” taslağı açıldı.", "#4F6F61") }
                .onFailure { showToast(it.localizedMessage ?: "Hata oluştu.", "#A84A35") }
        }
    }

    fun submitToPublisher(ms: Manuscript, house: PublisherHouse) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        if (ms.quality < house.minQuality - 10) {
            showToast("${house.name} daha yüksek kalite (min ${house.minQuality}) istiyor. Masanda yazmaya devam et!", "#A84A35")
            return
        }
        viewModelScope.launch {
            repository.updateManuscript(
                ms.id,
                mapOf(
                    "publisherMode" to PublisherMode.TRADITIONAL.name,
                    "publisherName" to house.name,
                    "royaltyRate" to house.royaltyRate,
                    "advanceAmount" to house.advanceBase,
                    "stage" to PublishingStage.BETA_READER.name,
                    "stageProgress" to 10
                )
            ).onSuccess {
                repository.updateProfileFields(
                    currentUserId,
                    mapOf("money" to (profile.money + house.advanceBase / 2))
                )
                showToast("“${ms.title}” ${house.name} kuruluna gönderildi!", "#4F6F61")
            }
        }
    }

    fun startSelfPublish(ms: Manuscript, paper: String, binding: String, printRun: Int, unitPrice: Int) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        val unitCost = when {
            paper.contains("Kuşe") -> 18
            paper.contains("Enzo") -> 9
            else -> 12
        } + when {
            binding.contains("Bez") -> 48
            binding.contains("İplik") -> 26
            else -> 14
        }
        val totalCost = unitCost * printRun + 850L
        if (profile.money < totalCost) {
            showToast("Yetersiz bakiye ($totalCost ₺ gerekli).", "#A84A35")
            return
        }
        val isbn = "978-625-${Random.nextInt(100, 999)}-${Random.nextInt(10, 99)}-${Random.nextInt(0, 9)}"
        val bandrol = "TR-${Random.nextInt(100000, 999999)}"
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("money" to (profile.money - totalCost)))
            repository.updateManuscript(
                ms.id,
                mapOf(
                    "publisherMode" to PublisherMode.SELF.name,
                    "publisherName" to "${profile.penName} Yayınları",
                    "paperType" to paper,
                    "bindingType" to binding,
                    "printRun" to printRun,
                    "unitPrice" to unitPrice,
                    "royaltyRate" to 45,
                    "isbn" to isbn,
                    "bandrolCode" to bandrol,
                    "stage" to PublishingStage.EDITING.name,
                    "stageProgress" to 15
                )
            ).onSuccess {
                showToast("Bandrol ($bandrol) alındı! Baskı süreci başladı.", "#4F6F61")
            }
        }
    }

    fun advanceManuscriptStage(ms: Manuscript) {
        val next = ms.stageEnum().nextStage() ?: return
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        val isbn = ms.isbn.ifBlank { "978-625-${Random.nextInt(100, 999)}-${Random.nextInt(10, 99)}-${Random.nextInt(0, 9)}" }
        val bandrol = ms.bandrolCode.ifBlank { "TR-${Random.nextInt(100000, 999999)}" }
        viewModelScope.launch {
            repository.updateManuscript(
                ms.id,
                mapOf(
                    "stage" to next.name,
                    "stageProgress" to if (next == PublishingStage.PUBLISHED) 100 else 10,
                    "isbn" to isbn,
                    "bandrolCode" to bandrol
                )
            ).onSuccess {
                if (next == PublishingStage.PUBLISHED) {
                    val publishedCopy = ms.copy(stage = next.name, isbn = isbn, bandrolCode = bandrol)
                    repository.publishToShowcase(publishedCopy)
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf("reputation" to (profile.reputation + 25))
                    )
                    repository.sendChatMessage(
                        currentUserId,
                        profile.penName,
                        "Yeni kitabım “${ms.title}” vitrine çıktı! ISBN: $isbn",
                        "LAUNCH"
                    )
                    showToast("Tebrikler! “${ms.title}” yayımlandı ve online vitrine eklendi!", "#4F6F61")
                } else {
                    showToast("${next.label} aşamasına geçildi.", "#2F6E7E")
                }
            }
        }
    }

    fun signAuthor(author: SignableAuthor) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        if (profile.money < author.signingCost) {
            showToast("Yetersiz bakiye (${author.signingCost} ₺ gerekli).", "#A84A35")
            return
        }
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("money" to (profile.money - author.signingCost)))
            repository.createManuscript(
                Manuscript(
                    userId = currentUserId,
                    title = author.bookTitle,
                    genre = author.genre,
                    synopsis = author.synopsis,
                    authorName = author.name,
                    publisherMode = PublisherMode.SIGNED_AUTHOR.name,
                    publisherName = "${profile.penName} Yayınları",
                    quality = author.quality,
                    royaltyRate = 28,
                    unitPrice = 225,
                    stage = PublishingStage.EDITING.name,
                    stageProgress = 18,
                    coverHex = author.coverHex
                )
            ).onSuccess {
                showToast("${author.name} ile anlaştın! Kitap editöre gönderildi.", "#4F6F61")
            }
        }
    }

    // --- Social, Coffee, Rings & Marriage ---
    fun buyRing(ring: RingOption) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        if (profile.money < ring.price) return
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "money" to (profile.money - ring.price),
                    "ownedRing" to ring.name
                )
            ).onSuccess {
                showToast("${ring.name} satın alındı! Artık teklif edebilirsin.", "#C99A4E")
                _activePanel.value = ActivePanel.NONE
            }
        }
    }

    fun sendChat(text: String) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        viewModelScope.launch {
            repository.sendChatMessage(currentUserId, profile.penName, text, "CHAT")
                .onFailure { showToast(it.localizedMessage ?: "Mesaj gönderilemedi.", "#A84A35") }
        }
    }

    fun sendFriendRequest(target: PlayerPresence) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        viewModelScope.launch {
            repository.createSocialEvent(
                fromUid = currentUserId,
                fromName = profile.penName,
                toUid = target.userId,
                toName = target.penName,
                eventType = "FRIEND_REQUEST",
                note = "Moda'da tanışıp edebiyat konuşalım mı?"
            ).onSuccess {
                repository.updateProfileFields(
                    currentUserId,
                    mapOf("socialNeed" to (profile.socialNeed + 16).coerceAtMost(100))
                )
                showToast("${target.penName} adlı yazara arkadaşlık isteği gönderildi.", "#4F6F61")
            }
        }
    }

    fun buyCoffeeFor(target: PlayerPresence) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        if (profile.money < 90L) return
        _worldTapTarget.value = null
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "money" to (profile.money - 90L),
                    "socialNeed" to (profile.socialNeed + 22).coerceAtMost(100),
                    "inspiration" to (profile.inspiration + 14).coerceAtMost(100)
                )
            )
            repository.createSocialEvent(
                fromUid = currentUserId,
                fromName = profile.penName,
                toUid = target.userId,
                toName = target.penName,
                eventType = "COFFEE_GIFT",
                note = "Bahariye Kahve Evi'nden sıcacık bir filtre kahve!"
            )
            repository.sendChatMessage(
                currentUserId,
                profile.penName,
                "${target.penName} adlı yazara kahve ısmarladı ☕",
                "COFFEE"
            )
            showToast("${target.penName} için kahve ısmarladın! +22 Sosyal, +14 İlham", "#C99A4E")
        }
    }

    fun sendMarriageProposal(target: PlayerPresence, ringName: String, venueName: String, note: String) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        viewModelScope.launch {
            repository.createSocialEvent(
                fromUid = currentUserId,
                fromName = profile.penName,
                toUid = target.userId,
                toName = target.penName,
                eventType = "MARRIAGE_PROPOSAL",
                ringName = ringName,
                venueName = venueName,
                note = note
            ).onSuccess {
                repository.sendChatMessage(
                    currentUserId,
                    profile.penName,
                    "$venueName önünde ${target.penName} adlı yazara evlilik teklifinde bulundu 💍",
                    "PROPOSAL"
                )
                showToast("Evlilik teklifin gönderildi!", "#B55D6D")
            }
        }
    }

    fun respondToSocialEvent(ev: SocialEvent, accept: Boolean) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        viewModelScope.launch {
            repository.respondToSocialEvent(ev.id, accept).onSuccess {
                if (accept && ev.eventType == "MARRIAGE_PROPOSAL") {
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "spouseName" to ev.fromName,
                            "spouseUid" to ev.fromUid,
                            "weddingVenue" to ev.venueName
                        )
                    )
                    repository.sendChatMessage(
                        currentUserId,
                        profile.penName,
                        "${ev.fromName} ile ${ev.venueName} töreninde evlendik! 💐",
                        "WEDDING"
                    )
                    showToast("Tebrikler! ${ev.fromName} ile evlendin! ♥", "#B55D6D")
                } else if (accept && ev.eventType == "COFFEE_GIFT") {
                    repository.updateProfileFields(
                        currentUserId,
                        mapOf(
                            "energy" to (profile.energy + 20).coerceAtMost(100),
                            "inspiration" to (profile.inspiration + 15).coerceAtMost(100)
                        )
                    )
                    showToast("Kahve ikramı kabul edildi! +20 enerji.", "#C99A4E")
                } else if (accept) {
                    showToast("${ev.fromName} artık arkadaşın!", "#4F6F61")
                }
            }
        }
    }

    // --- UI Panels ---
    fun openPanel(panel: ActivePanel) {
        _activePanel.value = panel
    }

    fun closePanel() {
        if (_activePanel.value == ActivePanel.WRITING_DESK) standUpFromDesk()
        else _activePanel.value = ActivePanel.NONE
    }

    fun dismissOfflineSummary() {
        _offlineSummary.value = null
    }

    fun backgroundQualityBonus(bgName: String): Int =
        LiteraryBackground.entries.firstOrNull { it.name == bgName }?.qualityBonus ?: 6

    private fun showToast(text: String, hex: String = "#1B2A38") {
        val toastObj = GameToast(System.currentTimeMillis(), text, hex)
        _toast.value = toastObj
        viewModelScope.launch {
            delay(3400L)
            if (_toast.value?.id == toastObj.id) _toast.value = null
        }
    }

    private companion object {
        const val TAG = "GameViewModel"
    }
}
