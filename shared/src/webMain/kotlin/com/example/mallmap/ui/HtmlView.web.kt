package com.example.mallmap.ui

import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.WebElementView
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLIFrameElement
import org.w3c.dom.MessageEvent
import org.w3c.dom.events.Event

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun HtmlView(html: String, modifier: Modifier, onMessage: (String) -> Unit) {
    // Listener hanya dipasang sekali, jadi selalu panggil versi onMessage yang terbaru.
    val latestOnMessage by rememberUpdatedState(onMessage)
    DisposableEffect(Unit) {
        val listener: (Event) -> Unit = { e -> (e as MessageEvent).data?.toString()?.let { latestOnMessage(it) } }
        window.addEventListener("message", listener)
        onDispose { window.removeEventListener("message", listener) }
    }
    key(html) {
        WebElementView(
            factory = {
                (document.createElement("iframe") as HTMLIFrameElement).apply {
                    setAttribute("allow", "geolocation; autoplay; fullscreen; encrypted-media; picture-in-picture")
                    setAttribute("style", "border:0")
                    srcdoc = html
                }
            },
            modifier = modifier,
        )
    }
}