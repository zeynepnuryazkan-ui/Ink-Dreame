package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.PlayerProfile
import com.example.ui.panels.DistrictMapSheet
import com.example.ui.panels.JewelerDialog
import com.example.ui.panels.OfflineWelcomeDialog
import com.example.ui.panels.PublishingSheet
import com.example.ui.panels.ShowcaseSheet
import com.example.ui.panels.SocialSheet
import com.example.ui.panels.WritingDeskOverlay
import com.example.ui.theme.BrassGold
import com.example.ui.theme.InkNavy
import com.example.ui.theme.MarmaraTeal
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Terracotta
import com.example.ui.world.ModaWorldCanvas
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
    val isSeated by viewModel.isSeated.collectAsStateWithLifecycle()
    val typingPulse by viewModel.typingPulse.collectAsStateWithLifecycle()
    val cameraYaw by viewModel.cameraYaw.collectAsStateWithLifecycle()
    val cameraZoom by viewModel.cameraZoom.collectAsStateWithLifecycle()
    val worldTime by viewModel.worldTime.collectAsStateWithLifecycle()
    val taxiX by viewModel.taxiX.collectAsStateWithLifecycle()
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

    val pendingSocialCount = socialEvents.count { it.toUid == profile.userId && it.status == "PENDING" }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed live 3D Kadıköy–Moda–Sahil district canvas
        ModaWorldCanvas(
            profile = profile,
            playerX = playerX,
            playerZ = playerZ,
            playerFacing = playerFacing,
            isMoving = isMoving,
            isSeated = isSeated,
            typingPulse = typingPulse,
            cameraYaw = cameraYaw,
            cameraZoom = cameraZoom,
            timeSec = worldTime,
            taxiX = taxiX,
            pedestrians = viewModel.pedestrians,
            onlinePlayers = onlinePlayers,
            nearestVenue = nearestVenue,
            onGroundTap = viewModel::onGroundTap
        )

        // HUD shown only when walking freely (cleanly hidden while seated typing!)
        if (!isSeated && activePanel == ActivePanel.NONE) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Author Stats Strip
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = InkNavy.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${profile.money} ₺",
                                style = MaterialTheme.typography.titleSmall,
                                color = BrassGold
                            )
                            HudStat(Icons.Rounded.Bolt, "${profile.energy}")
                            HudStat(Icons.Rounded.Lightbulb, "${profile.inspiration}")
                            HudStat(Icons.Rounded.People, "${onlinePlayers.size.coerceAtLeast(1)}")
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = InkNavy.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, ParchmentBorder.copy(alpha = 0.4f))
                    ) {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Çıkış Yap",
                                tint = ParchmentLight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Quick Navigation Pills
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickPill(Icons.Rounded.Map, "Harita", "nav_map_pill") {
                        viewModel.openPanel(ActivePanel.MAP)
                    }
                    QuickPill(Icons.Rounded.AutoStories, "Dosyalar (${manuscripts.size})", "nav_publishing_pill") {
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
                }
            }

            // Bottom Controls: Virtual Joystick + Camera Buttons + Contextual Interact Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                VirtualJoystick(
                    onMove = viewModel::setJoystick
                )

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Compact Camera Orbit / Zoom Controls
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InkNavy.copy(alpha = 0.78f)
                    ) {
                        Row {
                            IconButton(onClick = { viewModel.rotateCamera(-0.28f) }) {
                                Icon(Icons.Rounded.RotateLeft, contentDescription = "Sola döndür", tint = ParchmentLight, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { viewModel.rotateCamera(0.28f) }) {
                                Icon(Icons.Rounded.RotateRight, contentDescription = "Sağa döndür", tint = ParchmentLight, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { viewModel.adjustZoom(0.18f) }) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = "Yakınlaş", tint = ParchmentLight, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { viewModel.adjustZoom(-0.18f) }) {
                                Icon(Icons.Rounded.ZoomOut, contentDescription = "Uzaklaş", tint = ParchmentLight, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    // Contextual Venue Interact Button
                    nearestVenue?.let { venue ->
                        Button(
                            onClick = { viewModel.interactWithNearestVenue() },
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Terracotta),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("interact_venue_button")
                        ) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (venue.hasDesk) "Masaya Otur & Yaz" else venue.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SurfaceWhite
                                )
                                Text(
                                    text = venue.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentLight.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated Toast Notification Banner
        AnimatedVisibility(
            visible = toast != null && activePanel == ActivePanel.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 112.dp, start = 20.dp, end = 20.dp)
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

        // Active Overlays & Sheets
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
                        viewModel.openWritingDesk(nearestVenue?.takeIf { it.hasDesk } ?: com.example.data.model.VenueId.LIBRARY, ms)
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
                    currentVenue = nearestVenue,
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

        // Offline real-time welcome-back progression modal
        offlineSummary?.let { summary ->
            OfflineWelcomeDialog(
                summary = summary,
                onDismiss = viewModel::dismissOfflineSummary
            )
        }
    }
}

@Composable
private fun HudStat(icon: ImageVector, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = ParchmentLight, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(3.dp))
        Text(value, style = MaterialTheme.typography.labelLarge, color = ParchmentLight)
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
        color = if (highlight) Terracotta else SurfaceWhite.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, if (highlight) BrassGold else ParchmentBorder),
        shadowElevation = 3.dp,
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (highlight) SurfaceWhite else InkNavy,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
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
            .size(104.dp)
            .clip(CircleShape)
            .background(InkNavy.copy(alpha = 0.48f))
            .border(1.5.dp, BrassGold.copy(alpha = 0.55f), CircleShape)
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
                .background(ParchmentLight.copy(alpha = 0.92f))
                .border(2.dp, Terracotta, CircleShape)
        )
    }
}
