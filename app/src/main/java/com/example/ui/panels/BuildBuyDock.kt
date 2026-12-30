package com.example.ui.panels

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bathtub
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Desk
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FurnitureKind
import com.example.data.model.HomeFloorStyle
import com.example.data.model.HomeWallStyle
import com.example.data.model.PlacedFurniture
import com.example.data.model.PlayerProfile
import com.example.ui.theme.BrassGold
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyDeep
import com.example.ui.theme.MarmaraTeal
import com.example.ui.theme.ModaSage
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Terracotta
import com.example.ui.world.parseHexColor

@Composable
fun BuildBuyDock(
    profile: PlayerProfile,
    placedFurniture: List<PlacedFurniture>,
    selectedKind: FurnitureKind,
    buildRotation: Int,
    selectedItem: PlacedFurniture?,
    onSelectKind: (FurnitureKind) -> Unit,
    onRotateBuild: () -> Unit,
    onRotateSelectedItem: (PlacedFurniture) -> Unit,
    onSellSelectedItem: (PlacedFurniture) -> Unit,
    onClearSelectedItem: () -> Unit,
    onApplyFloor: (HomeFloorStyle) -> Unit,
    onApplyWall: (HomeWallStyle) -> Unit,
    onUpgradeTier: () -> Unit,
    onExitBuildMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onExitBuildMode() }
    var tab by remember { mutableIntStateOf(0) }
    val comfortScore = remember(placedFurniture) { placedFurniture.sumOf { it.kind.comfortScore } }

    Surface(
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        color = InkNavyDeep.copy(alpha = 0.95f),
        border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.55f)),
        shadowElevation = 14.dp,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar: Title + Money + Comfort + Rotate + Exit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "İNŞA & DEKOR MODU",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrassGold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "${profile.money} ₺ · Konfor +$comfortScore · ${placedFurniture.size} eşya",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentLight.copy(alpha = 0.82f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onRotateBuild,
                        shape = RoundedCornerShape(12.dp),
                        color = InkNavy,
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("build_rotate_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.RotateRight, contentDescription = "90° Döndür", tint = BrassGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${(buildRotation % 4) * 90}°", style = MaterialTheme.typography.labelMedium, color = ParchmentLight)
                        }
                    }

                    Button(
                        onClick = onExitBuildMode,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ModaSage),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("exit_build_mode_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Canlı Mod", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Selected Placed Item Controls (Move/Rotate/Sell)
            if (selectedItem != null) {
                val refund = (selectedItem.kind.price * 0.7f).toLong()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MarmaraTeal.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, Color(0xFF6EF560)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(selectedItem.kind.label, style = MaterialTheme.typography.titleSmall, color = ParchmentLight)
                            Text("Konum (${selectedItem.gridX + 1}, ${selectedItem.gridZ + 1})", style = MaterialTheme.typography.labelSmall, color = BrassGold)
                        }
                        IconButton(onClick = { onRotateSelectedItem(selectedItem) }) {
                            Icon(Icons.Rounded.RotateRight, contentDescription = "Eşyayı döndür", tint = ParchmentLight)
                        }
                        Surface(
                            onClick = { onSellSelectedItem(selectedItem) },
                            shape = RoundedCornerShape(10.dp),
                            color = Terracotta,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("build_sell_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sat (+${refund}₺)", style = MaterialTheme.typography.labelSmall, color = SurfaceWhite)
                            }
                        }
                        IconButton(onClick = onClearSelectedItem) {
                            Icon(Icons.Rounded.Close, contentDescription = "Seçimi kaldır", tint = ParchmentLight)
                        }
                    }
                }
            }

            // Category Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DockTabChip("Mobilya", tab == 0, Modifier.weight(1f)) { tab = 0 }
                DockTabChip("Zemin & Duvar", tab == 1, Modifier.weight(1f)) { tab = 1 }
                DockTabChip("Ev Büyüt", tab == 2, Modifier.weight(1f)) { tab = 2 }
            }

            when (tab) {
                0 -> {
                    Text(
                        text = "Eşya seç ve evin içindeki yeşil karelere dokunarak yerleştir:",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF7BE8C6)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FurnitureKind.entries.forEach { kind ->
                            val isSel = selectedKind == kind && selectedItem == null
                            val canAfford = profile.money >= kind.price
                            Surface(
                                onClick = {
                                    onClearSelectedItem()
                                    onSelectKind(kind)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSel) Terracotta else InkNavy,
                                border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) BrassGold else ParchmentBorder.copy(alpha = 0.3f)),
                                modifier = Modifier.width(136.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = furnitureIcon(kind),
                                            contentDescription = null,
                                            tint = if (isSel) ParchmentLight else BrassGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "${kind.price} ₺",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (canAfford) Color(0xFFE7BE68) else Color(0xFFFF8F85)
                                        )
                                    }
                                    Text(
                                        text = kind.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ParchmentLight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = kind.needHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ParchmentLight.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Zemin Kaplaması", style = MaterialTheme.typography.labelMedium, color = BrassGold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HomeFloorStyle.entries.forEach { style ->
                                val active = profile.homeFloorStyle == style.name
                                Surface(
                                    onClick = { onApplyFloor(style) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) Terracotta else InkNavy,
                                    border = BorderStroke(1.dp, if (active) BrassGold else ParchmentBorder.copy(alpha = 0.35f)),
                                    modifier = Modifier.height(50.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(style.primaryHex))
                                        )
                                        Column {
                                            Text(style.label, style = MaterialTheme.typography.labelMedium, color = ParchmentLight)
                                            Text(
                                                text = if (active) "Seçili" else if (style.price == 0L) "Ücretsiz" else "${style.price} ₺",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrassGold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text("Duvar Boyası & Dokusu", style = MaterialTheme.typography.labelMedium, color = BrassGold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HomeWallStyle.entries.forEach { wall ->
                                val active = profile.homeWallStyle == wall.name
                                Surface(
                                    onClick = { onApplyWall(wall) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) Terracotta else InkNavy,
                                    border = BorderStroke(1.dp, if (active) BrassGold else ParchmentBorder.copy(alpha = 0.35f)),
                                    modifier = Modifier.height(50.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(wall.wallHex))
                                        )
                                        Column {
                                            Text(wall.label, style = MaterialTheme.typography.labelMedium, color = ParchmentLight)
                                            Text(
                                                text = if (active) "Seçili" else if (wall.price == 0L) "Ücretsiz" else "${wall.price} ₺",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrassGold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val nextTierCost = if (profile.homeTier == 1) 2400L else 5500L
                    val nextTitle = when (profile.homeTier) {
                        1 -> "Seviye 2: Bahçeli Ahşap Teraslı Ev"
                        2 -> "Seviye 3: Marmara Çatı Katı Köşkü"
                        else -> "Maksimum Ev Seviyesine Ulaşıldı!"
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = InkNavy,
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Apartment, contentDescription = null, tint = BrassGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Mevcut Ev: Seviye ${profile.homeTier}/3", style = MaterialTheme.typography.titleSmall, color = ParchmentLight)
                                }
                                Text(nextTitle, style = MaterialTheme.typography.labelSmall, color = ParchmentLight.copy(alpha = 0.78f))
                            }
                            if (profile.homeTier < 3) {
                                Button(
                                    onClick = onUpgradeTier,
                                    enabled = profile.money >= nextTierCost,
                                    colors = ButtonDefaults.buttonColors(containerColor = Terracotta),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("upgrade_home_button")
                                ) {
                                    Text("Yükselt ($nextTierCost ₺)", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockTabChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ParchmentLight else InkNavy,
        border = BorderStroke(1.dp, if (selected) BrassGold else ParchmentBorder.copy(alpha = 0.25f)),
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) InkNavyDeep else ParchmentLight
            )
        }
    }
}

internal fun furnitureIcon(kind: FurnitureKind): ImageVector = when (kind) {
    FurnitureKind.DESK -> Icons.Rounded.Desk
    FurnitureKind.BED -> Icons.Rounded.Bed
    FurnitureKind.SOFA -> Icons.Rounded.Chair
    FurnitureKind.BOOKCASE -> Icons.Rounded.AutoStories
    FurnitureKind.ESPRESSO -> Icons.Rounded.Coffee
    FurnitureKind.BATHTUB -> Icons.Rounded.Bathtub
    FurnitureKind.EASEL -> Icons.Rounded.Brush
    FurnitureKind.PIANO -> Icons.Rounded.MusicNote
    FurnitureKind.PLANT -> Icons.Rounded.LocalFlorist
    FurnitureKind.LAMP -> Icons.Rounded.Lightbulb
}
