package com.example.ui.creator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EYE_COLORS
import com.example.data.model.HAIR_COLORS
import com.example.data.model.HAIR_STYLES
import com.example.data.model.LiteraryBackground
import com.example.data.model.OUTFIT_COLORS
import com.example.data.model.OUTFIT_STYLES
import com.example.data.model.PlayerProfile
import com.example.data.model.SKIN_TONES
import com.example.ui.theme.BrassGold
import com.example.ui.theme.EditorialSerif
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentWarm
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Terracotta
import com.example.ui.world.CharacterPreviewCanvas
import com.example.ui.world.parseHexColor

@Composable
fun CharacterCreatorScreen(
    currentUserId: String,
    initialDisplayName: String,
    isSaving: Boolean,
    errorText: String?,
    onCreateProfile: (PlayerProfile) -> Unit
) {
    var fullName by remember { mutableStateOf(initialDisplayName.ifBlank { "Elif Yılmaz" }.take(40)) }
    var penName by remember { mutableStateOf(fullName.split(" ").firstOrNull().orEmpty().ifBlank { "E. Marmara" }) }
    var background by remember { mutableStateOf(LiteraryBackground.ROMANCI) }
    var skinTone by remember { mutableStateOf(SKIN_TONES[1]) }
    var hairStyle by remember { mutableStateOf("WAVY") }
    var hairColor by remember { mutableStateOf(HAIR_COLORS[1]) }
    var eyeColor by remember { mutableStateOf(EYE_COLORS[0]) }
    var outfitStyle by remember { mutableStateOf("TRENCH") }
    var outfitColor by remember { mutableStateOf(OUTFIT_COLORS[0]) }
    var glassesOn by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ParchmentLight)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header + Rotatable 3D Character Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(265.dp)
        ) {
            CharacterPreviewCanvas(
                skinToneHex = skinTone,
                hairStyle = hairStyle,
                hairColorHex = hairColor,
                eyeColorHex = eyeColor,
                outfitStyle = outfitStyle,
                outfitColorHex = outfitColor,
                glassesOn = glassesOn
            )

            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = "Karakterini Oluştur",
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkNavy
                )
                Text(
                    text = "Moda'da yeni bir yazarlık hikâyesi başlıyor.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkNavy.copy(alpha = 0.78f)
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = InkNavy.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Rounded.RotateRight,
                        contentDescription = null,
                        tint = BrassGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Döndürmek için sürükle",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentLight
                    )
                }
            }
        }

        // Scrollable Customization Form
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { if (it.length <= 50) fullName = it },
                    label = { Text("Ad Soyad") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("creator_full_name")
                )
                OutlinedTextField(
                    value = penName,
                    onValueChange = { if (it.length <= 50) penName = it },
                    label = { Text("Yazar Adı") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("creator_pen_name")
                )
            }

            // Literary Background
            SectionTitle("Edebi Geçmiş")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LiteraryBackground.entries.forEach { bg ->
                    val selected = background == bg
                    Surface(
                        onClick = { background = bg },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) Terracotta.copy(alpha = 0.1f) else SurfaceWhite,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Terracotta else ParchmentBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bg.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = EditorialSerif,
                                    color = InkNavy
                                )
                                Text(
                                    text = bg.description,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${bg.startMoney} ₺",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Terracotta
                                )
                                Text(
                                    text = "+${bg.qualityBonus} kalite",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                        }
                    }
                }
            }

            // Appearance Swatches
            SectionTitle("Ten Rengi")
            ColorSwatchRow(SKIN_TONES, skinTone) { skinTone = it }

            SectionTitle("Saç Stili")
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                HAIR_STYLES.forEach { (label, code) ->
                    FilterChip(
                        selected = hairStyle == code,
                        onClick = { hairStyle = code },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InkNavy,
                            selectedLabelColor = ParchmentLight
                        )
                    )
                }
            }

            SectionTitle("Saç Rengi")
            ColorSwatchRow(HAIR_COLORS, hairColor) { hairColor = it }

            SectionTitle("Göz Rengi")
            ColorSwatchRow(EYE_COLORS, eyeColor) { eyeColor = it }

            SectionTitle("Kıyafet Stili")
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                OUTFIT_STYLES.forEach { (label, code) ->
                    FilterChip(
                        selected = outfitStyle == code,
                        onClick = { outfitStyle = code },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Terracotta,
                            selectedLabelColor = ParchmentLight
                        )
                    )
                }
            }

            SectionTitle("Kıyafet Rengi")
            ColorSwatchRow(OUTFIT_COLORS, outfitColor) { outfitColor = it }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, ParchmentBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Edebiyatçı Gözlüğü", style = MaterialTheme.typography.titleSmall, color = InkNavy)
                        Text("Yuvarlak pirinç çerçeve", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    }
                    Switch(checked = glassesOn, onCheckedChange = { glassesOn = it })
                }
            }

            if (errorText != null) {
                Text(
                    text = errorText,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }

        // Bottom CTA
        Surface(
            color = ParchmentWarm,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = {
                        val profile = PlayerProfile(
                            userId = currentUserId,
                            fullName = fullName.trim().ifBlank { "Elif Yılmaz" },
                            penName = penName.trim().ifBlank { fullName.trim().ifBlank { "E. Marmara" } },
                            background = background.name,
                            money = background.startMoney,
                            energy = 95,
                            inspiration = 85,
                            reputation = background.startReputation,
                            readers = 30,
                            posX = -16.0,
                            posZ = -5.5,
                            facing = 0.0,
                            skinTone = skinTone,
                            hairStyle = hairStyle,
                            hairColor = hairColor,
                            eyeColor = eyeColor,
                            outfitStyle = outfitStyle,
                            outfitColor = outfitColor,
                            glassesOn = glassesOn
                        )
                        onCreateProfile(profile)
                    },
                    enabled = !isSaving && fullName.isNotBlank() && penName.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Terracotta),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .height(54.dp)
                        .testTag("start_game_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = SurfaceWhite,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = "Moda'da Hayata Başla",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = InkNavy,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun ColorSwatchRow(
    colors: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEach { hex ->
            val selected = hex.equals(selectedHex, ignoreCase = true)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(parseHexColor(hex))
                    .border(
                        width = if (selected) 3.dp else 1.5.dp,
                        color = if (selected) InkNavy else ParchmentBorder,
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) }
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Seçili",
                        tint = if (hex.startsWith("#F") || hex.startsWith("#E")) InkNavy else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
