package com.example.mallmap.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Menampilkan HTML (peta/video). JavaScript mengirim pesan lewat fungsi send(teks). */
@Composable
expect fun HtmlView(html: String, modifier: Modifier, onMessage: (String) -> Unit)

/** True selama navigation drawer terbuka atau sedang bergerak. */
val LocalDrawerOpen = staticCompositionLocalOf { false }

/** Menutup navigation drawer (disediakan App). */
val LocalCloseDrawer = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * HtmlView adalah elemen native (iframe/WebView) yang selalu tampil di atas gambar Compose, sehingga tidak bisa ditimpa drawer.
 * Selama drawer terbuka, peta/video tetap tampil (tidak dibuat ulang, zoom dan posisi tetap) tetapi digeser ke kanan
 * sebesar lebar drawer. Mengetuk peta saat drawer terbuka akan menutup drawer.
 */
@Composable
fun DrawerSafeHtmlView(html: String, modifier: Modifier, onMessage: (String) -> Unit) {
    val open = LocalDrawerOpen.current
    val close = LocalCloseDrawer.current
    BoxWithConstraints(modifier) {
        // Lebar drawer Material 3: maksimal 360dp, dan menyisakan 56dp di layar sempit.
        val shift = if (open) minOf(360.dp, maxWidth - 56.dp).coerceAtLeast(0.dp) else 0.dp
        HtmlView(html, Modifier.fillMaxSize().padding(start = shift)) { m -> if (open) close() else onMessage(m) }
    }
}