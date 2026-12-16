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
import com.example.mallmap.data.mapEngineHead
import com.example.mallmap.data.mapEngineJs
import com.example.mallmap.data.today
import com.example.mallmap.data.isoDate
import com.example.mallmap.data.daysLabel
import com.example.mallmap.data.contractStatus
import com.example.mallmap.data.BLOCK_GRACE_SECONDS
import com.example.mallmap.data.MediaKind
import com.example.mallmap.data.Repo
import com.example.mallmap.data.ScheduleBlock
import com.example.mallmap.data.Videotron
import com.example.mallmap.data.mediaKindOf
import com.example.mallmap.data.youtubeId

internal fun js(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("<", "\\x3c").replace("\n", " ") + "\""

/** Keadaan peta yang tetap diingat saat pindah menu (WebView/iframe-nya dibuat ulang). */
private object MapState {
    val place = mutableStateOf<PickedPlace?>(null)
    val route = mutableStateOf<RouteState>(RouteState.Loading)
    var view: String? = null     // "lat,lng,zoom" tampilan terakhir
    var position: String? = null // "lat,lng,akurasi" lokasi pengguna terakhir
}

/** "a|b|c" dari JavaScript menjadi "a,b,c", atau null bila bukan angka semua. */
private fun numbers(text: String): String? {
    val parts = text.split('|').mapNotNull { it.toDoubleOrNull() }
    return if (parts.size == 3) parts.joinToString(",") else null
}

private fun mapHtml(): String {
    val selected = MapState.place.value
    val selectedJs = selected?.let { "[${it.lat},${it.lng}]" } ?: "null"
    val selectedPin = selected != null && selected.siteId == null // tempat terdaftar sudah punya pin sendiri
    val viewJs = MapState.view?.let { "[$it]" } ?: "null"
    val positionJs = MapState.position?.let { "[$it]" } ?: "null"
    val sites = Repo.sites.joinToString(",") { "[${it.id},${it.lat},${it.lng},${js(it.name)},${js(it.address)}]" }
    return """<!DOCTYPE html><meta name="viewport" content="width=device-width,initial-scale=1">
${mapEngineHead()}
<style>html,body,#m{height:100%;margin:0}#f{position:absolute;z-index:999;top:10px;left:50px;display:flex;gap:4px}#f input,#f button{position:static;padding:8px}#sg{position:absolute;z-index:1000;top:52px;left:50px;right:10px;max-width:420px;background:#fff;color:#111;border-radius:12px;box-shadow:0 2px 10px rgba(0,0,0,.3);display:none;overflow:hidden;font:14px sans-serif}.i{padding:10px 12px;border-bottom:1px solid #eee;cursor:pointer}.i b{display:block}.i small{color:#5f6368}button,#s{position:absolute;z-index:999;right:10px;padding:10px;background:#fff;color:#111;border:1px solid #999;border-radius:8px}button{bottom:28px}#s{top:56px;display:none}</style>
<div id="m"></div><form id="f" onsubmit="find();return false"><input id="q" placeholder="Cari tempat" autocomplete="off"><button>Cari</button></form><div id="sg"></div><div id="s"></div><button onclick="locate()">Lokasi saya</button>
<script>
function send(t){if(window.Android)Android.send(t);else if(window.webkit&&webkit.messageHandlers.app)webkit.messageHandlers.app.postMessage(t);else parent.postMessage(t,'*')}
var SITES=[$sites];
var VIEW=$viewJs,POS=$positionJs,SEL=$selectedJs,SELPIN=$selectedPin;
${mapEngineJs()}
var me,pos;
var pin,line,seq=0,N='https://nominatim.openstreetmap.org/',P='https://photon.komoot.io/api/',cur=[],sn=0,tm;
var sg=document.getElementById('sg'),qi=document.getElementById('q');
function clean(s){return String(s||'').split('|').join(' ')}
function route(a,b){var n=++seq;if(line){line.remove();line=null}
if(!pos){send('route:nopos');return}
send('route:loading');
fetch('https://router.project-osrm.org/route/v1/driving/'+pos[1]+','+pos[0]+';'+b+','+a+'?overview=full&geometries=geojson').then(function(r){return r.json()}).then(function(d){if(n!=seq)return;var r=d.routes[0];send('route:'+(r.distance/1000).toFixed(1)+'|'+Math.ceil(r.duration/60));line=mkLine(r.geometry.coordinates)}).catch(function(){if(n==seq)send('route:none')})}
function pickSite(p){if(pin){pin.remove();pin=null}send('site:'+p[0]);route(p[1],p[2])}
function go(a,b,name,addr,extra){if(pin)pin.remove();pin=mkMarker(a,b);viewTo(a,b,17);say('');
send('place:'+a+'|'+b+'|'+clean(name)+'|'+clean(addr)+'|'+clean(extra));route(a,b)}
function place(d){if(!d.lat)return say('Tempat tidak ditemukan');var t=d.extratags||{},name=(d.name||d.display_name.split(',')[0]);
go(+d.lat,+d.lon,name,d.display_name,[t.opening_hours&&'Jam buka: '+t.opening_hours,t.phone,t.website].filter(Boolean).map(clean).join(' \u00B7 '))}
function find(){if(cur.length){var c=cur[0];sg.style.display='none';c.pick();return}
fetch(N+'search?format=jsonv2&extratags=1&limit=1&viewbox=112.6,-7.18,112.85,-7.36&q='+encodeURIComponent(qi.value)).then(function(r){return r.json()}).then(function(d){place(d[0]||{})}).catch(function(){say('Pencarian gagal')})}
function mapClick(la,lo){sg.style.display='none';fetch(N+'reverse?format=jsonv2&extratags=1&lat='+la+'&lon='+lo).then(function(r){return r.json()}).then(place).catch(function(){say('Gagal memuat info')})}
function say(t){var s=document.getElementById('s');s.textContent=t;s.style.display=t?'block':'none'}
/* Saran pencarian real-time. Urutan: 1) kecocokan kata kunci (awal nama, awal kata, mengandung), 2) jarak terdekat. */
function hav(a,b,c,d){var R=6371,x=(c-a)*Math.PI/180,y=(d-b)*Math.PI/180,h=Math.sin(x/2)*Math.sin(x/2)+Math.cos(a*Math.PI/180)*Math.cos(c*Math.PI/180)*Math.sin(y/2)*Math.sin(y/2);return 2*R*Math.asin(Math.sqrt(h))}
function ref(){return pos||center()}
function tier(name,v){var n=name.toLowerCase();if(n.indexOf(v)==0)return 0;if(n.indexOf(' '+v)>=0)return 1;if(n.indexOf(v)>=0)return 2;return 3}
function sortS(l){return l.sort(function(a,b){return a.t-b.t||a.km-b.km})}
function render(list){cur=list;sg.textContent='';if(!list.length){sg.style.display='none';return}
list.forEach(function(it){var d=document.createElement('div');d.className='i';var b=document.createElement('b');b.textContent=it.name;var s=document.createElement('small');
s.textContent=(it.local?'Terdaftar \u00B7 ':'')+it.sub+' \u00B7 '+it.km.toFixed(1)+' km';d.appendChild(b);d.appendChild(s);
d.onclick=function(){sg.style.display='none';qi.value=it.name;it.pick()};sg.appendChild(d)});sg.style.display='block'}
function suggest(v){var n=++sn,lv=v.toLowerCase(),o=ref();
var loc=SITES.filter(function(p){return p[3].toLowerCase().indexOf(lv)>=0}).map(function(p){return{name:p[3],sub:p[4],km:hav(o[0],o[1],p[1],p[2]),t:tier(p[3],lv),local:1,pick:function(){pickSite(p);viewTo(p[1],p[2],17)}}});
render(sortS(loc));
fetch(P+'?limit=8&lang=default&lat='+o[0]+'&lon='+o[1]+'&q='+encodeURIComponent(v)).then(function(r){return r.json()}).then(function(d){if(n!=sn)return;
var ex=(d.features||[]).map(function(f){var c=f.geometry.coordinates,p=f.properties||{},name=p.name||p.street||'';if(!name)return null;
var sub=[p.name&&p.street?p.street+(p.housenumber?' '+p.housenumber:''):'',p.district,p.city,p.state].filter(Boolean).join(', ');
return{name:name,sub:sub,km:hav(o[0],o[1],c[1],c[0]),t:tier(name,lv),pick:function(){go(c[1],c[0],name,[name,sub].filter(Boolean).join(', '),'')}}}).filter(Boolean);
render(sortS(loc.concat(ex)).slice(0,8))}).catch(function(){})}
qi.addEventListener('input',function(){clearTimeout(tm);var v=qi.value.trim();if(v.length<2){cur=[];sg.style.display='none';return}tm=setTimeout(function(){suggest(v)},250)});
var want=SEL,wid=null;
function showMe(acc){if(me)me.set(pos[0],pos[1],acc);else me=mkMe(pos[0],pos[1],acc)}
function drawWanted(){if(want){route(want[0],want[1]);want=null}}
function watch(){if(!navigator.geolocation){say('Perangkat tidak mendukung lokasi');return}
if(wid!==null)navigator.geolocation.clearWatch(wid);
wid=navigator.geolocation.watchPosition(function(g){pos=[g.coords.latitude,g.coords.longitude];say('');showMe(g.coords.accuracy);
send('pos:'+pos[0]+'|'+pos[1]+'|'+g.coords.accuracy);drawWanted()},
function(e){say(e.code==1?'Izin lokasi ditolak. Ketuk Lokasi saya untuk meminta lagi.':'Lokasi tidak tersedia. Pastikan GPS menyala.')},{enableHighAccuracy:true})}
function start(){createMap(VIEW?[VIEW[0],VIEW[1]]:[-7.285,112.737],VIEW?VIEW[2]:13);
SITES.forEach(function(p){mkMarker(p[1],p[2],p[3],function(){pickSite(p)})});
onClickMap(mapClick);
onIdle(function(){var c=center();send('view:'+c[0]+'|'+c[1]+'|'+zoom())});
/* pulihkan pin, lokasi, dan rute yang terakhir dilihat */
if(SEL&&SELPIN)pin=mkMarker(SEL[0],SEL[1]);
if(POS){pos=[POS[0],POS[1]];showMe(POS[2]);drawWanted()}
watch()}
function locate(){if(pos)viewTo(pos[0],pos[1],17);else{say('Menunggu sinyal lokasi...');watch()}}
bootMap(start);
</script>"""
}

/**
 * Halaman utama: peta untuk semua pengunjung. Kartu tempat di sisi kanan (landscape/web/tablet) atau di bawah (portrait).
 * Klik tempat terdaftar -> kartu lengkap (lantai, event, videotron); klik tempat lain -> kartu ringkas (nama, alamat, jarak, waktu).
 */
@Composable
fun HomeMapScreen(onFloorPlan: (Int) -> Unit, onVenue: (Int) -> Unit, onVideotron: (Int) -> Unit) {
    var place by MapState.place
    var route by MapState.route
    val html = remember(Repo.sites.toList()) { mapHtml() }
    val onMessage: (String) -> Unit = remember {
        { m ->
            when {
                m.startsWith("view:") -> MapState.view = numbers(m.removePrefix("view:")) ?: MapState.view
                m.startsWith("pos:") -> MapState.position = numbers(m.removePrefix("pos:")) ?: MapState.position
                m.startsWith("site:") -> {
                    val s = Repo.sites.firstOrNull { it.id == m.removePrefix("site:").toIntOrNull() }
                    route = RouteState.Loading
                    place = s?.let { PickedPlace(it.name, it.address, it.lat, it.lng, siteId = it.id) }
                }
                m.startsWith("place:") -> {
                    val f = m.removePrefix("place:").split("|")
                    val lat = f.getOrNull(0)?.toDoubleOrNull()
                    val lng = f.getOrNull(1)?.toDoubleOrNull()
                    if (lat != null && lng != null) {
                        route = RouteState.Loading
                        place = PickedPlace(f.getOrElse(2) { "" }, f.getOrElse(3) { "" }, lat, lng, f.getOrElse(4) { "" })
                    }
                }
                m.startsWith("route:") -> route = when (val r = m.removePrefix("route:")) {
                    "loading" -> RouteState.Loading
                    "nopos" -> RouteState.NoLocation
                    "none" -> RouteState.Unavailable
                    else -> {
                        val km = r.substringBefore('|')
                        val min = r.substringAfter('|', "").toIntOrNull()
                        if (min == null) RouteState.Unavailable else RouteState.Ok(km, min)
                    }
                }
            }
        }
    }
    val map: @Composable (Modifier) -> Unit = { DrawerSafeHtmlView(html, it, onMessage) }
    val card: @Composable (Modifier) -> Unit = { modifier ->
        place?.let { p ->
            PlaceCard(p, route, onClose = { place = null }, onFloorPlan = onFloorPlan, onVenue = onVenue, onVideotron = onVideotron, modifier = modifier)
        }
    }
    AppScaffold("Interactive Mapping") { pad ->
        BoxWithConstraints(Modifier.padding(pad).fillMaxSize()) {
            if (maxWidth > maxHeight) Row {
                map(Modifier.weight(1f).fillMaxHeight())
                if (place != null) card(Modifier.width(340.dp).fillMaxHeight())
            } else Column {
                map(Modifier.weight(1f).fillMaxWidth())
                if (place != null) card(Modifier.weight(1f).fillMaxWidth())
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
            "[${js(src)},${js(kind.name)},${a.durationSec},${js(s.startAt)},${js(s.endAt)},${js(a.title)},${js(s.days)},${js(a.startDate)},${js(a.endDate)}]"
        }
    }.joinToString(",")
    val vt = Repo.videotrons.firstOrNull { it.id == videotronId }
    val openAt = js(vt?.openAt.orEmpty())
    val closeAt = js(vt?.closeAt.orEmpty())
    return """<!DOCTYPE html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<style>
html,body{margin:0;height:100%;background:#000;color:#fff;font:14px sans-serif;overflow:hidden}
#st{position:absolute;top:0;left:0;right:0;bottom:0;display:flex;align-items:center;justify-content:center;text-align:center}
#st video,#st img,#st iframe{width:100%;height:100%;border:0;object-fit:contain}
.au{font-size:18px;opacity:.9;padding:12px}.au i{display:block;font-size:56px;font-style:normal}
#bar{position:absolute;left:0;right:0;bottom:0;z-index:2;display:flex;align-items:center;gap:6px;padding:4px 8px;background:rgba(17,17,17,.85);transition:opacity .3s,visibility .3s}
/* saat diam: kontrol dan kursor hilang; lapisan #catch menangkap gerakan di atas video YouTube */
#catch{position:absolute;top:0;left:0;right:0;bottom:0;z-index:1;display:none}
.hide{cursor:none}.hide #bar{opacity:0;visibility:hidden}.hide #catch{display:block}
#bar button{background:#222;color:#fff;border:1px solid #444;border-radius:6px;padding:6px 10px;font-size:13px;min-width:38px}
#t{flex:1;overflow:hidden;white-space:nowrap;text-overflow:ellipsis;opacity:.8;font-size:12px}
</style>
<div id="st"></div>
<div id="catch"></div>
<div id="bar"><button id="pp">&#10074;&#10074;</button><span id="t"></span><button id="sp">1x</button><button id="mu">Suara</button><button id="fs">&#9974;</button></div>
<script>
var bad={},cur='',L=[$items],i=0,rate=1,muted=true,userMute=null,playing=true,fsOn=false,el=null,yt=null,tok=0,timer=null,GRACE=$BLOCK_GRACE_SECONDS,OPEN=$openAt,CLOSE=$closeAt;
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
function show(a){cur=a[0];var t=++tok,st=g('st'),k=a[1];st.textContent='';el=null;yt=null;muted=userMute!==null?userMute:k!=='AUDIO';
if(k==='YOUTUBE'){var f=document.createElement('iframe');f.allow='autoplay; encrypted-media; picture-in-picture';
f.referrerPolicy='strict-origin-when-cross-origin';
var org=(window.origin&&window.origin.indexOf('http')===0)?'&origin='+encodeURIComponent(window.origin):'';
f.src='https://www.youtube.com/embed/'+a[0]+'?autoplay=1&mute=1&playsinline=1&rel=0&fs=0&controls=1&enablejsapi=1'+org;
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
if(ps===0)done(tok);else if(d.event==='onError'){bad[cur]=1;g('t').textContent='YouTube menolak video ini (kode '+d.info+'), dilewati';done(tok,3000)}});
function akhir(e){return e==='23:59'?'24:00':e}
function inRange(t,s,e){e=akhir(e);return s<e?t>=s&&t<e:t>=s||t<e}
function dua(x){return (x<10?'0':'')+x}
function aktif(a,n,t){if(!inRange(t,a[3],a[4]))return false;
var d=new Date(n),e=akhir(a[4]);if(e<=a[3]&&t<e)d.setDate(d.getDate()-1);
var iso=d.getFullYear()+'-'+dua(d.getMonth()+1)+'-'+dua(d.getDate());
return a[6].indexOf(String(d.getDay()||7))>=0&&(!a[7]||iso>=a[7])&&(!a[8]||iso<=a[8])}
function idle(msg){tok++;el=null;yt=null;g('st').textContent=msg;g('t').textContent='';timer=setTimeout(tick,5000)}
function tick(){var n=new Date(),t=n.toTimeString().slice(0,5),ns=n.getHours()*3600+n.getMinutes()*60+n.getSeconds();
if(OPEN&&CLOSE&&!inRange(t,OPEN,CLOSE)){idle('Layar di luar jam operasional');return}
var on=L.filter(function(a){return !bad[a[0]]&&aktif(a,n,t)});
if(!on.length){idle('Tidak ada iklan pada jam '+t);return}
var a=on[i++%on.length];show(a);g('t').textContent=a[5];
var end=akhir(a[4]),em=(+end.slice(0,2))*60+(+end.slice(3,5)),rem=((em*60-ns)%86400+86400)%86400;if(rem===0)rem=86400;
timer=setTimeout(advance,Math.min(a[2],rem+GRACE)*1000)}
g('pp').onclick=function(){playing=!playing;apply()};
g('sp').onclick=function(){rate=RATES[(RATES.indexOf(rate)+1)%RATES.length];apply()};
g('mu').onclick=function(){muted=!muted;userMute=muted;apply()};
g('fs').onclick=function(){fsOn=!fsOn;send('fs:'+(fsOn?1:0));g('fs').innerHTML=fsOn?'&#10006;':'&#9974;'};
var hideTimer=null,overBar=false;
function wake(){document.body.classList.remove('hide');clearTimeout(hideTimer);
if(!overBar)hideTimer=setTimeout(function(){document.body.classList.add('hide')},3000)}
['mousemove','mousedown','touchstart','keydown'].forEach(function(n){document.addEventListener(n,wake)});
g('bar').onpointerenter=function(e){if(e.pointerType==='mouse'){overBar=true;wake()}};
g('bar').onpointerleave=function(e){if(e.pointerType==='mouse'){overBar=false;wake()}};
wake();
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
fun VideotronScreen(onBack: () -> Unit, initialId: Int = 0) {
    var selectedId by remember { mutableIntStateOf(initialId) }
    var query by remember { mutableStateOf("") }
    var fullscreen by remember { mutableStateOf(false) }
    val onMessage: (String) -> Unit = remember { { m -> if (m.startsWith("fs:")) fullscreen = m == "fs:1" } }
    val vt = Repo.videotrons.firstOrNull { it.id == selectedId }

    AppScaffold(
        title = vt?.name ?: "Videotron",
        onBack = if (vt != null && initialId == 0) ({ selectedId = 0; fullscreen = false }) else onBack,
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
        q.isEmpty() || listOfNotNull(v.name, v.locationDesc, Repo.floorOfVideotron(v)?.name, Repo.siteOfVideotron(v)?.name)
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
    val floor = Repo.floorOfVideotron(v)
    val site = Repo.siteOfVideotron(v)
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
                Text(listOfNotNull(site?.name, floor?.name).joinToString(" \u00B7 "), style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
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
            DrawerSafeHtmlView(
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
    val floor = Repo.floorOfVideotron(vt)
    val site = Repo.siteOfVideotron(vt)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(MapsColors.Blue, MapsColors.BlueDark))).padding(16.dp),
    ) {
        Text(vt.name, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(listOfNotNull(site?.name, floor?.name).joinToString(" \u00B7 "), color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
        if (vt.locationDesc.isNotBlank()) Text(vt.locationDesc, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
        val spec = listOf(
            vt.screenSize, if (vt.orientation == "portrait") "Vertikal" else "Horizontal", vt.resolution, vt.aspectRatio,
            if (vt.openAt.isNotBlank()) "Buka ${vt.openAt}\u2013${vt.closeAt}" else "24 jam",
        ).filter { it.isNotBlank() }.joinToString(" \u00B7 ")
        Text(spec, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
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
                // pengunjung tidak perlu melihat kontrak yang sudah berakhir
                val todayIso = isoDate(today())
                b.schedules.filter { s ->
                    Repo.adContents.firstOrNull { it.id == s.adContentId }
                        ?.let { contractStatus(it.startDate, it.endDate, todayIso) == null } ?: true
                }.forEach { s ->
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
                Text(daysLabel(b.days), style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
            }
        }
    }
}