package com.example.ui.world

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.model.HOME_LOT_CENTER_X
import com.example.data.model.HOME_LOT_CENTER_Z
import com.example.data.model.PedestrianState
import com.example.data.model.PlacedFurniture
import com.example.data.model.PlayerPresence
import com.example.data.model.PlayerProfile
import com.example.data.model.SimMood
import com.example.data.model.TimeMood
import com.example.data.model.VehicleState
import com.example.data.model.VenueId
import com.example.data.model.homeGridToWorld
import com.example.data.model.worldToHomeGrid
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun ModaWorldCanvas(
    profile: PlayerProfile,
    playerX: Float,
    playerZ: Float,
    playerFacing: Float,
    isMoving: Boolean,
    isSprinting: Boolean,
    isSeated: Boolean,
    typingPulse: Float,
    simMood: SimMood,
    isBuildMode: Boolean,
    selectedFurnitureId: String?,
    placedFurniture: List<PlacedFurniture>,
    cameraYaw: Float,
    cameraZoom: Float,
    timeSec: Float,
    timeMood: TimeMood,
    vehicles: List<VehicleState>,
    pedestrians: List<PedestrianState>,
    onlinePlayers: List<PlayerPresence>,
    nearestVenue: VenueId?,
    gpsTarget: VenueId?,
    onGroundTap: (Float, Float) -> Unit,
    onNpcTap: (PlayerPresence) -> Unit,
    onFurnitureTap: (PlacedFurniture) -> Unit,
    onHomeGridTap: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }
    val subLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
    }

    val occupiedTiles = remember(placedFurniture) {
        placedFurniture.map { it.gridX to it.gridZ }.toSet()
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(
                cameraYaw, cameraZoom, playerX, playerZ, isSeated,
                isBuildMode, onlinePlayers, placedFurniture
            ) {
                detectTapGestures { tapOffset ->
                    if (isSeated && !isBuildMode) return@detectTapGestures
                    val targetX = if (isBuildMode) HOME_LOT_CENTER_X else playerX
                    val targetZ = if (isBuildMode) HOME_LOT_CENTER_Z else playerZ
                    val camDist = when {
                        isBuildMode -> 19.5f
                        else -> (31f / cameraZoom).coerceIn(15f, 50f)
                    }
                    val camPitch = if (isBuildMode) 0.72f else 0.58f
                    val cam = Camera3D(
                        targetX = targetX,
                        targetY = if (isBuildMode) 0.8f else 1.4f,
                        targetZ = targetZ,
                        yaw = cameraYaw,
                        pitch = camPitch,
                        distance = camDist,
                        width = size.width.toFloat(),
                        height = size.height.toFloat()
                    )
                    val ground = cam.screenToGround(tapOffset.x, tapOffset.y) ?: return@detectTapGestures
                    val (gx, gz) = ground

                    if (isBuildMode) {
                        val tappedItem = placedFurniture.minByOrNull { item ->
                            val (ix, iz) = homeGridToWorld(item.gridX, item.gridZ)
                            hypot(gx - ix, gz - iz)
                        }?.takeIf { item ->
                            val (ix, iz) = homeGridToWorld(item.gridX, item.gridZ)
                            hypot(gx - ix, gz - iz) < 1.25f
                        }
                        if (tappedItem != null) {
                            onFurnitureTap(tappedItem)
                            return@detectTapGestures
                        }
                        worldToHomeGrid(gx, gz)?.let { (tileX, tileZ) ->
                            onHomeGridTap(tileX, tileZ)
                        }
                        return@detectTapGestures
                    }

                    // Live mode: check NPC tap first
                    val tappedNpc = onlinePlayers
                        .filter { it.userId != profile.userId }
                        .minByOrNull { hypot(gx - it.posX.toFloat(), gz - it.posZ.toFloat()) }
                        ?.takeIf { hypot(gx - it.posX.toFloat(), gz - it.posZ.toFloat()) < 2.2f }
                    if (tappedNpc != null) {
                        onNpcTap(tappedNpc)
                        return@detectTapGestures
                    }

                    // Check placed furniture tap inside home lot
                    val tappedFurniture = placedFurniture.minByOrNull { item ->
                        val (ix, iz) = homeGridToWorld(item.gridX, item.gridZ)
                        hypot(gx - ix, gz - iz)
                    }?.takeIf { item ->
                        val (ix, iz) = homeGridToWorld(item.gridX, item.gridZ)
                        hypot(gx - ix, gz - iz) < 1.35f
                    }
                    if (tappedFurniture != null) {
                        onFurnitureTap(tappedFurniture)
                        return@detectTapGestures
                    }

                    onGroundTap(gx, gz)
                }
            }
    ) {
        val w = size.width
        val h = size.height

        drawSkyAndAtmosphere(timeMood = timeMood, width = w, height = h)

        val camDist = when {
            isBuildMode -> 19.5f
            isSeated -> 10.5f
            else -> (31f / cameraZoom).coerceIn(15f, 50f)
        }
        val camPitch = when {
            isBuildMode -> 0.72f
            isSeated -> 0.40f
            else -> 0.58f
        }
        val camYaw = if (isSeated && !isBuildMode) cameraYaw + 0.55f else cameraYaw
        val camTargetX = if (isBuildMode) HOME_LOT_CENTER_X else playerX
        val camTargetY = if (isBuildMode) 0.8f else if (isSeated) 1.5f else 1.4f
        val camTargetZ = if (isBuildMode) HOME_LOT_CENTER_Z else playerZ

        val cam = Camera3D(
            targetX = camTargetX,
            targetY = camTargetY,
            targetZ = camTargetZ,
            yaw = camYaw,
            pitch = camPitch,
            distance = camDist,
            width = w,
            height = h
        )

        drawCityGroundAndRoads(cam = cam, timeMood = timeMood, timeSec = timeSec)

        // Draw walkable Sims-4 open house floor & grid directly on ground plane
        drawBuildableHomeLot(
            cam = cam,
            profile = profile,
            isBuildMode = isBuildMode,
            occupiedTiles = occupiedTiles,
            timeMood = timeMood,
            timeSec = timeSec,
            labelPaint = labelPaint
        )

        if (gpsTarget != null && !isSeated && !isBuildMode) {
            drawGpsRouteOnGround(cam, playerX, playerZ, gpsTarget, timeSec)
        }

        val items = mutableListOf<RenderItem>()
        fun addDepthItem(wx: Float, wy: Float, wz: Float, draw: DrawScope.() -> Unit) {
            val p = cam.project(wx, wy, wz) ?: return
            items.add(RenderItem(p.depth, draw))
        }

        // Distant perimeter skyline apartments
        addDepthItem(0f, 5f, -45f) {
            drawDistrictSkylineBackdrop(cam, timeMood)
        }

        // Placed home furniture items (depth-sorted with the player!)
        for (item in placedFurniture) {
            val (fx, fz) = homeGridToWorld(item.gridX, item.gridZ)
            val isSel = selectedFurnitureId == item.id
            addDepthItem(fx, 0.7f, fz) {
                drawPlacedFurniture3D(
                    cam = cam,
                    item = item,
                    isSelected = isSel,
                    timeMood = timeMood,
                    timeSec = timeSec
                )
            }
        }

        // All public city venues (STUDIO is rendered via drawBuildableHomeLot above)
        for (venue in VenueId.entries) {
            if (venue == VenueId.STUDIO) continue
            val isNearest = nearestVenue == venue
            val isGps = gpsTarget == venue
            addDepthItem(venue.x, 1.5f, venue.z) {
                drawVenueBuilding(
                    cam = cam,
                    venue = venue,
                    isNearest = isNearest,
                    isGps = isGps,
                    timeMood = timeMood,
                    timeSec = timeSec,
                    labelPaint = labelPaint,
                    subLabelPaint = subLabelPaint
                )
            }

            val doorZ = if (venue == VenueId.PIER || venue == VenueId.FERRY_TERMINAL) venue.z - 2f else venue.z + venue.depth * 0.5f + 1.8f
            val doorP = cam.project(venue.x, 0.05f, doorZ)
            if (doorP != null) {
                items.add(RenderItem(doorP.depth + 3f) {
                    val pulse = 1f + sin(timeSec * 3.5f) * 0.14f
                    val ringR = (if (isNearest || isGps) 1.6f else 1.0f) * doorP.scale * pulse
                    val ringColor = when {
                        isGps -> Color(0xFFFAD34F)
                        isNearest -> Color(0xFFE5B96B)
                        else -> parseHexColor(venue.district.accentHex, Color(0xFFA84A35))
                    }
                    drawOval(
                        color = ringColor.copy(alpha = if (isNearest || isGps) 0.44f else 0.18f),
                        topLeft = Offset(doorP.x - ringR, doorP.y - ringR * 0.45f),
                        size = Size(ringR * 2f, ringR * 0.9f)
                    )
                    if (isNearest || isGps) {
                        drawOval(
                            color = Color(0xFFFBF6EC),
                            topLeft = Offset(doorP.x - ringR, doorP.y - ringR * 0.45f),
                            size = Size(ringR * 2f, ringR * 0.9f),
                            style = Stroke(width = 2.4f)
                        )
                    }
                })
            }

            if (venue.hasDesk) {
                val deskZ = venue.z + venue.depth * 0.5f + 1.15f
                addDepthItem(venue.x, 0.5f, deskZ) {
                    drawWritingDesk3D(cam, venue.x, deskZ, isNearest && isSeated, timeSec)
                }
            }
        }

        // Wedding arch at tip of Evlilik İskelesi
        addDepthItem(0f, 2f, 27.0f) {
            val lBase = cam.project(-2.3f, 0.15f, 27f)
            val lTop = cam.project(-2.3f, 3.6f, 27f)
            val rBase = cam.project(2.3f, 0.15f, 27f)
            val rTop = cam.project(2.3f, 3.6f, 27f)
            val peak = cam.project(0f, 4.7f, 27f)
            if (lBase != null && lTop != null && rBase != null && rTop != null && peak != null) {
                drawLine(Color(0xFFFBF6EC), Offset(lBase.x, lBase.y), Offset(lTop.x, lTop.y), strokeWidth = 6f)
                drawLine(Color(0xFFFBF6EC), Offset(rBase.x, rBase.y), Offset(rTop.x, rTop.y), strokeWidth = 6f)
                val arch = Path().apply {
                    moveTo(lTop.x, lTop.y)
                    quadraticTo(peak.x, peak.y - 12f, rTop.x, rTop.y)
                }
                drawPath(arch, Color(0xFFFBF6EC), style = Stroke(width = 6f))
                drawCircle(Color(0xFFC86475), 6.5f, Offset(lTop.x, lTop.y))
                drawCircle(Color(0xFFC86475), 6.5f, Offset(rTop.x, rTop.y))
                drawCircle(Color(0xFFE5B96B), 7.5f, Offset(peak.x, peak.y - 6f))
            }
        }

        // Trees across all 4 districts
        val treeCoords = listOf(
            -48f to -14f, -32.5f to -14f, -14.8f to -14f, 22f to -13f, 40f to -13f,
            -48f to 4f, -30f to 6f, -44f to 11f, -32f to 11f, 22f to 5f, 22f to 11f,
            -38f to -30f, -4f to -30f, 14f to -31f, 42f to -30f, 52f to 10f
        )
        for ((tx, tz) in treeCoords) {
            addDepthItem(tx, 1.8f, tz) {
                drawTree3D(cam, tx, tz, timeSec + tx * 0.2f, timeMood)
            }
        }

        // Moving Istanbul vehicles
        for (v in vehicles) {
            addDepthItem(v.x, 1.0f, v.z) {
                drawVehicle3D(cam, v, timeMood, timeSec)
            }
        }

        // Street lamps
        val lamps = listOf(
            -42f to 12.6f, -20f to 12.6f, -6f to 12.6f, 10f to 12.6f, 26f to 12.6f, 44f to 12.6f,
            -30f to -18.2f, -4f to -18.2f, 16f to -18.2f, 36f to -18.2f
        )
        for ((lx, lz) in lamps) {
            addDepthItem(lx, 2.2f, lz) {
                val b = cam.project(lx, 0f, lz)
                val t = cam.project(lx, 4.4f, lz)
                if (b != null && t != null) {
                    drawLine(Color(0xFF2B2F36), Offset(b.x, b.y), Offset(t.x, t.y), strokeWidth = 3.2f)
                    val glowAlpha = when (timeMood) {
                        TimeMood.NIGHT -> 0.52f
                        TimeMood.GOLDEN -> 0.28f
                        TimeMood.MORNING -> 0.08f
                    }
                    drawCircle(Color(0xFFFFD98E).copy(alpha = glowAlpha), (if (timeMood == TimeMood.NIGHT) 1.8f else 1.0f) * t.scale, Offset(t.x, t.y))
                    drawCircle(Color(0xFFFFF1C1), 0.36f * t.scale, Offset(t.x, t.y))
                }
            }
        }

        // Ambient local pedestrians
        for (ped in pedestrians) {
            addDepthItem(ped.x, 1.0f, ped.z) {
                drawWorldHuman3D(
                    cam = cam,
                    x = ped.x,
                    z = ped.z,
                    facing = if (ped.dir >= 0) 1.57f else -1.57f,
                    skinColor = parseHexColor(ped.skinTone, Color(0xFFE4B896)),
                    hairStyle = "SHORT",
                    hairColor = parseHexColor(ped.hairColor, Color(0xFF2C1E1A)),
                    outfitColor = parseHexColor(ped.outfitColor, Color(0xFF4F6F61)),
                    glassesOn = false,
                    walkPhase = timeSec * 7f + ped.id,
                    isMoving = true,
                    isSprinting = false,
                    isSeated = false,
                    typingPulse = 0f,
                    nameLabel = null,
                    spouseBadge = null,
                    isSelf = false,
                    labelPaint = labelPaint
                )
            }
        }

        // Local Istanbul NPC authors
        for (other in onlinePlayers) {
            if (other.userId == profile.userId) continue
            addDepthItem(other.posX.toFloat(), 1.0f, other.posZ.toFloat()) {
                drawWorldHuman3D(
                    cam = cam,
                    x = other.posX.toFloat(),
                    z = other.posZ.toFloat(),
                    facing = other.facing.toFloat(),
                    skinColor = parseHexColor(other.skinTone, Color(0xFFE4B896)),
                    hairStyle = other.hairStyle,
                    hairColor = parseHexColor(other.hairColor, Color(0xFF2C1E1A)),
                    outfitColor = parseHexColor(other.outfitColor, Color(0xFF2F6E7E)),
                    glassesOn = other.glassesOn,
                    walkPhase = 0f,
                    isMoving = false,
                    isSprinting = false,
                    isSeated = other.seatedTyping,
                    typingPulse = if (other.seatedTyping) sin(timeSec * 12f) else 0f,
                    nameLabel = other.penName.ifBlank { "Yazar" },
                    spouseBadge = other.spouseName.takeIf { it.isNotBlank() },
                    isSelf = false,
                    labelPaint = labelPaint
                )
            }
        }

        // Player character + floating Sims 4 Plumbob
        if (!isBuildMode) {
            addDepthItem(playerX, 1.0f, playerZ) {
                drawWorldHuman3D(
                    cam = cam,
                    x = playerX,
                    z = playerZ,
                    facing = playerFacing,
                    skinColor = parseHexColor(profile.skinTone, Color(0xFFE4B896)),
                    hairStyle = profile.hairStyle,
                    hairColor = parseHexColor(profile.hairColor, Color(0xFF2C1E1A)),
                    outfitColor = parseHexColor(profile.outfitColor, Color(0xFFA84A35)),
                    glassesOn = profile.glassesOn,
                    walkPhase = timeSec * (if (isSprinting) 14f else 9f),
                    isMoving = isMoving,
                    isSprinting = isSprinting && isMoving,
                    isSeated = isSeated,
                    typingPulse = typingPulse,
                    nameLabel = profile.penName.ifBlank { "Sen" },
                    spouseBadge = profile.spouseName.takeIf { it.isNotBlank() },
                    isSelf = true,
                    labelPaint = labelPaint
                )
                drawSimsPlumbob3D(
                    cam = cam,
                    x = playerX,
                    z = playerZ,
                    mood = simMood,
                    timeSec = timeSec
                )
            }
        }

        items.sortByDescending { it.depth }
        for (item in items) {
            item.draw(this)
        }
    }
}

