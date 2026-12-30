package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.PlayerProfile
import com.example.data.model.SimSpeed
import com.example.data.model.TimeMood
import com.example.data.model.VenueId
import com.example.data.model.computeSimMood
import com.example.data.model.reputationToStars
import com.example.ui.panels.BuildBuyDock
import com.example.ui.panels.DistrictMapSheet
import com.example.ui.panels.JewelerDialog
import com.example.ui.panels.OfflineWelcomeDialog
import com.example.ui.panels.PublishingSheet
import com.example.ui.panels.ShowcaseSheet
import com.example.ui.panels.SimNeedsPopover
import com.example.ui.panels.SimsPieActionCard
import com.example.ui.panels.SocialSheet
import com.example.ui.panels.WritingDeskOverlay
import com.example.ui.theme.BrassGold
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyDeep
import com.example.ui.theme.MarmaraTeal
import com.example.ui.theme.ModaSage
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Terracotta
import com.example.ui.world.ModaWorldCanvas
import com.example.ui.world.WorldMinimap
import com.example.ui.world.parseHexColor
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun GameWorldScreen(
    viewModel: GameViewModel,
    profile: PlayerProfile,
    onSignOut: () -> Unit
) {
    val playerX by viewModel.playerX.collectAsStateWithLifecycle()
    val playerZ by viewModel.playerZ.collectAsStateWithLifecycle()
    val playerFacing by viewModel.playerFacing.collectAsStateWithLifecycle()
    val isMoving by viewModel.isMoving.collectAsStateWithLifecycle()
    val isSprinting by viewModel.isSprinting.collectAsStateWithLifecycle()
    val isSeated by viewModel.isSeated.collectAsStateWithLifecycle()
    val typingPulse by viewModel.typingPulse.collectAsStateWithLifecycle()
    val cameraYaw by viewModel.cameraYaw.collectAsStateWithLifecycle()
    val cameraZoom by viewModel.cameraZoom.collectAsStateWithLifecycle()
    val worldTime by viewModel.worldTime.collectAsStateWithLifecycle()
    val timeMood by viewModel.timeMood.collectAsStateWithLifecycle()
    val currentDistrict by viewModel.currentDistrict.collectAsStateWithLifecycle()
    val districtBanner by viewModel.districtBanner.collectAsStateWithLifecycle()
    val gpsTarget by viewModel.gpsTargetVenue.collectAsStateWithLifecycle()
    val nearestVenue by viewModel.nearestVenue.collectAsStateWithLifecycle()
    val activePanel by viewModel.activePanel.collectAsStateWithLifecycle()
    val manuscripts by viewModel.manuscripts.collectAsStateWithLifecycle()
    val onlinePlayers by viewModel.onlinePlayers.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val socialEvents by viewModel.socialEvents.collectAsStateWithLifecycle()
    val showcaseBooks by viewModel.showcaseBooks.collectAsStateWithLifecycle()
    val publishingTab by viewModel.publishingInitialTab.collectAsStateWithLifecycle()
    val activeDeskVenue by viewModel.activeDeskVenue.collectAsStateWithLifecycle()
    val activeManuscript by viewModel.activeManuscript.collectAsStateWithLifecycle()
    val offlineSummary by viewModel.offlineSummary.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()

    // Sims 4 simulation states
    val homeFurniture by viewModel.homeFurniture.collectAsStateWithLifecycle()
    val simSpeed by viewModel.simSpeed.collectAsStateWithLifecycle()
    val isBuildMode by viewModel.isBuildMode.collectAsStateWithLifecycle()
    val selectedBuildKind by viewModel.selectedBuildKind.collectAsStateWithLifecycle()
    val buildRotation by viewModel.buildRotation.collectAsStateWithLifecycle()
    val selectedFurnitureId by viewModel.selectedFurnitureId.collectAsStateWithLifecycle()
    val worldTapTarget by viewModel.worldTapTarget.collectAsStateWithLifecycle()
    val nearestFurniture by viewModel.nearestFurniture.collectAsStateWithLifecycle()
    val showNeedsPopover by viewModel.showNeedsPopover.collectAsStateWithLifecycle()

    val pendingSocialCount = socialEvents.count { it.toUid == profile.userId && it.status == "PENDING" }
    val fameStars = reputationToStars(profile.reputation)
    val simMood = remember(profile, isSeated) { computeSimMood(profile, isSeated) }
    val selectedFurniture = remember(homeFurniture, selectedFurnitureId) {
        homeFurniture.firstOrNull { it.id == selectedFurnitureId }
    }
    val comfortScore = remember(homeFurniture) { homeFurniture.sumOf { it.kind.comfortScore } }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed live 3D 4-district Istanbul open world + cutaway Sims 4 home lot
        ModaWorldCanvas(
            profile = profile,
            playerX = playerX,
            playerZ = playerZ,
            playerFacing = playerFacing,
            isMoving = isMoving,
            isSprinting = isSprinting,
            isSeated = isSeated,
            typingPulse = typingPulse,
            simMood = simMood,
            isBuildMode = isBuildMode,
            selectedFurnitureId = selectedFurnitureId,
            placedFurniture = homeFurniture,
            cameraYaw = cameraYaw,
            cameraZoom = cameraZoom,
            timeSec = worldTime,
            timeMood = timeMood,
            vehicles = viewModel.vehicles,
            pedestrians = viewModel.pedestrians,
            onlinePlayers = onlinePlayers,
            nearestVenue = nearestVenue,
            gpsTarget = gpsTarget,
            onGroundTap = viewModel::onGroundTap,
            onNpcTap = viewModel::onNpcTap,
            onFurnitureTap = viewModel::onFurnitureTap,
            onHomeGridTap = viewModel::onHomeGridTap
        )

        // Build/Buy Mode Overlay (Sims 4 House Customizer)
        if (isBuildMode && activePanel == ActivePanel.NONE) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InkNavyDeep.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = BrassGold, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Moda Evim · Seviye ${profile.homeTier}/3", style = MaterialTheme.typography.labelLarge, color = ParchmentLight)
                            Text("Boş karelere dokunarak yerleştir", style = MaterialTheme.typography.labelSmall, color = Color(0xFF7BE8C6))
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InkNavyDeep.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, ParchmentBorder.copy(alpha = 0.35f))
                ) {
                    Row {
                        IconButton(onClick = { viewModel.rotateCamera(-0.35f) }) {
                            Icon(Icons.Rounded.RotateLeft, contentDescription = "Kamerayı sola döndür", tint = ParchmentLight)
                        }
                        IconButton(onClick = { viewModel.rotateCamera(0.35f) }) {
                            Icon(Icons.Rounded.RotateRight, contentDescription = "Kamerayı sağa döndür", tint = ParchmentLight)
                        }
                    }
                }
            }

            BuildBuyDock(
                profile = profile,
                placedFurniture = homeFurniture,
                selectedKind = selectedBuildKind,
                buildRotation = buildRotation,
                selectedItem = selectedFurniture,
                onSelectKind = viewModel::selectBuildKind,
                onRotateBuild = viewModel::rotateBuild,
                onRotateSelectedItem = viewModel::rotateSelectedItem,
                onSellSelectedItem = viewModel::sellSelectedItem,
                onClearSelectedItem = viewModel::clearSelectedFurniture,
                onApplyFloor = viewModel::applyHomeFloor,
                onApplyWall = viewModel::applyHomeWall,
                onUpgradeTier = viewModel::upgradeHomeTier,
                onExitBuildMode = viewModel::exitBuildMode,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Live Simulation HUD
        if (!isBuildMode && !isSeated && activePanel == ActivePanel.NONE) {
            // Top HUD: Left = Status card (Cash, Mood Plumbob, Fame, 5 Needs) + Quick Pills, Right = Radar Minimap + Sign-out
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Sims 4 + GTA Author Status Card (tappable to open full 5-Need Popover)
                    Surface(
                        onClick = viewModel::toggleNeedsPopover,
                        shape = RoundedCornerShape(16.dp),
                        color = InkNavyDeep.copy(alpha = 0.88f),
                        border = BorderStroke(1.2.dp, parseHexColor(simMood.plumbobHex, BrassGold).copy(alpha = 0.78f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.testTag("status_needs_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${profile.money} ₺",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE7BE68)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.People, contentDescription = null, tint = Color(0xFF8CD5DE), modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("${onlinePlayers.size.coerceAtLeast(1)}", style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
                                    }
                                }

                                // Sims Plumbob Mood Pill
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = parseHexColor(simMood.badgeHex, InkNavy)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(simMood.plumbobHex))
                                        )
                                        Text(
                                            text = simMood.label,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SurfaceWhite
                                        )
                                    }
                                }
                            }

                            // 5-Star Literary Fame Row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                for (i in 1..5) {
                                    Icon(
                                        imageVector = if (i <= fameStars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = null,
                                        tint = if (i <= fameStars) BrassGold else ParchmentLight.copy(alpha = 0.35f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ŞÖHRET ${profile.reputation}", fontSize = 9.sp, color = ParchmentLight.copy(alpha = 0.72f), letterSpacing = 0.5.sp)
                            }

                            // 5 Sims Needs slim gauges
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MiniGauge(label = "EN", value = profile.energy, color = ModaSage, modifier = Modifier.weight(1f))
                                MiniGauge(label = "İL", value = profile.inspiration, color = MarmaraTeal, modifier = Modifier.weight(1f))
                                MiniGauge(label = "HJ", value = profile.hygiene, color = Color(0xFF4F93A8), modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MiniGauge(label = "EĞ", value = profile.funNeed, color = BrassGold, modifier = Modifier.weight(1f))
                                MiniGauge(label = "SO", value = profile.socialNeed, color = Terracotta, modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Compact quick navigation + Sims Build/Speed pills
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuickPill(
                            icon = Icons.Rounded.Build,
                            label = "İnşa Et",
                            testTag = "build_mode_pill",
                            highlight = nearestVenue == VenueId.STUDIO
                        ) {
                            viewModel.enterBuildMode()
                        }
                        QuickPill(
                            icon = Icons.Rounded.Home,
                            label = "Evim",
                            testTag = "go_home_pill"
                        ) {
                            viewModel.goHome()
                        }
                        QuickPill(
                            icon = when (simSpeed) {
                                SimSpeed.PAUSED -> Icons.Rounded.Pause
                                SimSpeed.NORMAL -> Icons.Rounded.PlayArrow
                                SimSpeed.FAST, SimSpeed.ULTRA -> Icons.Rounded.FastForward
                            },
                            label = simSpeed.label,
                            testTag = "sim_speed_pill",
                            highlight = simSpeed != SimSpeed.NORMAL
                        ) {
                            viewModel.cycleSimSpeed()
                        }
                        QuickPill(Icons.Rounded.AutoStories, "Dosya (${manuscripts.size})", "nav_publishing_pill") {
                            viewModel.openPanel(ActivePanel.PUBLISHING)
                        }
                        QuickPill(
                            Icons.Rounded.Forum,
                            if (pendingSocialCount > 0) "Sosyal ($pendingSocialCount)" else "Sosyal",
                            "nav_social_pill",
                            highlight = pendingSocialCount > 0
                        ) {
                            viewModel.openPanel(ActivePanel.SOCIAL)
                        }
                        QuickPill(Icons.Rounded.Storefront, "Vitrin", "nav_showcase_pill") {
                            viewModel.openPanel(ActivePanel.SHOWCASE)
                        }
                        QuickPill(
                            icon = when (timeMood) {
                                TimeMood.MORNING -> Icons.Rounded.WbSunny
                                TimeMood.GOLDEN -> Icons.Rounded.WbTwilight
                                TimeMood.NIGHT -> Icons.Rounded.NightsStay
                            },
                            label = timeMood.label,
                            testTag = "cycle_time_pill"
                        ) {
                            viewModel.cycleTimeMood()
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Top-Right: GTA-style Live Radar Minimap + Sign-out icon
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WorldMinimap(
                        playerX = playerX,
                        playerZ = playerZ,
                        playerFacing = playerFacing,
                        currentDistrict = currentDistrict,
                        timeMood = timeMood,
                        timeSec = worldTime,
                        gpsTarget = gpsTarget,
                        vehicles = viewModel.vehicles,
                        onlinePlayers = onlinePlayers,
                        selfUserId = profile.userId,
                        onClick = { viewModel.openPanel(ActivePanel.MAP) }
                    )
                    Surface(
                        shape = CircleShape,
                        color = InkNavyDeep.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, ParchmentBorder.copy(alpha = 0.35f))
                    ) {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Çıkış Yap",
                                tint = ParchmentLight,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Cinematic GTA-style District Entry Banner
            AnimatedVisibility(
                visible = districtBanner != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 188.dp, start = 24.dp, end = 24.dp)
            ) {
                districtBanner?.let { district ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = InkNavyDeep.copy(alpha = 0.9f),
                        border = BorderStroke(1.5.dp, parseHexColor(district.accentHex, BrassGold)),
                        shadowElevation = 10.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "SEMT GİRİŞİ",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassGold,
                                letterSpacing = 1.6.sp
                            )
                            Text(
                                text = district.title.uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = ParchmentLight
                            )
                            Text(
                                text = district.subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = ParchmentLight.copy(alpha = 0.82f)
                            )
                        }
                    }
                }
            }

            // Bottom Controls: Joystick (Left) + Sprint / Camera / GPS / Interact (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                VirtualJoystick(onMove = viewModel::setJoystick)

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // GPS Cancel chip when route is active
                    gpsTarget?.let { target ->
                        Surface(
                            onClick = { viewModel.clearGpsTarget() },
                            shape = RoundedCornerShape(50),
                            color = InkNavyDeep.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, Color(0xFFFAD34F)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("clear_gps_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("GPS: ${target.title}", style = MaterialTheme.typography.labelMedium, color = Color(0xFFFAD34F))
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Rounded.Close, contentDescription = "GPS iptal", tint = ParchmentLight, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Sprint toggle button (Koş)
                        Surface(
                            onClick = viewModel::toggleSprint,
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSprinting) Terracotta else InkNavyDeep.copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, if (isSprinting) BrassGold else ParchmentBorder.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("sprint_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.DirectionsRun,
                                    contentDescription = "Koş",
                                    tint = ParchmentLight,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isSprinting) "Koşuyor" else "Koş",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ParchmentLight
                                )
                            }
                        }

                        // Camera Orbit / Zoom bar
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = InkNavyDeep.copy(alpha = 0.8f)
                        ) {
                            Row {
                                IconButton(onClick = { viewModel.rotateCamera(-0.30f) }) {
                                    Icon(Icons.Rounded.RotateLeft, contentDescription = "Sola döndür", tint = ParchmentLight, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { viewModel.rotateCamera(0.30f) }) {
                                    Icon(Icons.Rounded.RotateRight, contentDescription = "Sağa döndür", tint = ParchmentLight, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { viewModel.adjustZoom(0.18f) }) {
                                    Icon(Icons.Rounded.ZoomIn, contentDescription = "Yakınlaş", tint = ParchmentLight, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { viewModel.adjustZoom(-0.18f) }) {
                                    Icon(Icons.Rounded.ZoomOut, contentDescription = "Uzaklaş", tint = ParchmentLight, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Contextual Home Furniture OR Venue Interact Button
                    val nearbyFurn = nearestFurniture
                    if (nearbyFurn != null) {
                        Button(
                            onClick = { viewModel.useFurniture(nearbyFurn) },
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ModaSage),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("interact_furniture_button")
                        ) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = nearbyFurn.kind.actionLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SurfaceWhite
                                )
                                Text(
                                    text = "${nearbyFurn.kind.label} · ${nearbyFurn.kind.needHint}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentLight.copy(alpha = 0.88f)
                                )
                            }
                        }
                    } else {
                        nearestVenue?.let { venue ->
                            val isHome = venue == VenueId.STUDIO
                            Button(
                                onClick = {
                                    if (isHome) viewModel.enterBuildMode()
                                    else viewModel.interactWithNearestVenue()
                                },
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = if (isHome) MarmaraTeal else Terracotta),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("interact_venue_button")
                            ) {
                                Icon(
                                    imageVector = if (isHome) Icons.Rounded.Build else Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = when {
                                            isHome -> "Ev İnşa & Dekor"
                                            venue.hasDesk -> "Masaya Otur & Yaz"
                                            else -> venue.title
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SurfaceWhite
                                    )
                                    Text(
                                        text = "${venue.district.shortTitle} · ${venue.subtitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ParchmentLight.copy(alpha = 0.88f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sims 4 Pie-Menu Card when tapping an NPC or Furniture item in the 3D world
            worldTapTarget?.let { target ->
                SimsPieActionCard(
                    target = target,
                    profile = profile,
                    onDismiss = viewModel::dismissTapTarget,
                    onUseFurniture = viewModel::useFurniture,
                    onEditFurnitureInBuild = { item -> viewModel.enterBuildMode(item.id) },
                    onNpcGreet = viewModel::npcGreet,
                    onNpcDeepTalk = viewModel::npcDeepTalk,
                    onNpcJoke = viewModel::npcJoke,
                    onNpcBuyCoffee = viewModel::buyCoffeeFor,
                    onOpenSocialWithNpc = {
                        viewModel.dismissTapTarget()
                        viewModel.openPanel(ActivePanel.SOCIAL)
                    },
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 20.dp)
                )
            }

            // Sims 4 Needs & Mood Popover
            if (showNeedsPopover) {
                SimNeedsPopover(
                    profile = profile,
                    mood = simMood,
                    comfortScore = comfortScore,
                    onGoHome = viewModel::goHome,
                    onOpenBuild = { viewModel.enterBuildMode() },
                    onClose = viewModel::closeNeedsPopover,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 20.dp)
                )
            }
        }

        // Toast Banner
        AnimatedVisibility(
            visible = toast != null && activePanel == ActivePanel.NONE && districtBanner == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = if (isBuildMode) 68.dp else 186.dp, start = 20.dp, end = 20.dp)
        ) {
            toast?.let { t ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = parseHexColor(t.accentHex, InkNavy).copy(alpha = 0.94f),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = t.text,
                        color = ParchmentLight,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Active Sheets & Dialogs
        when (activePanel) {
            ActivePanel.WRITING_DESK -> {
                activeManuscript?.let { ms ->
                    WritingDeskOverlay(
                        venue = activeDeskVenue,
                        manuscript = ms,
                        backgroundBonus = viewModel.backgroundQualityBonus(profile.background),
                        onTypingPulse = viewModel::triggerTypingPulse,
                        onSaveText = viewModel::saveManuscriptText,
                        onStandUp = viewModel::standUpFromDesk
                    )
                }
            }

            ActivePanel.PUBLISHING -> {
                PublishingSheet(
                    money = profile.money,
                    manuscripts = manuscripts,
                    initialTab = publishingTab,
                    onClose = viewModel::closePanel,
                    onCreateDraft = viewModel::createNewDraft,
                    onOpenWritingDesk = { ms ->
                        viewModel.openWritingDesk(nearestVenue?.takeIf { it.hasDesk } ?: VenueId.LIBRARY, ms)
                    },
                    onSubmitToPublisher = viewModel::submitToPublisher,
                    onStartSelfPublish = viewModel::startSelfPublish,
                    onAdvanceStage = viewModel::advanceManuscriptStage,
                    onSignAuthor = viewModel::signAuthor
                )
            }

            ActivePanel.SOCIAL -> {
                SocialSheet(
                    profile = profile,
                    onlinePlayers = onlinePlayers,
                    chatMessages = chatMessages,
                    socialEvents = socialEvents,
                    onClose = viewModel::closePanel,
                    onSendChat = viewModel::sendChat,
                    onSendFriendRequest = viewModel::sendFriendRequest,
                    onBuyCoffee = viewModel::buyCoffeeFor,
                    onSendMarriageProposal = viewModel::sendMarriageProposal,
                    onRespondEvent = viewModel::respondToSocialEvent
                )
            }

            ActivePanel.MAP -> {
                DistrictMapSheet(
                    playerX = playerX,
                    playerZ = playerZ,
                    currentDistrict = currentDistrict,
                    currentVenue = nearestVenue,
                    gpsTarget = gpsTarget,
                    vehicles = viewModel.vehicles,
                    onlinePlayers = onlinePlayers,
                    selfUserId = profile.userId,
                    onSetGps = viewModel::setGpsTarget,
                    onFastTravel = viewModel::fastTravelTo,
                    onClose = viewModel::closePanel
                )
            }

            ActivePanel.SHOWCASE -> {
                ShowcaseSheet(
                    books = showcaseBooks,
                    onClose = viewModel::closePanel
                )
            }

            ActivePanel.JEWELER -> {
                JewelerDialog(
                    money = profile.money,
                    ownedRing = profile.ownedRing,
                    onBuyRing = viewModel::buyRing,
                    onDismiss = viewModel::closePanel
                )
            }

            ActivePanel.NONE -> Unit
        }

        offlineSummary?.let { summary ->
            OfflineWelcomeDialog(
                summary = summary,
                onDismiss = viewModel::dismissOfflineSummary
            )
        }
    }
}

@Composable
private fun MiniGauge(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
    val barColor = if (value < 25) Color(0xFFD64545) else color
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, fontSize = 8.5.sp, color = ParchmentLight.copy(alpha = 0.78f), fontWeight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((value.coerceIn(0, 100) / 100f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun QuickPill(
    icon: ImageVector,
    label: String,
    testTag: String,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (highlight) Terracotta else SurfaceWhite.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, if (highlight) BrassGold else ParchmentBorder),
        shadowElevation = 3.dp,
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (highlight) SurfaceWhite else InkNavy,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlight) SurfaceWhite else InkNavy
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val maxRadius = 46f

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(106.dp)
            .clip(CircleShape)
            .background(InkNavyDeep.copy(alpha = 0.56f))
            .border(1.5.dp, BrassGold.copy(alpha = 0.6f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knob = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knob = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knob + dragAmount
                        val len = hypot(next.x, next.y)
                        knob = if (len > maxRadius) next * (maxRadius / len) else next
                        onMove(knob.x / maxRadius, knob.y / maxRadius)
                    }
                )
            }
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knob.x.roundToInt(), knob.y.roundToInt()) }
                .size(44.dp)
                .clip(CircleShape)
                .background(ParchmentLight.copy(alpha = 0.94f))
                .border(2.dp, Terracotta, CircleShape)
        )
    }
}
