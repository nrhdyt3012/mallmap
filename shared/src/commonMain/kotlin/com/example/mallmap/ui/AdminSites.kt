@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.mallmap.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mallmap.data.*

// ======================= Kelola Tempat / Situs =======================

/** Kata kunci tetap diingat setelah kembali dari form tambah/ubah tempat. */
private object SiteListState {
    var query by mutableStateOf("")
}

private fun matchesSite(s: Site, q: String): Boolean {
    val hay = "${s.name} ${siteTypeText(s)} ${s.address}".lowercase()
    return q.lowercase().split(' ').filter { it.isNotBlank() }.all { it in hay }
}

@Composable
fun AdminSitesScreen(onBack: () -> Unit, onEditSite: (Int) -> Unit) {
    var toDelete by remember { mutableStateOf<Site?>(null) }
    val query = SiteListState.query
    val shown = Repo.sites.filter { matchesSite(it, query) }

    AppScaffold(
        "Kelola Tempat / Situs", onBack,
        fab = {
            FloatingActionButton(
                onClick = { onEditSite(0) },
                containerColor = MapsColors.Blue, contentColor = Color.White, shape = CircleShape,
            ) { GlyphIcon(Glyph.Plus, Color.White) }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().background(MapsColors.Canvas)) {
            Box(Modifier.fillMaxWidth().background(HeaderBrush).padding(12.dp)) {
                OutlinedTextField(
                    value = query, onValueChange = { SiteListState.query = it },
                    placeholder = { Text("Cari nama atau alamat\u2026", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).clickable { SiteListState.query = "" },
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
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (shown.isEmpty()) item {
                    Text(
                        if (Repo.sites.isEmpty()) "Belum ada tempat. Ketuk tombol + biru untuk menambah."
                        else "Tidak ada tempat yang cocok. Coba kata kunci lain.",
                        Modifier.fillMaxWidth().padding(24.dp), color = MapsColors.Muted, textAlign = TextAlign.Center,
                    )
                }
                items(shown, key = { it.id }) { site ->
                    SiteCard(site, onEdit = { onEditSite(site.id) }, onDelete = { toDelete = site })
                }
            }
        }
    }
    toDelete?.let { site ->
        ConfirmDialog(
            "Hapus tempat?",
            "${site.name} beserta semua lantai, venue, dan videotron di dalamnya akan ikut terhapus, juga event yang hanya ada di tempat ini.",
            onDismiss = { toDelete = null },
        ) { Repo.deleteSite(site.id); toDelete = null }
    }
}

/** Titik tiga dengan popup Ubah / Hapus. */
@Composable
internal fun EditDeleteMenu(editLabel: String, deleteLabel: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier.size(36.dp).clip(CircleShape).clickable { open = true },
            contentAlignment = Alignment.Center,
        ) { MoreIcon(MapsColors.Muted) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(editLabel) }, onClick = { open = false; onEdit() })
            DropdownMenuItem(
                text = { Text(deleteLabel, color = MaterialTheme.colorScheme.error) },
                onClick = { open = false; onDelete() },
            )
        }
    }
}

@Composable
private fun SiteCard(site: Site, onEdit: () -> Unit, onDelete: () -> Unit) {
    val floors = Repo.floorsOf(site.id)
    var floorId by rememberSaveable(site.id) { mutableIntStateOf(0) } // 0 = lantai pertama
    val floor = floors.firstOrNull { it.id == floorId } ?: floors.firstOrNull()
    var floorForm by remember { mutableStateOf<Floor?>(null) } // id 0 = lantai baru
    var floorToDelete by remember { mutableStateOf<Floor?>(null) }

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Nama + alamat sebaris dengan menu titik tiga di ujung kanan
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(MapsColors.BlueLight),
                    contentAlignment = Alignment.Center,
                ) { GlyphIcon(Glyph.Pin, MapsColors.Blue, Modifier.size(22.dp)) }
                Column(Modifier.weight(1f)) {
                    Text(site.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(
                        listOf(siteTypeText(site), site.address).filter { it.isNotBlank() }.joinToString(" \u00B7 "),
                        style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                EditDeleteMenu("Ubah tempat", "Hapus tempat", onEdit, onDelete)
            }
            HorizontalDivider(color = MapsColors.Line)

            Text("Lantai", style = MaterialTheme.typography.labelMedium, color = MapsColors.Muted)
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                floors.forEach { f ->
                    FilterChip(
                        selected = f.id == floor?.id,
                        onClick = { floorId = f.id },
                        label = { Text(f.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MapsColors.Blue, selectedLabelColor = Color.White,
                        ),
                    )
                }
                // selalu paling ujung, setelah lantai terakhir
                AssistChip(
                    onClick = { floorForm = Floor(0, site.id, 0, "") },
                    label = { Text("+ Tambah lantai", color = MapsColors.Blue, fontWeight = FontWeight.Bold) },
                    border = BorderStroke(1.dp, MapsColors.Blue),
                )
            }
            floor?.let { f ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { floorForm = f }, modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MapsColors.Blue, contentColor = Color.White),
                    ) { Text("Ubah nama & denah", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(
                        onClick = { floorToDelete = f }, modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 8.dp),
                        border = BorderStroke(1.dp, MapsColors.Red),
                    ) { Text("Hapus lantai", color = MapsColors.Red, maxLines = 1) }
                }
            }
        }
    }

    floorForm?.let { initial ->
        FloorFormDialog(initial, floors, onDismiss = { floorForm = null }) { saved ->
            if (saved.id == 0) Repo.addFloor(site.id, saved.name, saved.planUrl) { newId -> floorId = newId }
            else Repo.saveFloor(saved)
            floorForm = null
        }
    }
    floorToDelete?.let { f ->
        ConfirmDialog(
            "Hapus lantai?",
            "${f.name} beserta venue di lantai ini akan ikut terhapus. Event tetap ada di tingkat tempat, dan videotron menjadi \"Di luar lantai\".",
            onDismiss = { floorToDelete = null },
        ) { Repo.deleteFloor(f.id); floorId = 0; floorToDelete = null }
    }
}

/** Popup tambah (id 0) atau ubah lantai: nama dan link gambar denah. */
@Composable
private fun FloorFormDialog(initial: Floor, siteFloors: List<Floor>, onDismiss: () -> Unit, onSave: (Floor) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var url by remember { mutableStateOf(initial.planUrl) }
    var error by remember { mutableStateOf<String?>(null) }
    FormDialog(if (initial.id == 0) "Tambah lantai" else "Ubah nama & denah", error, onDismiss, onSave = {
        val n = name.trim()
        val u = url.trim()
        when {
            n.isEmpty() -> error = "Nama lantai wajib diisi"
            siteFloors.any { it.id != initial.id && it.name.equals(n, ignoreCase = true) } -> error = "Nama lantai sudah ada"
            u.isNotEmpty() && !u.startsWith("https://") -> error = "Link denah harus diawali https://"
            else -> onSave(initial.copy(name = n, planUrl = u))
        }
    }) {
        OutlinedTextField(
            name, { name = it; error = null }, label = { Text("Nama lantai") }, singleLine = true,
            supportingText = { Text("Contoh: B1, LG, G, UG, 1, 2") }, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            url, { url = it; error = null }, label = { Text("Link gambar denah (opsional)") },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
