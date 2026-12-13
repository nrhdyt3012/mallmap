@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.mallmap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.mallmap.data.*

// ======================= Kelola Venue =======================

private enum class VenueSort(val label: String) {
    NameAsc("Nama A\u2013Z"),
    NameDesc("Nama Z\u2013A"),
    Newest("Terbaru ditambahkan"),
    ByFloor("Lantai terendah"),
    ByCategory("Kategori"),
    BySite("Tempat"),
}

/** Pencarian, urutan, dan filter tempat tetap diingat setelah kembali dari form tambah/ubah. */
private object VenueListState {
    var query by mutableStateOf("")
    var sort by mutableStateOf(VenueSort.NameAsc)
    var siteId by mutableIntStateOf(0) // 0 = semua tempat
}

private fun floorOf(v: Venue): Floor? = Repo.floors.firstOrNull { it.id == v.floorId }

private fun matchesVenue(v: Venue, q: String): Boolean {
    if (q.isBlank()) return true
    val hay = listOfNotNull(
        v.name, v.description, floorOf(v)?.name, Repo.category(v.categoryId)?.name, adminSiteOf(v)?.name,
    ).joinToString(" ").lowercase()
    return q.lowercase().split(' ').filter { it.isNotBlank() }.all { it in hay }
}

private fun sortVenues(list: List<Venue>, sort: VenueSort): List<Venue> {
    val byName = compareBy<Venue> { it.name.lowercase() }
    return when (sort) {
        VenueSort.NameAsc -> list.sortedWith(byName)
        VenueSort.NameDesc -> list.sortedByDescending { it.name.lowercase() }
        VenueSort.Newest -> list.sortedByDescending { it.id }
        VenueSort.ByFloor -> list.sortedWith(compareBy<Venue> { v -> floorOf(v)?.let { floorOrder(it) } ?: Int.MAX_VALUE }.then(byName))
        VenueSort.ByCategory -> list.sortedWith(
            compareBy<Venue> { Repo.category(it.categoryId)?.name?.lowercase() ?: "\uFFFF" }.then(byName),
        )
        VenueSort.BySite -> list.sortedWith(
            compareBy<Venue> { adminSiteOf(it)?.name?.lowercase() ?: "\uFFFF" }.then(byName),
        )
    }
}

/** Chip filter di atas latar biru: terpilih = putih, lainnya = putih transparan. */
@Composable
private fun HeaderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        Modifier.clip(RoundedCornerShape(50))
            .background(if (selected) Color.White else Color.White.copy(alpha = 0.18f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        color = if (selected) MapsColors.Blue else Color.White,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        style = MaterialTheme.typography.labelLarge,
    )
}

