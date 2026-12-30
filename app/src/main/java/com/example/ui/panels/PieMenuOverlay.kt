package com.example.ui.panels

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PlacedFurniture
import com.example.data.model.PlayerPresence
import com.example.data.model.PlayerProfile
import com.example.data.model.SimMood
import com.example.data.model.WorldTapTarget
import com.example.ui.theme.BrassGold
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyDeep
import com.example.ui.theme.MarmaraTeal
import com.example.ui.theme.ModaSage
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.RoseWedding
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Terracotta
import com.example.ui.world.parseHexColor

@Composable
fun SimsPieActionCard(
    target: WorldTapTarget,
    profile: PlayerProfile,
    onDismiss: () -> Unit,
    onUseFurniture: (PlacedFurniture) -> Unit,
    onEditFurnitureInBuild: (PlacedFurniture) -> Unit,
    onNpcGreet: (PlayerPresence) -> Unit,
    onNpcDeepTalk: (PlayerPresence) -> Unit,
    onNpcJoke: (PlayerPresence) -> Unit,
    onNpcBuyCoffee: (PlayerPresence) -> Unit,
    onOpenSocialWithNpc: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = InkNavyDeep.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.7f)),
        shadowElevation = 14.dp,
        modifier = modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .testTag("sims_pie_action_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (target) {
                is WorldTapTarget.HomeFurniture -> {
                    val item = target.item
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Terracotta)
                            ) {
                                Icon(furnitureIcon(item.kind), contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(item.kind.label, style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                Text(item.kind.needHint, style = MaterialTheme.typography.labelSmall, color = BrassGold)
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = ParchmentLight)
                        }
                    }

                    Button(
                        onClick = { onUseFurniture(item) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ModaSage),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pie_use_furniture_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(item.kind.actionLabel, style = MaterialTheme.typography.titleSmall)
                    }

                    OutlinedButton(
                        onClick = { onEditFurnitureInBuild(item) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BrassGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("İnşa Modunda Taşı / Sat")
                    }
                }

                is WorldTapTarget.NpcAuthor -> {
                    val npc = target.presence
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (npc.spouseName.isNotBlank()) "${npc.penName} ♥" else npc.penName,
                                style = MaterialTheme.typography.titleMedium,
                                color = ParchmentLight
                            )
                            Text(
                                text = "${npc.venueName} · Etkileşim Seç",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassGold
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = ParchmentLight)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PieButton(Icons.Rounded.WavingHand, "Selam Ver\n(+Sosyal)", MarmaraTeal, Modifier.weight(1f)) {
                            onNpcGreet(npc)
                        }
                        PieButton(Icons.Rounded.Forum, "Edebiyat\nSohbeti", ModaSage, Modifier.weight(1f)) {
                            onNpcDeepTalk(npc)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PieButton(Icons.Rounded.SentimentVerySatisfied, "Şaka Yap\n(+Eğlence)", BrassGold, Modifier.weight(1f), textDark = true) {
                            onNpcJoke(npc)
                        }
                        PieButton(Icons.Rounded.Coffee, "Kahve (90₺)\n(+İlham)", Terracotta, Modifier.weight(1f), enabled = profile.money >= 90L) {
                            onNpcBuyCoffee(npc)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenSocialWithNpc,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RoseWedding.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF6C2CB)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Arkadaşlık & Evlilik Menüsü")
                    }
                }

                is WorldTapTarget.DistrictVenue -> Unit
            }
        }
    }
}

@Composable
private fun PieButton(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textDark: Boolean = false,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bgColor,
            contentColor = if (textDark) InkNavyDeep else SurfaceWhite
        ),
        modifier = modifier.height(54.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SimNeedsPopover(
    profile: PlayerProfile,
    mood: SimMood,
    comfortScore: Int,
    onGoHome: () -> Unit,
    onOpenBuild: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ParchmentLight,
        border = BorderStroke(2.dp, parseHexColor(mood.plumbobHex)),
        shadowElevation = 12.dp,
        modifier = modifier
            .widthIn(max = 350.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(mood.plumbobHex))
                    )
                    Column {
                        Text("Ruh Hali: ${mood.label}", style = MaterialTheme.typography.titleMedium, color = InkNavy)
                        Text(mood.subtitle, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = InkNavy)
                }
            }

            NeedRow("Enerji", profile.energy, ModaSage)
            NeedRow("İlham", profile.inspiration, MarmaraTeal)
            NeedRow("Hijyen", profile.hygiene, Color(0xFF4F93A8))
            NeedRow("Eğlence", profile.funNeed, BrassGold)
            NeedRow("Sosyal", profile.socialNeed, Terracotta)

            Text(
                text = "Ev Konforu: +$comfortScore · Ev Seviyesi ${profile.homeTier}/3",
                style = MaterialTheme.typography.labelMedium,
                color = InkNavy
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onGoHome,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Eve Git")
                }
                Button(
                    onClick = onOpenBuild,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Terracotta),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Evi Düzenle")
                }
            }
        }
    }
}

@Composable
private fun NeedRow(label: String, value: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = InkNavy, modifier = Modifier.width(62.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(ParchmentBorder.copy(alpha = 0.65f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((value.coerceIn(0, 100) / 100f))
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (value < 25) Color(0xFFD64545) else color)
            )
        }
        Text("${value}%", style = MaterialTheme.typography.labelSmall, color = InkMuted, modifier = Modifier.width(36.dp))
    }
}
