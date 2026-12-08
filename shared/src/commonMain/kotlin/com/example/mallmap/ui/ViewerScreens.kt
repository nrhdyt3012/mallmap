package com.example.mallmap.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mallmap.data.Category
import com.example.mallmap.data.Repo
import com.example.mallmap.data.RouteFinder
import com.example.mallmap.data.Site
import kotlin.math.roundToInt

/** 1. Pilih lokasi (mal / rumah sakit / bandara). */
@Composable
fun SiteListScreen(onSite: (Site) -> Unit, onAdmin: () -> Unit) {
    AppScaffold(
        title = "Pilih Lokasi",
        actions = { TextButton(onClick = onAdmin) { Text("Admin") } },
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(Repo.sites) { s ->
                Card(Modifier.fillMaxWidth().clickable { onSite(s) }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(s.name, style = MaterialTheme.typography.titleMedium)
                        Text("${s.type} - ${s.address}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

/** 2. Peta utama: denah per lantai + titik "Anda di sini". */
@Composable
fun MapScreen(
    siteId: Int,
    onBack: () -> Unit,
    onVenue: (Int) -> Unit,
    onSearch: () -> Unit,
    onEvents: () -> Unit,
) {
    val site = Repo.sites.first { it.id == siteId }
    val floors = Repo.floorsOf(siteId)
    val kiosk = Repo.kioskOf(siteId)
    var floorIdx by remember { mutableIntStateOf(floors.indexOfFirst { it.id == kiosk?.floorId }.coerceAtLeast(0)) }

    AppScaffold(title = site.name, onBack = onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TabRow(selectedTabIndex = floorIdx) {
                floors.forEachIndexed { i, f -> Tab(selected = i == floorIdx, onClick = { floorIdx = i }, text = { Text(f.name) }) }
            }
            MapCanvas(floors[floorIdx], kiosk, onVenueClick = { onVenue(it.id) })
            Text("Titik merah = Anda di sini, kotak = videotron. Ketuk nama venue untuk detail.", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSearch) { Text("Cari Venue") }
                OutlinedButton(onClick = onEvents) { Text("Event") }
            }
        }
    }
}

/** 3. Pencarian + filter kategori. */
@Composable
fun SearchScreen(siteId: Int, onBack: () -> Unit, onVenue: (Int) -> Unit) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<Category?>(null) }
    val result = Repo.venuesOfSite(siteId).filter {
        it.name.contains(query, ignoreCase = true) && (category == null || it.categoryId == category?.id)
    }
    AppScaffold(title = "Cari Venue", onBack = onBack) { pad ->
        Column(Modifier.padding(pad).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(query, { query = it }, label = { Text("Nama venue") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            ChipRow(listOf<Category?>(null) + Repo.categories, category, { it?.name ?: "Semua" }) { category = it }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(result) { v ->
                    Card(Modifier.fillMaxWidth().clickable { onVenue(v.id) }) {
                        Column(Modifier.padding(12.dp)) {
                            Text(v.name, fontWeight = FontWeight.Bold)
                            Text("${Repo.floor(v.floorId).name} - ${Repo.category(v.categoryId)?.name ?: "-"}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (result.isEmpty()) item { Text("Venue tidak ditemukan.") }
            }
        }
    }
}

/** 4. Detail venue + event + tombol rute. */
@Composable
fun VenueDetailScreen(venueId: Int, onBack: () -> Unit, onRoute: () -> Unit) {
    val v = Repo.venue(venueId)
    AppScaffold(title = v?.name ?: "Venue", onBack = onBack) { pad ->
        if (v == null) { Text("Venue tidak ditemukan.", Modifier.padding(pad).padding(16.dp)); return@AppScaffold }
        val events = Repo.eventsOfVenue(v.id)
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${Repo.floor(v.floorId).name} - ${Repo.category(v.categoryId)?.name ?: "-"}", style = MaterialTheme.typography.labelLarge)
            Text(v.description)
            Button(onClick = onRoute, modifier = Modifier.fillMaxWidth()) { Text("Tunjukkan rute") }
            Text("Event di sini", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            if (events.isEmpty()) Text("Belum ada event.")
            events.forEach { e ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(e.title, fontWeight = FontWeight.Bold)
                        Text("${e.startAt} - ${e.endAt}", style = MaterialTheme.typography.bodySmall)
                        Text(e.description)
                    }
                }
            }
        }
    }
}

/** 5. Rute dari kiosk ke venue: denah bergaris + petunjuk patokan. */
@Composable
fun RouteScreen(venueId: Int, onBack: () -> Unit) {
    val v = Repo.venue(venueId)
    if (v == null) { AppScaffold("Rute", onBack) { Text("Venue tidak ditemukan.", Modifier.padding(it).padding(16.dp)) }; return }
    val site = Repo.siteOfFloor(v.floorId)
    val kiosk = Repo.kioskOf(site.id)
    val result = remember(venueId) { kiosk?.let { RouteFinder.find(it, v) } }

    AppScaffold(title = "Rute ke ${v.name}", onBack = onBack) { pad ->
        if (result == null || kiosk == null) {
            Text("Rute belum tersedia untuk venue ini.", Modifier.padding(pad).padding(16.dp)); return@AppScaffold
        }
        val floorIds = result.path.map { it.floorId }.distinct()
        var tab by remember { mutableIntStateOf(0) }
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("~ ${result.distanceM.roundToInt()} m - sekitar ${result.minutes} menit jalan", fontWeight = FontWeight.Bold)
                    if (result.passed.isNotEmpty()) Text("Melewati ${result.passed.size} venue", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (floorIds.size > 1) {
                TabRow(selectedTabIndex = tab) {
                    floorIds.forEachIndexed { i, id -> Tab(selected = i == tab, onClick = { tab = i }, text = { Text(Repo.floor(id).name) }) }
                }
            }
            MapCanvas(Repo.floor(floorIds[tab]), kiosk, route = result.path, highlightVenueId = v.id)
            Text("Petunjuk", style = MaterialTheme.typography.titleMedium)
            result.steps.forEachIndexed { i, s -> Text("${i + 1}. $s") }
        }
    }
}

/** 6. Daftar event per lokasi. */
@Composable
fun EventsScreen(siteId: Int, onBack: () -> Unit) {
    val events = Repo.eventsOfSite(siteId)
    AppScaffold(title = "Event", onBack = onBack) { pad ->
        LazyColumn(Modifier.padding(pad).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(events) { e ->
                val venue = Repo.venue(e.venueId)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(e.title, fontWeight = FontWeight.Bold)
                        Text("${venue?.name ?: "-"} - ${venue?.let { Repo.floor(it.floorId).name } ?: ""}", style = MaterialTheme.typography.bodySmall)
                        Text("${e.startAt} - ${e.endAt}", style = MaterialTheme.typography.bodySmall)
                        Text(e.description)
                    }
                }
            }
            if (events.isEmpty()) item { Text("Belum ada event.") }
        }
    }
}
