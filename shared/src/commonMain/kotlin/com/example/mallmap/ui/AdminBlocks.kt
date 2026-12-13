@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.mallmap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mallmap.data.*

// ======================= Kartu dan form blok tayang =======================

@Composable
internal fun blueChips() =
    FilterChipDefaults.filterChipColors(selectedContainerColor = MapsColors.Blue, selectedLabelColor = Color.White)

@Composable
private fun Pill(text: String, fg: Color, bg: Color) = Text(
    text,
    Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 3.dp),
    color = fg, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium,
)

@Composable
internal fun BlockCard(
    vt: Videotron, block: ScheduleBlock, allBlocks: List<ScheduleBlock>,
    onEdit: () -> Unit, onDelete: () -> Unit,
) {
    val todayIso = isoDate(today())
    fun duration(id: Int) = Repo.adContents.firstOrNull { it.id == id }?.durationSec ?: 0

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill("${block.start} \u2013 ${block.end}", MapsColors.BlueDark, MapsColors.BlueLight)
                Spacer(Modifier.width(8.dp))
                Text(daysLabel(block.days), Modifier.weight(1f), color = MapsColors.Blue, style = MaterialTheme.typography.labelLarge)
                EditDeleteMenu("Ubah blok", "Hapus blok", onEdit, onDelete)
            }
            block.schedules.forEachIndexed { i, s ->
                val ad = Repo.adContents.firstOrNull { it.id == s.adContentId } ?: return@forEachIndexed
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${i + 1}. ${ad.title} (${ad.advertiser.ifBlank { "-" }}, ${ad.durationLabel()})", Modifier.weight(1f, fill = false))
                        contractStatus(s.startDate, s.endDate, todayIso)?.let {
                            Pill(it, MapsColors.Red, MapsColors.RedLight)
                        }
                    }
                    Text(contractLabel(s.startDate, s.endDate), style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                    if (s.dailyTarget > 0) {
                        val spots = estimatedDailySpots(s.adContentId, allBlocks, vt.openAt, vt.closeAt, ::duration)
                        val short = s.dailyTarget - spots
                        Text(
                            "Perkiraan $spots dari ${s.dailyTarget} spot/hari" +
                                if (short > 0) " \u00B7 kurang $short" else " \u00B7 terpenuhi",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (short > 0) MapsColors.Red else MapsColors.Green,
                        )
                    }
                }
            }
            Text(
                "Satu putaran paling lama ${loopSeconds(block.schedules.map { duration(it.adContentId) })} dtk",
                style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
            )
        }
    }
}

