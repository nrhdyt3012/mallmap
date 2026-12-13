package com.example.mallmap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mallmap.data.Event
import com.example.mallmap.data.Floor
import com.example.mallmap.data.Repo
import com.example.mallmap.data.Site
import com.example.mallmap.data.Videotron
import com.example.mallmap.data.endDate
import com.example.mallmap.data.floorCode
import com.example.mallmap.data.timeLabel
import com.example.mallmap.data.today
import com.example.mallmap.data.timeLabelOrAllDay

/** Tempat yang sedang dipilih di peta (tempat terdaftar maupun hasil klik/pencarian umum). */
internal data class PickedPlace(
    val name: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val extra: String = "",
    val siteId: Int? = null, // tidak null bila tempat ini terdaftar (punya denah/venue/event)
)

/** Status jarak tempuh dan waktu tempuh dari posisi pengguna. */
internal sealed interface RouteState {
    data object Loading : RouteState
    data object NoLocation : RouteState
    data object Unavailable : RouteState
    data class Ok(val km: String, val minutes: Int) : RouteState
}

private val Orange = androidx.compose.ui.graphics.Color(0xFFB06000)
private val chipPalette = listOf(
    MapsColors.Blue to MapsColors.BlueLight,
    MapsColors.Green to MapsColors.GreenLight,
    Orange to MapsColors.YellowLight,
    MapsColors.Red to MapsColors.RedLight,
)

private fun mapsUrl(p: PickedPlace) = "https://www.google.com/maps/search/?api=1&query=${p.lat},${p.lng}"

/**
 * Kartu informasi tempat. Urutan isi:
 * 1. Nama, alamat lengkap, jarak dan waktu tempuh.
 * 2. Tombol: Selengkapnya (Google Maps), Buka denah (bila ada), Tutup.
 * 3. Bila tempat terdaftar: Pilih lantai (bisa dilebarkan/dikecilkan) -> halaman lantai berisi daftar venue + pencarian,
 *    lalu Event saat ini, lalu Tonton videotron milik tempat ini saja.
 */
@Composable
internal fun PlaceCard(
    place: PickedPlace,
    route: RouteState,
    onClose: () -> Unit,
    onFloorPlan: (Int) -> Unit,
    onVenue: (Int) -> Unit,
    onVideotron: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val site = place.siteId?.let { id -> Repo.sites.firstOrNull { it.id == id } }
    val floors = site?.let { Repo.floorsOf(it.id) }.orEmpty()
    var floorId by remember(place) { mutableStateOf<Int?>(null) }
    val floor = floors.firstOrNull { it.id == floorId }

    Column(modifier.background(MapsColors.Canvas)) {
        if (site != null && floor != null) {
            FloorPage(site, floor, onBack = { floorId = null }, onVenue = onVenue, onVideotron = onVideotron)
        } else {
            MainCard(place, route, site, floors, onClose, onFloorPlan, onVenue, onVideotron) { floorId = it }
        }
    }
}

