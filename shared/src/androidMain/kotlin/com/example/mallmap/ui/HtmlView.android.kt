package com.example.mallmap.ui

import androidx.compose.ui.platform.LocalContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.pm.PackageManager
import android.Manifest
import android.util.Log
import android.view.ViewGroup
import android.webkit.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@Composable
actual fun HtmlView(html: String, modifier: Modifier, onMessage: (String) -> Unit) {
    val context = LocalContext.current
    // Jawaban untuk WebView ditahan sampai pengguna menjawab dialog izin Android.
    val pending = remember { mutableListOf<(Boolean) -> Unit>() }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result.values.any { it } // lokasi perkiraan saja sudah cukup
        val waiting = pending.toList()
        pending.clear()
        waiting.forEach { it(granted) }
    }
    key(html) {
        AndroidView(modifier = modifier, factory = { context ->
            WebView(context).apply {
                // Tanpa ukuran eksplisit WebView memakai WRAP_CONTENT, sehingga "height:100%" di HTML
                // menjadi 0 dan peta/video tidak terlihat.
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                )
                webViewClient = WebViewClient() // tautan tetap dibuka di dalam WebView
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true // dibutuhkan embed YouTube
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = object : WebChromeClient() {
                    // Error JavaScript terlihat di Logcat dengan tag "MallMapWeb"
                    override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                        Log.d("MallMapWeb", "${m.message()} (baris ${m.lineNumber()})")
                        return true
                    }
                    override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
                        val permissions = arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION,
                        )
                        if (permissions.any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) {
                            callback.invoke(origin, true, false)
                        } else {
                            // Peta bisa dimuat ulang saat dialog masih terbuka. Meminta izin dua kali
                            // membuat permintaan kedua langsung dianggap ditolak, jadi cukup antre.
                            val first = pending.isEmpty()
                            pending.add { granted -> callback.invoke(origin, granted, false) }
                            if (first) launcher.launch(permissions)
                        }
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
