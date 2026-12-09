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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mallmap.data.BLOCK_GRACE_SECONDS
import com.example.mallmap.data.MediaKind
import com.example.mallmap.data.Repo
import com.example.mallmap.data.ScheduleBlock
import com.example.mallmap.data.Videotron
import com.example.mallmap.data.mediaKindOf
import com.example.mallmap.data.youtubeId

internal fun js(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("<", "\\x3c").replace("\n", " ") + "\""

private fun mapHtml(): String {
    val sites = Repo.sites.joinToString(",") { "[${it.id},${it.lat},${it.lng},${js(it.name)},${js(it.address)}]" }
    return """<!DOCTYPE html><meta name="viewport" content="width=device-width,initial-scale=1">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<style>html,body,#m{height:100%;margin:0}#f{position:absolute;z-index:999;top:10px;left:50px;display:flex;gap:4px}#f input,#f button{position:static;padding:8px}#c{position:absolute;z-index:999;left:8px;bottom:24px;max-width:65%;background:#fff;color:#111;padding:10px;border-radius:8px;white-space:pre-line;display:none;font:13px sans-serif}button,#s{position:absolute;z-index:999;right:10px;padding:10px;background:#fff;color:#111;border:1px solid #999;border-radius:8px}button{bottom:28px}#s{top:56px;display:none}</style>
<div id="m"></div><form id="f" onsubmit="find();return false"><input id="q" placeholder="Cari tempat"><button>Cari</button></form><div id="c"></div><div id="s"></div><button onclick="locate()">Lokasi saya</button>
<script>
function send(t){if(window.Android)Android.send(t);else if(window.webkit&&webkit.messageHandlers.app)webkit.messageHandlers.app.postMessage(t);else parent.postMessage(t,'*')}
var map=L.map('m').setView([-7.285,112.737],13),me,ring,pos;
L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'&copy; OpenStreetMap'}).addTo(map);
[$sites].forEach(function(p){L.marker([p[1],p[2]]).addTo(map).bindTooltip(p[3],{permanent:true}).on('click',function(){send('site:'+p[0]);show(p[1],p[2],p[3],p[4])})});
var pin,line,seq=0,N='https://nominatim.openstreetmap.org/';
function show(a,b,name,info){var n=++seq,c=document.getElementById('c');c.style.display='block';c.textContent=name+'\\n'+info;if(line)line.remove();
if(!pos){c.textContent+='\\nAktifkan lokasi untuk melihat jarak';return}
fetch('https://router.project-osrm.org/route/v1/driving/'+pos[1]+','+pos[0]+';'+b+','+a+'?overview=full&geometries=geojson').then(r=>r.json()).then(d=>{if(n!=seq)return;var r=d.routes[0];c.textContent+='\\n'+(r.distance/1000).toFixed(1)+' km, sekitar '+Math.ceil(r.duration/60)+' menit berkendara';line=L.geoJSON(r.geometry).addTo(map)}).catch(()=>{c.textContent+='\\nRute tidak tersedia'})}
function place(d){if(!d.lat)return say('Tempat tidak ditemukan');var a=+d.lat,b=+d.lon,t=d.extratags||{},name=(d.name||d.display_name.split(',')[0]).split('|').join(' ');
if(pin)pin.remove();pin=L.marker([a,b]).addTo(map);map.setView([a,b],17);say('');
show(a,b,name,[d.display_name,t.opening_hours&&'Jam buka: '+t.opening_hours,t.phone,t.website].filter(Boolean).join('\\n'));
send('place:'+a+'|'+b+'|'+name+'|'+d.display_name.split('|').join(' '))}
function find(){fetch(N+'search?format=jsonv2&extratags=1&limit=1&viewbox=112.6,-7.18,112.85,-7.36&q='+encodeURIComponent(document.getElementById('q').value)).then(r=>r.json()).then(d=>place(d[0]||{})).catch(()=>say('Pencarian gagal'))}
map.on('click',e=>fetch(N+'reverse?format=jsonv2&extratags=1&lat='+e.latlng.lat+'&lon='+e.latlng.lng).then(r=>r.json()).then(place).catch(()=>say('Gagal memuat info')));
function say(t){var s=document.getElementById('s');s.textContent=t;s.style.display=t?'block':'none'}
if(navigator.geolocation)navigator.geolocation.watchPosition(function(g){pos=[g.coords.latitude,g.coords.longitude];say('');
if(!me){ring=L.circle(pos,{radius:g.coords.accuracy,weight:1}).addTo(map);me=L.circleMarker(pos,{radius:8,color:'#fff',fillColor:'#1a73e8',fillOpacity:1}).addTo(map)}
me.setLatLng(pos);ring.setLatLng(pos).setRadius(g.coords.accuracy)},function(){say('Lokasi tidak tersedia. Izinkan akses lokasi.')},{enableHighAccuracy:true});
function locate(){if(pos)map.setView(pos,17);else say('Menunggu sinyal lokasi...')}
</script>"""
}

/**
 * Halaman utama: peta untuk semua pengunjung. Panel gedung di samping (landscape) atau di bawah (portrait).
 * Pengelolaan tempat, lantai, venue, event, dan videotron ada di menu Admin, bukan di sini.
 */
@Composable
fun HomeMapScreen(onFloorPlan: (Int) -> Unit, onVenue: (Int) -> Unit, onVideotron: () -> Unit) {
    var siteId by remember { mutableStateOf<Int?>(null) }
    val html = remember(Repo.sites.toList()) { mapHtml() }
    val onMessage: (String) -> Unit = remember {
        { m -> if (m.startsWith("site:")) siteId = m.removePrefix("site:").toIntOrNull() }
    }
    val map: @Composable (Modifier) -> Unit = { HtmlView(html, it, onMessage) }
    val panel: @Composable (Modifier) -> Unit = { modifier ->
        Repo.sites.firstOrNull { it.id == siteId }?.let { site ->
            val floors = Repo.floorsOf(site.id)
            var floor by remember(site.id) { mutableStateOf(floors.firstOrNull()) }
            LazyColumn(modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Text(site.name, style = MaterialTheme.typography.titleLarge)
                    Text(site.address, style = MaterialTheme.typography.bodySmall)
                    Row {
                        TextButton(onClick = { onFloorPlan(site.id) }, enabled = floors.isNotEmpty()) { Text("Buka denah") }
                        TextButton(onClick = { siteId = null }) { Text("Tutup") }
                    }
                    ChipRow(floors, floor, { it.name }) { floor = it }
                }
                items(Repo.venues.filter { it.floorId == floor?.id }) { v ->
                    Card(Modifier.fillMaxWidth().clickable { onVenue(v.id) }) { Text(v.name, Modifier.padding(12.dp)) }
                }
                items(Repo.videotrons.filter { it.floorId == floor?.id }) { vt ->
                    OutlinedButton(onClick = onVideotron, modifier = Modifier.fillMaxWidth()) { Text("Tonton ${vt.name}") }
                }
            }
        }
    }
    AppScaffold("Interactive Mapping") { pad ->
        BoxWithConstraints(Modifier.padding(pad).fillMaxSize()) {
            if (maxWidth > maxHeight) Row {
                map(Modifier.weight(1f).fillMaxHeight())
                if (siteId != null) panel(Modifier.width(300.dp).fillMaxHeight())
            } else Column {
                map(Modifier.weight(1f).fillMaxWidth())
                if (siteId != null) panel(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

/**
 * Pemutar videotron: memutar bergantian semua konten yang jam tayangnya mencakup jam perangkat saat ini.
 * Mendukung video (mp4), audio (mp3), foto, dan YouTube (iframe embed).
 * Video/audio/YouTube diputar sampai selesai; durationSec hanyalah batas maksimal (pengaman bila macet atau terlalu panjang).
 * Foto tampil sepanjang durationSec. Konten yang sedang tayang saat jam blok berakhir boleh selesai, paling lama BLOCK_GRACE_SECONDS.
 * Bilah kontrol: putar/jeda, kecepatan, bisukan, layar penuh (layar penuh diurus Compose lewat pesan "fs:1"/"fs:0").
 */
private fun playerHtml(videotronId: Int): String {
    val items = Repo.schedules.filter { it.videotronId == videotronId }.sortedBy { it.playOrder }.mapNotNull { s ->
        Repo.adContents.firstOrNull { it.id == s.adContentId }?.let { a ->
            val kind = mediaKindOf(a.videoUrl, a.isImage)
            val src = if (kind == MediaKind.YOUTUBE) youtubeId(a.videoUrl).orEmpty() else a.videoUrl
            "[${js(src)},${js(kind.name)},${a.durationSec},${js(s.startAt)},${js(s.endAt)},${js(a.title)}]"
        }
    }.joinToString(",")
    return """<!DOCTYPE html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<style>
html,body{margin:0;height:100%;background:#000;color:#fff;font:14px sans-serif;overflow:hidden}
body{display:flex;flex-direction:column}
#st{flex:1;min-height:0;position:relative;display:flex;align-items:center;justify-content:center;text-align:center}
#st video,#st img,#st iframe{width:100%;height:100%;border:0;object-fit:contain}
.au{font-size:18px;opacity:.9;padding:12px}.au i{display:block;font-size:56px;font-style:normal}
#bar{display:flex;align-items:center;gap:6px;padding:4px 8px;background:#111}
#bar button{background:#222;color:#fff;border:1px solid #444;border-radius:6px;padding:6px 10px;font-size:13px;min-width:38px}
#t{flex:1;overflow:hidden;white-space:nowrap;text-overflow:ellipsis;opacity:.8;font-size:12px}
</style>
<div id="st"></div>
<div id="bar"><button id="pp">&#10074;&#10074;</button><span id="t"></span><button id="sp">1x</button><button id="mu">Suara</button><button id="fs">&#9974;</button></div>
<script>
var L=[$items],i=0,rate=1,muted=true,userMute=null,playing=true,fsOn=false,el=null,yt=null,tok=0,timer=null,GRACE=$BLOCK_GRACE_SECONDS;
var RATES=[0.5,1,1.25,1.5,2];
function g(x){return document.getElementById(x)}
function send(t){if(window.Android)Android.send(t);else if(window.webkit&&webkit.messageHandlers.app)webkit.messageHandlers.app.postMessage(t);else parent.postMessage(t,'*')}
function yc(f,a){if(yt&&yt.contentWindow)yt.contentWindow.postMessage(JSON.stringify({event:'command',func:f,args:a||[]}),'*')}
function ui(){g('pp').innerHTML=playing?'&#10074;&#10074;':'&#9654;';g('sp').textContent=rate+'x';g('mu').textContent=muted?'Bisu':'Suara'}
function play(e){var p=e.play();if(p&&p.catch)p.catch(function(){muted=true;e.muted=true;ui();var q=e.play();if(q&&q.catch)q.catch(function(){})})}
function apply(){
if(el){el.playbackRate=rate;el.muted=muted;if(playing)play(el);else el.pause()}
else if(yt){yc('setPlaybackRate',[rate]);yc(muted?'mute':'unMute');yc(playing?'playVideo':'pauseVideo')}
ui()}
function advance(){clearTimeout(timer);tick()}
function done(t,wait){setTimeout(function(){if(t===tok)advance()},wait||0)}
function show(a){var t=++tok,st=g('st'),k=a[1];st.textContent='';el=null;yt=null;muted=userMute!==null?userMute:k!=='AUDIO';
if(k==='YOUTUBE'){var f=document.createElement('iframe');f.allow='autoplay; encrypted-media; picture-in-picture';
f.src='https://www.youtube-nocookie.com/embed/'+a[0]+'?autoplay=1&mute=1&playsinline=1&rel=0&fs=0&controls=1&enablejsapi=1';
f.onload=function(){f.contentWindow.postMessage(JSON.stringify({event:'listening',id:1,channel:'widget'}),'*');
yc('addEventListener',['onStateChange']);yc('addEventListener',['onError']);setTimeout(apply,900)};st.appendChild(f);yt=f}
else if(k==='IMAGE'){var m=document.createElement('img');m.src=a[0];st.appendChild(m)}
else if(k==='AUDIO'){var d=document.createElement('div');d.className='au';var n=document.createElement('i');n.textContent='\u266A';d.appendChild(n);d.appendChild(document.createTextNode(a[5]));st.appendChild(d);
var au=new Audio();au.src=a[0];au.onended=function(){done(t)};au.onerror=function(){done(t,3000)};el=au;apply()}
else{var v=document.createElement('video');v.src=a[0];v.playsInline=true;v.setAttribute('playsinline','');
v.onended=function(){done(t)};v.onerror=function(){done(t,3000)};st.appendChild(v);el=v;apply()}
ui()}
window.addEventListener('message',function(e){if(!yt||e.source!==yt.contentWindow)return;var d;try{d=JSON.parse(e.data)}catch(x){return}
var ps=d.event==='onStateChange'?d.info:(d.event==='infoDelivery'&&d.info&&d.info.playerState!==undefined?d.info.playerState:null);
if(ps===0)done(tok);else if(d.event==='onError')done(tok,3000)});
function tick(){var n=new Date(),t=n.toTimeString().slice(0,5),ns=n.getHours()*3600+n.getMinutes()*60+n.getSeconds();
var on=L.filter(function(a){return a[3]<a[4]?t>=a[3]&&t<a[4]:t>=a[3]||t<a[4]});
if(!on.length){tok++;el=null;yt=null;g('st').textContent='Tidak ada iklan pada jam '+t;g('t').textContent='';timer=setTimeout(tick,5000);return}
var a=on[i++%on.length];show(a);g('t').textContent=a[5];
var em=(+a[4].slice(0,2))*60+(+a[4].slice(3,5)),rem=((em*60-ns)%86400+86400)%86400;if(rem===0)rem=86400;
timer=setTimeout(advance,Math.min(a[2],rem+GRACE)*1000)}
g('pp').onclick=function(){playing=!playing;apply()};
g('sp').onclick=function(){rate=RATES[(RATES.indexOf(rate)+1)%RATES.length];apply()};
g('mu').onclick=function(){muted=!muted;userMute=muted;apply()};
g('fs').onclick=function(){fsOn=!fsOn;send('fs:'+(fsOn?1:0));g('fs').innerHTML=fsOn?'&#10006;':'&#9974;'};
tick()
</script>"""
}

private fun kindColors(k: MediaKind): Pair<Color, Color> = when (k) {
    MediaKind.VIDEO -> MapsColors.Blue to MapsColors.BlueLight
    MediaKind.YOUTUBE -> MapsColors.Red to MapsColors.RedLight
    MediaKind.AUDIO -> MapsColors.Green to MapsColors.GreenLight
    MediaKind.IMAGE -> Color(0xFFB06000) to MapsColors.YellowLight
}

/**
 * Layar videotron untuk tamu: (1) cari dan pilih videotron, (2) pemutar penuh dari kiri ke kanan di atas,
 * jadwal tayang di bawahnya (bisa di-scroll). Layar penuh menyembunyikan app bar dan jadwal.
 */
@Composable
fun VideotronScreen(onBack: () -> Unit) {
    var selectedId by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var fullscreen by remember { mutableStateOf(false) }
    val onMessage: (String) -> Unit = remember { { m -> if (m.startsWith("fs:")) fullscreen = m == "fs:1" } }
    val vt = Repo.videotrons.firstOrNull { it.id == selectedId }

    AppScaffold(
        title = vt?.name ?: "Videotron",
        onBack = if (vt != null) ({ selectedId = 0; fullscreen = false }) else onBack,
        actions = { if (vt != null) TextButton(onClick = { selectedId = 0; fullscreen = false }) { Text("Ganti") } },
        showBar = !fullscreen,
    ) { pad ->
        if (vt == null) VideotronPicker(pad, query, { query = it }) { selectedId = it.id }
        else VideotronPlayer(pad, vt, fullscreen, onMessage)
    }
}

@Composable
private fun VideotronPicker(pad: PaddingValues, query: String, onQuery: (String) -> Unit, onPick: (Videotron) -> Unit) {
    val q = query.trim()
    // Hasil langsung berubah tiap huruf diketik: cocok dengan nama, deskripsi lokasi, lantai, atau nama tempat.
    val results = Repo.videotrons.filter { v ->
        q.isEmpty() || listOf(v.name, v.locationDesc, Repo.floor(v.floorId).name, Repo.siteOfFloor(v.floorId).name)
            .any { it.contains(q, ignoreCase = true) }
    }
    Column(Modifier.padding(pad).fillMaxSize().background(MapsColors.Canvas)) {
        Column(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(MapsColors.Blue, MapsColors.BlueDark))).padding(16.dp),
        ) {
            Text("Pilih videotron", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Ketik nama atau lokasi untuk mencari", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                query, onQuery, singleLine = true, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari videotron...") },
                shape = RoundedCornerShape(14.dp),
                trailingIcon = if (query.isNotEmpty()) ({ TextButton(onClick = { onQuery("") }) { Text("Hapus") } }) else null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                    focusedBorderColor = Color.White, unfocusedBorderColor = Color.White,
                ),
            )
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    if (q.isEmpty()) "${results.size} videotron" else "${results.size} hasil untuk \"$q\"",
                    style = MaterialTheme.typography.labelMedium, color = MapsColors.Muted,
                )
            }
            if (results.isEmpty()) item { Text("Tidak ada videotron yang cocok.", color = MapsColors.Muted) }
            items(results, key = { it.id }) { v -> VideotronOption(v) { onPick(v) } }
        }
    }
}

