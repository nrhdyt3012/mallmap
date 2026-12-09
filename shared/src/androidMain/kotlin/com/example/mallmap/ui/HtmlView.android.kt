package com.example.mallmap.ui

import android.webkit.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@Composable
actual fun HtmlView(html: String, modifier: Modifier, onMessage: (String) -> Unit) {
    key(html) {
        AndroidView(modifier = modifier, factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true // dibutuhkan embed YouTube
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = object : WebChromeClient() {
                    override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
                        callback.invoke(origin, true, false)
                    }
                }
                addJavascriptInterface(object {
                    @JavascriptInterface
                    fun send(message: String) { post { onMessage(message) } }
                }, "Android")
                loadDataWithBaseURL("https://mallmap.local/", html, "text/html", "utf-8", null)
            }
        }, onRelease = { it.destroy() })
    }
}
