package com.example.mallmap.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mallmap.data.Floor
import com.example.mallmap.data.Kiosk
import com.example.mallmap.data.MapNode
import com.example.mallmap.data.Repo
import com.example.mallmap.data.Venue

// ---------- Format tanggal ----------
const val NOW_DEFAULT = "2026-12-17 10:00"
private val dtRegex = Regex("""\d{4}-\d{2}-\d{2} \d{2}:\d{2}""")

/** Mengembalikan teks waktu bila formatnya "yyyy-MM-dd HH:mm", selain itu null. */
fun parseDateTime(s: String): String? = s.trim().takeIf { dtRegex.matches(it) }

fun parseTime(s: String): String? = s.trim().takeIf { Regex("([01]\\d|2[0-3]):[0-5]\\d").matches(it) }

/** Tambah jam (maksimal sampai jam 23 di hari yang sama). */
fun addHours(s: String, h: Int): String {
    val hour = (s.substring(11, 13).toInt() + h).coerceAtMost(23)
    return s.substring(0, 11) + hour.toString().padStart(2, '0') + s.substring(13)
}

// ---------- Kerangka layar ----------
/** Tidak null di halaman menu utama: tombol kiri atas membuka navigation drawer. */
val LocalMenu = staticCompositionLocalOf<(() -> Unit)?> { null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    fab: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    val menu = LocalMenu.current
                    if (menu != null) {
                        IconButton(onClick = menu) {
                            val color = MaterialTheme.colorScheme.onSurface
                            Canvas(Modifier.size(20.dp)) {
                                for (i in 1..3) drawLine(color, Offset(0f, size.height * i / 4), Offset(size.width, size.height * i / 4), 2.dp.toPx())
                            }
                        }
                    } else if (onBack != null) {
                        IconButton(onClick = onBack) { GlyphIcon(Glyph.Back, MaterialTheme.colorScheme.onSurface) }
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        floatingActionButton = fab,
        content = content,
    )
}

// ---------- Chip pilihan tunggal ----------
@Composable
fun <T> ChipRow(options: List<T>, selected: T?, label: (T) -> String, onSelect: (T) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { opt ->
            FilterChip(selected = opt == selected, onClick = { onSelect(opt) }, label = { Text(label(opt)) })
        }
    }
}

// ---------- Dialog form ----------
@Composable
fun FormDialog(
    title: String,
    error: String?,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                content()
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { Button(onClick = onSave) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

// ---------- Dialog konfirmasi (untuk hapus yang ikut menghapus data turunan) ----------
@Composable
fun ConfirmDialog(title: String, message: String, confirmLabel: String = "Hapus", onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel, color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

// ---------- Denah ----------
/**
 * Menggambar denah satu lantai: lorong (edge), venue (chip), kiosk (lingkaran merah), videotron (kotak),
 * dan garis rute bila ada. Koordinat data (px) diskalakan ke lebar layar.
 */
@Composable
fun MapCanvas(
    floor: Floor,
    kiosk: Kiosk?,
    modifier: Modifier = Modifier,
    route: List<MapNode> = emptyList(),
    highlightVenueId: Int? = null,
    onVenueClick: (Venue) -> Unit = {},
) {
    val corridor = MaterialTheme.colorScheme.outlineVariant
    val routeColor = MaterialTheme.colorScheme.primary
    val kioskColor = MaterialTheme.colorScheme.error
    val vtColor = MaterialTheme.colorScheme.tertiary
    val nodesById = Repo.nodesOfFloor(floor.id).associateBy { it.id }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .aspectRatio(floor.widthPx.toFloat() / floor.heightPx),
    ) {
        val s = maxWidth.value / floor.widthPx // dp per piksel denah

        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / floor.widthPx
            for (e in Repo.edgesOfFloor(floor.id)) {
                val a = nodesById[e.fromNodeId] ?: continue
                val b = nodesById[e.toNodeId] ?: continue
                drawLine(corridor, Offset(a.x * k, a.y * k), Offset(b.x * k, b.y * k), strokeWidth = 28f, cap = StrokeCap.Round)
            }
            for ((a, b) in route.zipWithNext()) {
                if (a.floorId == floor.id && b.floorId == floor.id) {
                    drawLine(routeColor, Offset(a.x * k, a.y * k), Offset(b.x * k, b.y * k), strokeWidth = 12f, cap = StrokeCap.Round)
                }
            }
            if (kiosk != null && kiosk.floorId == floor.id) {
                drawCircle(kioskColor, radius = 18f, center = Offset(kiosk.x * k, kiosk.y * k))
            }
            for (vt in Repo.videotrons.filter { it.floorId == floor.id }) {
                drawRect(vtColor, topLeft = Offset(vt.x * k - 14f, vt.y * k - 10f), size = Size(28f, 20f))
            }
        }

        for (v in Repo.venues.filter { it.floorId == floor.id }) {
            val selected = v.id == highlightVenueId
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .offset(x = (v.x * s).dp - 28.dp, y = (v.y * s).dp - 10.dp)
                    .clickable { onVenueClick(v) },
            ) {
                Text(
                    v.name,
                    fontSize = 9.sp,
                    maxLines = 1,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }
    }
}
