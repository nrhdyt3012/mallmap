@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.mallmap.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.mallmap.data.*

// ======================= Kelola Event =======================

private enum class EventSort(val label: String) {
    EarliestFirst("Mulai paling awal"),
    LatestFirst("Mulai paling akhir"),
    TitleAsc("Judul A\u2013Z"),
    TitleDesc("Judul Z\u2013A"),
    ByVenue("Venue"),
    BySite("Tempat"),
}

private enum class FormPicker { Site, Venue, Dates, StartClock, EndClock }

internal val HeaderBrush get() = Brush.verticalGradient(listOf(MapsColors.Blue, MapsColors.BlueDark))

// ---------- Pencarian data venue / tempat ----------
internal fun adminSiteOf(v: Venue): Site? =
    Repo.floors.firstOrNull { it.id == v.floorId }?.let { f -> Repo.sites.firstOrNull { it.id == f.siteId } }

private fun venueSubtitle(v: Venue): String =
    listOfNotNull(Repo.floors.firstOrNull { it.id == v.floorId }?.name, adminSiteOf(v)?.name).joinToString(" \u00B7 ")

private fun venuesOf(e: Event): List<Venue> = e.allVenueIds.mapNotNull { Repo.venue(it) }

/** Tempat/situs (mal, kampus, bandara, ...) tempat event ini berlangsung. */
private fun eventSites(e: Event): List<Site> = Repo.sites.filter { it.id in e.allSiteIds }

private val SITE_TYPE_LABELS = mapOf(
    "mall" to "Mal", "hospital" to "Rumah sakit", "campus" to "Kampus",
    "airport" to "Bandara", "station" to "Stasiun", "other" to "Lainnya",
)
internal fun siteTypeText(s: Site) = SITE_TYPE_LABELS[s.type] ?: s.type

private fun matchesQuery(e: Event, q: String): Boolean {
    if (q.isBlank()) return true
    val s = e.startDate()
    val en = e.endDate()
    val hay = buildString {
        append(e.title).append(' ').append(e.description).append(' ')
        venuesOf(e).forEach { append(it.name).append(' ').append(venueSubtitle(it)).append(' ') }
        if (s != null) append(MONTH_NAMES[s.month - 1]).append(' ').append(rangeLabel(s, en ?: s)).append(' ')
        if (en != null) append(MONTH_NAMES[en.month - 1])
    }.lowercase()
    return q.lowercase().split(' ').filter { it.isNotBlank() }.all { it in hay }
}

private fun sortEvents(list: List<Event>, sort: EventSort): List<Event> = when (sort) {
    EventSort.EarliestFirst -> list.sortedWith(compareBy<Event>({ it.startAt }, { it.title.lowercase() }))
    EventSort.LatestFirst -> list.sortedWith(compareByDescending<Event> { it.startAt }.thenBy { it.title.lowercase() })
    EventSort.TitleAsc -> list.sortedBy { it.title.lowercase() }
    EventSort.TitleDesc -> list.sortedByDescending { it.title.lowercase() }
    EventSort.ByVenue -> list.sortedWith(
        compareBy<Event>({ venuesOf(it).firstOrNull()?.name?.lowercase() ?: "\uFFFF" }, { it.startAt }),
    )
    EventSort.BySite -> list.sortedWith(
        compareBy<Event>({ eventSites(it).firstOrNull()?.name?.lowercase() ?: "\uFFFF" }, { it.startAt }),
    )
}

private fun blankEvent(): Event {
    val t = today().iso()
    return Event(0, 0, "", "", "$t $DAY_START", "$t $DAY_END")
}

// ---------- Ikon kecil (digambar sendiri, tanpa material-icons-extended) ----------
@Composable
internal fun SearchIcon(tint: Color) = Canvas(Modifier.size(20.dp)) {
    val sw = size.width * 0.11f
    drawCircle(tint, radius = size.width * 0.3f, center = Offset(size.width * 0.42f, size.height * 0.42f), style = Stroke(sw))
    drawLine(tint, Offset(size.width * 0.65f, size.height * 0.65f), Offset(size.width * 0.9f, size.height * 0.9f), sw, StrokeCap.Round)
}

