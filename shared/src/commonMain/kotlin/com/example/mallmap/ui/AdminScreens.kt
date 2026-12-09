package com.example.mallmap.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.mallmap.data.*

// ======================= Komponen bersama =======================
@Composable
private fun SoftCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MapsColors.Line),
        content = content,
    )
}

@Composable
private fun GlyphBadge(glyph: Glyph, tint: Color, background: Color, size: Int = 44) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        GlyphIcon(glyph, tint, Modifier.size((size / 2).dp))
    }
}

private val SITE_TYPES = listOf(
    "mall" to "Mal", "hospital" to "Rumah sakit", "campus" to "Kampus",
    "airport" to "Bandara", "station" to "Stasiun", "other" to "Lainnya",
)
private fun siteTypeLabel(type: String) = SITE_TYPES.firstOrNull { it.first == type }?.second ?: type

// ======================= Login =======================
/** Latar bergaya peta: taman, sungai, dan jalan. */
@Composable
private fun MapBackdrop(modifier: Modifier) {
    Canvas(modifier.background(Color(0xFFF3F0EA))) {
        val w = size.width
        val h = size.height
        val road = 14.dp.toPx()
        drawRect(Color(0xFFCDE8CC), Offset(w * 0.04f, h * 0.06f), Size(w * 0.32f, h * 0.18f))
        drawRect(Color(0xFFCDE8CC), Offset(w * 0.6f, h * 0.74f), Size(w * 0.36f, h * 0.2f))
        drawLine(Color(0xFFAEDCF5), Offset(-w * 0.05f, h * 0.58f), Offset(w * 1.05f, h * 0.36f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
        fun street(a: Offset, b: Offset, width: Float) {
            drawLine(Color(0xFFE0DCD3), a, b, strokeWidth = width + 4.dp.toPx(), cap = StrokeCap.Round)
            drawLine(Color.White, a, b, strokeWidth = width, cap = StrokeCap.Round)
        }
        street(Offset(0f, h * 0.3f), Offset(w, h * 0.3f), road)
        street(Offset(0f, h * 0.82f), Offset(w, h * 0.82f), road)
        street(Offset(w * 0.28f, 0f), Offset(w * 0.28f, h), road)
        street(Offset(w * 0.74f, 0f), Offset(w * 0.74f, h), road)
        street(Offset(0f, h * 0.95f), Offset(w, h * 0.1f), road * 0.7f)
    }
}

@Composable
fun AdminLoginScreen(onBack: () -> Unit, onSuccess: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var emailTouched by remember { mutableStateOf(false) }
    var passTouched by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }

    val emailErr = if (emailTouched || submitted) validateEmail(email) else null
    val passErr = if (passTouched || submitted) validatePassword(pass) else null

    fun submit() {
        submitted = true
        if (validateEmail(email) != null || validatePassword(pass) != null) return
        if (email.trim().equals(Repo.DEMO_ADMIN_EMAIL, ignoreCase = true) && pass == Repo.DEMO_ADMIN_PASSWORD) onSuccess()
        else loginError = "Email atau kata sandi salah"
    }

    Box(Modifier.fillMaxSize()) {
        MapBackdrop(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Card(
                Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            ) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlyphBadge(Glyph.Pin, Color.White, MapsColors.Blue, size = 64)
                    Text("Masuk Admin", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Kelola tempat, venue, event, dan jadwal videotron",
                        style = MaterialTheme.typography.bodyMedium, color = MapsColors.Muted,
                    )
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; loginError = null },
                        label = { Text("Email") },
                        singleLine = true,
                        leadingIcon = { GlyphIcon(Glyph.Mail, MapsColors.Muted, Modifier.size(22.dp)) },
                        isError = emailErr != null,
                        supportingText = { Text(emailErr ?: "Contoh: nama@gmail.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused && email.isNotEmpty()) emailTouched = true },
                    )
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it; loginError = null },
                        label = { Text("Kata sandi") },
                        singleLine = true,
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        leadingIcon = { GlyphIcon(Glyph.Lock, MapsColors.Muted, Modifier.size(22.dp)) },
                        trailingIcon = {
                            IconButton(onClick = { showPass = !showPass }) {
                                // Mata terbuka = sandi tersembunyi (ketuk untuk melihat); mata dicoret = sandi terlihat.
                                GlyphIcon(if (showPass) Glyph.EyeOff else Glyph.Eye, MapsColors.Muted, Modifier.size(22.dp))
                            }
                        },
                        isError = passErr != null,
                        supportingText = { Text(passErr ?: "Minimal $MIN_PASSWORD_LENGTH karakter") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused && pass.isNotEmpty()) passTouched = true },
                    )
                    loginError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    Button(
                        onClick = { submit() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Masuk", fontWeight = FontWeight.SemiBold) }
                    TextButton(onClick = { email = Repo.DEMO_ADMIN_EMAIL; pass = Repo.DEMO_ADMIN_PASSWORD; loginError = null }) {
                        Text("Isi akun demo (${Repo.DEMO_ADMIN_EMAIL})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Surface(
            shape = CircleShape, color = Color.White, shadowElevation = 4.dp,
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp).size(44.dp),
        ) {
            IconButton(onClick = onBack) { GlyphIcon(Glyph.Back, MapsColors.Ink) }
        }
    }
}

// ======================= Dashboard =======================
@Composable
fun AdminDashboardScreen(
    onBack: () -> Unit, onSites: () -> Unit, onVenues: () -> Unit, onEvents: () -> Unit,
    onVideotron: () -> Unit, onLogout: () -> Unit,
) {
    AppScaffold("Dashboard Admin", onBack) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().background(MapsColors.Canvas).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(MapsColors.Blue, MapsColors.BlueDark))).padding(20.dp),
            ) {
                Column {
                    Text("Halo, Admin", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Ringkasan data Interactive Mapping", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Stat(Repo.sites.size, "Tempat")
                        Stat(Repo.venues.size, "Venue")
                        Stat(Repo.events.size, "Event")
                        Stat(Repo.videotrons.size, "Videotron")
                    }
                }
            }
            AdminMenuCard(
                Glyph.Pin, MapsColors.Blue, MapsColors.BlueLight, "Kelola Tempat / Situs",
                "${Repo.sites.size} tempat, ${Repo.floors.size} lantai", onSites,
            )
            AdminMenuCard(
                Glyph.Store, MapsColors.Green, MapsColors.GreenLight, "Kelola Venue",
                "${Repo.venues.size} venue di dalam tempat/situs", onVenues,
            )
            AdminMenuCard(
                Glyph.Calendar, Color(0xFFB06000), MapsColors.YellowLight, "Kelola Event",
                "${Repo.events.size} event terdaftar", onEvents,
            )
            AdminMenuCard(
                Glyph.Tv, Color(0xFF8430CE), Color(0xFFF3E8FD), "Kelola Jadwal Tayang Videotron",
                "${Repo.videotrons.size} videotron, ${Repo.videotrons.sumOf { Repo.blocksOf(it.id).size }} blok tayang", onVideotron,
            )
            AdminMenuCard(Glyph.Logout, MapsColors.Red, MapsColors.RedLight, "Keluar", "Akhiri sesi admin", onLogout)
        }
    }
}

