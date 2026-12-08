package com.example.mallmap.ui

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSURL
import platform.WebKit.*
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun HtmlView(html: String, modifier: Modifier, onMessage: (String) -> Unit) {
    val handler = remember {
        object : NSObject(), WKScriptMessageHandlerProtocol {
            override fun userContentController(userContentController: WKUserContentController, didReceiveScriptMessage: WKScriptMessage) {
                onMessage(didReceiveScriptMessage.body.toString())
            }
        }
    }
    key(html) {
        UIKitView(modifier = modifier, factory = {
            val config = WKWebViewConfiguration()
            config.userContentController.addScriptMessageHandler(handler, "app")
            config.allowsInlineMediaPlayback = true
            WKWebView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0), configuration = config).apply {
                loadHTMLString(html, baseURL = NSURL.URLWithString("https://mallmap.local/"))
            }
        })
    }
}