@Composable
private fun VideotronOption(v: Videotron, onClick: () -> Unit) {
    val floor = Repo.floor(v.floorId)
    val site = Repo.siteOfFloor(v.floorId)
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(MapsColors.BlueLight), contentAlignment = Alignment.Center) {
                Text("\u25B6\uFE0E", color = MapsColors.Blue, fontSize = 18.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(v.name, fontWeight = FontWeight.Bold)
                Text("${site.name} \u00B7 ${floor.name}", style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                if (v.locationDesc.isNotBlank()) Text(v.locationDesc, style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
            }
            Text("\u203A", fontSize = 26.sp, color = MapsColors.Blue)
        }
    }
}

@Composable
private fun VideotronPlayer(pad: PaddingValues, vt: Videotron, fullscreen: Boolean, onMessage: (String) -> Unit) {
    val html = playerHtml(vt.id)
    BoxWithConstraints(Modifier.padding(pad).fillMaxSize()) {
        // Tinggi pemutar 16:9 dari lebar layar, dibatasi 60% tinggi supaya jadwal tetap terlihat saat landscape.
        val playerHeight = minOf(maxWidth * 9f / 16f, maxHeight * 0.6f)
        Column(Modifier.fillMaxSize()) {
            HtmlView(
                html,
                if (fullscreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth().height(playerHeight),
                onMessage,
            )
            if (!fullscreen) LazyColumn(
                Modifier.weight(1f).fillMaxWidth().background(MapsColors.Canvas),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { VideotronInfoCard(vt) }
                item { Text("Jadwal tayang", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                val blocks = Repo.blocksOf(vt.id)
                if (blocks.isEmpty()) item { Text("Belum ada jadwal untuk videotron ini.", color = MapsColors.Muted) }
                items(blocks) { b -> ScheduleBlockCard(b) }
            }
        }
    }
}

@Composable
private fun VideotronInfoCard(vt: Videotron) {
    val floor = Repo.floor(vt.floorId)
    val site = Repo.siteOfFloor(vt.floorId)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(MapsColors.Blue, MapsColors.BlueDark))).padding(16.dp),
    ) {
        Text(vt.name, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("${site.name} \u00B7 ${floor.name}", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
        if (vt.locationDesc.isNotBlank()) Text(vt.locationDesc, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ScheduleBlockCard(b: ScheduleBlock) {
    Card(
        Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier.width(64.dp).clip(RoundedCornerShape(12.dp)).background(MapsColors.BlueLight).padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(b.start, color = MapsColors.BlueDark, fontWeight = FontWeight.Bold)
                Text("sampai", color = MapsColors.Muted, style = MaterialTheme.typography.labelSmall)
                Text(b.end, color = MapsColors.BlueDark, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                b.schedules.forEach { s ->
                    val ad = Repo.adContents.firstOrNull { it.id == s.adContentId }
                    if (ad == null) Text("-") else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val kind = mediaKindOf(ad.videoUrl, ad.isImage)
                        val (fg, bg) = kindColors(kind)
                        Text(
                            kind.label, color = fg, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                        Text(ad.title, modifier = Modifier.weight(1f))
                    }
                }
                Text("Berulang setiap hari", style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
            }
        }
    }
}