private fun DrawScope.drawVenueBuilding(
    cam: Camera3D,
    venue: VenueId,
    isNearest: Boolean,
    isGps: Boolean,
    timeMood: TimeMood,
    timeSec: Float,
    labelPaint: Paint,
    subLabelPaint: Paint
) {
    val wall = parseHexColor(venue.wallHex, Color(0xFFECE3D3))
    val roof = parseHexColor(venue.roofHex, Color(0xFFA84A35))

    if (venue == VenueId.GALATA_TOWER) {
        drawGalataTowerStructure(cam, venue.x, venue.z, timeMood)
    } else if (venue != VenueId.PIER) {
        val wallTint = if (timeMood == TimeMood.NIGHT) shadeColor(wall, 0.72f) else wall
        drawBox3D(cam, venue.x, 0f, venue.z, venue.width, venue.height, venue.depth, wallTint, shadeColor(wallTint, 0.88f), roof)
        drawBox3D(
            cam, venue.x, venue.height, venue.z,
            venue.width + 0.9f, 0.55f, venue.depth + 0.9f,
            roof, shadeColor(roof, 0.8f), shadeColor(roof, 1.1f)
        )
        val frontZ = venue.z + venue.depth * 0.5f + 0.05f
        drawQuad3D(
            cam,
            venue.x - 1.0f, 0.05f, frontZ,
            venue.x + 1.0f, 0.05f, frontZ,
            venue.x + 1.0f, 2.7f.coerceAtMost(venue.height - 0.5f), frontZ,
            venue.x - 1.0f, 2.7f.coerceAtMost(venue.height - 0.5f), frontZ,
            Color(0xFF4A3123)
        )
        if (venue.height > 4.2f) {
            val glow = if (timeMood == TimeMood.NIGHT) Color(0xFFFFD87D) else Color(0xFFFFE5A6)
            for (wx in listOf(venue.x - venue.width * 0.28f, venue.x + venue.width * 0.28f)) {
                drawQuad3D(
                    cam,
                    wx - 0.7f, venue.height * 0.55f, frontZ,
                    wx + 0.7f, venue.height * 0.55f, frontZ,
                    wx + 0.7f, venue.height * 0.78f, frontZ,
                    wx - 0.7f, venue.height * 0.78f, frontZ,
                    glow
                )
            }
        }
        if (venue == VenueId.COFFEE || venue == VenueId.BOOKSTALL || venue == VenueId.SIMIT || venue == VenueId.MODA_PARK || venue == VenueId.SAHAF_CARSI) {
            drawQuad3D(
                cam,
                venue.x - venue.width * 0.48f, 3.0f.coerceAtMost(venue.height - 0.6f), frontZ,
                venue.x + venue.width * 0.48f, 3.0f.coerceAtMost(venue.height - 0.6f), frontZ,
                venue.x + venue.width * 0.48f, 2.2f.coerceAtMost(venue.height - 1.2f), frontZ + 1.3f,
                venue.x - venue.width * 0.48f, 2.2f.coerceAtMost(venue.height - 1.2f), frontZ + 1.3f,
                roof
            )
        }
    }

    val signAnchor = cam.project(
        venue.x,
        when (venue) {
            VenueId.PIER -> 3.4f
            VenueId.GALATA_TOWER -> 21.0f
            else -> venue.height + 2.2f
        },
        venue.z
    ) ?: return
    val bob = if (isNearest || isGps) sin(timeSec * 4f) * 3f else 0f
    val sy = signAnchor.y + bob
    labelPaint.textSize = (signAnchor.scale * 0.66f).coerceIn(15f, 25f)
    val textW = labelPaint.measureText(venue.title)
    val pillW = textW + 22f
    val pillH = labelPaint.textSize + 14f
    val bgColor = when {
        isGps -> Color(0xFFB57C14)
        isNearest -> Color(0xFFA84A35)
        else -> Color(0xFF1B2A38).copy(alpha = 0.86f)
    }
    drawRoundRect(
        color = bgColor,
        topLeft = Offset(signAnchor.x - pillW * 0.5f, sy - pillH * 0.5f),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f)
    )
    if (isNearest || isGps) {
        drawRoundRect(
            color = Color(0xFFFAD34F),
            topLeft = Offset(signAnchor.x - pillW * 0.5f, sy - pillH * 0.5f),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f),
            style = Stroke(width = 2f)
        )
    }
    labelPaint.color = android.graphics.Color.parseColor("#FBF6EC")
    drawContext.canvas.nativeCanvas.drawText(
        venue.title,
        signAnchor.x,
        sy + labelPaint.textSize * 0.34f,
        labelPaint
    )
    if (venue.qualityBonus > 0 && venue.hasDesk) {
        subLabelPaint.textSize = (signAnchor.scale * 0.48f).coerceIn(12f, 17f)
        subLabelPaint.color = android.graphics.Color.parseColor("#F5D08A")
        drawContext.canvas.nativeCanvas.drawText(
            "+%${venue.qualityBonus} yazı bonusu",
            signAnchor.x,
            sy + pillH * 0.5f + subLabelPaint.textSize + 3f,
            subLabelPaint
        )
    }
}

