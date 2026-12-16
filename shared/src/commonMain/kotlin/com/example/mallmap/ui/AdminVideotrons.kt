@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.mallmap.data.*

// ======================= Videotron + jadwal tayang =======================
private class BlockEdit(val old: ScheduleBlock?)

/** "Royal Plaza · LG · Dekat pintu timur" */
private fun videotronPlace(v: Videotron): String = listOfNotNull(
    Repo.siteOfVideotron(v)?.name,
    Repo.floorOfVideotron(v)?.name ?: "Di luar lantai",
    v.locationDesc,
).filter { it.isNotBlank() }.distinct().joinToString(" \u00B7 ")

@Composable
private fun blueButtonColors() = ButtonDefaults.buttonColors(containerColor = MapsColors.Blue, contentColor = Color.White)

@Composable
private fun WhiteCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content) }
}

@Composable
fun AdminVideotronScreen(onBack: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var vtId by remember { mutableIntStateOf(0) } // 0 = belum dipilih
    var picking by remember { mutableStateOf(false) }
    var copying by remember { mutableStateOf(false) }
    var vtForm by remember { mutableStateOf<Videotron?>(null) }
    var vtToDelete by remember { mutableStateOf<Videotron?>(null) }
    var blockForm by remember { mutableStateOf<BlockEdit?>(null) }
    var blockToDelete by remember { mutableStateOf<ScheduleBlock?>(null) }
    var adForm by remember { mutableStateOf<AdContent?>(null) }
    var adToDelete by remember { mutableStateOf<AdContent?>(null) }
    var adError by remember { mutableStateOf<String?>(null) }

    val vt = Repo.videotrons.firstOrNull { it.id == vtId }
    val newVideotron = { vtForm = Videotron(0, name = "", locationDesc = "", x = 950f, y = 230f) }

    AppScaffold("Videotron", onBack) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().background(MapsColors.Canvas)) {
            TabRow(selectedTabIndex = tab, containerColor = Color.White, contentColor = MapsColors.Blue) {
                listOf("Pustaka Konten", "Jadwal Videotron").forEachIndexed { i, label ->
                    Tab(
                        selected = tab == i, onClick = { tab = i },
                        selectedContentColor = MapsColors.Blue, unselectedContentColor = MapsColors.Muted,
                        text = { Text(label, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal) },
                    )
                }
            }
            if (tab == 0) {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                        item {
                            Button(
                                onClick = { adError = null; adForm = AdContent(0, "", "", DEFAULT_MAX_PLAY_SECONDS) },
                                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                                colors = blueButtonColors(),
                            ) { Text("+ Tambah video/foto") }
                            Text(
                                "Pustaka ini dipakai bersama oleh semua videotron.",
                                style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                            )
                        }
                        items(Repo.adContents.toList(), key = { it.id }) { a ->
                            WhiteCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(a.title, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${a.advertiser.ifBlank { "-" }} \u00B7 ${mediaKindOf(a.videoUrl, a.isImage).label} \u00B7 ${a.durationLabel()}",
                                            style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                                        )
                                        Text(
                                            contractLabel(a.startDate, a.endDate),
                                            style = MaterialTheme.typography.bodySmall, color = MapsColors.Blue,
                                        )
                                    }
                                    ContractPill(a)
                                    EditDeleteMenu("Ubah konten", "Hapus konten", { adError = null; adForm = a }, { adToDelete = a })
                                }
                            }
                        }
                }
            } else {
            // Kepala biru: pilih videotron dulu
            Column(Modifier.fillMaxWidth().background(HeaderBrush).padding(12.dp)) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White)
                        .clickable { picking = true }.padding(start = 14.dp, top = 10.dp, end = 6.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlyphIcon(Glyph.Tv, MapsColors.Blue, Modifier.size(24.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            vt?.name ?: "Pilih videotron",
                            fontWeight = FontWeight.Bold, color = MapsColors.Ink,
                        )
                        Text(
                            vt?.let { videotronPlace(it) } ?: "Ketuk untuk mencari atau menambah",
                            style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(if (vt != null) "Ganti" else "Cari", color = MapsColors.Blue, fontWeight = FontWeight.Bold)
                    if (vt != null) EditDeleteMenu("Ubah videotron", "Hapus videotron", { vtForm = vt }, { vtToDelete = vt })
                }
            }

                if (vt == null) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "Pilih videotron terlebih dahulu untuk mengatur jadwal tayangnya.",
                        color = MapsColors.Muted, textAlign = TextAlign.Center,
                    )
                    Button(onClick = { picking = true }, colors = blueButtonColors()) { Text("Pilih videotron") }
                    OutlinedButton(onClick = newVideotron) { Text("+ Tambah videotron", color = MapsColors.Blue) }
                }
                } else {
                    LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { blockForm = BlockEdit(null) },
                                    enabled = Repo.adContents.isNotEmpty(),
                                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
                                    colors = blueButtonColors(),
                                ) { Text("+ Tambah blok tayang") }
                                OutlinedButton(
                                    onClick = { copying = true },
                                    enabled = Repo.blocksOf(vt.id).isNotEmpty() && Repo.videotrons.size > 1,
                                    shape = RoundedCornerShape(12.dp),
                                ) { Text("Salin jadwal") }
                            }
                            Text(
                                if (Repo.adContents.isEmpty()) "Tambahkan konten dulu di tab Pustaka Konten."
                                else "Playlist tiap blok diputar berulang pada hari dan jam bloknya.",
                                style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                            )
                        }
                        val blocks = Repo.blocksOf(vt.id)
                        if (blocks.isEmpty()) item { Text("Belum ada jadwal untuk videotron ini.", color = MapsColors.Muted) }
                        items(blocks) { b ->
                            BlockCard(b, onEdit = { blockForm = BlockEdit(b) }, onDelete = { blockToDelete = b })
                        }
                    }
                }
            }
        }
    }

    if (picking) VideotronPickerDialog(
        onDismiss = { picking = false },
        onAdd = { picking = false; newVideotron() },
        onPick = { vtId = it; picking = false },
    )
    if (copying) VideotronPickerDialog(
        title = "Salin jadwal ke", exclude = vtId,
        onDismiss = { copying = false }, onAdd = null,
        onPick = { target -> Repo.copySchedule(vtId, target); vtId = target; copying = false },
    )
    vtForm?.let { initial ->
        VideotronFormDialog(initial, onDismiss = { vtForm = null }) { saved ->
            Repo.saveVideotron(saved) { id -> vtId = id }
            vtForm = null
        }
    }
    vtToDelete?.let { v ->
        ConfirmDialog(
            "Hapus videotron?", "${v.name} beserta jadwal tayangnya akan dihapus.",
            onDismiss = { vtToDelete = null },
        ) { Repo.deleteVideotron(v.id); vtId = 0; vtToDelete = null }
    }
    blockForm?.let { edit ->
        BlockFormDialog(vtId, edit.old, onDismiss = { blockForm = null }) { blockForm = null }
    }
    blockToDelete?.let { b ->
        ConfirmDialog(
            "Hapus blok tayang?", "Blok ${b.start} \u2013 ${b.end} akan dihapus.",
            onDismiss = { blockToDelete = null },
        ) { Repo.deleteBlock(b); blockToDelete = null }
    }
    adForm?.let { initial ->
        // form tetap terbuka bila server menolak (mis. video YouTube yang tidak boleh diputar di sini)
        AdFormDialog(initial, adError, onDismiss = { adForm = null }) { saved ->
            adError = null
            Repo.saveAd(saved) { message -> if (message == null) adForm = null else adError = message }
        }
    }
    adToDelete?.let { a ->
        ConfirmDialog(
            "Hapus konten?", "${a.title} juga akan dihapus dari semua jadwal tayang.",
            onDismiss = { adToDelete = null },
        ) { Repo.deleteAd(a.id); adToDelete = null }
    }
}

