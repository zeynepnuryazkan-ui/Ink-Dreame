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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.model.PedestrianState
import com.example.data.model.PlayerPresence
import com.example.data.model.PlayerProfile
import com.example.data.model.VenueId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private data class Vec3(val x: Float, val y: Float, val z: Float)

private class ProjectedPoint(val x: Float, val y: Float, val depth: Float, val scale: Float)

private data class RenderItem(val depth: Float, val draw: DrawScope.() -> Unit)

private class Camera3D(
    val targetX: Float,
    val targetY: Float,
    val targetZ: Float,
    val yaw: Float,
    val pitch: Float,
    val distance: Float,
    val width: Float,
    val height: Float
) {
    private val fov = (width.coerceAtLeast(height) * 0.85f).coerceAtLeast(420f)
    private val cosYaw = cos(yaw)
    private val sinYaw = sin(yaw)
    private val cosPitch = cos(pitch)
    private val sinPitch = sin(pitch)

    fun project(wx: Float, wy: Float, wz: Float): ProjectedPoint? {
        val dx = wx - targetX
        val dy = wy - targetY
        val dz = wz - targetZ

        // Rotate around Y (yaw)
        val rx = dx * cosYaw - dz * sinYaw
        val rz0 = dx * sinYaw + dz * cosYaw

        // Rotate around X (pitch)
        val ry = dy * cosPitch - rz0 * sinPitch
        val rz = dy * sinPitch + rz0 * cosPitch + distance

        if (rz < 1.2f) return null
        val scale = fov / rz
        return ProjectedPoint(
            x = width * 0.5f + rx * scale,
            y = height * 0.52f - ry * scale,
            depth = rz,
            scale = scale
        )
    }

    fun screenToGround(sx: Float, sy: Float): Pair<Float, Float>? {
        // Ray-march on ground plane y = 0 using simple analytical inverse of camera basis
        val nx = (sx - width * 0.5f) / fov
        val ny = (height * 0.52f - sy) / fov
        // Ray direction in camera space: (nx, ny, 1)
        // Transform camera space origin (0, 0, -distance) and dir back to world
        val oRy = -(-distance) * sinPitch
        val oRz0 = (-distance) * cosPitch
        val oY = oRy + targetY

        val dRy = ny * cosPitch + 1f * sinPitch
        val dRz0 = -ny * sinPitch + 1f * cosPitch
        if (abs(dRy) < 0.01f) return null
        val t = -oY / dRy
        if (t <= 0f || t > 180f) return null

        val pRx = nx * t
        val pRz0 = oRz0 + dRz0 * t
        val wx = pRx * cosYaw + pRz0 * sinYaw + targetX
        val wz = -pRx * sinYaw + pRz0 * cosYaw + targetZ
        return Pair(wx.coerceIn(-33f, 33f), wz.coerceIn(-21f, 23f))
    }
}