@Composable
internal fun CloseIcon(tint: Color, size: Int = 14) = Canvas(Modifier.size(size.dp)) {
    val sw = this.size.width * 0.14f
    drawLine(tint, Offset(this.size.width * 0.15f, this.size.height * 0.15f), Offset(this.size.width * 0.85f, this.size.height * 0.85f), sw, StrokeCap.Round)
    drawLine(tint, Offset(this.size.width * 0.85f, this.size.height * 0.15f), Offset(this.size.width * 0.15f, this.size.height * 0.85f), sw, StrokeCap.Round)
}

@Composable
private fun ChevronDown(tint: Color) = Canvas(Modifier.size(16.dp)) {
    val sw = size.width * 0.14f
    drawLine(tint, Offset(size.width * 0.12f, size.height * 0.32f), Offset(size.width * 0.5f, size.height * 0.7f), sw, StrokeCap.Round)
    drawLine(tint, Offset(size.width * 0.5f, size.height * 0.7f), Offset(size.width * 0.88f, size.height * 0.32f), sw, StrokeCap.Round)
}

@Composable
internal fun MenuLinesIcon(tint: Color) = Canvas(Modifier.size(22.dp)) {
    val sw = size.height * 0.1f
    for (i in 0..2) {
        val y = size.height * (0.22f + 0.28f * i)
        drawLine(tint, Offset(size.width * 0.08f, y), Offset(size.width * 0.92f, y), sw, StrokeCap.Round)
    }
}

@Composable
internal fun MoreIcon(tint: Color) = Canvas(Modifier.size(20.dp)) {
    for (i in 0..2) drawCircle(tint, radius = size.width * 0.085f, center = Offset(size.width * 0.5f, size.height * (0.2f + 0.3f * i)))
}

@Composable
internal fun CheckIcon(tint: Color) = Canvas(Modifier.size(18.dp)) {
    val sw = size.width * 0.13f
    drawLine(tint, Offset(size.width * 0.12f, size.height * 0.55f), Offset(size.width * 0.4f, size.height * 0.8f), sw, StrokeCap.Round)
    drawLine(tint, Offset(size.width * 0.4f, size.height * 0.8f), Offset(size.width * 0.88f, size.height * 0.22f), sw, StrokeCap.Round)
}

@Composable
private fun NavCircle(symbol: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(symbol, color = Color.White, fontSize = 28.sp) }
}

/** Kolom bergaya input yang membuka dialog saat diketuk. */
@Composable
internal fun PickerField(
    label: String,
    value: String,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    showChevron: Boolean = true,
) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MapsColors.Muted)
        val shape = RoundedCornerShape(12.dp)
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp).clip(shape).border(1.dp, MapsColors.Line, shape)
                .background(Color.White).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                value.ifBlank { placeholder }, Modifier.weight(1f),
                color = if (value.isBlank()) MapsColors.Muted else MapsColors.Ink,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (showChevron) ChevronDown(MapsColors.Blue)
        }
        if (supporting != null) Text(
            supporting, Modifier.padding(top = 4.dp, start = 2.dp),
            style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
        )
    }
}

@Composable
internal fun DialogHeader(title: String, subtitle: String) {
    Column(
        Modifier.fillMaxWidth().background(HeaderBrush).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
    }
}

