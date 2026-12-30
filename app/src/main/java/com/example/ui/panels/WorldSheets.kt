package com.example.ui.panels

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.OfflineSummary
import com.example.data.model.RING_OPTIONS
import com.example.data.model.RingOption
import com.example.data.model.ShowcaseBook
import com.example.data.model.VenueId
import com.example.ui.theme.BrassGold
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.ModaSage
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentWarm
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Terracotta
import com.example.ui.world.parseHexColor

@Composable
fun DistrictMapSheet(
    playerX: Float,
    playerZ: Float,
    currentDistrict: com.example.data.model.IstanbulDistrict,
    currentVenue: VenueId?,
    gpsTarget: VenueId?,
    vehicles: List<com.example.data.model.VehicleState>,
    onlinePlayers: List<com.example.data.model.PlayerPresence>,
    selfUserId: String,
    onSetGps: (VenueId) -> Unit,
    onFastTravel: (VenueId) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    var selectedDistrict by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<com.example.data.model.IstanbulDistrict?>(null)
    }
    val filteredVenues = androidx.compose.runtime.remember(selectedDistrict) {
        if (selectedDistrict == null) VenueId.entries
        else VenueId.entries.filter { it.district == selectedDistrict }
    }

    Surface(
        color = ParchmentLight,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("İstanbul Semt Haritası", style = MaterialTheme.typography.headlineSmall, color = InkNavy)
                    Text("Şu an: ${currentDistrict.title} · ${VenueId.entries.size} mekân, 4 semt", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_map_sheet")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = InkNavy)
                }
            }

            // Live Full-City Visual Overview Map
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = com.example.ui.theme.InkNavyDeep,
                border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val minX = -56f
                    val maxX = 56f
                    val minZ = -40f
                    val maxZ = 34f
                    val mx: (Float) -> Float = { x -> ((x - minX) / (maxX - minX)) * w }
                    val mz: (Float) -> Float = { z -> ((z - minZ) / (maxZ - minZ)) * h }

                    drawRect(androidx.compose.ui.graphics.Color(0xFF285B6C))
                    drawRect(androidx.compose.ui.graphics.Color(0xFF5D5950), androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Size(w, mz(-18.5f)))
                    drawRect(androidx.compose.ui.graphics.Color(0xFF4F5D51), androidx.compose.ui.geometry.Offset(0f, mz(-18.5f)), androidx.compose.ui.geometry.Size(mx(21f), mz(14.2f) - mz(-18.5f)))
                    drawRect(androidx.compose.ui.graphics.Color(0xFF425961), androidx.compose.ui.geometry.Offset(mx(-31f), mz(2.2f)), androidx.compose.ui.geometry.Size(mx(21f) - mx(-31f), mz(14.2f) - mz(2.2f)))
                    drawRect(androidx.compose.ui.graphics.Color(0xFF5A4945), androidx.compose.ui.geometry.Offset(mx(21f), mz(-18.5f)), androidx.compose.ui.geometry.Size(w - mx(21f), mz(14.2f) - mz(-18.5f)))
                    // Roads & tram
                    drawRect(androidx.compose.ui.graphics.Color(0xFF1F242A), androidx.compose.ui.geometry.Offset(0f, mz(-4.5f)), androidx.compose.ui.geometry.Size(w, mz(0.8f) - mz(-4.5f)))
                    drawRect(androidx.compose.ui.graphics.Color(0xFF1F242A), androidx.compose.ui.geometry.Offset(mx(1.5f), 0f), androidx.compose.ui.geometry.Size(mx(6.5f) - mx(1.5f), mz(14.2f)))
                    drawLine(androidx.compose.ui.graphics.Color(0xFFC44233), androidx.compose.ui.geometry.Offset(0f, mz(-21f)), androidx.compose.ui.geometry.Offset(w, mz(-21f)), strokeWidth = 3f)
                    // Piers
                    drawRect(androidx.compose.ui.graphics.Color(0xFF8A6848), androidx.compose.ui.geometry.Offset(mx(-3.8f), mz(13.8f)), androidx.compose.ui.geometry.Size(mx(3.8f) - mx(-3.8f), mz(28f) - mz(13.8f)))
                    drawRect(androidx.compose.ui.graphics.Color(0xFF8A6848), androidx.compose.ui.geometry.Offset(mx(-30f), mz(13.8f)), androidx.compose.ui.geometry.Size(mx(-22f) - mx(-30f), mz(26f) - mz(13.8f)))

                    // GPS route
                    gpsTarget?.let { target ->
                        drawLine(
                            androidx.compose.ui.graphics.Color(0xFFFAD34F),
                            androidx.compose.ui.geometry.Offset(mx(playerX), mz(playerZ)),
                            androidx.compose.ui.geometry.Offset(mx(target.x), mz(target.z)),
                            strokeWidth = 4f
                        )
                    }

                    // Venues
                    for (v in VenueId.entries) {
                        val c = parseHexColor(v.district.accentHex, BrassGold)
                        drawCircle(androidx.compose.ui.graphics.Color(0xFF0E151E), 7f, androidx.compose.ui.geometry.Offset(mx(v.x), mz(v.z)))
                        drawCircle(c, if (gpsTarget == v) 6f else 4.5f, androidx.compose.ui.geometry.Offset(mx(v.x), mz(v.z)))
                    }
                    // Moving vehicles
                    for (veh in vehicles) {
                        drawCircle(androidx.compose.ui.graphics.Color(0xFFFAD34F), 3f, androidx.compose.ui.geometry.Offset(mx(veh.x), mz(veh.z)))
                    }
                    // Online players
                    for (p in onlinePlayers) {
                        if (p.userId == selfUserId) continue
                        drawCircle(androidx.compose.ui.graphics.Color(0xFF5CE1E6), 4.5f, androidx.compose.ui.geometry.Offset(mx(p.posX.toFloat()), mz(p.posZ.toFloat())))
                    }
                    // Self marker
                    drawCircle(androidx.compose.ui.graphics.Color(0xFFFBF6EC), 7.5f, androidx.compose.ui.geometry.Offset(mx(playerX), mz(playerZ)))
                    drawCircle(Terracotta, 5f, androidx.compose.ui.geometry.Offset(mx(playerX), mz(playerZ)))
                }
            }

            // District filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = { selectedDistrict = null },
                    shape = RoundedCornerShape(50),
                    color = if (selectedDistrict == null) InkNavy else SurfaceWhite,
                    border = BorderStroke(1.dp, if (selectedDistrict == null) BrassGold else ParchmentBorder),
                    modifier = Modifier.height(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text("Tümü", style = MaterialTheme.typography.labelMedium, color = if (selectedDistrict == null) ParchmentLight else InkNavy)
                    }
                }
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(com.example.data.model.IstanbulDistrict.entries) { dist ->
                        val active = selectedDistrict == dist
                        Surface(
                            onClick = { selectedDistrict = dist },
                            shape = RoundedCornerShape(50),
                            color = if (active) parseHexColor(dist.accentHex) else SurfaceWhite,
                            border = BorderStroke(1.dp, if (active) BrassGold else ParchmentBorder),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(dist.shortTitle, style = MaterialTheme.typography.labelMedium, color = if (active) SurfaceWhite else InkNavy)
                            }
                        }
                    }
                }
            }

            // Venue Cards with GPS Rota & Taksiyle Git actions
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 166.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredVenues) { venue ->
                    val isHere = currentVenue == venue
                    val isGps = gpsTarget == venue
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isHere) Terracotta.copy(alpha = 0.09f) else SurfaceWhite,
                        border = BorderStroke(
                            if (isHere || isGps) 2.dp else 1.dp,
                            when {
                                isGps -> BrassGold
                                isHere -> Terracotta
                                else -> ParchmentBorder
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(venue.district.accentHex))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = venue.district.shortTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                            Text(venue.title, style = MaterialTheme.typography.titleMedium, color = InkNavy)
                            Text(venue.subtitle, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = { onSetGps(venue) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = InkNavy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("GPS Rota", style = MaterialTheme.typography.labelSmall, color = BrassGold)
                                    }
                                }
                                Surface(
                                    onClick = { onFastTravel(venue) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Terracotta,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("Taksi", style = MaterialTheme.typography.labelSmall, color = SurfaceWhite)
                                    }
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
fun ShowcaseSheet(
    books: List<ShowcaseBook>,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    Surface(
        color = ParchmentLight,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Ortak Online Vitrin", style = MaterialTheme.typography.headlineSmall, color = InkNavy)
                    Text("Moda'da yayımlanan eserler & çok satanlar.", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_showcase_sheet")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = InkNavy)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (books.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, ParchmentBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = BrassGold, modifier = Modifier.size(36.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Vitrin ilk kitabını bekliyor", style = MaterialTheme.typography.titleLarge, color = InkNavy)
                                Text(
                                    "Bir dosyayı tüm aşamalardan geçirip yayımladığında tüm oyuncular burada görecek.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkMuted
                                )
                            }
                        }
                    }
                } else {
                    items(books, key = { it.id }) { book ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, ParchmentBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .width(46.dp)
                                        .height(66.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(parseHexColor(book.coverHex))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(book.title, style = MaterialTheme.typography.titleLarge, color = InkNavy)
                                    Text("${book.authorName} · ${book.publisherName}", style = MaterialTheme.typography.labelMedium, color = Terracotta)
                                    Text(
                                        "${book.genre} · Kalite ${book.quality} · ${book.copiesSold} satış · ${book.unitPrice} ₺",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted
                                    )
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
fun JewelerDialog(
    money: Long,
    ownedRing: String,
    onBuyRing: (RingOption) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ParchmentLight,
        title = { Text("Lale Kuyumculuk", style = MaterialTheme.typography.headlineSmall, color = InkNavy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Bakiye: $money ₺ · Yüzük seçip Evlilik İskelesi'nde teklif edebilirsin.", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                RING_OPTIONS.forEach { ring ->
                    val owned = ownedRing == ring.name || ownedRing == ring.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, ParchmentBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ring.name, style = MaterialTheme.typography.titleSmall, color = InkNavy)
                                Text(ring.description, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onBuyRing(ring) },
                                enabled = !owned && money >= ring.price,
                                colors = ButtonDefaults.buttonColors(containerColor = Terracotta),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(if (owned) "Sende" else "${ring.price} ₺", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = InkNavy)) {
                Text("Kapat")
            }
        }
    )
}

@Composable
fun OfflineWelcomeDialog(
    summary: OfflineSummary,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ParchmentLight,
        icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrassGold) },
        title = { Text("Tekrar Hoş Geldin!", style = MaterialTheme.typography.headlineSmall, color = InkNavy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Sen yokken Kadıköy–Moda'da ${summary.elapsedMinutes} dakika geçti:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ParchmentWarm,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("• Satılan kitap: ${summary.copiesSold} adet", style = MaterialTheme.typography.bodyMedium, color = InkNavy)
                        Text("• Kazanılan telif: +${summary.royaltyEarned} ₺", style = MaterialTheme.typography.bodyMedium, color = ModaSage)
                        Text("• Yenilenen enerji: +${summary.energyRestored}", style = MaterialTheme.typography.bodyMedium, color = InkNavy)
                        if (summary.advancedStages.isNotEmpty()) {
                            summary.advancedStages.forEach { line ->
                                Text("• $line", style = MaterialTheme.typography.bodyMedium, color = Terracotta)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = Terracotta)) {
                Text("Moda'ya Dön")
            }
        }
    )
}
