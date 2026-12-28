package com.mohamed.hbshare.web

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewClientCompat
import org.json.JSONObject

/**
 * المتصفح المشترك: صفحة محلية بتشغّل SDK بتاع هايبربيم جوه WebView.
 * لو الـSDK فشل (WebView قديم مثلاً) بنرجع نفتح لينك الجلسة مباشرة.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PlayerWeb(
    embedUrl: String,
    adminToken: String,
    modifier: Modifier = Modifier,
    onReady: (String) -> Unit = {},
    onFallback: () -> Unit = {},
) {
    val context = LocalContext.current
    val handler = remember { Handler(Looper.getMainLooper()) }

    val webView = remember(embedUrl) {
        WebView(context).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webChromeClient = WebChromeClient()
        }
    }

    val loader = remember {
        WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()
    }

    DisposableEffect(webView) {
        val bridge = Bridge(
            handler = handler,
            onLoaded = {
                webView.evaluateJavascript(
                    "window.hbs && window.hbs.start(${JSONObject.quote(embedUrl)}, ${JSONObject.quote(adminToken)});",
                    null,
                )
            },
            onReady = { userId -> onReady(userId) },
            onFallback = {
                onFallback()
                if (embedUrl.isNotBlank()) webView.loadUrl(embedUrl)
            },
        )
        webView.addJavascriptInterface(bridge, "Android")
        webView.webViewClient = object : WebViewClientCompat() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest,
            ): WebResourceResponse? = loader.shouldInterceptRequest(request.url)
        }
        PlayerBridge.evaluate = { code -> webView.evaluateJavascript(code, null) }
        webView.loadUrl("https://appassets.androidplatform.net/assets/player.html")

        onDispose {
            PlayerBridge.evaluate = null
            runCatching { webView.destroy() }
        }
    }

    AndroidView(factory = { webView }, modifier = modifier)
}

private class Bridge(
    private val handler: Handler,
    private val onLoaded: () -> Unit,
    private val onReady: (String) -> Unit,
    private val onFallback: () -> Unit,
) {
    @JavascriptInterface
    fun post(json: String) {
        handler.post {
            runCatching {
                val o = JSONObject(json)
                when (o.optString("t")) {
                    "loaded" -> onLoaded()
                    "ready" -> onReady(o.optString("userId"))
                    "fallback" -> onFallback()
                }
            }
        }
    }
}