// ======================= Layar utama =======================
@Composable
fun AdminVenuesScreen(onBack: () -> Unit, onEdit: (venueId: Int, siteId: Int) -> Unit) {
    var sortMenu by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Venue?>(null) }

    val query = VenueListState.query
    val sort = VenueListState.sort
    // Tempat yang difilter bisa saja sudah dihapus: kembali ke "Semua tempat".
    val siteId = VenueListState.siteId.takeIf { id -> Repo.sites.any { it.id == id } } ?: 0
    val inSite = if (siteId == 0) Repo.venues.toList() else Repo.venuesOfSite(siteId)
    val shown = sortVenues(inSite.filter { matchesVenue(it, query) }, sort)

    AppScaffold(
        "Kelola Venue", onBack,
        fab = {
            if (Repo.sites.isNotEmpty()) FloatingActionButton(
                onClick = { onEdit(0, siteId) },
                containerColor = MapsColors.Blue,
                contentColor = Color.White,
                shape = CircleShape,
            ) { GlyphIcon(Glyph.Plus, Color.White) }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().background(MapsColors.Canvas)) {
            // Kepala biru: kolom cari + urutkan + filter tempat
            Column(
                Modifier.fillMaxWidth().background(HeaderBrush).padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = query, onValueChange = { VenueListState.query = it },
                        placeholder = { Text("Cari venue, kategori, atau lantai\u2026", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape).clickable { VenueListState.query = "" },
                                    contentAlignment = Alignment.Center,
                                ) { CloseIcon(MapsColors.Muted) }
                            }
                        } else null,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color.White, unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = MapsColors.Ink, unfocusedTextColor = MapsColors.Ink,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Box {
                        Box(
                            Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).clickable { sortMenu = true },
                            contentAlignment = Alignment.Center,
                        ) { MenuLinesIcon(MapsColors.Blue) }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            Text(
                                "Urutkan berdasarkan", Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium, color = MapsColors.Muted,
                            )
                            VenueSort.entries.forEach { opt ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            opt.label,
                                            color = if (opt == sort) MapsColors.Blue else MapsColors.Ink,
                                            fontWeight = if (opt == sort) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    leadingIcon = { if (opt == sort) CheckIcon(MapsColors.Blue) else Spacer(Modifier.size(18.dp)) },
                                    onClick = { VenueListState.sort = opt; sortMenu = false },
                                )
                            }
                        }
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item { HeaderChip("Semua tempat", siteId == 0) { VenueListState.siteId = 0 } }
                    items(Repo.sites.toList()) { s -> HeaderChip(s.name, s.id == siteId) { VenueListState.siteId = s.id } }
                }
            }

            Text(
                "Menampilkan ${shown.size} dari ${inSite.size} venue",
                Modifier.padding(start = 16.dp, top = 8.dp),
                style = MaterialTheme.typography.labelMedium, color = MapsColors.Muted,
            )

            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (shown.isEmpty()) item {
                    Card(
                        Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (inSite.isEmpty()) "Belum ada venue" else "Tidak ada venue yang cocok",
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                when {
                                    Repo.sites.isEmpty() -> "Tambahkan tempat dulu di Kelola Tempat / Situs."
                                    inSite.isEmpty() -> "Ketuk tombol + biru untuk menambah venue."
                                    else -> "Coba kata kunci lain atau hapus pencarian."
                                },
                                style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted, textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                items(shown, key = { it.id }) { v ->
                    AdminVenueCard(
                        v,
                        onEdit = { onEdit(v.id, adminSiteOf(v)?.id ?: 0) },
                        onDelete = { toDelete = v },
                    )
                }
            }
        }
    }

    toDelete?.let { v ->
        ConfirmDialog(
            "Hapus venue?", "\u201C${v.name}\u201D akan dihapus. Event di venue ini tetap ada di tingkat tempat.",
            onDismiss = { toDelete = null },
        ) { Repo.deleteVenue(v.id); toDelete = null }
    }
}

@Composable
private fun AdminVenueCard(v: Venue, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(MapsColors.Blue))
            Row(
                Modifier.weight(1f).padding(start = 14.dp, top = 14.dp, end = 4.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(MapsColors.BlueLight),
                    contentAlignment = Alignment.Center,
                ) { GlyphIcon(Glyph.Store, MapsColors.Blue, Modifier.size(24.dp)) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(v.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    adminSiteOf(v)?.let {
                        Text(
                            it.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                            color = MapsColors.BlueDark,
                        )
                    }
                    Text(
                        listOfNotNull(floorOf(v)?.name, Repo.category(v.categoryId)?.name).joinToString(" \u00B7 "),
                        style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                    )
                    if (!v.hasPin) Text(
                        "Belum ada pin di denah",
                        color = MapsColors.Blue, style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(MapsColors.BlueLight)
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                    if (v.description.isNotBlank()) Text(
                        v.description, style = MaterialTheme.typography.bodySmall,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                // Menu titik tiga di pojok kanan atas kartu
                Box {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).clickable { menu = true },
                        contentAlignment = Alignment.Center,
                    ) { MoreIcon(MapsColors.Muted) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Ubah") }, onClick = { menu = false; onEdit() })
                        DropdownMenuItem(
                            text = { Text("Hapus", color = MaterialTheme.colorScheme.error) },
                            onClick = { menu = false; onDelete() },
                        )
                    }
                }
            }
        }
    }
}

// ======================= Form tambah / ubah =======================
@Composable
private fun blueChipColors() =
    FilterChipDefaults.filterChipColors(selectedContainerColor = MapsColors.Blue, selectedLabelColor = Color.White)

