package com.example.mallmap.ui

import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/** Menampilkan HTML (peta/video). JavaScript mengirim pesan lewat fungsi send(teks). */
@Composable
expect fun HtmlView(html: String, modifier: Modifier, onMessage: (String) -> Unit)

/** Lebar drawer yang sedang terlihat (px). Dibaca saat layout supaya mengikuti animasinya. */
val LocalDrawerShift = staticCompositionLocalOf<() -> Int> { { 0 } }

/** True selama navigation drawer terbuka atau sedang bergerak. */
val LocalDrawerOpen = staticCompositionLocalOf { false }

/** Menutup navigation drawer (disediakan App). */
val LocalCloseDrawer = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * HtmlView adalah elemen native (iframe/WebView) yang selalu tampil di atas gambar Compose, sehingga tidak bisa ditimpa drawer.
 * Selama drawer terbuka, peta/video tetap tampil (tidak dibuat ulang, zoom dan posisi tetap) tetapi digeser ke kanan
 * sebesar lebar drawer. Ukurannya sengaja tidak diubah: WebView Android yang dibuat saat masih sempit (drawer belum
 * tertutup) tetap memakai skala itu, sehingga isinya tampak membesar setelah drawer ditutup. Mengetuk peta saat drawer terbuka akan menutup drawer.
 */
@Composable
fun DrawerSafeHtmlView(html: String, modifier: Modifier, onMessage: (String) -> Unit) {
    val open = LocalDrawerOpen.current
    val close = LocalCloseDrawer.current
    val shift = LocalDrawerShift.current
    Box(modifier) {
        HtmlView(html, Modifier.fillMaxSize().offset { IntOffset(shift(), 0) }) { m ->
            // Laporan otomatis (posisi GPS, geser peta, rute) bukan ketukan: jangan menutup drawer.
            val automatic = m.startsWith("pos:") || m.startsWith("view:") || m.startsWith("route:")
            if (open && !automatic) close() else onMessage(m)
        }
    }
}