// ======================= Dialog cari & pilih videotron =======================
@Composable
private fun VideotronPickerDialog(
    onDismiss: () -> Unit, onAdd: (() -> Unit)?, onPick: (Int) -> Unit,
    title: String = "Pilih videotron", exclude: Int = 0,
) {
    var query by remember { mutableStateOf("") }
    val words = query.lowercase().split(' ').filter { it.isNotBlank() }
    val visible = Repo.videotrons.filter { v ->
        val hay = "${v.name} ${videotronPlace(v)}".lowercase()
        v.id != exclude && words.all { it in hay }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.widthIn(max = 560.dp).fillMaxWidth(0.94f).fillMaxHeight(0.8f),
            shape = RoundedCornerShape(20.dp), color = Color.White,
        ) {
            Column {
                DialogHeader(title, "Cari nama, tempat, lantai, atau lokasi")
                Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    OutlinedTextField(
                        query, { query = it }, placeholder = { Text("Cari videotron\u2026") }, singleLine = true,
                        leadingIcon = { SearchIcon(MapsColors.Muted) },
                        shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(),
                    )
                }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp)) {
                    if (visible.isEmpty()) item {
                        Text(
                            if (Repo.videotrons.isEmpty()) "Belum ada videotron." else "Tidak ada videotron yang cocok.",
                            Modifier.padding(vertical = 16.dp), color = MapsColors.Muted,
                        )
                    }
                    items(visible, key = { it.id }) { v ->
                        Column(Modifier.fillMaxWidth().clickable { onPick(v.id) }.padding(vertical = 10.dp)) {
                            Text(v.name, fontWeight = FontWeight.SemiBold)
                            Text(videotronPlace(v), style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                        }
                        HorizontalDivider(color = MapsColors.Line)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onAdd != null) Button(onClick = onAdd, colors = blueButtonColors()) { Text("+ Tambah videotron") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Batal") }
                }
            }
        }
    }
}

