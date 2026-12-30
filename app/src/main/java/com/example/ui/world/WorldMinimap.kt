package com.example.ui.world

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.IstanbulDistrict
import com.example.data.model.PlayerPresence
import com.example.data.model.TimeMood
import com.example.data.model.VehicleKind
import com.example.data.model.VehicleState
import com.example.data.model.VenueId
import com.example.ui.theme.BrassGold
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyDeep
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.Terracotta
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun WorldMinimap(
    playerX: Float,
    playerZ: Float,
    playerFacing: Float,
    currentDistrict: IstanbulDistrict,
    timeMood: TimeMood,
    timeSec: Float,
    gpsTarget: VenueId?,
    vehicles: List<VehicleState>,
    onlinePlayers: List<PlayerPresence>,
    selfUserId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = InkNavyDeep.copy(alpha = 0.88f),
        border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.65f)),
        shadowElevation = 8.dp,
        modifier = modifier
            .size(width = 128.dp, height = 136.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = "İstanbul semt radarı ve mini harita, ${currentDistrict.title}" }
            .testTag("radar_minimap")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(13.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Map world coordinates x in [-56, 56], z in [-40, 34]
                    val minX = -56f
                    val maxX = 56f
                    val minZ = -40f
                    val maxZ = 34f
                    val mapX: (Float) -> Float = { x -> ((x - minX) / (maxX - minX)) * w }
                    val mapZ: (Float) -> Float = { z -> ((z - minZ) / (maxZ - minZ)) * h }

                    // District base quadrants
                    drawRect(Color(0xFF285B6C)) // Marmara Sea base

                    // Galata & Karaköy (North)
                    drawRect(
                        color = Color(0xFF5D5950),
                        topLeft = Offset(0f, 0f),
                        size = Size(w, mapZ(-18.5f))
                    )
                    // Moda & Bahariye (West-Center)
                    drawRect(
                        color = Color(0xFF4F5D51),
                        topLeft = Offset(0f, mapZ(-18.5f)),
                        size = Size(mapX(21f), mapZ(14.2f) - mapZ(-18.5f))
                    )
                    // Kadıköy Sahil (South-Center)
                    drawRect(
                        color = Color(0xFF425961),
                        topLeft = Offset(mapX(-31f), mapZ(2.2f)),
                        size = Size(mapX(21f) - mapX(-31f), mapZ(14.2f) - mapZ(2.2f))
                    )
                    // Cağaloğlu (East)
                    drawRect(
                        color = Color(0xFF5A4945),
                        topLeft = Offset(mapX(21f), mapZ(-18.5f)),
                        size = Size(w - mapX(21f), mapZ(14.2f) - mapZ(-18.5f))
                    )

                    // Piers over sea
                    drawRect(
                        color = Color(0xFF8A6848),
                        topLeft = Offset(mapX(-3.8f), mapZ(13.8f)),
                        size = Size(mapX(3.8f) - mapX(-3.8f), mapZ(28f) - mapZ(13.8f))
                    )
                    drawRect(
                        color = Color(0xFF8A6848),
                        topLeft = Offset(mapX(-30f), mapZ(13.8f)),
                        size = Size(mapX(-22f) - mapX(-30f), mapZ(26f) - mapZ(13.8f))
                    )

                    // Main road grid & tramway
                    val roadColor = Color(0xFF1F242A)
                    drawRect(
                        color = roadColor,
                        topLeft = Offset(0f, mapZ(-4.5f)),
                        size = Size(w, mapZ(0.8f) - mapZ(-4.5f))
                    )
                    drawRect(
                        color = roadColor,
                        topLeft = Offset(mapX(1.5f), 0f),
                        size = Size(mapX(6.5f) - mapX(1.5f), mapZ(14.2f))
                    )
                    // Tram track line
                    drawLine(
                        color = Color(0xFFC44233),
                        start = Offset(0f, mapZ(-21f)),
                        end = Offset(w, mapZ(-21f)),
                        strokeWidth = 2.4f
                    )

                    // GPS Route Line on Radar
                    if (gpsTarget != null) {
                        val doorZ = if (gpsTarget == VenueId.PIER || gpsTarget == VenueId.FERRY_TERMINAL) {
                            gpsTarget.z - 2f
                        } else {
                            gpsTarget.z + gpsTarget.depth * 0.5f + 1.8f
                        }
                        drawLine(
                            color = Color(0xFFFAD34F),
                            start = Offset(mapX(playerX), mapZ(playerZ)),
                            end = Offset(mapX(gpsTarget.x), mapZ(doorZ)),
                            strokeWidth = 3f
                        )
                        val pulse = 4.5f + sin(timeSec * 6f) * 2f
                        drawCircle(
                            color = Color(0xFFFAD34F).copy(alpha = 0.4f),
                            radius = pulse * 1.6f,
                            center = Offset(mapX(gpsTarget.x), mapZ(doorZ))
                        )
                        drawCircle(
                            color = Color(0xFFFAD34F),
                            radius = 4f,
                            center = Offset(mapX(gpsTarget.x), mapZ(doorZ))
                        )
                    }

                    // Venue dots color-coded by district
                    for (venue in VenueId.entries) {
                        val vx = mapX(venue.x)
                        val vz = mapZ(venue.z)
                        val dotColor = parseHexColor(venue.district.accentHex, BrassGold)
                        drawCircle(Color(0xFF101820), 4.2f, Offset(vx, vz))
                        drawCircle(dotColor, 2.8f, Offset(vx, vz))
                    }

                    // Moving vehicles on radar
                    for (v in vehicles) {
                        val color = when (v.kind) {
                            VehicleKind.TAXI -> Color(0xFFFAD34F)
                            VehicleKind.TRAM -> Color(0xFFE0483B)
                            VehicleKind.VAN -> Color(0xFFEAF0F5)
                            VehicleKind.FERRY -> Color(0xFF9DD0DA)
                        }
                        drawCircle(color, if (v.kind == VehicleKind.FERRY) 3.4f else 2.2f, Offset(mapX(v.x), mapZ(v.z)))
                    }

                    // Other real online players
                    for (other in onlinePlayers) {
                        if (other.userId == selfUserId) continue
                        drawCircle(
                            color = Color(0xFF5CE1E6),
                            radius = 3.2f,
                            center = Offset(mapX(other.posX.toFloat()), mapZ(other.posZ.toFloat()))
                        )
                    }

                    // Player directional chevron
                    val px = mapX(playerX)
                    val pz = mapZ(playerZ)
                    val deg = (playerFacing * 180f / PI.toFloat())
                    rotate(degrees = deg, pivot = Offset(px, pz)) {
                        val arrow = Path().apply {
                            moveTo(px, pz + 6f)
                            lineTo(px - 4.5f, pz - 4.5f)
                            lineTo(px, pz - 2f)
                            lineTo(px + 4.5f, pz - 4.5f)
                            close()
                        }
                        drawPath(arrow, Color(0xFFFBF6EC))
                        drawPath(arrow, Terracotta, style = Stroke(width = 1.6f))
                    }

                    // North indicator dot at top edge
                    drawRect(
                        color = InkNavy.copy(alpha = 0.72f),
                        topLeft = Offset(w * 0.5f - 8f, 2f),
                        size = Size(16f, 13f)
                    )
                }

                // Crisp 'K' (Kuzey / North) compass pill
                Text(
                    text = "K",
                    color = BrassGold,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 1.dp)
                )
            }

            // Bottom strip inside radar: active district + time mood
            Row(
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .padding(bottom = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(50))
                        .padding(0.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(parseHexColor(currentDistrict.accentHex, BrassGold))
                    }
                }
                Text(
                    text = currentDistrict.shortTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentLight,
                    fontSize = 10.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${timeMood.displayHour}:00",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassGold,
                    fontSize = 9.sp
                )
            }
        }
    }
}
