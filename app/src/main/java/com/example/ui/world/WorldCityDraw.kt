package com.example.ui.world

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.model.TimeMood
import com.example.data.model.VehicleKind
import com.example.data.model.VehicleState
import com.example.data.model.VenueId
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal data class ProjectedPoint(val x: Float, val y: Float, val depth: Float, val scale: Float)

internal data class RenderItem(val depth: Float, val draw: DrawScope.() -> Unit)

internal class Camera3D(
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
        val rx = dx * cosYaw - dz * sinYaw
        val rz0 = dx * sinYaw + dz * cosYaw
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
        val nx = (sx - width * 0.5f) / fov
        val ny = (height * 0.52f - sy) / fov
        val oY = distance * sinPitch + targetY
        val oRz0 = -distance * cosPitch
        val dRy = ny * cosPitch + sinPitch
        val dRz0 = -ny * sinPitch + cosPitch
        if (abs(dRy) < 0.01f) return null
        val t = -oY / dRy
        if (t <= 0f || t > 240f) return null
        val pRx = nx * t
        val pRz0 = oRz0 + dRz0 * t
        val wx = pRx * cosYaw + pRz0 * sinYaw + targetX
        val wz = -pRx * sinYaw + pRz0 * cosYaw + targetZ
        return Pair(wx.coerceIn(-54f, 54f), wz.coerceIn(-39f, 27f))
    }
}

internal fun DrawScope.drawSkyAndAtmosphere(timeMood: TimeMood, width: Float, height: Float) {
    val stops = when (timeMood) {
        TimeMood.MORNING -> arrayOf(
            0.0f to Color(0xFF4C86B8),
            0.35f to Color(0xFF97C6DE),
            0.65f to Color(0xFFE7EFF2),
            1.0f to Color(0xFF2B6F84)
        )
        TimeMood.GOLDEN -> arrayOf(
            0.0f to Color(0xFF3F5F7E),
            0.35f to Color(0xFF94A7B2),
            0.65f to Color(0xFFE5BF92),
            1.0f to Color(0xFF245566)
        )
        TimeMood.NIGHT -> arrayOf(
            0.0f to Color(0xFF0C1524),
            0.40f to Color(0xFF17273E),
            0.70f to Color(0xFF25374B),
            1.0f to Color(0xFF102433)
        )
    }
    drawRect(brush = Brush.verticalGradient(colorStops = stops))

    // Celestial orb (sun / moon)
    val orbColor = when (timeMood) {
        TimeMood.MORNING -> Color(0xFFFFF5C8)
        TimeMood.GOLDEN -> Color(0xFFFFD18A)
        TimeMood.NIGHT -> Color(0xFFE6ECF5)
    }
    val orbCenter = Offset(width * 0.78f, height * 0.14f)
    drawCircle(orbColor.copy(alpha = 0.22f), 42f, orbCenter)
    drawCircle(orbColor.copy(alpha = 0.92f), 19f, orbCenter)
}