// ======================= Layar utama =======================
@Composable
fun AdminEventsScreen(onBack: () -> Unit) {
    var form by remember { mutableStateOf<Event?>(null) }
    var toDelete by remember { mutableStateOf<Event?>(null) }
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(EventSort.EarliestFirst) }
    var sortMenu by remember { mutableStateOf(false) }

    val shown = sortEvents(Repo.events.filter { matchesQuery(it, query) }, sort)

    AppScaffold(
        "Kelola Event", onBack,
        fab = {
            FloatingActionButton(
                onClick = { form = blankEvent() },
                containerColor = MapsColors.Blue,
                contentColor = Color.White,
                shape = CircleShape,
            ) { GlyphIcon(Glyph.Plus, Color.White) }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().background(MapsColors.Canvas)) {
            // Kepala biru + kolom cari + ikon urutkan
            Column(
                Modifier.fillMaxWidth().background(HeaderBrush).padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        placeholder = { Text("Cari judul, venue, tempat, atau bulan\u2026") },
                        singleLine = true,
//                        leadingIcon = { SearchIcon(MapsColors.Muted) },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                Box(Modifier.size(40.dp).clip(CircleShape).clickable { query = "" }, contentAlignment = Alignment.Center) {
                                    CloseIcon(MapsColors.Muted)
                                }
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
                            EventSort.entries.forEach { opt ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            opt.label,
                                            color = if (opt == sort) MapsColors.Blue else MapsColors.Ink,
                                            fontWeight = if (opt == sort) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    leadingIcon = { if (opt == sort) CheckIcon(MapsColors.Blue) else Spacer(Modifier.size(18.dp)) },
                                    onClick = { sort = opt; sortMenu = false },
                                )
                            }
                        }
                    }
                }
            }

            if (query.isNotBlank()) Text(
                "Menampilkan ${shown.size} dari ${Repo.events.size} event",
                Modifier.padding(start = 16.dp, top = 8.dp), style = MaterialTheme.typography.labelMedium, color = MapsColors.Muted,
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
                                if (Repo.events.isEmpty()) "Belum ada event" else "Tidak ada event yang cocok",
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                if (Repo.events.isEmpty()) "Ketuk tombol + biru untuk menambah event pertama."
                                else "Coba kata kunci lain atau hapus pencarian.",
                                style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted, textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                items(shown, key = { it.id }) { e ->
                    AdminEventCard(e, onEdit = { form = e }, onDelete = { toDelete = e })
                }
            }
        }
    }

    form?.let { initial ->
        EventFormDialog(initial, onDismiss = { form = null }) { saved -> Repo.saveEvent(saved); form = null }
    }
    toDelete?.let { e ->
        ConfirmDialog(
            "Hapus event?", "\u201C${e.title}\u201D akan dihapus.",
            onDismiss = { toDelete = null },
        ) { Repo.deleteEvent(e.id); toDelete = null }
    }
}