private fun DrawScope.drawWritingDesk3D(
    cam: Camera3D,
    x: Float,
    z: Float,
    active: Boolean,
    timeSec: Float
) {
    drawBox3D(cam, x, 0.85f, z + 0.35f, 2.3f, 0.14f, 1.1f, Color(0xFF7A4E2F), Color(0xFF5F3A22), Color(0xFF8F5E3A))
    drawBox3D(cam, x, 0.45f, z - 0.55f, 0.9f, 0.12f, 0.85f, Color(0xFF6B4226), Color(0xFF55331E), Color(0xFF7B4E30))
    drawBox3D(
        cam, x, 1.0f, z + 0.3f, 0.72f, 0.45f, 0.08f,
        if (active) Color(0xFFFFF4D6) else Color(0xFFBFD4E0),
        Color(0xFF475563),
        Color(0xFFCFD8DC)
    )
    val tea = cam.project(x + 0.75f, 1.12f, z + 0.35f)
    if (tea != null) {
        drawCircle(Color(0xFF9C2F1F), 0.16f * tea.scale, Offset(tea.x, tea.y))
        if (active) {
            val steam = (sin(timeSec * 5f) * 0.1f + 0.3f) * tea.scale
            drawCircle(Color.White.copy(alpha = 0.55f), 0.1f * tea.scale, Offset(tea.x, tea.y - steam))
        }
    }
}

