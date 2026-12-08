package com.example.mallmap.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mallmap.data.Repo
import com.example.mallmap.data.Site

private fun js(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("<", "\\x3c").replace("\n", " ") + "\""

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

/** Halaman utama: peta. Panel gedung di samping (landscape) atau di bawah (portrait). */
@Composable
fun HomeMapScreen(isAdmin: Boolean, onVenues: () -> Unit, onFloorPlan: (Int) -> Unit, onVenue: (Int) -> Unit, onVideotron: () -> Unit) {
    var siteId by remember { mutableStateOf<Int?>(null) }
    var place by remember { mutableStateOf<Site?>(null) }
    var form by remember { mutableStateOf<Site?>(null) }
    val html = remember(Repo.sites.toList()) { mapHtml() }
    val onMessage: (String) -> Unit = remember {
        { m ->
            if (m.startsWith("site:")) { siteId = m.removePrefix("site:").toIntOrNull(); place = null }
            val p = m.removePrefix("place:").split("|")
            if (m.startsWith("place:") && p.size == 4) {
                siteId = null
                place = Site(0, p[2], "mall", p[3], p[0].toDouble(), p[1].toDouble())
            }
        }
    }
    val map: @Composable (Modifier) -> Unit = { HtmlView(html, it, onMessage) }
    val panel: @Composable (Modifier) -> Unit = { modifier ->
        if (siteId == null) place?.let { p ->
            Column(modifier.padding(12.dp)) {
                Text(p.name, style = MaterialTheme.typography.titleMedium)
                Button(onClick = { form = p }) { Text("Tambahkan tempat ini") }
            }
        }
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
                    if (isAdmin) {
                        Row {
                            TextButton(onClick = { form = site }) { Text("Ubah tempat") }
                            TextButton(onClick = { Repo.deleteSite(site.id); siteId = null }) { Text("Hapus tempat") }
                        }
                        Row {
                            TextButton(onClick = { Repo.addFloor(site.id); floor = Repo.floorsOf(site.id).last() }) { Text("+ Lantai") }
                            floor?.let { f ->
                                TextButton(onClick = { Repo.deleteFloor(f.id); floor = Repo.floorsOf(site.id).firstOrNull() }) { Text("Hapus lantai") }
                            }
                        }
                        floor?.let { f ->
                            Row {
                                TextButton(onClick = onVenues) { Text("Kelola venue") }
                                TextButton(onClick = { Repo.addVideotron(f.id) }) { Text("+ Videotron") }
                            }
                        }
                    }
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
    form?.let { initial ->
        var name by remember(initial) { mutableStateOf(initial.name) }
        var address by remember(initial) { mutableStateOf(initial.address) }
        FormDialog("Data tempat", null, onDismiss = { form = null }, onSave = {
            if (name.isNotBlank()) {
                Repo.saveSite(initial.copy(name = name.trim(), address = address.trim()))
                form = null; place = null
            }
        }) {
            OutlinedTextField(name, { name = it }, label = { Text("Nama") })
            OutlinedTextField(address, { address = it }, label = { Text("Alamat") })
        }
    }
    AppScaffold("Interactive Mapping") { pad ->
        BoxWithConstraints(Modifier.padding(pad).fillMaxSize()) {
            if (maxWidth > maxHeight) Row {
                if (form == null) map(Modifier.weight(1f).fillMaxHeight()) else Spacer(Modifier.weight(1f))
                if (siteId != null || (isAdmin && place != null)) panel(Modifier.width(300.dp).fillMaxHeight())
            } else Column {
                if (form == null) map(Modifier.weight(1f).fillMaxWidth()) else Spacer(Modifier.weight(1f))
                if (siteId != null || (isAdmin && place != null)) panel(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

@Composable
fun AllEventsScreen(onVenue: (Int) -> Unit) {
    AppScaffold("Event di Surabaya") { pad ->
        LazyColumn(Modifier.padding(pad).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Repo.events.sortedBy { it.startAt }) { e ->
                val v = Repo.venue(e.venueId)
                Card(Modifier.fillMaxWidth().clickable { v?.let { onVenue(it.id) } }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(e.title, style = MaterialTheme.typography.titleMedium)
                        Text(v?.let { "${it.name}, ${Repo.siteOfFloor(it.floorId).name}" } ?: "-")
                        Text("${e.startAt} sampai ${e.endAt}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

/** Memutar bergantian semua iklan yang jam tayangnya mencakup jam perangkat saat ini. */
private fun playerHtml(videotronId: Int): String {
    val items = Repo.schedules.filter { it.videotronId == videotronId }.sortedBy { it.playOrder }.mapNotNull { s ->
        Repo.adContents.firstOrNull { it.id == s.adContentId }?.let { a ->
            "[${js(a.videoUrl)},${a.isImage},${a.durationSec},${js(s.startAt)},${js(s.endAt)}]"
        }
    }.joinToString(",")
    return """<body style="margin:0;background:#000;color:#fff;height:100vh"><script>
var L=[$items],i=0,last;
function next(){var t=new Date().toTimeString().slice(0,5);
var on=L.filter(a=>a[3]<a[4]?t>=a[3]&&t<a[4]:t>=a[3]||t<a[4]);
if(!on.length){last=null;document.body.textContent='Tidak ada iklan pada jam '+t;return setTimeout(next,5000)}
var a=on[i++%on.length];
if(a!==last){var e=document.createElement(a[1]?'img':'video');if(!a[1]){e.autoplay=e.muted=e.loop=e.playsInline=true}
e.src=a[0];e.style.cssText='width:100%;height:100%;object-fit:contain';document.body.replaceChildren(e);last=a}
setTimeout(next,a[2]*1000)}
next()</script>"""
}

@Composable
fun VideotronScreen(onBack: () -> Unit) {
    var vtId by remember { mutableStateOf(Repo.videotrons.firstOrNull()?.id ?: 0) }
    val list = Repo.schedules.filter { it.videotronId == vtId }.sortedBy { it.playOrder }
    val schedule: @Composable (Modifier) -> Unit = { modifier ->
        LazyColumn(modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { ChipRow(Repo.videotrons, Repo.videotrons.firstOrNull { it.id == vtId }, { it.name }) { vtId = it.id } }
            items(list) { s ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(Repo.adContents.firstOrNull { it.id == s.adContentId }?.title ?: "-")
                        Text("Setiap hari ${s.startAt} sampai ${s.endAt}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
    AppScaffold("Videotron", onBack) { pad ->
        BoxWithConstraints(Modifier.padding(pad).fillMaxSize()) {
            if (maxWidth > maxHeight) Row {
                HtmlView(playerHtml(vtId), Modifier.weight(2f).fillMaxHeight()) {}
                schedule(Modifier.weight(1f))
            } else Column {
                HtmlView(playerHtml(vtId), Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {}
                schedule(Modifier.weight(1f))
            }
        }
    }
}