@Composable
private fun Stat(value: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun AdminMenuCard(glyph: Glyph, tint: Color, container: Color, title: String, subtitle: String, onClick: () -> Unit) {
    SoftCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            GlyphBadge(glyph, tint, container)
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
            }
            GlyphIcon(Glyph.Chevron, MapsColors.Muted, Modifier.size(20.dp))
        }
    }
}

// ======================= Tempat / Situs =======================
@Composable
fun AdminSitesScreen(onBack: () -> Unit, onEditSite: (Int) -> Unit) {
    var toDelete by remember { mutableStateOf<Site?>(null) }
    AppScaffold(
        "Kelola Tempat / Situs", onBack,
        fab = { FloatingActionButton(onClick = { onEditSite(0) }) { GlyphIcon(Glyph.Plus, Color.White) } },
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize().background(MapsColors.Canvas),
            contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (Repo.sites.isEmpty()) item { Text("Belum ada tempat. Ketuk + untuk menambah.", color = MapsColors.Muted) }
            items(Repo.sites.toList()) { site -> SiteCard(site, onEdit = { onEditSite(site.id) }, onDelete = { toDelete = site }) }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
    toDelete?.let { site ->
        ConfirmDialog(
            "Hapus tempat?",
            "${site.name} beserta semua lantai, venue, event, dan videotron di dalamnya akan ikut terhapus.",
            onDismiss = { toDelete = null },
        ) { Repo.deleteSite(site.id); toDelete = null }
    }
}

@Composable
private fun SiteCard(site: Site, onEdit: () -> Unit, onDelete: () -> Unit) {
    val floors = Repo.floorsOf(site.id)
    var floorId by remember(site.id) { mutableIntStateOf(floors.firstOrNull()?.id ?: 0) }
    val floor = floors.firstOrNull { it.id == floorId } ?: floors.firstOrNull()
    var floorToDelete by remember { mutableStateOf<Floor?>(null) }

    SoftCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlyphBadge(Glyph.Pin, MapsColors.Blue, MapsColors.BlueLight)
                Column(Modifier.weight(1f)) {
                    Text(site.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text("${siteTypeLabel(site.type)} - ${site.address}", style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                }
            }
            HorizontalDivider(color = MapsColors.Line)
            Text("Lantai", style = MaterialTheme.typography.labelMedium)
            if (floors.isEmpty()) Text("Belum ada lantai. Ketuk + Lantai.", style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
            else ChipRow(floors, floor, { it.name }) { floorId = it.id }

            floor?.let { f ->
                val boards = Repo.videotrons.filter { it.floorId == f.id }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${Repo.venues.count { it.floorId == f.id }} venue, ${boards.size} videotron",
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { floorToDelete = f }) { Text("Hapus lantai", color = MaterialTheme.colorScheme.error) }
                }
                boards.forEach { vt ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlyphIcon(Glyph.Tv, MapsColors.Muted, Modifier.size(20.dp))
                        Text(vt.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { Repo.deleteVideotron(vt.id) }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { Repo.addFloor(site.id); floorId = Repo.floorsOf(site.id).last().id }) { Text("+ Lantai") }
                if (floor != null) OutlinedButton(onClick = { Repo.addVideotron(floor.id) }) { Text("+ Videotron") }
            }
            HorizontalDivider(color = MapsColors.Line)
            Row {
                TextButton(onClick = onEdit) { Text("Ubah tempat") }
                TextButton(onClick = onDelete) { Text("Hapus tempat", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    floorToDelete?.let { f ->
        ConfirmDialog(
            "Hapus lantai?", "${f.name} beserta venue dan videotron di lantai ini akan ikut terhapus.",
            onDismiss = { floorToDelete = null },
        ) { Repo.deleteFloor(f.id); floorToDelete = null }
    }
}

/** Peta pemilih lokasi: ketuk peta atau cari nama tempat, lalu koordinat/nama/alamat dikirim ke form. */
private fun pickerHtml(lat: Double, lng: Double, zoom: Int, hasMarker: Boolean): String =
    """<!DOCTYPE html><meta name="viewport" content="width=device-width,initial-scale=1">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<style>html,body,#m{height:100%;margin:0}#f{position:absolute;z-index:999;top:10px;left:10px;right:10px;display:flex;gap:4px}#q{flex:1;min-width:0;padding:10px;border:1px solid #999;border-radius:8px;font:14px sans-serif}#f button{padding:10px 14px;background:#1a73e8;color:#fff;border:0;border-radius:8px}</style>
<div id="m"></div><form id="f" onsubmit="find();return false"><input id="q" placeholder="Cari tempat, mis. RS Soetomo"><button>Cari</button></form>
<script>
function send(t){if(window.Android)Android.send(t);else if(window.webkit&&webkit.messageHandlers.app)webkit.messageHandlers.app.postMessage(t);else parent.postMessage(t,'*')}
var map=L.map('m').setView([$lat,$lng],$zoom),pin,N='https://nominatim.openstreetmap.org/';
L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'&copy; OpenStreetMap'}).addTo(map);
function setPin(a,b){if(pin)pin.setLatLng([a,b]);else pin=L.marker([a,b]).addTo(map)}
function place(d){if(!d.lat)return;var a=+d.lat,b=+d.lon;setPin(a,b);map.setView([a,b],17);
send('pick:'+a+'|'+b+'|'+(d.name||d.display_name.split(',')[0]).split('|').join(' ')+'|'+d.display_name.split('|').join(' '))}
function find(){fetch(N+'search?format=jsonv2&limit=1&q='+encodeURIComponent(document.getElementById('q').value)).then(r=>r.json()).then(d=>{if(d[0])place(d[0])}).catch(()=>{})}
map.on('click',function(e){setPin(e.latlng.lat,e.latlng.lng);
fetch(N+'reverse?format=jsonv2&lat='+e.latlng.lat+'&lon='+e.latlng.lng).then(r=>r.json()).then(place).catch(()=>send('pick:'+e.latlng.lat+'|'+e.latlng.lng+'||'))});
${if (hasMarker) "setPin($lat,$lng);" else ""}
</script>"""

@Composable
fun AdminSiteFormScreen(siteId: Int, onBack: () -> Unit, onDone: () -> Unit) {
    val initial = remember { Repo.sites.firstOrNull { it.id == siteId } ?: Site(0, "", "mall", "", -7.2575, 112.7521) }
    val isNew = initial.id == 0
    var name by remember { mutableStateOf(initial.name) }
    var address by remember { mutableStateOf(initial.address) }
    var type by remember { mutableStateOf(initial.type) }
    var lat by remember { mutableStateOf(if (isNew) "" else initial.lat.toString()) }
    var lng by remember { mutableStateOf(if (isNew) "" else initial.lng.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    val html = remember { pickerHtml(initial.lat, initial.lng, if (isNew) 12 else 16, !isNew) }
    val onMessage: (String) -> Unit = remember {
        { m ->
            if (m.startsWith("pick:")) {
                val p = m.removePrefix("pick:").split("|", limit = 4)
                if (p.size == 4) {
                    lat = p[0]; lng = p[1]
                    if (name.isBlank() && p[2].isNotBlank()) name = p[2]
                    if (p[3].isNotBlank()) address = p[3]
                    error = null
                }
            }
        }
    }

    fun save() {
        val la = validateLatitude(lat)
        val ln = validateLongitude(lng)
        when {
            name.isBlank() -> error = "Nama tempat wajib diisi"
            la == null || ln == null -> error = "Pilih lokasi di peta atau isi koordinat yang valid"
            else -> {
                Repo.saveSite(initial.copy(name = name.trim(), type = type, address = address.trim(), lat = la, lng = ln))
                onDone()
            }
        }
    }

    val map: @Composable (Modifier) -> Unit = { HtmlView(html, it, onMessage) }
    val form: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ketuk peta atau cari nama tempat. Nama, alamat, dan koordinat terisi otomatis.", style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
            OutlinedTextField(name, { name = it }, label = { Text("Nama tempat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Jenis tempat", style = MaterialTheme.typography.labelMedium)
            ChipRow(SITE_TYPES, SITE_TYPES.firstOrNull { it.first == type }, { it.second }) { type = it.first }
            OutlinedTextField(address, { address = it }, label = { Text("Alamat") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(lat, { lat = it }, label = { Text("Lintang") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(lng, { lng = it }, label = { Text("Bujur") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(onClick = { save() }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                Text(if (isNew) "Simpan tempat" else "Simpan perubahan")
            }
        }
    }
    AppScaffold(if (isNew) "Tambah Tempat" else "Ubah Tempat", onBack) { pad ->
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
}

// ======================= Venue =======================
@Composable
fun AdminVenuesScreen(onBack: () -> Unit) {
    var siteId by remember { mutableIntStateOf(Repo.sites.firstOrNull()?.id ?: 0) }
    var form by remember { mutableStateOf<Venue?>(null) }
    val floors = Repo.floorsOf(siteId)
    val venues = Repo.venuesOfSite(siteId)
    AppScaffold(
        "Kelola Venue", onBack,
        fab = {
            if (floors.isNotEmpty()) FloatingActionButton(onClick = {
                val f = floors.first()
                form = Venue(0, f.id, Repo.categories.first().id, Repo.nodesOfFloor(f.id).first().id, "", "", 0f, 0f, "left", false)
            }) { GlyphIcon(Glyph.Plus, Color.White) }
        },
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize().background(MapsColors.Canvas),
            contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text("Venue berada di dalam tempat/situs. Pilih tempatnya:", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                ChipRow(Repo.sites.toList(), Repo.sites.firstOrNull { it.id == siteId }, { it.name }) { siteId = it.id }
            }
            if (floors.isEmpty()) item { Text("Tempat ini belum punya lantai. Tambahkan dulu di Kelola Tempat / Situs.", color = MapsColors.Muted) }
            else if (venues.isEmpty()) item { Text("Belum ada venue di tempat ini. Ketuk + untuk menambah.", color = MapsColors.Muted) }
            items(venues) { v ->
                SoftCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(v.name, fontWeight = FontWeight.Bold)
                            Text(
                                "${Repo.floor(v.floorId).name} - ${Repo.category(v.categoryId)?.name ?: "-"}",
                                style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                            )
                        }
                        TextButton(onClick = { form = v }) { Text("Ubah") }
                        TextButton(onClick = { Repo.deleteVenue(v.id) }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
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
    val siteFloors = Repo.floorsOf(Repo.siteOfFloor(initial.floorId).id)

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
        ChipRow(siteFloors, siteFloors.firstOrNull { it.id == floorId }, { it.name }) {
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
            }) { GlyphIcon(Glyph.Plus, Color.White) }
        },
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize().background(MapsColors.Canvas),
            contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(Repo.events.sortedBy { it.startAt }) { e ->
                SoftCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.title, fontWeight = FontWeight.Bold)
                            Text("${Repo.venue(e.venueId)?.name ?: "-"} - ${e.startAt}", style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                        }
                        TextButton(onClick = { form = e }) { Text("Ubah") }
                        TextButton(onClick = { Repo.deleteEvent(e.id) }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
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
            // Event memakai tanggal + jam (yyyy-MM-dd HH:mm), bukan jam saja seperti jadwal videotron.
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

// ======================= Jadwal tayang videotron =======================
private class BlockEdit(val old: ScheduleBlock?)

@Composable
fun AdminVideotronScreen(onBack: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var vtId by remember { mutableIntStateOf(Repo.videotrons.firstOrNull()?.id ?: 0) }
    var blockForm by remember { mutableStateOf<BlockEdit?>(null) }
    var adForm by remember { mutableStateOf<AdContent?>(null) }
    var adToDelete by remember { mutableStateOf<AdContent?>(null) }

    AppScaffold("Jadwal Tayang Videotron", onBack) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().background(MapsColors.Canvas)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Jadwal Tayang") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Pustaka Konten") })
            }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tab == 0) {
                    item {
                        if (Repo.videotrons.isEmpty()) Text("Belum ada videotron. Tambahkan di Kelola Tempat / Situs.", color = MapsColors.Muted)
                        else ChipRow(Repo.videotrons.toList(), Repo.videotrons.firstOrNull { it.id == vtId }, { it.name }) { vtId = it.id }
                    }
                    item {
                        Text(
                            "Seperti jadwal acara TV: tiap blok punya jam tayang, dan playlist di dalamnya diputar berulang setiap hari selama jam itu.",
                            style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                        )
                    }
                    item {
                        Button(
                            enabled = vtId != 0 && Repo.adContents.isNotEmpty(),
                            onClick = { blockForm = BlockEdit(null) },
                        ) { Text("+ Tambah blok tayang") }
                        if (Repo.adContents.isEmpty()) Text("Tambahkan konten dulu di tab Pustaka Konten.", style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                    }
                    val blocks = Repo.blocksOf(vtId)
                    if (blocks.isEmpty() && vtId != 0) item { Text("Belum ada jadwal untuk videotron ini.", color = MapsColors.Muted) }
                    items(blocks) { b ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.width(52.dp).padding(top = 12.dp)) {
                                Text(b.start, fontWeight = FontWeight.Bold, color = MapsColors.Blue)
                                Text(b.end, style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                            }
                            SoftCard(Modifier.weight(1f)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    val ads = b.schedules.mapNotNull { s -> Repo.adContents.firstOrNull { it.id == s.adContentId } }
                                    ads.forEachIndexed { i, a ->
                                        Text("${i + 1}. ${a.title} (${a.advertiser.ifBlank { "-" }}, ${a.durationSec} dtk)")
                                    }
                                    Text(
                                        "Satu putaran ${loopSeconds(ads.map { it.durationSec })} dtk, berulang sampai ${b.end}",
                                        style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                                    )
                                    Row {
                                        TextButton(onClick = { blockForm = BlockEdit(b) }) { Text("Ubah") }
                                        TextButton(onClick = { Repo.deleteBlock(b) }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item { Button(onClick = { adForm = AdContent(0, "", "", 10) }) { Text("+ Tambah video/foto") } }
                    items(Repo.adContents.toList()) { a ->
                        SoftCard(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(a.title, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${a.advertiser.ifBlank { "-" }} - ${if (a.isImage) "foto" else "video"} - ${a.durationSec} dtk",
                                        style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted,
                                    )
                                }
                                TextButton(onClick = { adForm = a }) { Text("Ubah") }
                                TextButton(onClick = { adToDelete = a }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }
    blockForm?.let { edit ->
        BlockFormDialog(vtId, edit.old, onDismiss = { blockForm = null }) { blockForm = null }
    }
    adForm?.let { AdFormDialog(it, onDismiss = { adForm = null }) { saved -> Repo.saveAd(saved); adForm = null } }
    adToDelete?.let { a ->
        ConfirmDialog(
            "Hapus konten?", "${a.title} juga akan dihapus dari semua jadwal tayang.",
            onDismiss = { adToDelete = null },
        ) { Repo.deleteAd(a.id); adToDelete = null }
    }
}

@Composable
private fun AdFormDialog(initial: AdContent, onDismiss: () -> Unit, onSave: (AdContent) -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var advertiser by remember { mutableStateOf(initial.advertiser) }
    var url by remember { mutableStateOf(initial.videoUrl) }
    var duration by remember { mutableStateOf(initial.durationSec.toString()) }
    var image by remember { mutableStateOf(initial.isImage) }
    var error by remember { mutableStateOf<String?>(null) }
    FormDialog(if (initial.id == 0) "Tambah Konten" else "Ubah Konten", error, onDismiss, onSave = {
        val d = duration.toIntOrNull()
        if (title.isBlank() || !url.trim().startsWith("https://") || d == null || d < 1) error = "Isi judul, link https, dan durasi"
        else onSave(initial.copy(title = title.trim(), advertiser = advertiser.trim(), videoUrl = url.trim(), durationSec = d, isImage = image))
    }) {
        OutlinedTextField(title, { title = it }, label = { Text("Judul") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(advertiser, { advertiser = it }, label = { Text("Pengiklan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ChipRow(listOf(false, true), image, { if (it) "Foto" else "Video" }) { image = it }
        OutlinedTextField(url, { url = it }, label = { Text("Link file (mp4/jpg/png)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(duration, { duration = it }, label = { Text("Durasi tayang (detik)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun BlockFormDialog(videotronId: Int, old: ScheduleBlock?, onDismiss: () -> Unit, onSaved: () -> Unit) {
    var start by remember { mutableStateOf(old?.start ?: "08:00") }
    var end by remember { mutableStateOf(old?.end ?: "12:00") }
    var selected by remember { mutableStateOf(old?.schedules?.map { it.adContentId } ?: emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    FormDialog(
        title = if (old == null) "Tambah Blok Tayang" else "Ubah Blok Tayang",
        error = error,
        onDismiss = onDismiss,
        onSave = {
            val s = parseTime(start)
            val e = parseTime(end)
            when {
                s == null || e == null -> error = "Format jam: HH:mm (contoh 07:00)"
                s == e -> error = "Jam mulai dan selesai tidak boleh sama"
                selected.isEmpty() -> error = "Pilih minimal satu konten untuk diputar"
                Repo.blockOverlaps(videotronId, s, e, old) -> error = "Jam bentrok dengan blok lain di videotron ini"
                else -> { Repo.saveBlock(videotronId, old, s, e, selected); onSaved() }
            }
        },
    ) {
        OutlinedTextField(start, { start = it }, label = { Text("Jam mulai (HH:mm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(end, { end = it }, label = { Text("Jam selesai (HH:mm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Playlist: ketuk konten untuk menambah/membuang, angka = urutan putar", style = MaterialTheme.typography.labelMedium)
        Repo.adContents.forEach { a ->
            val idx = selected.indexOf(a.id)
            FilterChip(
                selected = idx >= 0,
                onClick = { selected = if (idx >= 0) selected - a.id else selected + a.id },
                label = { Text((if (idx >= 0) "${idx + 1}. " else "") + "${a.title} (${a.durationSec} dtk)") },
            )
        }
        Text(
            "Satu putaran playlist: ${loopSeconds(selected.mapNotNull { id -> Repo.adContents.firstOrNull { it.id == id }?.durationSec })} dtk",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
