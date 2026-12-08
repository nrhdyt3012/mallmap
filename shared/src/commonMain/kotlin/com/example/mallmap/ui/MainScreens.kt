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

private fun mapHtml(): String {
    val sites = Repo.sites.joinToString(",") { "[${it.id},${it.lat},${it.lng},\"${it.name}\"]" }
    return """<!DOCTYPE html><meta name="viewport" content="width=device-width,initial-scale=1">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<style>html,body,#m{height:100%;margin:0}button,#s{position:absolute;z-index:999;right:10px;padding:10px;background:#fff;color:#111;border:1px solid #999;border-radius:8px}button{bottom:28px}#s{top:10px;display:none}</style>
<div id="m"></div><div id="s"></div><button onclick="locate()">Lokasi saya</button>
<script>
function send(t){if(window.Android)Android.send(t);else if(window.webkit&&webkit.messageHandlers.app)webkit.messageHandlers.app.postMessage(t);else parent.postMessage(t,'*')}
var map=L.map('m').setView([-7.285,112.737],13),me,ring,pos;
L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'&copy; OpenStreetMap'}).addTo(map);
[$sites].forEach(function(p){L.marker([p[1],p[2]]).addTo(map).bindTooltip(p[3],{permanent:true}).on('click',function(){send('site:'+p[0])})});
function say(t){var s=document.getElementById('s');s.textContent=t;s.style.display=t?'block':'none'}
if(navigator.geolocation)navigator.geolocation.watchPosition(function(g){pos=[g.coords.latitude,g.coords.longitude];say('');
if(!me){ring=L.circle(pos,{radius:g.coords.accuracy,weight:1}).addTo(map);me=L.circleMarker(pos,{radius:8,color:'#fff',fillColor:'#1a73e8',fillOpacity:1}).addTo(map)}
me.setLatLng(pos);ring.setLatLng(pos).setRadius(g.coords.accuracy)},function(){say('Lokasi tidak tersedia. Izinkan akses lokasi.')},{enableHighAccuracy:true});
function locate(){if(pos)map.setView(pos,17);else say('Menunggu sinyal lokasi...')}
</script>"""
}

/** Halaman utama: peta. Panel gedung di samping (landscape) atau di bawah (portrait). */
@Composable
fun HomeMapScreen(onFloorPlan: (Int) -> Unit, onVenue: (Int) -> Unit, onVideotron: () -> Unit) {
    var siteId by remember { mutableStateOf<Int?>(null) }
    val html = remember { mapHtml() }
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
                        TextButton(onClick = { onFloorPlan(site.id) }) { Text("Buka denah") }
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

@Composable
fun VideotronScreen() {
    var vtId by remember { mutableStateOf(Repo.videotrons.first().id) }
    val list = Repo.schedules.filter { it.videotronId == vtId }.sortedBy { it.startAt }
    val live = list.firstOrNull { NOW_DEFAULT >= it.startAt && NOW_DEFAULT < it.endAt }
    var picked by remember(vtId) { mutableStateOf<Int?>(null) }
    val shown = list.firstOrNull { it.id == picked } ?: live
    val ad = Repo.adContents.firstOrNull { it.id == shown?.adContentId }

    val player: @Composable (Modifier) -> Unit = { modifier ->
        if (ad == null || ad.videoUrl.isEmpty()) Text("Tidak ada video yang tayang. Pilih jadwal.", modifier.padding(16.dp))
        else HtmlView(
            """<body style="margin:0;background:#000"><video src="${ad.videoUrl}" autoplay muted loop controls playsinline style="width:100%;height:100vh"></video>""",
            modifier,
        ) {}
    }
    val schedule: @Composable (Modifier) -> Unit = { modifier ->
        LazyColumn(modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { ChipRow(Repo.videotrons, Repo.videotrons.firstOrNull { it.id == vtId }, { it.name }) { vtId = it.id } }
            items(list) { s ->
                Card(Modifier.fillMaxWidth().clickable { picked = s.id }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(Repo.adContents.firstOrNull { it.id == s.adContentId }?.title ?: "-")
                        Text("${s.startAt} sampai ${s.endAt}", style = MaterialTheme.typography.bodySmall)
                        if (s.id == live?.id) Text("Sedang tayang (waktu simulasi)", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
    AppScaffold("Videotron") { pad ->
        BoxWithConstraints(Modifier.padding(pad).fillMaxSize()) {
            if (maxWidth > maxHeight) Row {
                player(Modifier.weight(2f).fillMaxHeight())
                schedule(Modifier.weight(1f))
            } else Column {
                player(Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                schedule(Modifier.weight(1f))
            }
        }
    }
}