@Composable
internal fun BlockFormDialog(videotronId: Int, old: ScheduleBlock?, onDismiss: () -> Unit, onSaved: () -> Unit) {
    var start by remember { mutableStateOf(old?.start ?: "08:00") }
    var end by remember { mutableStateOf(old?.end ?: "12:00") }
    var days by remember { mutableStateOf(old?.days ?: ALL_DAYS) }
    var items by remember {
        mutableStateOf(old?.schedules?.map { BlockItem(it.adContentId, it.startDate, it.endDate, it.dailyTarget) } ?: emptyList())
    }
    var pickingClock by remember { mutableIntStateOf(0) } // 1 = mulai, 2 = selesai
    var pickingDates by remember { mutableIntStateOf(0) } // id konten
    var error by remember { mutableStateOf<String?>(null) }
    val allDay = start == "00:00" && end == "23:59"

    fun update(id: Int, change: (BlockItem) -> BlockItem) {
        items = items.map { if (it.adContentId == id) change(it) else it }
        error = null
    }

    FormDialog(
        title = if (old == null) "Tambah Blok Tayang" else "Ubah Blok Tayang",
        error = error,
        onDismiss = onDismiss,
        onSave = {
            when {
                start == end -> error = "Jam mulai dan selesai tidak boleh sama"
                days.isEmpty() -> error = "Pilih minimal satu hari"
                items.isEmpty() -> error = "Pilih minimal satu konten untuk diputar"
                Repo.blockOverlaps(videotronId, start, end, days, old) -> error = "Jam bentrok dengan blok lain di videotron ini"
                else -> { Repo.saveBlock(videotronId, old, start, end, days, items); onSaved() }
            }
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PickerField("Jam mulai", start, "--:--", onClick = { pickingClock = 1 }, modifier = Modifier.weight(1f))
            PickerField("Jam selesai", end, "--:--", onClick = { pickingClock = 2 }, modifier = Modifier.weight(1f))
        }
        FilterChip(
            selected = allDay,
            onClick = {
                if (allDay) { start = "08:00"; end = "12:00" } else { start = "00:00"; end = "23:59" }
                error = null
            },
            label = { Text("24 jam") }, colors = blueChips(),
        )
        Text("Hari tayang", style = MaterialTheme.typography.labelMedium, color = MapsColors.Muted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DAY_SHORT.forEachIndexed { i, label ->
                val day = '1' + i
                FilterChip(
                    selected = day in days,
                    onClick = {
                        days = ALL_DAYS.filter { if (it == day) day !in days else it in days }
                        error = null
                    },
                    label = { Text(label) }, colors = blueChips(),
                )
            }
        }
        Text("Konten: ketuk untuk menambah atau membuang, angka = urutan putar", style = MaterialTheme.typography.labelMedium, color = MapsColors.Muted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Repo.adContents.forEach { a ->
                val idx = items.indexOfFirst { it.adContentId == a.id }
                FilterChip(
                    selected = idx >= 0,
                    onClick = {
                        items = if (idx >= 0) items.filter { it.adContentId != a.id } else items + BlockItem(a.id)
                        error = null
                    },
                    label = { Text((if (idx >= 0) "${idx + 1}. " else "") + "${a.title} (${a.durationLabel()})") },
                    colors = blueChips(),
                )
            }
        }
        items.forEach { item ->
            val ad = Repo.adContents.firstOrNull { it.id == item.adContentId } ?: return@forEach
            key(item.adContentId) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MapsColors.Canvas).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(ad.title, fontWeight = FontWeight.Bold)
                    PickerField(
                        label = "Masa kontrak (opsional)",
                        value = if (item.startDate.isBlank() && item.endDate.isBlank()) ""
                        else contractLabel(item.startDate, item.endDate),
                        placeholder = "Tanpa batas tanggal",
                        onClick = { pickingDates = item.adContentId },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (item.startDate.isNotBlank() || item.endDate.isNotBlank()) TextButton(
                        onClick = { update(item.adContentId) { it.copy(startDate = "", endDate = "") } },
                    ) { Text("Hapus batas tanggal") }
                    OutlinedTextField(
                        value = if (item.dailyTarget == 0) "" else "${item.dailyTarget}",
                        onValueChange = { text ->
                            val n = text.filter { it.isDigit() }.take(5).toIntOrNull() ?: 0
                            update(item.adContentId) { it.copy(dailyTarget = n) }
                        },
                        label = { Text("Target spot per hari (opsional)") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (pickingClock != 0) ClockDialog(
        if (pickingClock == 1) "Jam mulai" else "Jam selesai",
        initial = if (pickingClock == 1) start else end,
        fallback = "08:00", allowClear = false,
        onDismiss = { pickingClock = 0 },
        onClear = { pickingClock = 0 },
        onPick = { if (pickingClock == 1) start = it else end = it; pickingClock = 0; error = null },
    )
    if (pickingDates != 0) {
        val item = items.firstOrNull { it.adContentId == pickingDates }
        val now = today()
        val from = item?.let { parseIsoDate(it.startDate) } ?: now
        DateRangeDialog(
            initialStart = from,
            initialEnd = item?.let { parseIsoDate(it.endDate) } ?: from,
            todayDate = now,
            title = "Pilih masa kontrak",
            onDismiss = { pickingDates = 0 },
        ) { s, e ->
            update(pickingDates) { it.copy(startDate = isoDate(s), endDate = isoDate(e)) }
            pickingDates = 0
        }
    }
}
