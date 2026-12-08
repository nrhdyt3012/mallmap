package com.example.mallmap.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.mallmap.data.AdSchedule
import com.example.mallmap.data.Event
import com.example.mallmap.data.Repo
import com.example.mallmap.data.Venue

// ======================= Login =======================
@Composable
fun AdminLoginScreen(onBack: () -> Unit, onSuccess: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AppScaffold("Login Admin", onBack) { pad ->
        Column(Modifier.padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                pass, { pass = it }, label = { Text("Kata sandi") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
            )
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    if (email.trim() == Repo.DEMO_ADMIN_EMAIL && pass == Repo.DEMO_ADMIN_PASSWORD) onSuccess()
                    else error = "Email atau kata sandi salah"
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Masuk") }
            Text("Demo: ${Repo.DEMO_ADMIN_EMAIL} / ${Repo.DEMO_ADMIN_PASSWORD}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ======================= Dashboard =======================
@Composable
fun AdminDashboardScreen(
    onBack: () -> Unit, onVenues: () -> Unit, onEvents: () -> Unit, onVideotron: () -> Unit, onLogout: () -> Unit,
) {
    AppScaffold("Dashboard Admin", onBack) { pad ->
        Column(Modifier.padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("${Repo.venues.size} venue - ${Repo.events.size} event", style = MaterialTheme.typography.titleMedium)
                    Text("${Repo.schedules.size} jadwal iklan di ${Repo.videotrons.size} videotron", style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(onClick = onVenues, modifier = Modifier.fillMaxWidth()) { Text("Kelola Venue") }
            Button(onClick = onEvents, modifier = Modifier.fillMaxWidth()) { Text("Kelola Event") }
            Button(onClick = onVideotron, modifier = Modifier.fillMaxWidth()) { Text("Kelola Videotron & Jadwal Iklan") }
            OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Keluar") }
        }
    }
}

// ======================= Venue =======================
@Composable
fun AdminVenuesScreen(onBack: () -> Unit) {
    var form by remember { mutableStateOf<Venue?>(null) }
    AppScaffold(
        "Kelola Venue", onBack,
        fab = {
            FloatingActionButton(onClick = {
                val f = Repo.floors.first()
                form = Venue(0, f.id, Repo.categories.first().id, Repo.nodesOfFloor(f.id).first().id, "", "", 0f, 0f, "left", false)
            }) { Text("+") }
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Repo.venues.toList()) { v ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(v.name, fontWeight = FontWeight.Bold)
                            Text(
                                "${Repo.siteOfFloor(v.floorId).name} - ${Repo.floor(v.floorId).name} - ${Repo.category(v.categoryId)?.name ?: "-"}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        TextButton(onClick = { form = v }) { Text("Ubah") }
                        TextButton(onClick = { Repo.deleteVenue(v.id) }) { Text("Hapus") }
                    }
                }
            }
        }
    }
    form?.let { initial ->
        VenueFormDialog(initial, onDismiss = { form = null }) { saved -> Repo.saveVenue(saved); form = null }
    }
}

@Composable
private fun VenueFormDialog(initial: Venue, onDismiss: () -> Unit, onSave: (Venue) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var desc by remember { mutableStateOf(initial.description) }
    var floorId by remember { mutableIntStateOf(initial.floorId) }
    var categoryId by remember { mutableIntStateOf(initial.categoryId) }
    var nodeId by remember { mutableIntStateOf(initial.nodeId) }
    var side by remember { mutableStateOf(initial.side) }
    var landmark by remember { mutableStateOf(initial.isLandmark) }
    var error by remember { mutableStateOf<String?>(null) }

    FormDialog(
        title = if (initial.id == 0) "Tambah Venue" else "Ubah Venue",
        error = error,
        onDismiss = onDismiss,
        onSave = {
            val node = Repo.nodes.firstOrNull { it.id == nodeId }
            when {
                name.isBlank() -> error = "Nama wajib diisi"
                node == null -> error = "Pilih node lorong terdekat"
                else -> {
                    val dy = when (side) { "left" -> -50f; "right" -> 50f; else -> -120f }
                    onSave(
                        initial.copy(
                            floorId = floorId, categoryId = categoryId, nodeId = nodeId,
                            name = name.trim(), description = desc.trim(),
                            x = node.x, y = node.y + dy, side = side, isLandmark = landmark,
                        ),
                    )
                }
            }
        },
    ) {
        OutlinedTextField(name, { name = it }, label = { Text("Nama venue") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(desc, { desc = it }, label = { Text("Deskripsi") }, modifier = Modifier.fillMaxWidth())
        Text("Lantai", style = MaterialTheme.typography.labelMedium)
        ChipRow(Repo.floors, Repo.floors.firstOrNull { it.id == floorId }, { "${Repo.siteOfFloor(it.id).name} - ${it.name}" }) {
            floorId = it.id
            nodeId = Repo.nodesOfFloor(it.id).firstOrNull()?.id ?: 0
        }
        Text("Kategori", style = MaterialTheme.typography.labelMedium)
        ChipRow(Repo.categories, Repo.category(categoryId), { it.name }) { categoryId = it.id }
        Text("Node lorong terdekat", style = MaterialTheme.typography.labelMedium)
        ChipRow(Repo.nodesOfFloor(floorId), Repo.nodes.firstOrNull { it.id == nodeId }, { "Node ${it.id}" }) { nodeId = it.id }
        Text("Posisi terhadap lorong", style = MaterialTheme.typography.labelMedium)
        ChipRow(listOf("left", "right", "both"), side, { if (it == "left") "Kiri" else if (it == "right") "Kanan" else "Kedua sisi" }) { side = it }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(landmark, { landmark = it })
            Text("  Venue patokan (landmark)")
        }
    }
}

// ======================= Event =======================
@Composable
fun AdminEventsScreen(onBack: () -> Unit) {
    var form by remember { mutableStateOf<Event?>(null) }
    AppScaffold(
        "Kelola Event", onBack,
        fab = {
            FloatingActionButton(onClick = {
                Repo.venues.firstOrNull()?.let { v ->
                    form = Event(0, v.id, "", "", NOW_DEFAULT, addHours(NOW_DEFAULT, 2))
                }
            }) { Text("+") }
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Repo.events.sortedBy { it.startAt }) { e ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.title, fontWeight = FontWeight.Bold)
                            Text("${Repo.venue(e.venueId)?.name ?: "-"} - ${e.startAt}", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { form = e }) { Text("Ubah") }
                        TextButton(onClick = { Repo.deleteEvent(e.id) }) { Text("Hapus") }
                    }
                }
            }
        }
    }
    form?.let { initial ->
        EventFormDialog(initial, onDismiss = { form = null }) { saved -> Repo.saveEvent(saved); form = null }
    }
}

