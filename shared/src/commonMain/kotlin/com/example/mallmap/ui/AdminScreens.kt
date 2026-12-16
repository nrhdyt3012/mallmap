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
        loginError = null
        if (validateEmail(email) != null || validatePassword(pass) != null) return
        Repo.login(email.trim(), pass) { message ->
            if (message == null) onSuccess() else loginError = message
        }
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
                    Text("Masuk", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Khusus admin dan superadmin",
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
                        enabled = !Repo.loading,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            if (Repo.loading) "Menghubungkan ke server..." else "Masuk",
                            fontWeight = FontWeight.SemiBold,
                        )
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
    onVideotron: () -> Unit, onUsers: () -> Unit,
) {
    AppScaffold("Dashboard", onBack) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().background(MapsColors.Canvas).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(MapsColors.Blue, MapsColors.BlueDark))).padding(20.dp),
            ) {
                Column {
                    Text("Halo, ${Repo.user?.name ?: "Admin"}", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
            if (Repo.user?.role == "superadmin") AdminMenuCard(
                Glyph.Lock, MapsColors.Blue, MapsColors.BlueLight, "Kelola Pengguna", "Akun admin dan kata sandi", onUsers,
            )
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

/**
 * Peta pemilih lokasi untuk form tempat:
 * - kotak cari dengan saran langsung saat mengetik (Photon/OSM), diurutkan dari yang terdekat dengan posisi
 *   pengguna; bila lokasi belum aktif dipakai pusat Surabaya;
 * - tombol "Lokasi saya";
 * - ketuk peta untuk memilih titik.
 * Hasil dikirim ke form sebagai "pick:lat|lng|nama|alamat".
 */
private fun pickerHtml(lat: Double, lng: Double, zoom: Int, hasMarker: Boolean): String =
    """<!DOCTYPE html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
${mapEngineHead()}
<style>html,body,#m{height:100%;margin:0}
#f{position:absolute;z-index:999;top:10px;left:10px;right:10px;font:14px sans-serif}
#q{box-sizing:border-box;width:100%;padding:10px 12px;border:1px solid #999;border-radius:8px;font:14px sans-serif}
#r{background:#fff;color:#111;border-radius:8px;margin-top:4px;max-height:45vh;overflow:auto;box-shadow:0 2px 8px #0004;display:none;padding:8px 12px}
#r div{padding:8px 0;border-bottom:1px solid #eee;cursor:pointer}#r b{display:block}#r small{color:#666}
#loc{position:absolute;z-index:999;right:10px;bottom:24px;padding:10px 12px;background:#fff;color:#111;border:1px solid #999;border-radius:8px;font:13px sans-serif}
#s{position:absolute;z-index:999;left:10px;bottom:24px;max-width:55%;background:#fff;color:#111;padding:6px 10px;border-radius:8px;font:12px sans-serif;display:none}</style>
<div id="m"></div>
<div id="f"><input id="q" placeholder="Cari tempat, mis. bandara" autocomplete="off"><div id="r"></div></div>
<div id="s"></div><button id="loc" onclick="locate()">Lokasi saya</button>
<script>
function g(i){return document.getElementById(i)}
function send(t){if(window.Android)Android.send(t);else if(window.webkit&&webkit.messageHandlers.app)webkit.messageHandlers.app.postMessage(t);else parent.postMessage(t,'*')}
${mapEngineJs()}
var pin,me,pos=null,seq=0,tm=null,
N='https://nominatim.openstreetmap.org/',PH='https://photon.komoot.io/api/',SBY=[-7.2575,112.7521];
function say(t){var s=g('s');s.textContent=t;s.style.display=t?'block':'none'}
function setPin(a,b){if(pin)pin.set(a,b);else pin=mkMarker(a,b)}
function dot(){if(!pos)return;if(me)me.set(pos[0],pos[1]);else me=mkMe(pos[0],pos[1])}
function ref(){return pos||SBY}
function km(a,b,c,d){var r=Math.PI/180,x=(c-a)*r,y=(d-b)*r,h=Math.sin(x/2)*Math.sin(x/2)+Math.cos(a*r)*Math.cos(c*r)*Math.sin(y/2)*Math.sin(y/2);return 12742*Math.asin(Math.sqrt(h))}
function choose(a,b,name,addr){setPin(a,b);viewTo(a,b,17);g('r').style.display='none';
send('pick:'+a+'|'+b+'|'+name.split('|').join(' ')+'|'+addr.split('|').join(' '))}
function place(d){if(!d||!d.lat)return;choose(+d.lat,+d.lon,d.name||d.display_name.split(',')[0],d.display_name)}
function pickAt(a,b){setPin(a,b);fetch(N+'reverse?format=jsonv2&lat='+a+'&lon='+b).then(function(r){return r.json()}).then(place).catch(function(){send('pick:'+a+'|'+b+'||')})}
function mapClick(a,b){g('r').style.display='none';pickAt(a,b)}
function label(p){return [p.street&&(p.street+(p.housenumber?' '+p.housenumber:'')),p.district,p.locality,p.city,p.state].filter(Boolean).join(', ')}
function search(){var v=g('q').value.trim(),r=g('r');if(v.length<2){r.style.display='none';return}
var n=++seq,c=ref();
fetch(PH+'?q='+encodeURIComponent(v)+'&limit=10&lat='+c[0]+'&lon='+c[1]).then(function(x){return x.json()}).then(function(d){if(n!=seq)return;
var rows=(d.features||[]).map(function(f){var p=f.properties,co=f.geometry.coordinates;return{n:p.name||p.street||v,s:label(p),a:co[1],b:co[0],k:km(c[0],c[1],co[1],co[0])}}).sort(function(x,y){return x.k-y.k}).slice(0,6);
r.textContent='';r.style.display='block';
if(!rows.length){r.textContent='Tidak ditemukan';return}
rows.forEach(function(o){var e=document.createElement('div'),bb=document.createElement('b'),sm=document.createElement('small');
bb.textContent=o.n;sm.textContent=(o.k<1?'kurang dari 1':Math.round(o.k))+' km'+(o.s?' - '+o.s:'');e.appendChild(bb);e.appendChild(sm);
e.onclick=function(){g('q').value=o.n;choose(o.a,o.b,o.n,[o.n,o.s].filter(Boolean).join(', '))};r.appendChild(e)})
}).catch(function(){if(n==seq){r.textContent='Pencarian gagal';r.style.display='block'}})}
g('q').oninput=function(){clearTimeout(tm);tm=setTimeout(search,300)};
g('q').onkeydown=function(e){if(e.key==='Enter'){var f=g('r').firstChild;if(f&&f.onclick)f.onclick()}};
function locate(){if(!navigator.geolocation)return say('Lokasi tidak didukung perangkat ini');say('Mencari lokasi...');
navigator.geolocation.getCurrentPosition(function(x){say('');pos=[x.coords.latitude,x.coords.longitude];dot();viewTo(pos[0],pos[1],17);pickAt(pos[0],pos[1])},
function(){say('Lokasi tidak tersedia. Izinkan akses lokasi.')},{enableHighAccuracy:true,timeout:15000})}
function start(){createMap([$lat,$lng],$zoom);onClickMap(mapClick);${if (hasMarker) "setPin($lat,$lng);" else ""}
if(navigator.geolocation)navigator.geolocation.getCurrentPosition(function(x){pos=[x.coords.latitude,x.coords.longitude];dot()},function(){},{timeout:8000});}
bootMap(start);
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

// ======================= Jadwal tayang videotron =======================
@Composable
internal fun AdFormDialog(initial: AdContent, serverError: String?, onDismiss: () -> Unit, onSave: (AdContent) -> Unit) {
    var startDate by remember { mutableStateOf(initial.startDate) }
    var endDate by remember { mutableStateOf(initial.endDate) }
    var pickingDates by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf(initial.title) }
    var advertiser by remember { mutableStateOf(initial.advertiser) }
    var url by remember { mutableStateOf(initial.videoUrl) }
    var duration by remember { mutableStateOf(initial.durationSec.toString()) }
    var image by remember { mutableStateOf(initial.isImage) }
    var error by remember { mutableStateOf<String?>(null) }
    val kind = mediaKindOf(url, image)
    FormDialog(if (initial.id == 0) "Tambah Konten" else "Ubah Konten", error ?: serverError, onDismiss, onSave = {
        val d = duration.toIntOrNull()
        when {
            title.isBlank() || !url.trim().startsWith("https://") -> error = "Isi judul dan link https"
            d == null || d < 1 || d > MAX_PLAY_SECONDS -> error = "Durasi harus 1 sampai $MAX_PLAY_SECONDS detik"
            else -> onSave(initial.copy(title = title.trim(), advertiser = advertiser.trim(), videoUrl = url.trim(), durationSec = d, isImage = image, startDate = startDate, endDate = endDate))
        }
    }) {
        OutlinedTextField(title, { title = it }, label = { Text("Judul") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(advertiser, { advertiser = it }, label = { Text("Pengiklan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            url, { url = it }, label = { Text("Link konten (YouTube, mp4, mp3, foto)") },
            supportingText = { Text(if (url.isBlank()) "Tempel link YouTube, file mp4/mp3, atau gambar" else "Terdeteksi: ${kind.label}") },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(image, { image = it })
            Text("  Paksa sebagai foto (bila link foto tanpa ekstensi)", style = MaterialTheme.typography.bodySmall)
        }
        OutlinedTextField(
            duration, { duration = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            label = { Text(if (kind == MediaKind.IMAGE) "Durasi tampil foto (detik)" else "Batas maksimal tayang (detik)") },
            supportingText = {
                Text(if (kind == MediaKind.IMAGE) "Foto ditampilkan selama ini" else "Diputar sampai selesai, paling lama sebanyak ini (maks. $MAX_PLAY_SECONDS)")
            },
        )
        PickerField(
            label = "Masa kontrak (opsional)",
            value = if (startDate.isBlank() && endDate.isBlank()) "" else contractLabel(startDate, endDate),
            placeholder = "Tanpa batas tanggal",
            onClick = { pickingDates = true },
            modifier = Modifier.fillMaxWidth(),
        )
        if (startDate.isNotBlank() || endDate.isNotBlank()) TextButton(onClick = { startDate = ""; endDate = "" }) {
            Text("Hapus batas tanggal")
        }
    }

    if (pickingDates) {
        val now = today()
        val from = parseIsoDate(startDate) ?: now
        DateRangeDialog(
            initialStart = from,
            initialEnd = parseIsoDate(endDate) ?: from,
            todayDate = now,
            title = "Pilih masa kontrak",
            onDismiss = { pickingDates = false },
        ) { s, e -> startDate = isoDate(s); endDate = isoDate(e); pickingDates = false }
    }
}
