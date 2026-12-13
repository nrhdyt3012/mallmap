package com.example.mallmap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.mallmap.data.CalDate
import com.example.mallmap.data.Event
import com.example.mallmap.data.MONTH_NAMES
import com.example.mallmap.data.MONTH_SHORT
import com.example.mallmap.data.Repo
import com.example.mallmap.data.allVenueIds
import com.example.mallmap.data.daysInMonth
import com.example.mallmap.data.endDate
import com.example.mallmap.data.occursOn
import com.example.mallmap.data.startDate
import com.example.mallmap.data.timeLabelOrAllDay
import com.example.mallmap.data.today
import com.example.mallmap.data.allSiteIds
import com.example.mallmap.data.allVenueIds
import com.example.mallmap.data.timeLabelOrAllDay

private class EventPalette(val accent: Color, val soft: Color)

// Variasi warna tetap dalam keluarga biru/putih tema aplikasi.
private val EVENT_PALETTE = listOf(
    EventPalette(Color(0xFF1A73E8), Color(0xFFE8F0FE)),
    EventPalette(Color(0xFF0288D1), Color(0xFFE1F5FE)),
    EventPalette(Color(0xFF3949AB), Color(0xFFE8EAF6)),
    EventPalette(Color(0xFF00897B), Color(0xFFE0F2F1)),
    EventPalette(Color(0xFF7E57C2), Color(0xFFEDE7F6)),
    EventPalette(Color(0xFFF9AB00), Color(0xFFFEF7E0)),
)

private data class SiteFilter(val id: Int, val name: String)

/** Menu Event (semua tempat). Untuk event satu tempat dari denah, lihat [EventsScreen]. */
@Composable
fun AllEventsScreen(onVenue: (Int) -> Unit) {
    AppScaffold("Event") { pad -> EventsContent(pad, 0, onVenue) }
}

/** Event satu tempat, dibuka dari layar denah. Isinya sama dengan menu Event, dengan filter awal tempat itu. */
@Composable
fun EventsScreen(siteId: Int, onBack: () -> Unit, onVenue: (Int) -> Unit) {
    AppScaffold("Event", onBack) { pad -> EventsContent(pad, siteId, onVenue) }
}

@Composable
private fun EventsContent(pad: PaddingValues, initialSiteId: Int, onVenue: (Int) -> Unit) {
    val todayDate = remember { today() }
    var date by remember { mutableStateOf(todayDate) }
    var siteId by remember { mutableIntStateOf(initialSiteId) }
    var showCalendar by remember { mutableStateOf(false) }

    val inScope = Repo.events.filter { siteId == 0 || siteId in it.allSiteIds }
    val dayEvents = inScope.filter { it.occursOn(date) }.sortedBy { it.startAt }
    val next = inScope.mapNotNull { e -> e.startDate()?.takeIf { it > date }?.let { e to it } }.minByOrNull { it.second }
    val filters = listOf(SiteFilter(0, "Semua tempat")) + Repo.sites.map { SiteFilter(it.id, it.name) }

    Column(Modifier.padding(pad).fillMaxSize().background(MapsColors.Canvas)) {
        Column(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(MapsColors.Blue, MapsColors.BlueDark)))
                .padding(horizontal = 8.dp, vertical = 12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ArrowButton("\u2039") { date = date.plusDays(-1) }
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { showCalendar = true }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        if (date == todayDate) "Hari ini" else "Tanggal terpilih",
                        color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium,
                    )
                    Text(
                        date.label(), color = Color.White, style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    )
                    Text("Ketuk untuk membuka kalender", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                }
                ArrowButton("\u203A") { date = date.plusDays(1) }
            }
            if (date != todayDate) Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Kembali ke hari ini", color = MapsColors.BlueDark, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White).clickable { date = todayDate }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
        Box(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            ChipRow(filters, filters.firstOrNull { it.id == siteId }, { it.name }) { siteId = it.id }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (dayEvents.isEmpty()) item {
                Card(
                    Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                ) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Tidak ada event pada tanggal ini", fontWeight = FontWeight.Bold)
                        Text(
                            "Geser tanggal dengan tombol panah atau buka kalender.",
                            style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted, textAlign = TextAlign.Center,
                        )
                        next?.let { (e, d) ->
                            TextButton(onClick = { date = d }) { Text("Lompat ke ${d.shortLabel()}: ${e.title}") }
                        }
                    }
                }
            }
            items(dayEvents, key = { it.id }) { e ->
                EventCard(e, date, EVENT_PALETTE[e.id % EVENT_PALETTE.size], onVenue)
            }
        }
    }

    if (showCalendar) YearCalendarDialog(
        selected = date, today = todayDate,
        hasEvent = { d -> inScope.any { it.occursOn(d) } },
        onPick = { date = it; showCalendar = false },
        onDismiss = { showCalendar = false },
    )
}

@Composable
private fun ArrowButton(symbol: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(symbol, color = Color.White, fontSize = 28.sp) }
}