// ======================= Form tambah / ubah videotron =======================
@Composable
private fun VideotronFormDialog(initial: Videotron, onDismiss: () -> Unit, onSave: (Videotron) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var siteId by remember { mutableIntStateOf(initial.siteId) }
    var floorId by remember { mutableStateOf(initial.floorId) }
    var location by remember { mutableStateOf(initial.locationDesc) }
    var screenSize by remember { mutableStateOf(initial.screenSize) }
    var orientation by remember { mutableStateOf(initial.orientation) }
    var resolution by remember { mutableStateOf(initial.resolution) }
    var ratio by remember { mutableStateOf(initial.aspectRatio) }
    var openAt by remember { mutableStateOf(initial.openAt) }
    var closeAt by remember { mutableStateOf(initial.closeAt) }
    var pickingClock by remember { mutableIntStateOf(0) } // 1 = buka, 2 = tutup
    var pickingSite by remember { mutableStateOf(false) }
    var floorMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val site = Repo.sites.firstOrNull { it.id == siteId }
    val floors = Repo.floorsOf(siteId)

    FormDialog(if (initial.id == 0) "Tambah videotron" else "Ubah videotron", error, onDismiss, onSave = {
        when {
            site == null -> error = "Pilih tempat atau situs terlebih dahulu"
            name.isBlank() -> error = "Nama videotron wajib diisi"
            floorId == null && location.isBlank() -> error = "Isi keterangan lokasi, mis. Parkiran timur"
            openAt.isBlank() != closeAt.isBlank() -> error = "Isi jam buka dan jam tutup, atau kosongkan keduanya"
            openAt.isNotBlank() && openAt == closeAt -> error = "Jam buka dan tutup tidak boleh sama"
            else -> onSave(
                initial.copy(
                    siteId = siteId, floorId = floorId, name = name.trim(), locationDesc = location.trim(),
                    screenSize = screenSize.trim(), orientation = orientation, resolution = resolution.trim(),
                    aspectRatio = ratio.trim(), openAt = openAt, closeAt = closeAt,
                ),
            )
        }
    }) {
        PickerField(
            label = "Tempat / situs",
            value = site?.name.orEmpty(),
            placeholder = "Pilih mal atau tempat",
            onClick = { pickingSite = true },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            name, { name = it; error = null }, label = { Text("Nama videotron") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Box {
            PickerField(
                label = "Lantai (opsional)",
                value = floors.firstOrNull { it.id == floorId }?.name ?: "Di luar lantai",
                placeholder = "",
                onClick = { floorMenu = true },
                modifier = Modifier.fillMaxWidth(),
            )
            DropdownMenu(expanded = floorMenu, onDismissRequest = { floorMenu = false }) {
                DropdownMenuItem(text = { Text("Di luar lantai") }, onClick = { floorId = null; floorMenu = false; error = null })
                floors.forEach { f ->
                    DropdownMenuItem(text = { Text(f.name) }, onClick = { floorId = f.id; floorMenu = false; error = null })
                }
            }
        }
        OutlinedTextField(
            location, { location = it; error = null }, label = { Text("Keterangan lokasi") },
            supportingText = { Text("Contoh: Parkiran timur, fasad depan") }, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            screenSize, { screenSize = it.take(40) }, label = { Text("Ukuran layar (mis. 4 x 3 m)") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("landscape" to "Horizontal", "portrait" to "Vertikal").forEach { (value, label) ->
                FilterChip(
                    selected = orientation == value, onClick = { orientation = value },
                    label = { Text(label) }, colors = blueChips(),
                )
            }
        }
        OutlinedTextField(
            resolution, { resolution = it.take(20) }, label = { Text("Resolusi video (mis. 1920x1080)") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            ratio, { ratio = it.take(10) }, label = { Text("Rasio video (mis. 16:9)") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Jam operasional layar (kosong = 24 jam)", style = MaterialTheme.typography.labelMedium, color = MapsColors.Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PickerField("Buka", openAt, "--:--", onClick = { pickingClock = 1 }, modifier = Modifier.weight(1f))
            PickerField("Tutup", closeAt, "--:--", onClick = { pickingClock = 2 }, modifier = Modifier.weight(1f))
        }
    }

    if (pickingClock != 0) ClockDialog(
        if (pickingClock == 1) "Jam buka" else "Jam tutup",
        initial = (if (pickingClock == 1) openAt else closeAt).ifBlank { null },
        fallback = if (pickingClock == 1) "10:00" else "22:00",
        onDismiss = { pickingClock = 0 },
        onClear = { openAt = ""; closeAt = ""; pickingClock = 0; error = null },
        onPick = { if (pickingClock == 1) openAt = it else closeAt = it; pickingClock = 0; error = null },
    )

    if (pickingSite) SingleSiteDialog(siteId, onDismiss = { pickingSite = false }) { id ->
        if (id != siteId) { siteId = id; floorId = null }
        error = null
        pickingSite = false
    }
}