private fun DrawScope.drawTree3D(cam: Camera3D, x: Float, z: Float, phase: Float, timeMood: TimeMood) {
    val sway = sin(phase * 1.4f) * 0.14f
    val trunkB = cam.project(x, 0f, z)
    val trunkT = cam.project(x + sway * 0.3f, 2.2f, z)
    val crown = cam.project(x + sway, 3.8f, z)
    val dim = if (timeMood == TimeMood.NIGHT) 0.58f else 1f
    if (trunkB != null && trunkT != null && crown != null) {
        drawLine(Color(0xFF6B4A31), Offset(trunkB.x, trunkB.y), Offset(trunkT.x, trunkT.y), strokeWidth = (0.42f * trunkB.scale).coerceIn(3f, 12f))
        val r = 1.9f * crown.scale
        drawCircle(shadeColor(Color(0xFF3E5E4A), dim), r * 0.96f, Offset(crown.x + r * 0.12f, crown.y + r * 0.1f))
        drawCircle(shadeColor(Color(0xFF567D5C), dim), r * 0.88f, Offset(crown.x, crown.y))
        drawCircle(shadeColor(Color(0xFF759B69), dim), r * 0.55f, Offset(crown.x - r * 0.25f, crown.y - r * 0.22f))
    }
}

private fun DrawScope.drawWorldHuman3D(
    cam: Camera3D,
    x: Float,
    z: Float,
    facing: Float,
    skinColor: Color,
    hairStyle: String,
    hairColor: Color,
    outfitColor: Color,
    glassesOn: Boolean,
    walkPhase: Float,
    isMoving: Boolean,
    isSprinting: Boolean,
    isSeated: Boolean,
    typingPulse: Float,
    nameLabel: String?,
    spouseBadge: String?,
    isSelf: Boolean,
    labelPaint: Paint
) {
    val footP = cam.project(x, 0f, z) ?: return
    val s = footP.scale

    if (isSprinting && isSelf) {
        val puff = (abs(sin(walkPhase)) * 0.28f + 0.18f) * s
        drawCircle(Color(0xFFEAE1CE).copy(alpha = 0.55f), puff, Offset(footP.x - sin(facing) * 0.5f * s, footP.y - 0.1f * s))
    }

    drawOval(
        color = Color(0xFF1B2A38).copy(alpha = 0.26f),
        topLeft = Offset(footP.x - 0.65f * s, footP.y - 0.28f * s),
        size = Size(1.3f * s, 0.56f * s)
    )

    val heightScale = if (isSeated) 0.78f else 1f
    val bob = if (isMoving && !isSeated) abs(sin(walkPhase)) * (if (isSprinting) 0.22f else 0.14f) * s else 0f
    val legSwing = if (isMoving && !isSeated) sin(walkPhase) * (if (isSprinting) 0.52f else 0.34f) * s else 0f
    val armSwing = if (isMoving && !isSeated) -sin(walkPhase) * (if (isSprinting) 0.56f else 0.38f) * s else 0f
    val typingOffset = if (isSeated) typingPulse * 0.12f * s else 0f

    val pantsColor = Color(0xFF283440)
    val baseY = footP.y - bob
    val legH = (if (isSeated) 0.45f else 1.15f) * s
    val hipY = baseY - legH
    for (dir in listOf(-1f, 1f)) {
        val swing = if (dir < 0) legSwing else -legSwing
        drawLine(
            color = pantsColor,
            start = Offset(footP.x + dir * 0.18f * s, hipY),
            end = Offset(footP.x + dir * 0.22f * s + swing * 0.4f, baseY + swing * 0.15f),
            strokeWidth = (0.24f * s).coerceIn(2.5f, 14f)
        )
    }

    val torsoH = 1.05f * s * heightScale
    val torsoW = 0.76f * s
    val shoulderY = hipY - torsoH
    drawRoundRect(
        color = outfitColor,
        topLeft = Offset(footP.x - torsoW * 0.5f, shoulderY),
        size = Size(torsoW, torsoH + 0.14f * s),
        cornerRadius = CornerRadius(0.22f * s, 0.22f * s)
    )

    val armStroke = (0.18f * s).coerceIn(2f, 11f)
    if (isSeated) {
        drawLine(outfitColor, Offset(footP.x - 0.36f * s, shoulderY + 0.2f * s), Offset(footP.x - 0.22f * s, shoulderY + 0.65f * s + typingOffset), strokeWidth = armStroke)
        drawLine(outfitColor, Offset(footP.x + 0.36f * s, shoulderY + 0.2f * s), Offset(footP.x + 0.22f * s, shoulderY + 0.65f * s - typingOffset), strokeWidth = armStroke)
        drawCircle(skinColor, (0.12f * s).coerceIn(2f, 6f), Offset(footP.x - 0.22f * s, shoulderY + 0.68f * s + typingOffset))
        drawCircle(skinColor, (0.12f * s).coerceIn(2f, 6f), Offset(footP.x + 0.22f * s, shoulderY + 0.68f * s - typingOffset))
    } else {
        for (dir in listOf(-1f, 1f)) {
            val swing = if (dir < 0) armSwing else -armSwing
            drawLine(outfitColor, Offset(footP.x + dir * 0.42f * s, shoulderY + 0.15f * s), Offset(footP.x + dir * 0.45f * s + swing * 0.3f, hipY + 0.08f * s + swing * 0.2f), strokeWidth = armStroke)
            drawCircle(skinColor, (0.11f * s).coerceIn(2f, 6f), Offset(footP.x + dir * 0.45f * s + swing * 0.3f, hipY + 0.1f * s + swing * 0.2f))
        }
    }

    val headR = (0.36f * s).coerceIn(5f, 24f)
    val headC = Offset(footP.x, shoulderY - headR * 0.92f)
    drawCircle(skinColor, headR, headC)
    drawArc(
        color = hairColor,
        startAngle = 175f,
        sweepAngle = 190f,
        useCenter = true,
        topLeft = Offset(headC.x - headR * 1.08f, headC.y - headR * 1.12f),
        size = Size(headR * 2.16f, headR * 1.55f)
    )
    if (hairStyle == "BUN") {
        drawCircle(hairColor, headR * 0.46f, Offset(headC.x, headC.y - headR * 1.15f))
    } else if (hairStyle == "LONG" || hairStyle == "WAVY") {
        drawRoundRect(
            color = shadeColor(hairColor, 0.9f),
            topLeft = Offset(headC.x - headR * 0.95f, headC.y - headR * 0.2f),
            size = Size(headR * 1.9f, headR * 1.4f),
            cornerRadius = CornerRadius(headR * 0.4f, headR * 0.4f)
        )
    }

    if (cos(facing) >= -0.4f) {
        drawCircle(Color(0xFF2B221A), (headR * 0.12f).coerceAtLeast(1.2f), Offset(headC.x - headR * 0.3f, headC.y + headR * 0.05f))
        drawCircle(Color(0xFF2B221A), (headR * 0.12f).coerceAtLeast(1.2f), Offset(headC.x + headR * 0.3f, headC.y + headR * 0.05f))
        if (glassesOn) {
            val gStroke = Stroke(width = 1.2f)
            drawCircle(Color(0xFF1E1A16), headR * 0.28f, Offset(headC.x - headR * 0.3f, headC.y + headR * 0.05f), style = gStroke)
            drawCircle(Color(0xFF1E1A16), headR * 0.28f, Offset(headC.x + headR * 0.3f, headC.y + headR * 0.05f), style = gStroke)
        }
    }

    if (!nameLabel.isNullOrBlank()) {
        val display = if (!spouseBadge.isNullOrBlank()) "$nameLabel ♥" else nameLabel
        labelPaint.textSize = (s * 0.54f).coerceIn(14f, 21f)
        val tw = labelPaint.measureText(display)
        val ny = headC.y - headR * 1.9f
        val pw = tw + 18f
        val ph = labelPaint.textSize + 10f
        drawRoundRect(
            color = (if (isSelf) Color(0xFF1B2A38) else Color(0xFF2F6E7E)).copy(alpha = 0.85f),
            topLeft = Offset(headC.x - pw * 0.5f, ny - ph * 0.5f),
            size = Size(pw, ph),
            cornerRadius = CornerRadius(ph * 0.5f, ph * 0.5f)
        )
        labelPaint.color = android.graphics.Color.parseColor(if (isSelf) "#F5D08A" else "#FBF6EC")
        drawContext.canvas.nativeCanvas.drawText(display, headC.x, ny + labelPaint.textSize * 0.34f, labelPaint)
    }
}