@Composable
fun ModaWorldCanvas(
    profile: PlayerProfile,
    playerX: Float,
    playerZ: Float,
    playerFacing: Float,
    isMoving: Boolean,
    isSeated: Boolean,
    typingPulse: Float,
    cameraYaw: Float,
    cameraZoom: Float,
    timeSec: Float,
    taxiX: Float,
    pedestrians: List<PedestrianState>,
    onlinePlayers: List<PlayerPresence>,
    nearestVenue: VenueId?,
    onGroundTap: (Float, Float) -> Unit,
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

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(cameraYaw, cameraZoom, playerX, playerZ, isSeated) {
                detectTapGestures { tapOffset ->
                    if (isSeated) return@detectTapGestures
                    val cam = Camera3D(
                        targetX = playerX,
                        targetY = 1.6f,
                        targetZ = playerZ,
                        yaw = cameraYaw,
                        pitch = 0.62f,
                        distance = (30f / cameraZoom).coerceIn(14f, 46f),
                        width = size.width.toFloat(),
                        height = size.height.toFloat()
                    )
                    cam.screenToGround(tapOffset.x, tapOffset.y)?.let { (gx, gz) ->
                        onGroundTap(gx, gz)
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height

        // Warm golden-hour Istanbul sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF4F7896),
                    0.35f to Color(0xFF9EB5BC),
                    0.65f to Color(0xFFDFC7A8),
                    1.0f to Color(0xFF285D6E)
                )
            )
        )

        val camDist = if (isSeated) 10.5f else (29f / cameraZoom).coerceIn(15f, 46f)
        val camPitch = if (isSeated) 0.40f else 0.60f
        val camYaw = if (isSeated) cameraYaw + 0.55f else cameraYaw
        val camTargetY = if (isSeated) 1.5f else 1.4f

        val cam = Camera3D(
            targetX = playerX,
            targetY = camTargetY,
            targetZ = playerZ,
            yaw = camYaw,
            pitch = camPitch,
            distance = camDist,
            width = w,
            height = h
        )

        // 1. Ground planes: Marmara sea, coastal promenade, Moda boulevard, grass parks
        drawQuad3D(cam, -80f, -0.05f, 11f, 80f, -0.05f, 11f, 80f, -0.05f, 80f, -80f, -0.05f, 80f, Color(0xFF2E6F82))
        // Animated sea wave shimmer lines
        for (i in 0..10) {
            val wz = 13.5f + i * 3.4f
            val waveShift = sin(timeSec * 1.4f + i * 0.9f) * 3.5f
            val a = cam.project(-40f + waveShift, 0.01f, wz)
            val b = cam.project(40f + waveShift, 0.01f, wz)
            if (a != null && b != null) {
                drawLine(
                    color = Color(0xFF9DD0DA).copy(alpha = (0.28f - i * 0.018f).coerceAtLeast(0.06f)),
                    start = Offset(a.x, a.y),
                    end = Offset(b.x, b.y),
                    strokeWidth = (2.4f - i * 0.1f).coerceAtLeast(0.8f)
                )
            }
        }

        // Cobblestone district ground
        drawQuad3D(cam, -44f, 0f, -26f, 44f, 0f, -26f, 44f, 0f, 11.2f, -44f, 0f, 11.2f, Color(0xFFE3D5BC))
        // Main Moda Caddesi asphalt road strip
        drawQuad3D(cam, -44f, 0.02f, -4.5f, 44f, 0.02f, -4.5f, 44f, 0.02f, 0.8f, -44f, 0.02f, 0.8f, Color(0xFF4F545C))
        // Dashed road centerline
        for (rx in -38..38 step 6) {
            drawQuad3D(cam, rx.toFloat(), 0.04f, -2.0f, rx + 2.8f, 0.04f, -2.0f, rx + 2.8f, 0.04f, -1.7f, rx.toFloat(), 0.04f, -1.7f, Color(0xFFEADDBB))
        }
        // Coastal stone seawall
        drawQuad3D(cam, -44f, 0.06f, 10.6f, 44f, 0.06f, 10.6f, 44f, 0.06f, 11.4f, -44f, 0.06f, 11.4f, Color(0xFFCBBBA0))
        // Park lawn patches
        drawQuad3D(cam, -36f, 0.03f, 2f, -21f, 0.03f, 2f, -21f, 0.03f, 9.8f, -36f, 0.03f, 9.8f, Color(0xFF7B9B6F))
        drawQuad3D(cam, 14f, 0.03f, 2f, 34f, 0.03f, 2f, 34f, 0.03f, 9.8f, 14f, 0.03f, 9.8f, Color(0xFF7B9B6F))

        // Wooden Evlilik İskelesi pier floor stretching over the Marmara Sea
        drawQuad3D(cam, -3.8f, 0.14f, 10.5f, 3.8f, 0.14f, 10.5f, 3.8f, 0.14f, 25f, -3.8f, 0.14f, 25f, Color(0xFFA07549))
        for (pz in 12..24 step 2) {
            val l = cam.project(-3.8f, 0.16f, pz.toFloat())
            val r = cam.project(3.8f, 0.16f, pz.toFloat())
            if (l != null && r != null) {
                drawLine(Color(0xFF6B4B2D), Offset(l.x, l.y), Offset(r.x, r.y), strokeWidth = 1.6f)
            }
        }

        // Collect all 3D objects for depth-sorted drawing
        val items = mutableListOf<RenderItem>()

        fun addDepthItem(wx: Float, wy: Float, wz: Float, draw: DrawScope.() -> Unit) {
            val p = cam.project(wx, wy, wz) ?: return
            items.add(RenderItem(p.depth, draw))
        }

        // All 12 Venues
        for (venue in VenueId.entries) {
            val isNearest = nearestVenue == venue
            addDepthItem(venue.x, 1.5f, venue.z) {
                drawVenueBuilding(
                    cam = cam,
                    venue = venue,
                    isNearest = isNearest,
                    timeSec = timeSec,
                    labelPaint = labelPaint,
                    subLabelPaint = subLabelPaint
                )
            }

            // Interactive glow circle in front of each venue entrance
            val doorZ = if (venue == VenueId.PIER) venue.z - 2f else venue.z + venue.depth * 0.5f + 1.8f
            val doorP = cam.project(venue.x, 0.05f, doorZ)
            if (doorP != null) {
                items.add(RenderItem(doorP.depth + 3f) {
                    val pulse = 1f + sin(timeSec * 3.5f) * 0.12f
                    val ringR = (if (isNearest) 1.55f else 1.0f) * doorP.scale * pulse
                    drawOval(
                        color = (if (isNearest) Color(0xFFE5B96B) else Color(0xFFA84A35)).copy(
                            alpha = if (isNearest) 0.42f else 0.18f
                        ),
                        topLeft = Offset(doorP.x - ringR, doorP.y - ringR * 0.45f),
                        size = Size(ringR * 2f, ringR * 0.9f)
                    )
                    if (isNearest) {
                        drawOval(
                            color = Color(0xFFFBF6EC),
                            topLeft = Offset(doorP.x - ringR, doorP.y - ringR * 0.45f),
                            size = Size(ringR * 2f, ringR * 0.9f),
                            style = Stroke(width = 2.4f)
                        )
                    }
                })
            }

            // Writing desk + chair visible outside/porch terrace for STUDIO, LIBRARY, COFFEE
            if (venue.hasDesk) {
                val deskX = venue.x
                val deskZ = venue.z + venue.depth * 0.5f + 1.15f
                addDepthItem(deskX, 0.5f, deskZ) {
                    drawWritingDesk3D(cam, deskX, deskZ, isNearest && isSeated, timeSec)
                }
            }
        }

        // Wedding arch at tip of Evlilik İskelesi
        addDepthItem(0f, 2f, 24.0f) {
            val lBase = cam.project(-2.3f, 0.15f, 24f)
            val lTop = cam.project(-2.3f, 3.6f, 24f)
            val rBase = cam.project(2.3f, 0.15f, 24f)
            val rTop = cam.project(2.3f, 3.6f, 24f)
            val peak = cam.project(0f, 4.7f, 24f)
            if (lBase != null && lTop != null && rBase != null && rTop != null && peak != null) {
                drawLine(Color(0xFFFBF6EC), Offset(lBase.x, lBase.y), Offset(lTop.x, lTop.y), strokeWidth = 6f)
                drawLine(Color(0xFFFBF6EC), Offset(rBase.x, rBase.y), Offset(rTop.x, rTop.y), strokeWidth = 6f)
                val arch = Path().apply {
                    moveTo(lTop.x, lTop.y)
                    quadraticTo(peak.x, peak.y - 12f, rTop.x, rTop.y)
                }
                drawPath(arch, Color(0xFFFBF6EC), style = Stroke(width = 6f))
                // Rose flower clusters
                drawCircle(Color(0xFFC86475), 6.5f, Offset(lTop.x, lTop.y))
                drawCircle(Color(0xFFC86475), 6.5f, Offset(rTop.x, rTop.y))
                drawCircle(Color(0xFFE5B96B), 7.5f, Offset(peak.x, peak.y - 6f))
            }
        }

        // Decorative trees & flowerbeds across Kadıköy–Moda
        val treeCoords = listOf(
            -30f to -14f, -24f to -14f, -12f to -14f, 4f to -13f, 18f to -13f, 31f to -12f,
            -32f to 6f, -24f to 7f, -22f to 2.5f, 17f to 4.5f, 29f to 4.5f, 32f to 9f
        )
        for ((tx, tz) in treeCoords) {
            addDepthItem(tx, 1.8f, tz) {
                drawTree3D(cam, tx, tz, timeSec + tx * 0.2f)
            }
        }
        val flowerCoords = listOf(-26f to 5f, -10f to 3f, 4f to 3f, 15f to 9f, -19f to 9.5f, 25f to 10f)
        for ((fx, fz) in flowerCoords) {
            addDepthItem(fx, 0.25f, fz) {
                val p = cam.project(fx, 0.1f, fz) ?: return@addDepthItem
                val s = p.scale
                drawOval(Color(0xFF4F6F61), Offset(p.x - 1.3f * s, p.y - 0.5f * s), Size(2.6f * s, 1.0f * s))
                drawCircle(Color(0xFFD14F76), 0.28f * s, Offset(p.x - 0.6f * s, p.y - 0.1f * s))
                drawCircle(Color(0xFFE5B96B), 0.28f * s, Offset(p.x + 0.1f * s, p.y - 0.2f * s))
                drawCircle(Color(0xFFC2528D), 0.26f * s, Offset(p.x + 0.7f * s, p.y))
            }
        }

        // Yellow Kadıköy Taxi moving smoothly on Moda Caddesi
        addDepthItem(taxiX, 0.8f, -1.8f) {
            drawYellowTaxi3D(cam, taxiX, -1.8f)
        }

        // Street lamps with warm amber glow
        for (lx in listOf(-26f, -14f, -2f, 10f, 22f)) {
            addDepthItem(lx, 2.2f, 9.6f) {
                val b = cam.project(lx, 0f, 9.6f)
                val t = cam.project(lx, 4.2f, 9.6f)
                if (b != null && t != null) {
                    drawLine(Color(0xFF2B2F36), Offset(b.x, b.y), Offset(t.x, t.y), strokeWidth = 3.2f)
                    drawCircle(Color(0xFFFFD98E).copy(alpha = 0.28f), 1.0f * t.scale, Offset(t.x, t.y))
                    drawCircle(Color(0xFFFFF1C1), 0.36f * t.scale, Offset(t.x, t.y))
                }
            }
        }

        // Walking ambient pedestrians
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
                    isSeated = false,
                    typingPulse = 0f,
                    nameLabel = null,
                    spouseBadge = null,
                    isSelf = false,
                    labelPaint = labelPaint
                )
            }
        }

        // Other real online players from Firestore /presence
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
                    isSeated = other.seatedTyping,
                    typingPulse = if (other.seatedTyping) sin(timeSec * 12f) else 0f,
                    nameLabel = other.penName.ifBlank { "Yazar" },
                    spouseBadge = other.spouseName.takeIf { it.isNotBlank() },
                    isSelf = false,
                    labelPaint = labelPaint
                )
            }
        }

        // Player character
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
                walkPhase = timeSec * 9f,
                isMoving = isMoving,
                isSeated = isSeated,
                typingPulse = typingPulse,
                nameLabel = profile.penName.ifBlank { "Sen" },
                spouseBadge = profile.spouseName.takeIf { it.isNotBlank() },
                isSelf = true,
                labelPaint = labelPaint
            )
        }

        // Render farthest -> nearest
        items.sortByDescending { it.depth }
        for (item in items) {
            item.draw(this)
        }
    }
}