@Composable
private fun AdminEventCard(e: Event, onEdit: () -> Unit, onDelete: () -> Unit) {
    val start = e.startDate()
    val end = e.endDate() ?: start
    val days = e.dayCount()
    val venues = venuesOf(e)

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(MapsColors.Blue))
            Column(Modifier.weight(1f).padding(start = 14.dp, top = 14.dp, end = 4.dp, bottom = 14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        Modifier.width(56.dp).clip(RoundedCornerShape(14.dp)).background(MapsColors.BlueLight).padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(start?.day?.toString() ?: "-", color = MapsColors.Blue, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(
                            start?.let { MONTH_SHORT[it.month - 1].uppercase() } ?: "",
                            color = MapsColors.Blue, style = MaterialTheme.typography.labelSmall,
                        )
                        if (days > 1) Text(
                            "$days hari", color = MapsColors.BlueDark, style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (start != null && end != null) rangeLabel(start, end) else "Tanggal tidak valid",
                            color = MapsColors.Blue, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(MapsColors.BlueLight)
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                        Text(e.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val sites = eventSites(e)
                        if (sites.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                            GlyphIcon(Glyph.Store, MapsColors.BlueDark, Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                sites.joinToString(", ") { it.name },
                                Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                                color = MapsColors.BlueDark, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(e.timeLabelOrAllDay(), style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                        venues.take(3).forEach { v ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GlyphIcon(Glyph.Pin, MapsColors.Blue, Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    listOf(v.name, venueSubtitle(v)).filter { it.isNotBlank() }.joinToString(" \u00B7 "),
                                    Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (venues.size > 3) Text(
                            "+${venues.size - 3} venue lainnya", style = MaterialTheme.typography.labelSmall,
                            color = MapsColors.Blue, fontWeight = FontWeight.Bold,
                        )
                        if (venues.isEmpty()) Text(
                            "Tingkat tempat \u00B7 tenant peserta belum dipilih",
                            style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                        )
                        if (e.description.isNotBlank()) Text(
                            e.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // Menu titik tiga di pojok kanan atas kartu
                    var menu by remember { mutableStateOf(false) }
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
}

// ======================= Form tambah / ubah =======================
@Composable
private fun EventFormDialog(initial: Event, onDismiss: () -> Unit, onSave: (Event) -> Unit) {
    val todayDate = remember { today() }
    val firstDate = initial.startDate() ?: todayDate
    var title by remember { mutableStateOf(initial.title) }
    var desc by remember { mutableStateOf(initial.description) }
    var venueIds by remember { mutableStateOf(initial.allVenueIds.filter { Repo.venue(it) != null }) }
    var siteIds by remember {
        mutableStateOf(
            initial.allSiteIds.filter { id -> Repo.sites.any { it.id == id } }
                .ifEmpty { if (initial.id == 0 && Repo.sites.size == 1) listOf(Repo.sites.first().id) else emptyList() },
        )
    }
    var startDate by remember { mutableStateOf(firstDate) }
    var endDate by remember { mutableStateOf((initial.endDate() ?: firstDate).let { if (it < firstDate) firstDate else it }) }
    var startTime by remember { mutableStateOf(initial.startTime()) }
    var endTime by remember { mutableStateOf(initial.endTime()) }
    var error by remember { mutableStateOf<String?>(null) }
    var picker by remember { mutableStateOf<FormPicker?>(null) }

    fun save() {
        val startAt = "${startDate.iso()} ${startTime ?: DAY_START}"
        val endAt = "${endDate.iso()} ${endTime ?: DAY_END}"
        error = when {
            title.isBlank() -> "Judul wajib diisi"
            siteIds.isEmpty() ->
                if (Repo.sites.isEmpty()) "Belum ada tempat. Tambahkan mal atau tempat dulu di Kelola Tempat."
                else "Pilih tempat atau situs terlebih dahulu"
            endAt <= startAt -> "Jam selesai harus setelah jam mulai"
            else -> null
        }
        if (error == null) onSave(
            initial.copy(
                venueId = venueIds.firstOrNull() ?: 0, venueIds = venueIds, siteIds = siteIds,
                title = title.trim(), description = desc.trim(), startAt = startAt, endAt = endAt,
            ),
        )
    }

    val days = (endDate.toEpochDay() - startDate.toEpochDay() + 1).toInt()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.widthIn(max = 560.dp).fillMaxWidth(0.94f).fillMaxHeight(0.92f),
            shape = RoundedCornerShape(20.dp), color = Color.White,
        ) {
            Column {
                DialogHeader(
                    if (initial.id == 0) "Tambah Event" else "Ubah Event",
                    "Atur judul, tanggal (bisa beberapa hari), dan venue",
                )
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    OutlinedTextField(
                        title, { title = it }, label = { Text("Judul event") }, singleLine = true,
                        shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        desc, { desc = it }, label = { Text("Deskripsi") }, minLines = 2,
                        shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(),
                    )

                    // Tahap 1: tempat / situs (mal, kampus, bandara, ...)
                    PickerField(
                        label = "Tempat / situs",
                        value = Repo.sites.filter { it.id in siteIds }.joinToString(", ") { it.name },
                        placeholder = "Pilih mal atau tempat",
                        onClick = { picker = FormPicker.Site },
                        supporting = "Pilih dulu di tempat mana event berlangsung. Boleh lebih dari satu tempat.",
                    )

                    // Tahap 2: venue / tenant peserta (opsional, boleh kosong)
                    PickerField(
                        label = "Venue / tenant yang berpartisipasi (opsional)",
                        value = when (venueIds.size) {
                            0 -> ""
                            1 -> Repo.venue(venueIds.first())?.name ?: ""
                            else -> "${venueIds.size} venue dipilih"
                        },
                        placeholder = if (siteIds.isEmpty()) "Pilih tempat dulu" else "Kosong \u00B7 event untuk seluruh tempat",
                        onClick = {
                            if (siteIds.isEmpty()) error = "Pilih tempat atau situs terlebih dahulu"
                            else { error = null; picker = FormPicker.Venue }
                        },
                        supporting = "Boleh dikosongkan. Pilih hanya tenant yang ikut berpartisipasi.",
                    )
                    if (venueIds.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        venueIds.forEach { id ->
                            val v = Repo.venue(id) ?: return@forEach
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MapsColors.BlueLight)
                                    .padding(start = 10.dp, top = 2.dp, bottom = 2.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GlyphIcon(Glyph.Pin, MapsColors.Blue, Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(v.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val sub = venueSubtitle(v)
                                    if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                                }
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape).clickable { venueIds = venueIds - id },
                                    contentAlignment = Alignment.Center,
                                ) { CloseIcon(MapsColors.Muted) }
                            }
                        }
                    }

                    // Tanggal (rentang)
                    PickerField(
                        label = "Tanggal event",
                        value = rangeLabel(startDate, endDate) + if (days > 1) " \u00B7 $days hari" else "",
                        placeholder = "Pilih tanggal",
                        onClick = { picker = FormPicker.Dates },
                        supporting = "Ketuk untuk membuka kalender. Pilih tanggal mulai dan selesai untuk event beberapa hari.",
                    )

                    // Jam (opsional)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PickerField(
                            "Jam mulai (opsional)", startTime?.replace(':', '.') ?: "", "Tidak diatur",
                            { picker = FormPicker.StartClock }, Modifier.weight(1f), showChevron = false,
                        )
                        PickerField(
                            "Jam selesai (opsional)", endTime?.replace(':', '.') ?: "", "Tidak diatur",
                            { picker = FormPicker.EndClock }, Modifier.weight(1f), showChevron = false,
                        )
                    }
                    Text(
                        "Jam boleh dikosongkan. Event tanpa jam dianggap berlangsung sepanjang hari.",
                        style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                    )
                }
                error?.let {
                    Text(it, Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text("Batal") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { save() },
                        colors = ButtonDefaults.buttonColors(containerColor = MapsColors.Blue, contentColor = Color.White),
                    ) { Text(if (initial.id == 0) "Simpan event" else "Simpan perubahan") }
                }
            }
        }
    }

    when (picker) {
        FormPicker.Site -> SitePickerDialog(siteIds, onDismiss = { picker = null }) { chosen ->
            siteIds = chosen
            // venue dari tempat yang tidak dipilih lagi ikut dilepas
            venueIds = venueIds.filter { id -> Repo.venue(id)?.let { adminSiteOf(it)?.id }?.let { it in chosen } == true }
            picker = null
        }
        FormPicker.Venue -> VenuePickerDialog(venueIds, siteIds, onDismiss = { picker = null }) { venueIds = it; picker = null }
        FormPicker.Dates -> DateRangeDialog(startDate, endDate, todayDate, onDismiss = { picker = null }) { s, e ->
            startDate = s; endDate = e; picker = null
        }
        FormPicker.StartClock -> ClockDialog(
            "Jam mulai", startTime, "10:00", onDismiss = { picker = null },
            onClear = { startTime = null; picker = null },
        ) { startTime = it; picker = null }
        FormPicker.EndClock -> ClockDialog(
            "Jam selesai", endTime, startTime ?: "12:00", onDismiss = { picker = null },
            onClear = { endTime = null; picker = null },
        ) { endTime = it; picker = null }
        null -> {}
    }
}

// ======================= Dialog pilih venue =======================
@Composable
private fun VenuePickerDialog(selected: List<Int>, allowedSiteIds: List<Int>, onDismiss: () -> Unit, onConfirm: (List<Int>) -> Unit) {
    var picked by remember { mutableStateOf(selected) }
    var siteId by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }

    val allowedSites = Repo.sites.filter { it.id in allowedSiteIds }
    val siteName = allowedSites.firstOrNull { it.id == siteId }?.name ?: "Semua tempat terpilih"
    val q = query.trim().lowercase()
    val visible = Repo.venues.filter { v ->
        (adminSiteOf(v)?.id ?: -1) in allowedSiteIds &&
                (siteId == 0 || adminSiteOf(v)?.id == siteId) &&
                (q.isEmpty() || "${v.name} ${venueSubtitle(v)}".lowercase().contains(q))
    }

    fun toggle(id: Int) { picked = if (id in picked) picked - id else picked + id }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.widthIn(max = 560.dp).fillMaxWidth(0.94f).fillMaxHeight(0.9f),
            shape = RoundedCornerShape(20.dp), color = Color.White,
        ) {
            Column {
                DialogHeader(
                    "Pilih venue",
                    "${allowedSites.joinToString(", ") { it.name }} \u00B7 ${picked.size} dipilih \u00B7 boleh kosong",
                )
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (allowedSites.size > 1) Box {
                        PickerField("Tempat", siteName, "", { menuOpen = true }, Modifier.fillMaxWidth())
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(text = { Text("Semua tempat terpilih") }, onClick = { siteId = 0; menuOpen = false })
                            allowedSites.forEach { s ->
                                DropdownMenuItem(text = { Text(s.name) }, onClick = { siteId = s.id; menuOpen = false })
                            }
                        }
                    }
                    OutlinedTextField(
                        query, { query = it }, placeholder = { Text("Cari venue\u2026") }, singleLine = true,
                        leadingIcon = { SearchIcon(MapsColors.Muted) },
                        shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(),
                    )
                    Row {
                        TextButton(onClick = { picked = emptyList() }) { Text("Kosongkan pilihan") }
                    }
                }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 8.dp)) {
                    if (visible.isEmpty()) item {
                        Text(
                            if (Repo.venues.none { (adminSiteOf(it)?.id ?: -1) in allowedSiteIds }) "Tempat ini belum punya venue. Event tetap bisa disimpan tanpa venue."
                            else "Tidak ada venue yang cocok.",
                            Modifier.padding(16.dp), color = MapsColors.Muted,
                        )
                    }
                    items(visible, key = { it.id }) { v ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { toggle(v.id) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = v.id in picked, onCheckedChange = { toggle(v.id) })
                            Column(Modifier.weight(1f)) {
                                Text(v.name, fontWeight = FontWeight.SemiBold)
                                val sub = venueSubtitle(v)
                                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text("Batal") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        // urutan mengikuti daftar venue; venue pertama menjadi venue utama event
                        onClick = { onConfirm(Repo.venues.map { it.id }.filter { it in picked }) },
                        colors = ButtonDefaults.buttonColors(containerColor = MapsColors.Blue, contentColor = Color.White),
                    ) { Text(if (picked.isEmpty()) "Simpan tanpa venue" else "Pilih (${picked.size})") }
                }
            }
        }
    }
}