/**
 * Urutan isian: tempat/situs dulu, baru nama, lantai, kategori, deskripsi, dan pin denah.
 * [siteId] = tempat yang sedang difilter di daftar (0 = belum dipilih).
 */
@Composable
fun AdminVenueFormScreen(venueId: Int, siteId: Int, onBack: () -> Unit, onDone: () -> Unit) {
    val initial = remember {
        Repo.venue(venueId) ?: Venue(0, 0, Repo.categories.firstOrNull()?.id ?: 0, "", "")
    }
    val firstSiteId = remember {
        adminSiteOf(initial)?.id
            ?: siteId.takeIf { id -> Repo.sites.any { it.id == id } }
            ?: Repo.sites.singleOrNull()?.id
            ?: 0
    }
    var chosenSiteId by remember { mutableIntStateOf(firstSiteId) }
    var name by remember { mutableStateOf(initial.name) }
    var desc by remember { mutableStateOf(initial.description) }
    var floorId by remember {
        mutableIntStateOf(if (initial.id != 0) initial.floorId else Repo.floorsOf(firstSiteId).firstOrNull()?.id ?: 0)
    }
    var categoryId by remember { mutableIntStateOf(initial.categoryId) }
    var x by remember { mutableStateOf(initial.x) }
    var y by remember { mutableStateOf(initial.y) }
    var error by remember { mutableStateOf<String?>(null) }
    var pickingSite by remember { mutableStateOf(false) }
    var pinReset by remember { mutableIntStateOf(0) }

    val site = Repo.sites.firstOrNull { it.id == chosenSiteId }
    val siteFloors = Repo.floorsOf(chosenSiteId)
    val floor = siteFloors.firstOrNull { it.id == floorId }
    val plan = floor?.planUrl.orEmpty()
    // Denah dimuat ulang hanya saat lantai berganti, pin dihapus, atau dialog tempat ditutup, supaya zoom tidak reset tiap pin diketuk.
    val html = remember(floorId, plan, pickingSite, pinReset) {
        planHtml(plan, emptyList(), pickMode = true, pickX = x, pickY = y)
    }
    val onMessage: (String) -> Unit = remember {
        { m ->
            if (m.startsWith("pin:")) {
                val p = m.removePrefix("pin:").split("|")
                val px = p.getOrNull(0)?.toFloatOrNull()
                val py = p.getOrNull(1)?.toFloatOrNull()
                if (px != null && py != null) { x = px; y = py }
            }
        }
    }

    fun save() {
        error = when {
            site == null -> "Pilih tempat atau situs terlebih dahulu"
            name.isBlank() -> "Nama venue wajib diisi"
            floor == null -> "Pilih lantai"
            Repo.category(categoryId) == null -> "Pilih kategori"
            else -> null
        }
        if (error != null) return
        Repo.saveVenue(initial.copy(floorId = floorId, categoryId = categoryId, name = name.trim(), description = desc.trim(), x = x, y = y))
        onDone()
    }

    val map: @Composable (Modifier) -> Unit = { modifier ->
        // Di web, denah (iframe) menutupi dialog, jadi disembunyikan selama dialog tempat terbuka.
        if (plan.isBlank() || pickingSite) Box(modifier.background(MapsColors.BlueLight).padding(16.dp), contentAlignment = Alignment.Center) {
            Text(
                when {
                    pickingSite -> ""
                    site == null -> "Pilih tempat dulu untuk melihat denah."
                    floor == null -> "Tempat ini belum punya lantai."
                    else -> "${floor.name} belum punya denah. Tambahkan di Kelola Tempat / Situs agar pin bisa ditaruh. Venue tetap bisa disimpan tanpa pin."
                },
                color = MapsColors.BlueDark, textAlign = TextAlign.Center,
            )
        } else HtmlView(html, modifier, onMessage)
    }
    val form: @Composable (Modifier) -> Unit = { modifier ->
        Column(
            modifier.background(Color.White).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PickerField(
                label = "Tempat / situs",
                value = site?.name.orEmpty(),
                placeholder = "Pilih mal atau tempat",
                onClick = { pickingSite = true },
                supporting = if (site == null) "Pilih dulu tempatnya, baru isi data venue." else null,
            )
            if (site != null) {
                if (siteFloors.isEmpty()) Text(
                    "Tempat ini belum punya lantai. Tambahkan dulu di Kelola Tempat / Situs.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
                ) else {
                    OutlinedTextField(
                        name, { name = it; error = null }, label = { Text("Nama venue") }, singleLine = true,
                        shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Lantai", style = MaterialTheme.typography.labelMedium, color = MapsColors.Muted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(siteFloors) { f ->
                            FilterChip(
                                selected = f.id == floorId,
                                onClick = { if (f.id != floorId) { floorId = f.id; x = -1f; y = -1f } },
                                label = { Text(f.name) }, colors = blueChipColors(),
                            )
                        }
                    }
                    Text("Kategori", style = MaterialTheme.typography.labelMedium, color = MapsColors.Muted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(Repo.categories.toList()) { c ->
                            FilterChip(
                                selected = c.id == categoryId, onClick = { categoryId = c.id },
                                label = { Text(c.name) }, colors = blueChipColors(),
                            )
                        }
                    }
                    OutlinedTextField(
                        desc, { desc = it }, label = { Text("Deskripsi (opsional)") }, minLines = 2,
                        shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(),
                    )
                    if (plan.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (x in 0f..1f && y in 0f..1f) "Pin sudah ditaruh di denah." else "Ketuk denah untuk menaruh pin (opsional).",
                            style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted, modifier = Modifier.weight(1f),
                        )
                        if (x in 0f..1f) TextButton(onClick = { x = -1f; y = -1f; pinReset++ }) { Text("Hapus pin") }
                    }
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = { save() },
                enabled = site != null && siteFloors.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MapsColors.Blue, contentColor = Color.White),
            ) { Text(if (initial.id == 0) "Simpan venue" else "Simpan perubahan", fontWeight = FontWeight.SemiBold) }
        }
    }

    AppScaffold(if (initial.id == 0) "Tambah Venue" else "Ubah Venue", onBack) { pad ->
        BoxWithConstraints(Modifier.padding(pad).fillMaxSize()) {
            if (maxWidth > maxHeight) Row {
                map(Modifier.weight(1f).fillMaxHeight())
                form(Modifier.weight(1f).fillMaxHeight())
            } else Column {
                map(Modifier.weight(1f).fillMaxWidth())
                form(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }

    if (pickingSite) SingleSiteDialog(chosenSiteId, onDismiss = { pickingSite = false }) { id ->
        if (id != chosenSiteId) {
            // Ganti tempat: lantai dan pin lama tidak berlaku lagi.
            chosenSiteId = id
            floorId = Repo.floorsOf(id).firstOrNull()?.id ?: 0
            x = -1f; y = -1f
        }
        error = null
        pickingSite = false
    }
}

// ======================= Dialog pilih satu tempat =======================
@Composable
internal fun SingleSiteDialog(selected: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val visible = Repo.sites.filter { q.isEmpty() || "${it.name} ${siteTypeText(it)} ${it.address}".lowercase().contains(q) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.widthIn(max = 560.dp).fillMaxWidth(0.94f).fillMaxHeight(0.8f),
            shape = RoundedCornerShape(20.dp), color = Color.White,
        ) {
            Column {
                DialogHeader("Pilih tempat / situs", "Cari lalu ketuk satu tempat")
                Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    OutlinedTextField(
                        query, { query = it }, placeholder = { Text("Cari tempat\u2026") }, singleLine = true,
                        leadingIcon = { SearchIcon(MapsColors.Muted) },
                        shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(),
                    )
                }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 8.dp)) {
                    if (visible.isEmpty()) item {
                        Text(
                            if (Repo.sites.isEmpty()) "Belum ada tempat. Tambahkan di Kelola Tempat / Situs." else "Tidak ada tempat yang cocok.",
                            Modifier.padding(16.dp), color = MapsColors.Muted,
                        )
                    }
                    items(visible, key = { it.id }) { s ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onPick(s.id) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = s.id == selected, onClick = { onPick(s.id) })
                            Column(Modifier.weight(1f)) {
                                Text(s.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    listOf(siteTypeText(s), s.address).filter { it.isNotBlank() }.joinToString(" \u00B7 "),
                                    style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Batal") }
                }
            }
        }
    }
}