private fun DrawScope.drawQuad3D(
    cam: Camera3D,
    x1: Float, y1: Float, z1: Float,
    x2: Float, y2: Float, z2: Float,
    x3: Float, y3: Float, z3: Float,
    x4: Float, y4: Float, z4: Float,
    color: Color
) {
    val p1 = cam.project(x1, y1, z1) ?: return
    val p2 = cam.project(x2, y2, z2) ?: return
    val p3 = cam.project(x3, y3, z3) ?: return
    val p4 = cam.project(x4, y4, z4) ?: return
    val path = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        lineTo(p4.x, p4.y)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawBox3D(
    cam: Camera3D,
    cx: Float,
    cy: Float,
    cz: Float,
    w: Float,
    h: Float,
    d: Float,
    frontColor: Color,
    sideColor: Color,
    topColor: Color
) {
    val x0 = cx - w * 0.5f
    val x1 = cx + w * 0.5f
    val z0 = cz - d * 0.5f
    val z1 = cz + d * 0.5f
    val y0 = cy
    val y1 = cy + h

    // Back / Left / Right sides (order roughly for warm sunlit side shading)
    drawQuad3D(cam, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, sideColor)
    drawQuad3D(cam, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, shadeColor(sideColor, 0.85f))
    drawQuad3D(cam, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, shadeColor(frontColor, 0.88f))
    drawQuad3D(cam, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, frontColor)
    drawQuad3D(cam, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, topColor)
}

private fun DrawScope.drawVenueBuilding(
    cam: Camera3D,
    venue: VenueId,
    isNearest: Boolean,
    timeSec: Float,
    labelPaint: Paint,
    subLabelPaint: Paint
) {
    val wall = parseHexColor(venue.wallHex, Color(0xFFECE3D3))
    val roof = parseHexColor(venue.roofHex, Color(0xFFA84A35))

    if (venue != VenueId.PIER) {
        drawBox3D(cam, venue.x, 0f, venue.z, venue.width, venue.height, venue.depth, wall, shadeColor(wall, 0.88f), roof)
        // Roof overhang eaves
        drawBox3D(
            cam, venue.x, venue.height, venue.z,
            venue.width + 0.9f, 0.55f, venue.depth + 0.9f,
            roof, shadeColor(roof, 0.8f), shadeColor(roof, 1.1f)
        )
        // Warm glowing doorway on front wall
        val frontZ = venue.z + venue.depth * 0.5f + 0.05f
        drawQuad3D(
            cam,
            venue.x - 1.0f, 0.05f, frontZ,
            venue.x + 1.0f, 0.05f, frontZ,
            venue.x + 1.0f, 2.7f.coerceAtMost(venue.height - 0.5f), frontZ,
            venue.x - 1.0f, 2.7f.coerceAtMost(venue.height - 0.5f), frontZ,
            Color(0xFF4A3123)
        )
        // Illuminated upper windows
        if (venue.height > 4.2f) {
            val glow = Color(0xFFFFE5A6)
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
        // Awning for cafe / bookstall / simit
        if (venue == VenueId.COFFEE || venue == VenueId.BOOKSTALL || venue == VenueId.SIMIT) {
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

    // Floating crisp venue sign pill above building
    val signAnchor = cam.project(
        venue.x,
        if (venue == VenueId.PIER) 3.4f else venue.height + 2.2f,
        venue.z
    ) ?: return
    val bob = if (isNearest) sin(timeSec * 4f) * 3f else 0f
    val sy = signAnchor.y + bob
    labelPaint.textSize = (signAnchor.scale * 0.68f).coerceIn(17f, 27f)
    val textW = labelPaint.measureText(venue.title)
    val pillW = textW + 24f
    val pillH = labelPaint.textSize + 15f
    drawRoundRect(
        color = if (isNearest) Color(0xFFA84A35) else Color(0xFF1B2A38).copy(alpha = 0.86f),
        topLeft = Offset(signAnchor.x - pillW * 0.5f, sy - pillH * 0.5f),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f)
    )
    if (isNearest) {
        drawRoundRect(
            color = Color(0xFFE5B96B),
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
        subLabelPaint.textSize = (signAnchor.scale * 0.5f).coerceIn(13f, 18f)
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
    // Desk tabletop
    drawBox3D(cam, x, 0.85f, z + 0.35f, 2.3f, 0.14f, 1.1f, Color(0xFF7A4E2F), Color(0xFF5F3A22), Color(0xFF8F5E3A))
    // Wooden chair behind desk
    drawBox3D(cam, x, 0.45f, z - 0.55f, 0.9f, 0.12f, 0.85f, Color(0xFF6B4226), Color(0xFF55331E), Color(0xFF7B4E30))
    // Glowing laptop screen
    drawBox3D(
        cam, x, 1.0f, z + 0.3f, 0.72f, 0.45f, 0.08f,
        if (active) Color(0xFFFFF4D6) else Color(0xFFBFD4E0),
        Color(0xFF475563),
        Color(0xFFCFD8DC)
    )
    // Classic tulip tea glass
    val tea = cam.project(x + 0.75f, 1.12f, z + 0.35f)
    if (tea != null) {
        drawCircle(Color(0xFF9C2F1F), 0.16f * tea.scale, Offset(tea.x, tea.y))
        if (active) {
            val steam = (sin(timeSec * 5f) * 0.1f + 0.3f) * tea.scale
            drawCircle(Color.White.copy(alpha = 0.55f), 0.1f * tea.scale, Offset(tea.x, tea.y - steam))
        }
    }
}

private fun DrawScope.drawTree3D(cam: Camera3D, x: Float, z: Float, phase: Float) {
    val sway = sin(phase * 1.4f) * 0.14f
    val trunkB = cam.project(x, 0f, z)
    val trunkT = cam.project(x + sway * 0.3f, 2.2f, z)
    val crown = cam.project(x + sway, 3.8f, z)
    if (trunkB != null && trunkT != null && crown != null) {
        drawLine(Color(0xFF6B4A31), Offset(trunkB.x, trunkB.y), Offset(trunkT.x, trunkT.y), strokeWidth = (0.42f * trunkB.scale).coerceIn(3f, 12f))
        val r = 1.9f * crown.scale
        drawCircle(Color(0xFF3E5E4A), r * 0.96f, Offset(crown.x + r * 0.12f, crown.y + r * 0.1f))
        drawCircle(Color(0xFF567D5C), r * 0.88f, Offset(crown.x, crown.y))
        drawCircle(Color(0xFF759B69), r * 0.55f, Offset(crown.x - r * 0.25f, crown.y - r * 0.22f))
    }
}

private fun DrawScope.drawYellowTaxi3D(cam: Camera3D, x: Float, z: Float) {
    drawBox3D(cam, x, 0.25f, z, 3.8f, 0.85f, 1.8f, Color(0xFFF2BE22), Color(0xFFD9A318), Color(0xFFFAD34F))
    drawBox3D(cam, x - 0.15f, 1.1f, z, 2.1f, 0.7f, 1.6f, Color(0xFF354A59), Color(0xFF283A47), Color(0xFFF2BE22))
    // Taxi top sign
    drawBox3D(cam, x - 0.15f, 1.82f, z, 0.65f, 0.25f, 0.35f, Color(0xFFFFF8E1), Color(0xFFE0B424), Color(0xFFFFF8E1))
    // Wheels
    for (wx in listOf(x - 1.2f, x + 1.2f)) {
        val wp = cam.project(wx, 0.28f, z + 0.9f)
        if (wp != null) drawCircle(Color(0xFF1E2228), 0.34f * wp.scale, Offset(wp.x, wp.y))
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
    isSeated: Boolean,
    typingPulse: Float,
    nameLabel: String?,
    spouseBadge: String?,
    isSelf: Boolean,
    labelPaint: Paint
) {
    val footP = cam.project(x, 0f, z) ?: return
    val s = footP.scale

    // Contact shadow
    drawOval(
        color = Color(0xFF1B2A38).copy(alpha = 0.24f),
        topLeft = Offset(footP.x - 0.65f * s, footP.y - 0.28f * s),
        size = Size(1.3f * s, 0.56f * s)
    )

    val heightScale = if (isSeated) 0.78f else 1f
    val bob = if (isMoving && !isSeated) abs(sin(walkPhase)) * 0.14f * s else 0f
    val legSwing = if (isMoving && !isSeated) sin(walkPhase) * 0.34f * s else 0f
    val armSwing = if (isMoving && !isSeated) -sin(walkPhase) * 0.38f * s else 0f
    val typingOffset = if (isSeated) typingPulse * 0.12f * s else 0f

    val pantsColor = Color(0xFF283440)
    val baseY = footP.y - bob

    // Legs (bent shorter if seated)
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

    // Torso
    val torsoH = 1.05f * s * heightScale
    val torsoW = 0.76f * s
    val shoulderY = hipY - torsoH
    drawRoundRect(
        color = outfitColor,
        topLeft = Offset(footP.x - torsoW * 0.5f, shoulderY),
        size = Size(torsoW, torsoH + 0.14f * s),
        cornerRadius = CornerRadius(0.22f * s, 0.22f * s)
    )

    // Arms (extended forward & typing animatedly when seated!)
    val armStroke = (0.18f * s).coerceIn(2f, 11f)
    if (isSeated) {
        drawLine(
            outfitColor,
            Offset(footP.x - 0.36f * s, shoulderY + 0.2f * s),
            Offset(footP.x - 0.22f * s, shoulderY + 0.65f * s + typingOffset),
            strokeWidth = armStroke
        )
        drawLine(
            outfitColor,
            Offset(footP.x + 0.36f * s, shoulderY + 0.2f * s),
            Offset(footP.x + 0.22f * s, shoulderY + 0.65f * s - typingOffset),
            strokeWidth = armStroke
        )
        drawCircle(skinColor, (0.12f * s).coerceIn(2f, 6f), Offset(footP.x - 0.22f * s, shoulderY + 0.68f * s + typingOffset))
        drawCircle(skinColor, (0.12f * s).coerceIn(2f, 6f), Offset(footP.x + 0.22f * s, shoulderY + 0.68f * s - typingOffset))
    } else {
        for (dir in listOf(-1f, 1f)) {
            val swing = if (dir < 0) armSwing else -armSwing
            drawLine(
                outfitColor,
                Offset(footP.x + dir * 0.42f * s, shoulderY + 0.15f * s),
                Offset(footP.x + dir * 0.45f * s + swing * 0.3f, hipY + 0.08f * s + swing * 0.2f),
                strokeWidth = armStroke
            )
            drawCircle(
                skinColor,
                (0.11f * s).coerceIn(2f, 6f),
                Offset(footP.x + dir * 0.45f * s + swing * 0.3f, hipY + 0.1f * s + swing * 0.2f)
            )
        }
    }

    // Head
    val headR = (0.36f * s).coerceIn(5f, 24f)
    val headC = Offset(footP.x, shoulderY - headR * 0.92f)
    drawCircle(skinColor, headR, headC)

    // Hair cap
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

    // Face eyes & glasses when facing generally toward camera
    if (cos(facing) >= -0.4f) {
        drawCircle(Color(0xFF2B221A), (headR * 0.12f).coerceAtLeast(1.2f), Offset(headC.x - headR * 0.3f, headC.y + headR * 0.05f))
        drawCircle(Color(0xFF2B221A), (headR * 0.12f).coerceAtLeast(1.2f), Offset(headC.x + headR * 0.3f, headC.y + headR * 0.05f))
        if (glassesOn) {
            val gStroke = Stroke(width = 1.2f)
            drawCircle(Color(0xFF1E1A16), headR * 0.28f, Offset(headC.x - headR * 0.3f, headC.y + headR * 0.05f), style = gStroke)
            drawCircle(Color(0xFF1E1A16), headR * 0.28f, Offset(headC.x + headR * 0.3f, headC.y + headR * 0.05f), style = gStroke)
        }
    }

    // Name tag above player/online avatars
    if (!nameLabel.isNullOrBlank()) {
        val display = if (!spouseBadge.isNullOrBlank()) "$nameLabel ♥" else nameLabel
        labelPaint.textSize = (s * 0.56f).coerceIn(15f, 22f)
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