@Composable
private fun EventCard(e: Event, date: CalDate, palette: EventPalette, onVenue: (Int) -> Unit) {
    val venue = Repo.venue(e.venueId)
    val site = venue?.let { Repo.siteOfFloor(it.floorId) }
    val start = e.startDate()
    val end = e.endDate()
    val multiDay = start != null && end != null && start != end
    val pill = if (multiDay) "${start?.shortLabel()} \u2013 ${end?.shortLabel()}" else e.timeLabelOrAllDay()
    val extraVenues = e.allVenueIds.size - 1
    val place = if (venue == null) {
        // event tingkat tempat (tanpa venue/tenant tertentu)
        Repo.sites.filter { it.id in e.allSiteIds }.joinToString(", ") { it.name }
    } else {
        listOfNotNull(venue.name, Repo.floor(venue.floorId).name, site?.name).joinToString(" \u00B7 ") +
                if (extraVenues > 0) " \u00B7 +$extraVenues venue lain" else ""
    }
    Card(
        Modifier.fillMaxWidth(), // kartu event hanya informasi, tidak mengarah ke halaman lokasi
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(palette.accent))
            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    Modifier.width(56.dp).clip(RoundedCornerShape(14.dp)).background(palette.soft).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text((start ?: date).day.toString(), color = palette.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(MONTH_SHORT[((start ?: date).month - 1).coerceIn(0, 11)].uppercase(), color = palette.accent, style = MaterialTheme.typography.labelSmall)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        pill, color = palette.accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(palette.soft).padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                    Text(e.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (place.isNotBlank()) Text(place, style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                    if (e.description.isNotBlank()) Text(
                        e.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    AddToCalendarButton(e)
                }
            }
        }
    }
}

/** Kalender setahun penuh: geser tahun dengan panah, ketuk tanggal untuk memilih. Titik biru = ada event. */
@Composable
private fun YearCalendarDialog(
    selected: CalDate,
    today: CalDate,
    hasEvent: (CalDate) -> Boolean,
    onPick: (CalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    var year by remember { mutableIntStateOf(selected.year) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth(0.96f).fillMaxHeight(0.9f), shape = RoundedCornerShape(20.dp), color = Color.White) {
            Column {
                Row(
                    Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(MapsColors.Blue, MapsColors.BlueDark))).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArrowButton("\u2039") { year-- }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Pilih tanggal", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium)
                        Text("$year", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                    ArrowButton("\u203A") { year++ }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { onPick(today) }) { Text("Hari ini") }
                    TextButton(onClick = onDismiss) { Text("Tutup") }
                }
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val cols = when {
                        maxWidth >= 720.dp -> 3
                        maxWidth >= 460.dp -> 2
                        else -> 1
                    }
                    key(year, cols) {
                        val startRow = if (year == selected.year) (selected.month - 1) / cols else 0
                        val listState = rememberLazyListState(initialFirstVisibleItemIndex = startRow)
                        LazyColumn(
                            state = listState, contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            items((1..12).chunked(cols)) { months ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    months.forEach { m -> MonthGrid(year, m, selected, today, hasEvent, onPick, Modifier.weight(1f)) }
                                    repeat(cols - months.size) { Spacer(Modifier.weight(1f)) }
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
private fun MonthGrid(
    year: Int, month: Int, selected: CalDate, today: CalDate,
    hasEvent: (CalDate) -> Boolean, onPick: (CalDate) -> Unit, modifier: Modifier,
) {
    val offset = CalDate(year, month, 1).dayOfWeek - 1 // minggu dimulai Senin
    val cells = List<Int?>(offset) { null } + (1..daysInMonth(year, month)).toList()
    val current = selected.year == year && selected.month == month
    Column(modifier) {
        Text(
            MONTH_NAMES[month - 1], fontWeight = FontWeight.Bold,
            color = if (current) MapsColors.Blue else MapsColors.Ink, modifier = Modifier.padding(bottom = 4.dp),
        )
        Row(Modifier.fillMaxWidth()) {
            listOf("S", "S", "R", "K", "J", "S", "M").forEach {
                Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MapsColors.Muted)
            }
        }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                for (i in 0 until 7) {
                    Box(Modifier.weight(1f).height(34.dp), contentAlignment = Alignment.Center) {
                        week.getOrNull(i)?.let { day -> DayCell(CalDate(year, month, day), selected, today, hasEvent, onPick) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(d: CalDate, selected: CalDate, today: CalDate, hasEvent: (CalDate) -> Boolean, onPick: (CalDate) -> Unit) {
    val isSelected = d == selected
    val isToday = d == today
    val textColor = when {
        isSelected -> Color.White
        d.dayOfWeek == 7 -> MapsColors.Red
        else -> MapsColors.Ink
    }
    Box(
        Modifier.size(30.dp).clip(CircleShape)
            .background(if (isSelected) MapsColors.Blue else Color.Transparent)
            .then(if (isToday && !isSelected) Modifier.border(1.5.dp, MapsColors.Blue, CircleShape) else Modifier)
            .clickable { onPick(d) },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            d.day.toString(), fontSize = 12.sp, color = textColor,
            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
        )
        if (hasEvent(d)) Box(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).size(4.dp).clip(CircleShape)
                .background(if (isSelected) Color.White else MapsColors.Blue),
        )
    }
}