// ======================= Dialog pilih tempat / situs =======================
@Composable
private fun SitePickerDialog(selected: List<Int>, onDismiss: () -> Unit, onConfirm: (List<Int>) -> Unit) {
    var picked by remember { mutableStateOf(selected) }
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val visible = Repo.sites.filter { q.isEmpty() || "${it.name} ${siteTypeText(it)} ${it.address}".lowercase().contains(q) }

    fun toggle(id: Int) { picked = if (id in picked) picked - id else picked + id }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.widthIn(max = 560.dp).fillMaxWidth(0.94f).fillMaxHeight(0.8f),
            shape = RoundedCornerShape(20.dp), color = Color.White,
        ) {
            Column {
                DialogHeader("Pilih tempat / situs", "${picked.size} dipilih \u00B7 mal, kampus, bandara, dan lainnya")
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
                            if (Repo.sites.isEmpty()) "Belum ada tempat. Tambahkan di Kelola Tempat." else "Tidak ada tempat yang cocok.",
                            Modifier.padding(16.dp), color = MapsColors.Muted,
                        )
                    }
                    items(visible, key = { it.id }) { site ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { toggle(site.id) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = site.id in picked, onCheckedChange = { toggle(site.id) })
                            Column(Modifier.weight(1f)) {
                                Text(site.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    listOf(siteTypeText(site), site.address).filter { it.isNotBlank() }.joinToString(" \u00B7 "),
                                    style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text("Batal") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(Repo.sites.map { it.id }.filter { it in picked }) },
                        colors = ButtonDefaults.buttonColors(containerColor = MapsColors.Blue, contentColor = Color.White),
                    ) { Text("Pilih (${picked.size})") }
                }
            }
        }
    }
}

