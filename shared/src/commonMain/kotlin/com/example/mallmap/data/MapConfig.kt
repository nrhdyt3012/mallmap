package com.example.mallmap.data

/**
 * Key gratis CARTO (https://carto.com/basemaps/apikey/) untuk tampilan peta "Voyager" yang lebih bersih.
 * Gratis untuk pemakaian non-komersial. Dibiarkan kosong = tetap memakai OpenStreetMap standar.
 */
const val CARTO_API_KEY = ""
/**
 * Key Google Maps (Maps Demo Key, https://developers.google.com/maps/demo-key). Khusus uji coba, bukan produksi.
 * Dikosongkan = peta memakai Leaflet + OpenStreetMap seperti sebelumnya.
 */
const val GOOGLE_MAPS_API_KEY = "AIzaSyC3P6LawOApMvGVXyBab5CVuXkdKMQjjaY"

private val useGoogle: Boolean get() = GOOGLE_MAPS_API_KEY.isNotBlank()

/** Tag <link>/<script> pustaka peta; Google dimuat dari JavaScript oleh bootMap(). */
fun mapEngineHead(): String =
    if (useGoogle) "" else """<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>"""

/**
 * Fungsi JavaScript yang sama untuk kedua mesin peta, supaya logika halaman tidak bergantung pada Leaflet/Google:
 * createMap(pusat,zoom), mkMarker(lat,lng,label,onClick), mkMe(lat,lng,akurasi), mkLine([[lng,lat]...]),
 * viewTo(lat,lng,zoom), center(), zoom(), onIdle(fn), onClickMap(fn(lat,lng)), bootMap(fn).
 * Marker dan garis punya remove(); marker punya set(lat,lng); titik lokasi saya punya set(lat,lng,akurasi).
 */
fun mapEngineJs(): String = if (useGoogle) googleEngineJs() else leafletEngineJs()

private fun leafletEngineJs(): String = """var map;
function bootMap(fn){fn()}
function createMap(c,z){map=L.map('m').setView(c,z);
${tileLayerJs()}
return map}
function mkMarker(a,b,label,cb){var m=L.marker([a,b]).addTo(map);if(label)m.bindTooltip(label,{permanent:true});if(cb)m.on('click',cb);
return{set:function(x,y){m.setLatLng([x,y])},remove:function(){m.remove()}}}
function mkMe(a,b,acc){var ring=acc?L.circle([a,b],{radius:acc,weight:1}).addTo(map):null,dot=L.circleMarker([a,b],{radius:8,color:'#fff',fillColor:'#1a73e8',fillOpacity:1}).addTo(map);
return{set:function(x,y,r){dot.setLatLng([x,y]);if(ring){ring.setLatLng([x,y]);if(r)ring.setRadius(r)}}}}
function mkLine(co){var l=L.geoJSON({type:'LineString',coordinates:co}).addTo(map);return{remove:function(){l.remove()}}}
function viewTo(a,b,z){map.setView([a,b],z)}
function center(){var c=map.getCenter();return[c.lat,c.lng]}
function zoom(){return map.getZoom()}
function onIdle(cb){map.on('moveend',cb)}
function onClickMap(cb){map.on('click',function(e){cb(e.latlng.lat,e.latlng.lng)})}
"""

private fun googleEngineJs(): String = """var gmap,AdvMarker,PinEl;
window.gm_authFailure=function(){var d=document.createElement('div');d.style.cssText='position:absolute;z-index:2000;top:60px;left:10px;right:10px;background:#fff;color:#b00020;padding:10px;border-radius:8px;font:13px sans-serif';
d.textContent='Key Google Maps ditolak atau kuotanya habis. Periksa GOOGLE_MAPS_API_KEY di MapConfig.kt.';document.body.appendChild(d)};
function bootMap(fn){window.initGm=function(){google.maps.importLibrary('marker').then(function(m){AdvMarker=m.AdvancedMarkerElement;PinEl=m.PinElement;fn()})};
var s=document.createElement('script');s.async=true;
s.src='https://maps.googleapis.com/maps/api/js?key=$GOOGLE_MAPS_API_KEY&callback=initGm&loading=async&v=weekly&language=id&region=ID';document.head.appendChild(s)}
function createMap(c,z){gmap=new google.maps.Map(document.getElementById('m'),{center:{lat:c[0],lng:c[1]},zoom:z,mapId:'DEMO_MAP_ID',
gestureHandling:'greedy',fullscreenControl:false,streetViewControl:false,mapTypeControl:false,clickableIcons:false});return gmap}
function pinEl(label){var w=document.createElement('div');w.style.cssText='display:flex;flex-direction:column;align-items:center;cursor:pointer';
if(label){var t=document.createElement('div');t.textContent=label;t.style.cssText='background:#fff;color:#202124;border-radius:6px;padding:2px 6px;margin-bottom:2px;font:12px sans-serif;white-space:nowrap;box-shadow:0 1px 4px rgba(0,0,0,.4)';w.appendChild(t)}
w.appendChild(new PinEl({background:'#d93025',borderColor:'#a52714',glyphColor:'#fff'}).element);return w}
function mkMarker(a,b,label,cb){var el=pinEl(label);
if(cb)el.addEventListener('click',function(e){e.stopPropagation();cb()});
var m=new AdvMarker({map:gmap,position:{lat:a,lng:b},content:el,gmpClickable:!!cb});
return{set:function(x,y){m.position={lat:x,lng:y}},remove:function(){m.map=null}}}
function mkMe(a,b,acc){var el=document.createElement('div');
el.style.cssText='width:16px;height:16px;border-radius:50%;background:#1a73e8;border:2px solid #fff;box-shadow:0 0 4px rgba(0,0,0,.5);transform:translate(0,50%)';
var m=new AdvMarker({map:gmap,position:{lat:a,lng:b},content:el,zIndex:2});
var ring=acc?new google.maps.Circle({map:gmap,center:{lat:a,lng:b},radius:acc,strokeColor:'#1a73e8',strokeWeight:1,fillColor:'#1a73e8',fillOpacity:.15,clickable:false}):null;
return{set:function(x,y,r){var p={lat:x,lng:y};m.position=p;if(ring){ring.setCenter(p);if(r)ring.setRadius(r)}}}}
function mkLine(co){var l=new google.maps.Polyline({map:gmap,path:co.map(function(c){return{lat:c[1],lng:c[0]}}),strokeColor:'#1a73e8',strokeWeight:5,strokeOpacity:.9});
return{remove:function(){l.setMap(null)}}}
function viewTo(a,b,z){gmap.setCenter({lat:a,lng:b});gmap.setZoom(z)}
function center(){var c=gmap.getCenter();return[c.lat(),c.lng()]}
function zoom(){return gmap.getZoom()}
function onIdle(cb){gmap.addListener('idle',cb)}
function onClickMap(cb){gmap.addListener('click',function(e){cb(e.latLng.lat(),e.latLng.lng())})}
"""

/** Baris JavaScript Leaflet yang menambahkan lapisan peta ke `map`. */
fun tileLayerJs(): String =
    if (CARTO_API_KEY.isBlank()) {
        "L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'&copy; OpenStreetMap'}).addTo(map);"
    } else {
        "L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png?key=$CARTO_API_KEY'," +
            "{subdomains:'abcd',maxZoom:20,attribution:'&copy; OpenStreetMap &copy; CARTO'}).addTo(map);"
    }
