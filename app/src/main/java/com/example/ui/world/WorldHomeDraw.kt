package com.example.ui.world

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.model.FurnitureKind
import com.example.data.model.HOME_GRID_COLS
import com.example.data.model.HOME_GRID_ROWS
import com.example.data.model.HOME_LOT_CENTER_X
import com.example.data.model.HOME_LOT_CENTER_Z
import com.example.data.model.HOME_LOT_DEPTH
import com.example.data.model.HOME_LOT_WIDTH
import com.example.data.model.HOME_TILE_D
import com.example.data.model.HOME_TILE_W
import com.example.data.model.HomeFloorStyle
import com.example.data.model.HomeWallStyle
import com.example.data.model.PlacedFurniture
import com.example.data.model.PlayerProfile
import com.example.data.model.SimMood
import com.example.data.model.TimeMood
import com.example.data.model.homeGridToWorld
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawBuildableHomeLot(
    cam: Camera3D,
    profile: PlayerProfile,
    isBuildMode: Boolean,
    occupiedTiles: Set<Pair<Int, Int>>,
    timeMood: TimeMood,
    timeSec: Float,
    labelPaint: Paint
) {
    val floorStyle = HomeFloorStyle.entries.firstOrNull { it.name == profile.homeFloorStyle }
        ?: HomeFloorStyle.OAK_PARQUET
    val wallStyle = HomeWallStyle.entries.firstOrNull { it.name == profile.homeWallStyle }
        ?: HomeWallStyle.WARM_PLASTER
    val dim = if (timeMood == TimeMood.NIGHT) 0.72f else 1f

    val halfW = HOME_LOT_WIDTH * 0.5f
    val halfD = HOME_LOT_DEPTH * 0.5f
    val leftX = HOME_LOT_CENTER_X - halfW
    val rightX = HOME_LOT_CENTER_X + halfW
    val backZ = HOME_LOT_CENTER_Z - halfD
    val frontZ = HOME_LOT_CENTER_Z + halfD

    // Foundation slab & front porch steps
    drawBox3D(
        cam = cam,
        cx = HOME_LOT_CENTER_X,
        cy = 0f,
        cz = HOME_LOT_CENTER_Z,
        w = HOME_LOT_WIDTH + 0.6f,
        h = 0.14f,
        d = HOME_LOT_DEPTH + 0.6f,
        frontColor = shadeColor(Color(0xFFA59885), dim),
        sideColor = shadeColor(Color(0xFF8C8070), dim),
        topColor = shadeColor(Color(0xFFCBBBA0), dim)
    )
    // Front entry step
    drawBox3D(
        cam = cam,
        cx = HOME_LOT_CENTER_X,
        cy = 0f,
        cz = frontZ + 0.65f,
        w = 3.4f,
        h = 0.08f,
        d = 0.85f,
        frontColor = shadeColor(Color(0xFF9C8D78), dim),
        sideColor = shadeColor(Color(0xFF847765), dim),
        topColor = shadeColor(Color(0xFFDAD0BE), dim)
    )

    // Tier 2+: Side garden patio decks & flower boxes
    if (profile.homeTier >= 2) {
        drawBox3D(
            cam, leftX - 0.8f, 0f, HOME_LOT_CENTER_Z, 1.1f, 0.12f, HOME_LOT_DEPTH - 1.2f,
            shadeColor(Color(0xFF7B573A), dim), shadeColor(Color(0xFF5D4029), dim), shadeColor(Color(0xFF9B714E), dim)
        )
        drawBox3D(
            cam, rightX + 0.8f, 0f, HOME_LOT_CENTER_Z, 1.1f, 0.12f, HOME_LOT_DEPTH - 1.2f,
            shadeColor(Color(0xFF7B573A), dim), shadeColor(Color(0xFF5D4029), dim), shadeColor(Color(0xFF9B714E), dim)
        )
    }

    // Interior Tiled Floor Grid (6 x 4)
    val c1 = shadeColor(parseHexColor(floorStyle.primaryHex), dim)
    val c2 = shadeColor(parseHexColor(floorStyle.altHex), dim)
    for (gx in 0 until HOME_GRID_COLS) {
        for (gz in 0 until HOME_GRID_ROWS) {
            val (tx, tz) = homeGridToWorld(gx, gz)
            val x0 = tx - HOME_TILE_W * 0.5f
            val x1 = tx + HOME_TILE_W * 0.5f
            val z0 = tz - HOME_TILE_D * 0.5f
            val z1 = tz + HOME_TILE_D * 0.5f
            val tileColor = if ((gx + gz) % 2 == 0) c1 else c2
            drawQuad3D(cam, x0, 0.15f, z0, x1, 0.15f, z0, x1, 0.15f, z1, x0, 0.15f, z1, tileColor)

            if (isBuildMode) {
                val p0 = cam.project(x0, 0.17f, z0)
                val p1 = cam.project(x1, 0.17f, z0)
                val p2 = cam.project(x1, 0.17f, z1)
                val p3 = cam.project(x0, 0.17f, z1)
                if (p0 != null && p1 != null && p2 != null && p3 != null) {
                    val isBusy = (gx to gz) in occupiedTiles
                    val gridStroke = if (isBusy) Color(0xFFE5B96B).copy(alpha = 0.72f) else Color(0xFF56E1B8).copy(alpha = 0.85f)
                    val path = Path().apply {
                        moveTo(p0.x, p0.y)
                        lineTo(p1.x, p1.y)
                        lineTo(p2.x, p2.y)
                        lineTo(p3.x, p3.y)
                        close()
                    }
                    if (!isBusy) {
                        drawPath(path, Color(0xFF56E1B8).copy(alpha = 0.08f))
                    }
                    drawPath(path, gridStroke, style = Stroke(width = 2.0f))
                }
            }
        }
    }

    // Cutaway Walls (Back & Sides full height, Front low threshold with wide open doorway)
    val wallCol = shadeColor(parseHexColor(wallStyle.wallHex), dim)
    val trimCol = shadeColor(parseHexColor(wallStyle.trimHex), dim)
    val wallH = when (profile.homeTier) {
        3 -> 4.8f
        2 -> 4.1f
        else -> 3.5f
    }

    // Back wall
    drawBox3D(
        cam, HOME_LOT_CENTER_X, 0.15f, backZ + 0.18f,
        HOME_LOT_WIDTH, wallH, 0.36f,
        wallCol, shadeColor(wallCol, 0.85f), trimCol
    )
    // Left cutaway wall
    drawBox3D(
        cam, leftX + 0.18f, 0.15f, HOME_LOT_CENTER_Z,
        0.36f, wallH * 0.78f, HOME_LOT_DEPTH,
        shadeColor(wallCol, 0.92f), shadeColor(wallCol, 0.82f), trimCol
    )
    // Right cutaway wall
    drawBox3D(
        cam, rightX - 0.18f, 0.15f, HOME_LOT_CENTER_Z,
        0.36f, wallH * 0.78f, HOME_LOT_DEPTH,
        shadeColor(wallCol, 0.92f), shadeColor(wallCol, 0.82f), trimCol
    )
    // Front low knee walls flanking wide doorway
    drawBox3D(
        cam, leftX + 2.3f, 0.15f, frontZ - 0.15f,
        4.4f, 0.85f, 0.3f,
        wallCol, shadeColor(wallCol, 0.85f), trimCol
    )
    drawBox3D(
        cam, rightX - 2.3f, 0.15f, frontZ - 0.15f,
        4.4f, 0.85f, 0.3f,
        wallCol, shadeColor(wallCol, 0.85f), trimCol
    )

    // Back wall windows (glow warm inside)
    val winColor = if (timeMood == TimeMood.NIGHT) Color(0xFFFFD87D) else Color(0xFF9ED0DF)
    val winH = if (profile.homeTier >= 2) 1.7f else 1.3f
    for (wx in listOf(HOME_LOT_CENTER_X - 3.3f, HOME_LOT_CENTER_X + 3.3f)) {
        drawQuad3D(
            cam,
            wx - 0.95f, 1.3f, backZ + 0.38f,
            wx + 0.95f, 1.3f, backZ + 0.38f,
            wx + 0.95f, 1.3f + winH, backZ + 0.38f,
            wx - 0.95f, 1.3f + winH, backZ + 0.38f,
            winColor
        )
    }
    // Framed art piece in center of back wall
    drawQuad3D(
        cam,
        HOME_LOT_CENTER_X - 0.85f, 1.5f, backZ + 0.38f,
        HOME_LOT_CENTER_X + 0.85f, 1.5f, backZ + 0.38f,
        HOME_LOT_CENTER_X + 0.85f, 2.7f, backZ + 0.38f,
        HOME_LOT_CENTER_X - 0.85f, 2.7f, backZ + 0.38f,
        Color(0xFFC99A4E)
    )
    drawQuad3D(
        cam,
        HOME_LOT_CENTER_X - 0.7f, 1.65f, backZ + 0.4f,
        HOME_LOT_CENTER_X + 0.7f, 1.65f, backZ + 0.4f,
        HOME_LOT_CENTER_X + 0.7f, 2.55f, backZ + 0.4f,
        HOME_LOT_CENTER_X - 0.7f, 2.55f, backZ + 0.4f,
        Color(0xFF2F6E7E)
    )

    // Tier 3: Penthouse brass trim & rooftop terrace rail along back wall
    if (profile.homeTier >= 3) {
        drawBox3D(
            cam, HOME_LOT_CENTER_X, 0.15f + wallH, backZ + 0.18f,
            HOME_LOT_WIDTH + 0.5f, 0.42f, 0.65f,
            Color(0xFF9F4D3A), Color(0xFF7C392A), Color(0xFFC99A4E)
        )
    }

    // Floating Home Label
    val signAnchor = cam.project(HOME_LOT_CENTER_X, wallH + 1.4f, backZ)
    if (signAnchor != null) {
        val tierTag = when (profile.homeTier) {
            3 -> "Marmara Köşkü"
            2 -> "Bahçeli Ev"
            else -> "Moda Stüdyom"
        }
        val title = if (isBuildMode) "İNŞA MODU · $tierTag" else tierTag
        labelPaint.textSize = (signAnchor.scale * 0.62f).coerceIn(14f, 23f)
        val tw = labelPaint.measureText(title)
        val pw = tw + 22f
        val ph = labelPaint.textSize + 13f
        val pillY = signAnchor.y + sin(timeSec * 2.5f) * 2f
        drawRoundRect(
            color = if (isBuildMode) Color(0xFF2F6E7E).copy(alpha = 0.92f) else Color(0xFF1B2A38).copy(alpha = 0.85f),
            topLeft = Offset(signAnchor.x - pw * 0.5f, pillY - ph * 0.5f),
            size = Size(pw, ph),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(ph * 0.5f, ph * 0.5f)
        )
        labelPaint.color = android.graphics.Color.parseColor("#F5D08A")
        drawContext.canvas.nativeCanvas.drawText(title, signAnchor.x, pillY + labelPaint.textSize * 0.34f, labelPaint)
    }
}