// ======================= Dialog kalender rentang =======================
@Composable
internal fun DateRangeDialog(
    initialStart: CalDate, initialEnd: CalDate, todayDate: CalDate,
    title: String = "Pilih tanggal event",
    onDismiss: () -> Unit, onPick: (CalDate, CalDate) -> Unit,
) {
    var start by remember { mutableStateOf<CalDate?>(initialStart) }
    var end by remember { mutableStateOf<CalDate?>(initialEnd) }
    var year by remember { mutableIntStateOf(initialStart.year) }
    var month by remember { mutableIntStateOf(initialStart.month) }

    fun shift(delta: Int) {
        var m = month + delta
        var y = year
        while (m < 1) { m += 12; y-- }
        while (m > 12) { m -= 12; y++ }
        month = m; year = y
    }

    // Ketuk 1 = tanggal mulai, ketuk 2 = tanggal selesai. Ketuk lagi setelah rentang lengkap = mulai pilihan baru.
    fun tap(d: CalDate) {
        val s = start
        val e = end
        if (s == null || e != null) { start = d; end = null }
        else if (d < s) start = d
        else end = d
    }

    val rs = start
    val re = end
    val last = re ?: rs
    val summary = if (rs == null || last == null) "Belum ada tanggal dipilih" else {
        val n = (last.toEpochDay() - rs.toEpochDay() + 1).toInt()
        rangeLabel(rs, last) + " \u00B7 $n hari"
    }
    val hint = when {
        rs == null -> "Ketuk tanggal mulai."
        re == null -> "Ketuk tanggal selesai, atau langsung tekan Pilih untuk satu hari."
        else -> "Ketuk tanggal lain untuk mengubah rentang."
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.widthIn(max = 480.dp).fillMaxWidth(0.94f).wrapContentHeight(),
            shape = RoundedCornerShape(20.dp), color = Color.White,
        ) {
            Column {
                Row(
                    Modifier.fillMaxWidth().background(HeaderBrush).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NavCircle("\u2039") { shift(-1) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(title, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium)
                        Text(
                            "${MONTH_NAMES[month - 1]} $year", color = Color.White,
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                        )
                    }
                    NavCircle("\u203A") { shift(1) }
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(summary, color = MapsColors.Blue, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text(hint, style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                }
                Column(Modifier.padding(horizontal = 8.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        listOf("S", "S", "R", "K", "J", "S", "M").forEach {
                            Text(
                                it, Modifier.weight(1f), textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall, color = MapsColors.Muted,
                            )
                        }
                    }
                    val offset = CalDate(year, month, 1).dayOfWeek - 1 // minggu dimulai Senin
                    val cells = List<Int?>(offset) { null } + (1..daysInMonth(year, month)).toList()
                    cells.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth()) {
                            for (i in 0 until 7) {
                                Box(Modifier.weight(1f).height(42.dp), contentAlignment = Alignment.Center) {
                                    week.getOrNull(i)?.let { day ->
                                        RangeDayCell(CalDate(year, month, day), rs, re, todayDate) { tap(it) }
                                    }
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { year = todayDate.year; month = todayDate.month }) { Text("Bulan ini") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Batal") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = rs != null,
                        onClick = { if (rs != null) onPick(rs, re ?: rs) },
                        colors = ButtonDefaults.buttonColors(containerColor = MapsColors.Blue, contentColor = Color.White),
                    ) { Text("Pilih") }
                }
            }
        }
    }
}

@Composable
private fun RangeDayCell(d: CalDate, start: CalDate?, end: CalDate?, today: CalDate, onTap: (CalDate) -> Unit) {
    val isEdge = d == start || (end != null && d == end)
    val bandLeft = start != null && end != null && d > start && d <= end
    val bandRight = start != null && end != null && d >= start && d < end
    val textColor = when {
        isEdge -> Color.White
        d.dayOfWeek == 7 -> MapsColors.Red
        else -> MapsColors.Ink
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Row(Modifier.matchParentSize().padding(vertical = 3.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight().background(if (bandLeft) MapsColors.BlueLight else Color.Transparent))
            Box(Modifier.weight(1f).fillMaxHeight().background(if (bandRight) MapsColors.BlueLight else Color.Transparent))
        }
        Box(
            Modifier.size(36.dp).clip(CircleShape)
                .background(if (isEdge) MapsColors.Blue else Color.Transparent)
                .then(if (d == today && !isEdge) Modifier.border(1.5.dp, MapsColors.Blue, CircleShape) else Modifier)
                .clickable { onTap(d) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                d.day.toString(), fontSize = 13.sp, color = textColor,
                fontWeight = if (isEdge || d == today) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}

// ======================= Dialog jam (jam dinding) =======================
@Composable
internal fun ClockDialog(
    title: String, initial: String?, fallback: String, allowClear: Boolean = true,
    onDismiss: () -> Unit, onClear: () -> Unit, onPick: (String) -> Unit,
) {
    val base = initial ?: fallback
    val state = rememberTimePickerState(
        initialHour = base.take(2).toIntOrNull()?.coerceIn(0, 23) ?: 10,
        initialMinute = base.drop(3).take(2).toIntOrNull()?.coerceIn(0, 59) ?: 0,
        is24Hour = true,
    )
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(contentAlignment = Alignment.Center) {
            // Layar lebar: angka dan jam dinding berdampingan (lebih pendek). Layar sempit: atas-bawah.
            val wide = maxWidth >= 600.dp
            Surface(
                Modifier.widthIn(max = if (wide) 580.dp else 380.dp).fillMaxWidth(0.94f),
                shape = RoundedCornerShape(20.dp), color = Color.White,
            ) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                    TimePicker(
                        state = state,
                        layoutType = if (wide) TimePickerLayoutType.Horizontal else TimePickerLayoutType.Vertical,
                    )
                    if (initial != null && allowClear) TextButton(onClick = onClear) { Text("Kosongkan jam (sepanjang hari)") }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) { Text("Batal") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onPick(clock(state.hour, state.minute)) },
                            colors = ButtonDefaults.buttonColors(containerColor = MapsColors.Blue, contentColor = Color.White),
                        ) { Text("Pilih") }
                    }
                }
            }
        }
    }
}