@Composable
private fun MainCard(
    place: PickedPlace, route: RouteState, site: Site?, floors: List<Floor>,
    onClose: () -> Unit, onFloorPlan: (Int) -> Unit, onVenue: (Int) -> Unit, onVideotron: (Int) -> Unit,
    onPickFloor: (Int) -> Unit,
) {
    val uri = LocalUriHandler.current
    var expanded by remember(place) { mutableStateOf(true) }
    val events = remember(site?.id, Repo.events.toList()) { if (site == null) emptyList() else currentEvents(site.id) }
    val videotrons = if (site == null) emptyList() else Repo.videotronsOf(site.id)

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(
                Modifier.fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(MapsColors.Blue, MapsColors.BlueDark)))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(place.name, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(place.address, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
                if (place.extra.isNotBlank()) {
                    Text(place.extra, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                }
                RouteChips(route)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { uri.openUri(mapsUrl(place)) }, modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = MapsColors.BlueDark),
                    ) { Text("Selengkapnya", fontSize = 12.sp, maxLines = 1) }
                    if (site != null) Button(
                        onClick = { onFloorPlan(site.id) }, enabled = floors.isNotEmpty(), modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MapsColors.Yellow, contentColor = MapsColors.Ink),
                    ) { Text("Buka denah", fontSize = 12.sp, maxLines = 1) }
                    OutlinedButton(
                        onClick = onClose, modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    ) { Text("Tutup", fontSize = 12.sp, maxLines = 1) }
                }
            }
        }
        // Tempat belum punya lantai/denah/event: tampilkan kartu putih berisi keterangan, lalu berhenti.
        if (site == null || floors.isEmpty()) {
            item {
                SectionCard(Modifier.padding(horizontal = 12.dp)) {
                    Text(
                        "Belum ada informasi mengenai denah, lantai, venue, atau event di tempat ini.",
                        Modifier.padding(14.dp), color = MapsColors.Muted, style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            return@LazyColumn
        }

        item {
            SectionCard(Modifier.padding(horizontal = 12.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Pilih lantai", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Text(if (expanded) "\u25B4" else "\u25BE", color = MapsColors.Blue, fontSize = 18.sp)
                }
                if (expanded) floors.forEach { f ->
                    val count = Repo.venues.count { it.floorId == f.id }
                    Row(
                        Modifier.fillMaxWidth().clickable { onPickFloor(f.id) }.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MapsColors.BlueLight),
                            contentAlignment = Alignment.Center,
                        ) { Text(floorCode(f), color = MapsColors.BlueDark, fontWeight = FontWeight.Bold) }
                        Column(Modifier.weight(1f)) {
                            Text(f.name, fontWeight = FontWeight.Medium)
                            Text("$count venue", style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                        }
                        Text("\u203A", fontSize = 22.sp, color = MapsColors.Blue)
                    }
                }
            }
        }

        item { SectionTitle("Event saat ini") }
        if (events.isEmpty()) item { Text("Belum ada event.", Modifier.padding(horizontal = 12.dp), color = MapsColors.Muted) }
        items(events, key = { "event-${it.id}" }) { e -> EventRow(e, onVenue) }

        if (videotrons.isNotEmpty()) {
            item { SectionTitle("Videotron") }
            items(videotrons, key = { "videotron-${it.id}" }) { vt -> VideotronButton(vt, onVideotron) }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

/** Halaman kedua dalam kartu: venue pada satu lantai + kolom pencarian. Tombol kembali menuju kartu utama. */
@Composable
private fun FloorPage(site: Site, floor: Floor, onBack: () -> Unit, onVenue: (Int) -> Unit, onVideotron: (Int) -> Unit) {
    var query by remember(floor.id) { mutableStateOf("") }
    val q = query.trim()
    val venues = Repo.venues.filter { it.floorId == floor.id && (q.isEmpty() || it.name.contains(q, ignoreCase = true)) }
    val boards = Repo.videotrons.filter { it.floorId == floor.id }

    Column(
        Modifier.fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(MapsColors.Blue, MapsColors.BlueDark)))
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { GlyphIcon(Glyph.Back, Color.White) }
            Column {
                Text(floor.name, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(site.name, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            OutlinedTextField(
                query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari venue di ${floor.name}...") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                trailingIcon = if (query.isNotEmpty()) ({ TextButton(onClick = { query = "" }) { Text("Hapus") } }) else null,
            )
        }
        if (venues.isEmpty()) item { Text("Tidak ada venue yang cocok.", color = MapsColors.Muted) }
        items(venues, key = { "venue-${it.id}" }) { v ->
            val (fg, bg) = chipPalette[v.categoryId % chipPalette.size]
            SectionCard(Modifier.clickable { onVenue(v.id) }) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(v.name, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                    Repo.category(v.categoryId)?.let {
                        Text(
                            it.name, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
        if (boards.isNotEmpty()) {
            item { SectionTitle("Videotron di ${floor.name}", Modifier) }
            items(boards, key = { "videotron-${it.id}" }) { vt -> VideotronButton(vt, onVideotron, Modifier) }
        }
    }
}

@Composable
private fun RouteChips(route: RouteState) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        when (route) {
            is RouteState.Ok -> {
                Pill("${route.km} km", MapsColors.Green, MapsColors.GreenLight)
                Pill("\u00B1 ${route.minutes} menit berkendara", Orange, MapsColors.YellowLight)
            }
            RouteState.Loading -> Text("Menghitung jarak...", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
            RouteState.NoLocation -> Text("Aktifkan lokasi untuk melihat jarak dan waktu tempuh", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
            RouteState.Unavailable -> Text("Rute tidak tersedia", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Pill(text: String, fg: Color, bg: Color) {
    Text(
        text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun SectionCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) { Column(content = content) }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier.padding(horizontal = 12.dp)) {
    Text(text, modifier, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun EventRow(e: Event, onVenue: (Int) -> Unit) {
    val venue = Repo.venue(e.venueId)
    SectionCard(Modifier.padding(horizontal = 12.dp)) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier.width(60.dp).clip(RoundedCornerShape(12.dp)).background(MapsColors.RedLight).padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(e.startAt.substring(8, 10), color = MapsColors.Red, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(timeLabel(e.startAt), color = MapsColors.Muted, style = MaterialTheme.typography.labelSmall)
            }
            Column(Modifier.weight(1f)) {
                Text(e.title, fontWeight = FontWeight.Bold)
                if (venue != null) Text(venue.name, style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                Text(e.timeLabelOrAllDay(), style = MaterialTheme.typography.bodySmall, color = MapsColors.Blue)
                AddToCalendarButton(e)
            }
        }
    }
}

@Composable
private fun VideotronButton(vt: Videotron, onVideotron: (Int) -> Unit, modifier: Modifier = Modifier.padding(horizontal = 12.dp)) {
    Button(
        onClick = { onVideotron(vt.id) }, modifier = modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = MapsColors.Red, contentColor = Color.White),
    ) { Text("Tonton ${vt.name}") }
}

/** Event yang sedang berlangsung atau akan datang (belum lewat tanggal akhirnya) di satu tempat. */
private fun currentEvents(siteId: Int): List<Event> {
    val t = today()
    return Repo.eventsOfSite(siteId).filter { e -> e.endDate()?.let { it >= t } ?: true }
}