internal fun DrawScope.drawPlacedFurniture3D(
    cam: Camera3D,
    item: PlacedFurniture,
    isSelected: Boolean,
    timeMood: TimeMood,
    timeSec: Float
) {
    val (wx, wz) = homeGridToWorld(item.gridX, item.gridZ)
    val rot = item.rotationQuarter % 4
    val swapDims = rot == 1 || rot == 3

    if (isSelected) {
        val p0 = cam.project(wx - 0.85f, 0.19f, wz - 0.85f)
        val p1 = cam.project(wx + 0.85f, 0.19f, wz - 0.85f)
        val p2 = cam.project(wx + 0.85f, 0.19f, wz + 0.85f)
        val p3 = cam.project(wx - 0.85f, 0.19f, wz + 0.85f)
        if (p0 != null && p1 != null && p2 != null && p3 != null) {
            val path = Path().apply {
                moveTo(p0.x, p0.y); lineTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); close()
            }
            drawPath(path, Color(0xFF56C24A).copy(alpha = 0.28f))
            drawPath(path, Color(0xFF6EF560), style = Stroke(width = 3f))
        }
    }

    val primary = parseHexColor(item.kind.primaryHex)
    val accent = parseHexColor(item.kind.accentHex)

    when (item.kind) {
        FurnitureKind.DESK -> {
            val w = if (swapDims) 1.0f else 1.55f
            val d = if (swapDims) 1.55f else 0.95f
            drawBox3D(cam, wx, 0.15f, wz, w, 0.65f, d, shadeColor(primary, 0.85f), shadeColor(primary, 0.72f), primary)
            drawBox3D(cam, wx, 0.8f, wz, w + 0.1f, 0.1f, d + 0.08f, primary, shadeColor(primary, 0.82f), shadeColor(primary, 1.15f))
            // Monitor + keyboard
            drawBox3D(cam, wx, 0.92f, wz - 0.1f, 0.55f, 0.42f, 0.08f, Color(0xFFD5E6EB), Color(0xFF2B3E50), Color(0xFF475563))
            // Chair
            drawBox3D(cam, wx, 0.15f, wz + 0.62f, 0.55f, 0.42f, 0.52f, accent, shadeColor(accent, 0.85f), accent)
        }
        FurnitureKind.BED -> {
            val w = if (swapDims) 1.65f else 1.25f
            val d = if (swapDims) 1.25f else 1.72f
            // Frame & headboard
            drawBox3D(cam, wx, 0.15f, wz, w, 0.48f, d, Color(0xFF6E472B), Color(0xFF54351E), accent)
            // Blanket
            drawBox3D(cam, wx, 0.55f, wz + d * 0.12f, w - 0.1f, 0.16f, d * 0.65f, primary, shadeColor(primary, 0.82f), shadeColor(primary, 1.08f))
            // Pillow & Headboard
            drawBox3D(cam, wx, 0.62f, wz - d * 0.34f, w * 0.72f, 0.2f, 0.35f, Color(0xFFFFFDF8), Color(0xFFEAE2D2), Color(0xFFFFFFFF))
            drawBox3D(cam, wx, 0.15f, wz - d * 0.46f, w, 1.15f, 0.16f, Color(0xFF5A3820), Color(0xFF462B18), Color(0xFF7A4E2F))
        }
        FurnitureKind.SOFA -> {
            val w = if (swapDims) 0.9f else 1.65f
            val d = if (swapDims) 1.65f else 0.9f
            drawBox3D(cam, wx, 0.15f, wz, w, 0.48f, d, primary, shadeColor(primary, 0.82f), shadeColor(primary, 1.1f))
            drawBox3D(cam, wx, 0.63f, wz - d * 0.32f, w, 0.55f, 0.26f, shadeColor(primary, 0.92f), shadeColor(primary, 0.8f), primary)
            drawBox3D(cam, wx - w * 0.38f, 0.62f, wz + 0.05f, 0.25f, 0.25f, 0.25f, accent, shadeColor(accent, 0.85f), accent)
        }
        FurnitureKind.BOOKCASE -> {
            val w = if (swapDims) 0.6f else 1.45f
            val d = if (swapDims) 1.45f else 0.6f
            drawBox3D(cam, wx, 0.15f, wz, w, 1.95f, d, primary, shadeColor(primary, 0.82f), shadeColor(primary, 1.1f))
            // Colorful book rows
            drawBox3D(cam, wx, 0.55f, wz + 0.06f, w * 0.8f, 0.26f, d * 0.85f, Color(0xFFA84A35), Color(0xFF2F6E7E), Color(0xFFC99A4E))
            drawBox3D(cam, wx, 1.05f, wz + 0.06f, w * 0.8f, 0.26f, d * 0.85f, Color(0xFF2F6E7E), Color(0xFF4F6F61), Color(0xFFFBF6EC))
            drawBox3D(cam, wx, 1.55f, wz + 0.06f, w * 0.8f, 0.26f, d * 0.85f, Color(0xFFC99A4E), Color(0xFF7C3E4F), Color(0xFFE5B96B))
        }
        FurnitureKind.ESPRESSO -> {
            drawBox3D(cam, wx, 0.15f, wz, 1.25f, 0.82f, 0.8f, Color(0xFF6B4830), Color(0xFF543622), Color(0xFFECE3D3))
            drawBox3D(cam, wx, 0.97f, wz, 0.65f, 0.58f, 0.52f, primary, Color(0xFF22272C), accent)
            val steam = cam.project(wx, 1.75f + sin(timeSec * 4f) * 0.1f, wz)
            if (steam != null) drawCircle(Color.White.copy(alpha = 0.45f), 0.16f * steam.scale, Offset(steam.x, steam.y))
        }
        FurnitureKind.BATHTUB -> {
            val w = if (swapDims) 1.0f else 1.58f
            val d = if (swapDims) 1.58f else 0.96f
            drawBox3D(cam, wx, 0.15f, wz, w, 0.66f, d, primary, Color(0xFFDAD5CC), Color(0xFFFFFFFF))
            drawQuad3D(
                cam,
                wx - w * 0.4f, 0.83f, wz - d * 0.36f,
                wx + w * 0.4f, 0.83f, wz - d * 0.36f,
                wx + w * 0.4f, 0.83f, wz + d * 0.36f,
                wx - w * 0.4f, 0.83f, wz + d * 0.36f,
                accent
            )
        }
        FurnitureKind.EASEL -> {
            val lB = cam.project(wx - 0.4f, 0.15f, wz + 0.3f)
            val rB = cam.project(wx + 0.4f, 0.15f, wz + 0.3f)
            val top = cam.project(wx, 2.0f, wz - 0.2f)
            if (lB != null && rB != null && top != null) {
                drawLine(primary, Offset(lB.x, lB.y), Offset(top.x, top.y), strokeWidth = 4f)
                drawLine(primary, Offset(rB.x, rB.y), Offset(top.x, top.y), strokeWidth = 4f)
            }
            drawBox3D(cam, wx, 0.8f, wz, 0.85f, 0.9f, 0.1f, Color(0xFFFBF6EC), Color(0xFFD9CDB8), Color(0xFFFFFFFF))
            drawBox3D(cam, wx, 0.95f, wz + 0.06f, 0.65f, 0.55f, 0.04f, accent, Color(0xFF2F6E7E), Color(0xFFA84A35))
        }
        FurnitureKind.PIANO -> {
            val w = if (swapDims) 1.2f else 1.65f
            val d = if (swapDims) 1.65f else 1.25f
            drawBox3D(cam, wx, 0.15f, wz - 0.1f, w, 0.92f, d, primary, Color(0xFF101318), Color(0xFF2C323B))
            // Keyboard strip
            drawBox3D(cam, wx, 0.72f, wz + d * 0.38f, w * 0.82f, 0.12f, 0.25f, accent, Color(0xFFDAD5CC), accent)
            // Bench
            drawBox3D(cam, wx, 0.15f, wz + d * 0.65f, 0.75f, 0.4f, 0.35f, Color(0xFF4F3424), Color(0xFF3A2519), Color(0xFFA84A35))
        }
        FurnitureKind.PLANT -> {
            drawBox3D(cam, wx, 0.15f, wz, 0.55f, 0.55f, 0.55f, accent, shadeColor(accent, 0.82f), Color(0xFF4B3729))
            val crown = cam.project(wx, 1.15f, wz)
            if (crown != null) {
                val r = 0.65f * crown.scale
                drawCircle(shadeColor(primary, 0.85f), r, Offset(crown.x + r * 0.15f, crown.y))
                drawCircle(primary, r * 0.9f, Offset(crown.x - r * 0.15f, crown.y - r * 0.12f))
                drawCircle(Color(0xFF729E7C), r * 0.55f, Offset(crown.x, crown.y - r * 0.22f))
            }
        }
        FurnitureKind.LAMP -> {
            val b = cam.project(wx, 0.15f, wz)
            val t = cam.project(wx, 1.75f, wz)
            if (b != null && t != null) {
                drawLine(primary, Offset(b.x, b.y), Offset(t.x, t.y), strokeWidth = 4f)
                val glowAlpha = if (timeMood == TimeMood.NIGHT) 0.58f else 0.24f
                drawCircle(accent.copy(alpha = glowAlpha), 1.25f * t.scale, Offset(t.x, t.y))
                drawBox3D(cam, wx, 1.55f, wz, 0.56f, 0.38f, 0.56f, accent, shadeColor(accent, 0.88f), Color(0xFFFFFDF8))
            }
        }
    }
}

