package com.example.mallmap.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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

/** 2. Denah statis per lantai: pilih lantai, lalu cubit/geser denah dan ketuk pin venue. */
@Composable
fun MapScreen(
    siteId: Int,
    highlightVenueId: Int,
    onBack: () -> Unit,
    onVenue: (Int) -> Unit,
    onSearch: () -> Unit,
    onEvents: () -> Unit,
) {
    val site = Repo.sites.first { it.id == siteId }
    val floors = Repo.floorsOf(siteId)
    val startFloor = floors.indexOfFirst { it.id == Repo.venue(highlightVenueId)?.floorId }.coerceAtLeast(0)
    var floorIdx by remember { mutableIntStateOf(startFloor) }

    AppScaffold(title = site.name, onBack = onBack) { pad ->
        if (floors.isEmpty()) {
            Text("Tempat ini belum punya lantai.", Modifier.padding(pad).padding(16.dp))
            return@AppScaffold
        }
        val idx = floorIdx.coerceIn(0, floors.lastIndex)
        val floor = floors[idx]
        Column(Modifier.padding(pad).fillMaxSize()) {
            TabRow(selectedTabIndex = idx) {
                floors.forEachIndexed { i, f -> Tab(selected = i == idx, onClick = { floorIdx = i }, text = { Text(f.name) }) }
            }
            if (floor.planUrl.isBlank()) {
                Text(
                    "Denah ${floor.name} belum ditambahkan. Admin bisa menambahkannya di Kelola Tempat / Situs.",
                    Modifier.weight(1f).padding(16.dp),
                )
            } else {
                HtmlView(
                    planHtml(floor.planUrl, Repo.venues.filter { it.floorId == floor.id }, highlightVenueId),
                    Modifier.weight(1f).fillMaxWidth(),
                ) { m -> if (m.startsWith("venue:")) m.removePrefix("venue:").toIntOrNull()?.let(onVenue) }
            }
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

/** 4. Detail venue + event + tombol lihat di denah. */
@Composable
fun VenueDetailScreen(venueId: Int, onBack: () -> Unit, onMap: () -> Unit) {
    val v = Repo.venue(venueId)
    AppScaffold(title = v?.name ?: "Venue", onBack = onBack) { pad ->
        if (v == null) { Text("Venue tidak ditemukan.", Modifier.padding(pad).padding(16.dp)); return@AppScaffold }
        val events = Repo.eventsOfVenue(v.id)
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${Repo.floor(v.floorId).name} - ${Repo.category(v.categoryId)?.name ?: "-"}", style = MaterialTheme.typography.labelLarge)
            Text(v.description)
            Button(
                onClick = onMap, modifier = Modifier.fillMaxWidth(),
                enabled = Repo.floor(v.floorId).planUrl.isNotBlank(),
            ) { Text(if (v.hasPin) "Lihat di denah" else "Buka denah lantai") }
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