@Composable
private fun EventFormDialog(initial: Event, onDismiss: () -> Unit, onSave: (Event) -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var desc by remember { mutableStateOf(initial.description) }
    var venueId by remember { mutableIntStateOf(initial.venueId) }
    var start by remember { mutableStateOf(initial.startAt) }
    var end by remember { mutableStateOf(initial.endAt) }
    var error by remember { mutableStateOf<String?>(null) }

    FormDialog(
        title = if (initial.id == 0) "Tambah Event" else "Ubah Event",
        error = error,
        onDismiss = onDismiss,
        onSave = {
            val s = parseDateTime(start)
            val e = parseDateTime(end)
            when {
                title.isBlank() -> error = "Judul wajib diisi"
                s == null || e == null -> error = "Format waktu: yyyy-MM-dd HH:mm (contoh 2026-12-20 15:00)"
                e <= s -> error = "Waktu selesai harus setelah waktu mulai"
                else -> onSave(initial.copy(venueId = venueId, title = title.trim(), description = desc.trim(), startAt = s, endAt = e))
            }
        },
    ) {
        OutlinedTextField(title, { title = it }, label = { Text("Judul event") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(desc, { desc = it }, label = { Text("Deskripsi") }, modifier = Modifier.fillMaxWidth())
        Text("Venue", style = MaterialTheme.typography.labelMedium)
        ChipRow(Repo.venues.toList(), Repo.venue(venueId), { it.name }) { venueId = it.id }
        OutlinedTextField(start, { start = it }, label = { Text("Mulai (yyyy-MM-dd HH:mm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(end, { end = it }, label = { Text("Selesai (yyyy-MM-dd HH:mm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }
}

// ======================= Videotron & jadwal iklan =======================
@Composable
fun AdminVideotronScreen(onBack: () -> Unit) {
    var vtId by remember { mutableIntStateOf(Repo.videotrons.first().id) }
    var form by remember { mutableStateOf<AdSchedule?>(null) }
    val vt = Repo.videotrons.first { it.id == vtId }
    val list = Repo.schedules.filter { it.videotronId == vtId }.sortedBy { it.startAt }

    AppScaffold(
        "Videotron & Jadwal", onBack,
        fab = {
            FloatingActionButton(onClick = {
                val start = list.lastOrNull()?.endAt ?: NOW_DEFAULT
                form = AdSchedule(0, vtId, Repo.adContents.first().id, start, addHours(start, 1), list.size + 1)
            }) { Text("+") }
        },
    ) { pad ->
        Column(Modifier.padding(pad).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChipRow(Repo.videotrons, vt, { it.name }) { vtId = it.id }
            Text("${Repo.siteOfFloor(vt.floorId).name} - ${Repo.floor(vt.floorId).name} - ${vt.locationDesc}", style = MaterialTheme.typography.bodySmall)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list) { s ->
                    val ad = Repo.adContents.firstOrNull { it.id == s.adContentId }
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("#${s.playOrder} ${ad?.title ?: "-"}", fontWeight = FontWeight.Bold)
                                Text("${ad?.advertiser ?: ""} - ${ad?.durationSec ?: 0} dtk", style = MaterialTheme.typography.bodySmall)
                                Text("${s.startAt} - ${s.endAt}", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { form = s }) { Text("Ubah") }
                            TextButton(onClick = { Repo.deleteSchedule(s.id) }) { Text("Hapus") }
                        }
                    }
                }
                if (list.isEmpty()) item { Text("Belum ada jadwal.") }
            }
        }
    }
    form?.let { initial ->
        ScheduleFormDialog(initial, onDismiss = { form = null }) { saved -> Repo.saveSchedule(saved); form = null }
    }
}

@Composable
private fun ScheduleFormDialog(initial: AdSchedule, onDismiss: () -> Unit, onSave: (AdSchedule) -> Unit) {
    var adId by remember { mutableIntStateOf(initial.adContentId) }
    var start by remember { mutableStateOf(initial.startAt) }
    var end by remember { mutableStateOf(initial.endAt) }
    var order by remember { mutableStateOf(initial.playOrder.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    FormDialog(
        title = if (initial.id == 0) "Tambah Jadwal" else "Ubah Jadwal",
        error = error,
        onDismiss = onDismiss,
        onSave = {
            val s = parseDateTime(start)
            val e = parseDateTime(end)
            when {
                s == null || e == null -> error = "Format waktu: yyyy-MM-dd HH:mm (contoh 2026-12-17 08:00)"
                e <= s -> error = "Waktu selesai harus setelah waktu mulai"
                Repo.hasOverlap(initial.videotronId, s, e, initial.id) -> error = "Jadwal bentrok dengan jadwal lain di videotron ini"
                else -> onSave(initial.copy(adContentId = adId, startAt = s, endAt = e, playOrder = order.toIntOrNull() ?: 1))
            }
        },
    ) {
        Text("Konten iklan", style = MaterialTheme.typography.labelMedium)
        ChipRow(Repo.adContents, Repo.adContents.firstOrNull { it.id == adId }, { it.title }) { adId = it.id }
        OutlinedTextField(start, { start = it }, label = { Text("Mulai (yyyy-MM-dd HH:mm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(end, { end = it }, label = { Text("Selesai (yyyy-MM-dd HH:mm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(order, { order = it }, label = { Text("Urutan putar") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }
}