internal fun DrawScope.drawQuad3D(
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

internal fun DrawScope.drawBox3D(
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
    drawQuad3D(cam, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, sideColor)
    drawQuad3D(cam, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, shadeColor(sideColor, 0.85f))
    drawQuad3D(cam, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, shadeColor(frontColor, 0.88f))
    drawQuad3D(cam, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, frontColor)
    drawQuad3D(cam, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, topColor)
}

internal fun DrawScope.drawCityGroundAndRoads(cam: Camera3D, timeMood: TimeMood, timeSec: Float) {
    val seaColor = if (timeMood == TimeMood.NIGHT) Color(0xFF133142) else Color(0xFF2B6B7E)
    drawQuad3D(cam, -120f, -0.05f, 14.2f, 120f, -0.05f, 14.2f, 120f, -0.05f, 120f, -120f, -0.05f, 120f, seaColor)

    // Animated Marmara sea shimmer waves
    val waveTint = if (timeMood == TimeMood.NIGHT) Color(0xFF5A8EA0) else Color(0xFF9DD0DA)
    for (i in 0..12) {
        val wz = 16.5f + i * 3.8f
        val waveShift = sin(timeSec * 1.4f + i * 0.9f) * 4.5f
        val a = cam.project(-60f + waveShift, 0.01f, wz)
        val b = cam.project(60f + waveShift, 0.01f, wz)
        if (a != null && b != null) {
            drawLine(
                color = waveTint.copy(alpha = (0.28f - i * 0.016f).coerceAtLeast(0.05f)),
                start = Offset(a.x, a.y),
                end = Offset(b.x, b.y),
                strokeWidth = (2.4f - i * 0.09f).coerceAtLeast(0.8f)
            )
        }
    }

    val nightDim = if (timeMood == TimeMood.NIGHT) 0.56f else 1f
    // District ground plates
    // Galata & Karaköy (North)
    drawQuad3D(cam, -64f, 0f, -46f, 64f, 0f, -46f, 64f, 0f, -18.5f, -64f, 0f, -18.5f, shadeColor(Color(0xFFD8D0C0), nightDim))
    // Moda & Bahariye (Center-West)
    drawQuad3D(cam, -64f, 0f, -18.5f, 21f, 0f, -18.5f, 21f, 0f, 14.3f, -64f, 0f, 14.3f, shadeColor(Color(0xFFE6D8BF), nightDim))
    // Cağaloğlu (East)
    drawQuad3D(cam, 21f, 0f, -18.5f, 64f, 0f, -18.5f, 64f, 0f, 14.3f, 21f, 0f, 14.3f, shadeColor(Color(0xFFD0C5B6), nightDim))
    // Kadıköy Sahil promenade plaza
    drawQuad3D(cam, -31f, 0.015f, 2.2f, 21f, 0.015f, 2.2f, 21f, 0.015f, 14.3f, -31f, 0.015f, 14.3f, shadeColor(Color(0xFFDDD3BF), nightDim))

    // Main East-West Boulevard (Moda–Bahariye Caddesi)
    val asphalt = if (timeMood == TimeMood.NIGHT) Color(0xFF282D34) else Color(0xFF474C54)
    drawQuad3D(cam, -64f, 0.02f, -4.6f, 64f, 0.02f, -4.6f, 64f, 0.02f, 1.0f, -64f, 0.02f, 1.0f, asphalt)
    for (rx in -56..56 step 7) {
        drawQuad3D(cam, rx.toFloat(), 0.04f, -1.95f, rx + 3.2f, 0.04f, -1.95f, rx + 3.2f, 0.04f, -1.65f, rx.toFloat(), 0.04f, -1.65f, Color(0xFFEEDEB8))
    }

    // North-South Avenue (Karaköy–Kadıköy Bulvarı)
    drawQuad3D(cam, 1.5f, 0.025f, -46f, 6.5f, 0.025f, -46f, 6.5f, 0.025f, 14.2f, 1.5f, 0.025f, 14.2f, asphalt)
    for (rz in -42..10 step 6) {
        drawQuad3D(cam, 3.85f, 0.045f, rz.toFloat(), 4.15f, 0.045f, rz.toFloat(), 4.15f, 0.045f, rz + 2.6f, 3.85f, 0.045f, rz + 2.6f, Color(0xFFEEDEB8))
    }

    // Zebra crosswalk stripes at the central intersection
    for (cx in listOf(-0.2f, 8.2f)) {
        for (sy in -4..0) {
            val z0 = sy.toFloat() * 1.05f - 0.1f
            drawQuad3D(cam, cx - 1.2f, 0.05f, z0, cx + 1.2f, 0.05f, z0, cx + 1.2f, 0.05f, z0 + 0.5f, cx - 1.2f, 0.05f, z0 + 0.5f, Color(0xFFF3ECE0))
        }
    }

    // Galata–Karaköy nostalgic tramway avenue & iron rails
    drawQuad3D(cam, -64f, 0.03f, -23.0f, 64f, 0.03f, -23.0f, 64f, 0.03f, -19.0f, -64f, 0.03f, -19.0f, shadeColor(Color(0xFF8C7262), nightDim))
    for (railZ in listOf(-21.7f, -20.3f)) {
        val a = cam.project(-64f, 0.05f, railZ)
        val b = cam.project(64f, 0.05f, railZ)
        if (a != null && b != null) {
            drawLine(Color(0xFF2B2E33), Offset(a.x, a.y), Offset(b.x, b.y), strokeWidth = 2.2f)
        }
    }

    // Coastal stone seawall
    drawQuad3D(cam, -64f, 0.06f, 13.7f, 64f, 0.06f, 13.7f, 64f, 0.06f, 14.5f, -64f, 0.06f, 14.5f, shadeColor(Color(0xFFCBBBA0), nightDim))

    // Park lawns in Moda & Cağaloğlu
    val grass = shadeColor(Color(0xFF6B8F60), nightDim)
    drawQuad3D(cam, -52f, 0.03f, 2.2f, -28f, 0.03f, 2.2f, -28f, 0.03f, 13.0f, -52f, 0.03f, 13.0f, grass)
    drawQuad3D(cam, 19f, 0.03f, 2.2f, 26f, 0.03f, 2.2f, 26f, 0.03f, 13.0f, 19f, 0.03f, 13.0f, grass)

    // Evlilik İskelesi pier
    drawQuad3D(cam, -3.8f, 0.14f, 13.7f, 3.8f, 0.14f, 13.7f, 3.8f, 0.14f, 28f, -3.8f, 0.14f, 28f, shadeColor(Color(0xFFA07549), nightDim))
    for (pz in 15..27 step 2) {
        val l = cam.project(-3.8f, 0.16f, pz.toFloat())
        val r = cam.project(3.8f, 0.16f, pz.toFloat())
        if (l != null && r != null) drawLine(Color(0xFF6B4B2D), Offset(l.x, l.y), Offset(r.x, r.y), strokeWidth = 1.6f)
    }

    // Kadıköy Vapur İskelesi pier
    drawQuad3D(cam, -30.2f, 0.14f, 13.7f, -21.8f, 0.14f, 13.7f, -21.8f, 0.14f, 26f, -30.2f, 0.14f, 26f, shadeColor(Color(0xFF8C6D4F), nightDim))
}

internal fun DrawScope.drawGpsRouteOnGround(
    cam: Camera3D,
    playerX: Float,
    playerZ: Float,
    target: VenueId,
    timeSec: Float
) {
    val doorZ = if (target == VenueId.PIER || target == VenueId.FERRY_TERMINAL) target.z - 2f else target.z + target.depth * 0.5f + 1.8f
    val steps = 14
    val pulseColor = Color(0xFFFAD34F)
    for (i in 0 until steps) {
        val t0 = i.toFloat() / steps
        val t1 = (i + 0.65f) / steps
        val x0 = playerX + (target.x - playerX) * t0
        val z0 = playerZ + (doorZ - playerZ) * t0
        val x1 = playerX + (target.x - playerX) * t1
        val z1 = playerZ + (doorZ - playerZ) * t1
        val p0 = cam.project(x0, 0.12f, z0) ?: continue
        val p1 = cam.project(x1, 0.12f, z1) ?: continue
        val phase = ((timeSec * 4f - i * 0.5f) % 2f).coerceIn(0f, 1f)
        drawLine(
            color = pulseColor.copy(alpha = 0.45f + 0.5f * phase),
            start = Offset(p0.x, p0.y),
            end = Offset(p1.x, p1.y),
            strokeWidth = (p0.scale * 0.25f).coerceIn(3f, 8f)
        )
    }
    val dest = cam.project(target.x, 0.25f, doorZ)
    if (dest != null) {
        val r = (1.6f + sin(timeSec * 6f) * 0.35f) * dest.scale
        drawOval(
            color = pulseColor.copy(alpha = 0.35f),
            topLeft = Offset(dest.x - r, dest.y - r * 0.45f),
            size = Size(r * 2f, r * 0.9f)
        )
        drawOval(
            color = pulseColor,
            topLeft = Offset(dest.x - r, dest.y - r * 0.45f),
            size = Size(r * 2f, r * 0.9f),
            style = Stroke(width = 3f)
        )
    }
}

internal fun DrawScope.drawVehicle3D(cam: Camera3D, v: VehicleState, timeMood: TimeMood, timeSec: Float) {
    val body = parseHexColor(v.bodyHex, Color(0xFFF2BE22))
    val headlightOn = timeMood != TimeMood.MORNING
    when (v.kind) {
        VehicleKind.TAXI -> {
            drawBox3D(cam, v.x, 0.25f, v.z, 3.8f, 0.85f, 1.8f, body, shadeColor(body, 0.86f), shadeColor(body, 1.1f))
            drawBox3D(cam, v.x - 0.15f * v.dir, 1.1f, v.z, 2.1f, 0.7f, 1.6f, Color(0xFF354A59), Color(0xFF283A47), body)
            drawBox3D(cam, v.x - 0.15f * v.dir, 1.82f, v.z, 0.65f, 0.25f, 0.35f, Color(0xFFFFF8E1), Color(0xFFE0B424), Color(0xFFFFF8E1))
            if (headlightOn) {
                val hl = cam.project(v.x + 2.1f * v.dir, 0.65f, v.z)
                if (hl != null) drawCircle(Color(0xFFFFEB99).copy(alpha = 0.5f), 0.75f * hl.scale, Offset(hl.x, hl.y))
            }
            for (wx in listOf(v.x - 1.2f, v.x + 1.2f)) {
                val wp = cam.project(wx, 0.28f, v.z + 0.9f)
                if (wp != null) drawCircle(Color(0xFF1E2228), 0.34f * wp.scale, Offset(wp.x, wp.y))
            }
        }
        VehicleKind.VAN -> {
            drawBox3D(cam, v.x, 0.28f, v.z, 4.6f, 2.0f, 1.9f, body, shadeColor(body, 0.86f), shadeColor(body, 1.05f))
            drawBox3D(cam, v.x + 1.5f * v.dir, 1.1f, v.z, 1.2f, 0.72f, 1.75f, Color(0xFF304452), Color(0xFF263540), body)
            for (wx in listOf(v.x - 1.4f, v.x + 1.4f)) {
                val wp = cam.project(wx, 0.3f, v.z + 0.95f)
                if (wp != null) drawCircle(Color(0xFF1E2228), 0.38f * wp.scale, Offset(wp.x, wp.y))
            }
        }
        VehicleKind.TRAM -> {
            // Iconic red nostalgic Kadıköy-Moda / İstiklal tram
            drawBox3D(cam, v.x, 0.35f, v.z, 7.6f, 2.4f, 2.2f, Color(0xFFC0392B), Color(0xFF962D22), Color(0xFFEAE2D2))
            // Cream window stripe
            drawBox3D(cam, v.x, 1.35f, v.z, 7.65f, 0.9f, 2.24f, Color(0xFFF6E7B8), Color(0xFFDFCC9C), Color(0xFF962D22))
            // Overhead pantograph arm
            val pB = cam.project(v.x, 2.75f, v.z)
            val pT = cam.project(v.x, 4.3f, v.z)
            if (pB != null && pT != null) {
                drawLine(Color(0xFF2B2F36), Offset(pB.x, pB.y), Offset(pT.x, pT.y), strokeWidth = 3f)
            }
            if (headlightOn) {
                val hl = cam.project(v.x + 3.9f * v.dir, 0.9f, v.z)
                if (hl != null) drawCircle(Color(0xFFFFD87D).copy(alpha = 0.6f), 1.0f * hl.scale, Offset(hl.x, hl.y))
            }
        }
        VehicleKind.FERRY -> {
            val bob = sin(timeSec * 2.2f) * 0.14f
            // White & navy Marmara ferry (Vapur)
            drawBox3D(cam, v.x, 0.05f + bob, v.z, 11.5f, 1.4f, 4.0f, Color(0xFFFAF6EE), Color(0xFFE0D9CC), Color(0xFF23394B))
            drawBox3D(cam, v.x, 1.45f + bob, v.z, 8.2f, 1.5f, 3.2f, Color(0xFFFAF6EE), Color(0xFFDCD5C7), Color(0xFFFAF6EE))
            // Yellow iconic chimney funnel
            drawBox3D(cam, v.x - 1.2f * v.dir, 2.95f + bob, v.z, 1.8f, 1.6f, 1.3f, Color(0xFFE2B44F), Color(0xFFC99A3B), Color(0xFF1F2B36))
            // Wake foam line behind ferry
            val wStart = cam.project(v.x - 6.0f * v.dir, 0.04f, v.z)
            val wEnd = cam.project(v.x - 13.0f * v.dir, 0.04f, v.z)
            if (wStart != null && wEnd != null) {
                drawLine(Color.White.copy(alpha = 0.45f), Offset(wStart.x, wStart.y), Offset(wEnd.x, wEnd.y), strokeWidth = 5f)
            }
        }
    }
}

internal fun DrawScope.drawGalataTowerStructure(cam: Camera3D, x: Float, z: Float, timeMood: TimeMood) {
    // Cylindrical-look stepped stone tower
    val stone = Color(0xFFC9BCAA)
    val darkStone = Color(0xFF9E9281)
    drawBox3D(cam, x, 0f, z, 6.2f, 11.5f, 6.2f, stone, darkStone, darkStone)
    drawBox3D(cam, x, 11.5f, z, 6.8f, 1.8f, 6.8f, Color(0xFFE0D3BE), stone, Color(0xFF56626E))
    // Glowing arched observation windows
    val glow = if (timeMood == TimeMood.NIGHT) Color(0xFFFFD87D) else Color(0xFF3E4E5C)
    for (ox in listOf(-1.9f, 0f, 1.9f)) {
        drawQuad3D(cam, x + ox - 0.45f, 11.9f, z + 3.45f, x + ox + 0.45f, 11.9f, z + 3.45f, x + ox + 0.45f, 13.0f, z + 3.45f, x + ox - 0.45f, 13.0f, z + 3.45f, glow)
    }
    // Conical copper roof spire
    val baseL = cam.project(x - 3.3f, 13.3f, z)
    val baseR = cam.project(x + 3.3f, 13.3f, z)
    val apex = cam.project(x, 19.6f, z)
    if (baseL != null && baseR != null && apex != null) {
        val cone = Path().apply {
            moveTo(baseL.x, baseL.y)
            lineTo(apex.x, apex.y)
            lineTo(baseR.x, baseR.y)
            close()
        }
        drawPath(cone, Color(0xFF4F5D68))
        drawLine(Color(0xFFC99A4E), Offset(apex.x, apex.y), Offset(apex.x, apex.y - 16f), strokeWidth = 3f)
    }
}

internal fun DrawScope.drawDistrictSkylineBackdrop(cam: Camera3D, timeMood: TimeMood) {
    val buildings = listOf(
        Triple(-56f, -42f, 12f), Triple(-44f, -43f, 15f), Triple(-30f, -42f, 10f),
        Triple(8f, -42f, 14f), Triple(44f, -42f, 16f), Triple(56f, -40f, 11f),
        Triple(-56f, -18f, 10f), Triple(57f, -16f, 13f), Triple(57f, -2f, 9f)
    )
    val baseColor = when (timeMood) {
        TimeMood.MORNING -> Color(0xFF9EA8AE)
        TimeMood.GOLDEN -> Color(0xFF7D7B7B)
        TimeMood.NIGHT -> Color(0xFF1F2B38)
    }
    val winGlow = if (timeMood == TimeMood.NIGHT) Color(0xFFFFD87D).copy(alpha = 0.72f) else Color(0xFFE9DFCE).copy(alpha = 0.45f)
    for ((bx, bz, bh) in buildings) {
        drawBox3D(cam, bx, 0f, bz, 8.5f, bh, 7f, baseColor, shadeColor(baseColor, 0.85f), shadeColor(baseColor, 0.75f))
        if (timeMood == TimeMood.NIGHT) {
            for (wy in listOf(bh * 0.35f, bh * 0.65f)) {
                drawQuad3D(cam, bx - 2.2f, wy, bz + 3.55f, bx - 0.8f, wy, bz + 3.55f, bx - 0.8f, wy + 1.1f, bz + 3.55f, bx - 2.2f, wy + 1.1f, bz + 3.55f, winGlow)
                drawQuad3D(cam, bx + 0.8f, wy, bz + 3.55f, bx + 2.2f, wy, bz + 3.55f, bx + 2.2f, wy + 1.1f, bz + 3.55f, bx + 0.8f, wy + 1.1f, bz + 3.55f, winGlow)
            }
        }
    }
}
