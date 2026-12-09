package com.example.mallmap.ui

import com.example.mallmap.data.Venue

/**
 * Denah statis: gambar + pin venue, bisa dicubit/digeser/di-zoom (tombol + - dan roda mouse di web).
 *
 * - Mode lihat: ketuk pin -> kirim "venue:<id>". Venue [highlightId] berwarna merah dan langsung di-zoom.
 * - Mode pilih ([pickMode]): ketuk denah menaruh pin -> kirim "pin:<x>|<y>" (pecahan 0..1 dari gambar).
 *   [pickX]/[pickY] hanya posisi awal; jangan ikut berubah saat mengetuk supaya WebView tidak dimuat ulang.
 */
internal fun planHtml(
    planUrl: String,
    venues: List<Venue>,
    highlightId: Int = 0,
    pickMode: Boolean = false,
    pickX: Float = -1f,
    pickY: Float = -1f,
): String {
    val pins = venues.filter { it.hasPin }.joinToString(",") { "[${it.id},${it.x},${it.y},${js(it.name)}]" }
    return """<!DOCTYPE html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,user-scalable=no">
<style>
html,body{margin:0;height:100%;background:#eceff1;overflow:hidden;touch-action:none;font:12px sans-serif}
#w{position:absolute;left:0;top:0;transform-origin:0 0}
#w img{display:block;user-select:none;-webkit-user-drag:none;pointer-events:none}
.p{position:absolute;transform:translate(-50%,-100%);transform-origin:50% 100%;background:#1a73e8;color:#fff;padding:2px 6px;border-radius:6px;white-space:nowrap;font-size:11px;border:1px solid #fff;box-shadow:0 1px 3px #0005}
.p.h{background:#d93025;z-index:5}
#z{position:absolute;right:8px;bottom:8px;display:flex;flex-direction:column;gap:4px}
#z button{width:38px;height:38px;border:1px solid #999;border-radius:8px;background:#fff;color:#111;font-size:18px}
#e{position:absolute;left:0;right:0;top:40%;text-align:center;color:#555;display:none}
</style>
<div id="w"><img id="im" src=${js(planUrl)}></div>
<div id="e">Denah gagal dimuat. Periksa link gambar.</div>
<div id="z"><button onclick="zm(1.4)">+</button><button onclick="zm(1/1.4)">-</button><button onclick="fit()">&#8982;</button></div>
<script>
function g(i){return document.getElementById(i)}
function send(t){if(window.Android)Android.send(t);else if(window.webkit&&webkit.messageHandlers.app)webkit.messageHandlers.app.postMessage(t);else parent.postMessage(t,'*')}
var PICK=$pickMode,HL=$highlightId,V=[$pins],im=g('im'),w=g('w'),s=1,tx=0,ty=0,iw=1,ih=1,P={},d0=1,s0=1,moved=0,sx=0,sy=0,mk=null;
function ap(){w.style.transform='translate('+tx+'px,'+ty+'px) scale('+s+')';var k=1/s;
document.querySelectorAll('.p').forEach(function(p){p.style.transform='translate(-50%,-100%) scale('+k+')'})}
function za(cx,cy,f){var n=Math.min(10,Math.max(.1,s*f));f=n/s;tx=cx-(cx-tx)*f;ty=cy-(cy-ty)*f;s=n;ap()}
function zm(f){za(innerWidth/2,innerHeight/2,f)}
function fit(){s=Math.min(innerWidth/iw,innerHeight/ih);tx=(innerWidth-iw*s)/2;ty=(innerHeight-ih*s)/2;ap()}
function mkPin(x,y,name,cls,onclick){var p=document.createElement('div');p.className='p '+cls;p.textContent=name;
p.style.left=(x*100)+'%';p.style.top=(y*100)+'%';if(onclick)p.onclick=onclick;w.appendChild(p);return p}
im.onerror=function(){g('e').style.display='block'};
im.onload=function(){iw=im.naturalWidth||1;ih=im.naturalHeight||1;w.style.width=iw+'px';w.style.height=ih+'px';fit();
if(!PICK)V.forEach(function(v){mkPin(v[1],v[2],v[3],v[0]==HL?'h':'',function(){if(!moved)send('venue:'+v[0])})});
if(PICK&&$pickX>=0)mk=mkPin($pickX,$pickY,'Posisi venue','h');
var t=null;V.forEach(function(v){if(v[0]==HL)t=v});if(t){s=Math.min(10,s*2.5);tx=innerWidth/2-t[1]*iw*s;ty=innerHeight/2-t[2]*ih*s}
ap()};
function dist(){var k=Object.keys(P),a=P[k[0]],b=P[k[1]];return Math.hypot(a.x-b.x,a.y-b.y)||1}
function mid(){var k=Object.keys(P),a=P[k[0]],b=P[k[1]];return{x:(a.x+b.x)/2,y:(a.y+b.y)/2}}
g('z').onpointerdown=function(e){e.stopPropagation()};
document.onpointerdown=function(e){P[e.pointerId]={x:e.clientX,y:e.clientY};if(Object.keys(P).length==1){moved=0;sx=e.clientX;sy=e.clientY}else{d0=dist();s0=s;moved=1}};
document.onpointermove=function(e){var p=P[e.pointerId];if(!p)return;var n=Object.keys(P).length;
if(n==1){tx+=e.clientX-p.x;ty+=e.clientY-p.y;p.x=e.clientX;p.y=e.clientY;if(Math.abs(e.clientX-sx)+Math.abs(e.clientY-sy)>8)moved=1;ap()}
else if(n==2){p.x=e.clientX;p.y=e.clientY;var m=mid();za(m.x,m.y,s0*dist()/d0/s)}};
document.onpointerup=document.onpointercancel=function(e){if(!P[e.pointerId])return;delete P[e.pointerId];
if(Object.keys(P).length==0&&!moved&&PICK&&e.type=='pointerup'){var x=(e.clientX-tx)/s/iw,y=(e.clientY-ty)/s/ih;
if(x>=0&&x<=1&&y>=0&&y<=1){if(mk)mk.remove();mk=mkPin(x,y,'Posisi venue','h');send('pin:'+x+'|'+y)}}};
document.addEventListener('wheel',function(e){e.preventDefault();za(e.clientX,e.clientY,e.deltaY<0?1.15:1/1.15)},{passive:false});
</script>"""
}
