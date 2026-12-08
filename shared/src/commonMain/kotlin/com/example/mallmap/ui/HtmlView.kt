package com.example.mallmap.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Menampilkan HTML (peta/video). JavaScript mengirim pesan lewat fungsi send(teks). */
@Composable
expect fun HtmlView(html: String, modifier: Modifier, onMessage: (String) -> Unit)