internal fun DrawScope.drawSimsPlumbob3D(
    cam: Camera3D,
    x: Float,
    z: Float,
    mood: SimMood,
    timeSec: Float
) {
    val bob = sin(timeSec * 3.4f) * 0.14f
    val spin = cos(timeSec * 2.2f)
    val baseY = 3.25f + bob
    val midY = baseY + 0.44f
    val topY = baseY + 0.88f
    val halfW = (0.28f * (0.6f + 0.4f * kotlin.math.abs(spin))).coerceAtLeast(0.14f)

    val topP = cam.project(x, topY, z) ?: return
    val botP = cam.project(x, baseY, z) ?: return
    val leftP = cam.project(x - halfW, midY, z) ?: return
    val rightP = cam.project(x + halfW, midY, z) ?: return
    val centerP = cam.project(x, midY, z + 0.12f) ?: return

    val c = parseHexColor(mood.plumbobHex, Color(0xFF56C24A))
    val lightC = shadeColor(c, 1.25f)
    val darkC = shadeColor(c, 0.72f)

    val leftTop = Path().apply {
        moveTo(topP.x, topP.y); lineTo(leftP.x, leftP.y); lineTo(centerP.x, centerP.y); close()
    }
    val rightTop = Path().apply {
        moveTo(topP.x, topP.y); lineTo(centerP.x, centerP.y); lineTo(rightP.x, rightP.y); close()
    }
    val leftBot = Path().apply {
        moveTo(botP.x, botP.y); lineTo(centerP.x, centerP.y); lineTo(leftP.x, leftP.y); close()
    }
    val rightBot = Path().apply {
        moveTo(botP.x, botP.y); lineTo(rightP.x, rightP.y); lineTo(centerP.x, centerP.y); close()
    }

    drawPath(leftTop, lightC)
    drawPath(rightTop, c)
    drawPath(leftBot, c)
    drawPath(rightBot, darkC)
    drawLine(Color.White.copy(alpha = 0.6f), Offset(topP.x, topP.y), Offset(centerP.x, centerP.y), strokeWidth = 1.6f)
}
