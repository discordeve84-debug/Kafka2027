package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

object KafkaSplashConfig {
    const val ASSET_URL = "file:///android_asset/splash/splash_kafka_auto.html"
    const val BG_COLOR_INT = 0xFF0B0620.toInt()
    val BgColor = Color(0xFF0B0620)
    const val FALLBACK_TIMEOUT_MS = 8_800L
}

private class SplashKafkaJsBridge(
    private val onDone: () -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onSplashDone() {
        mainHandler.post { onDone() }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SplashKafkaAutoScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnFinished by rememberUpdatedState(onFinished)

    var hasCompleted by remember { mutableStateOf(false) }

    val webView = remember(context) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setBackgroundColor(KafkaSplashConfig.BG_COLOR_INT)
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = false
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = true
                allowContentAccess = false
                allowFileAccessFromFileURLs = false
                allowUniversalAccessFromFileURLs = false
                cacheMode = WebSettings.LOAD_NO_CACHE
                setSupportZoom(false)
                builtInZoomControls = false
                displayZoomControls = false
            }
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val url = request?.url?.toString().orEmpty()
                    return url != KafkaSplashConfig.ASSET_URL
                }
            }
            addJavascriptInterface(
                SplashKafkaJsBridge {
                    if (!hasCompleted) {
                        hasCompleted = true
                        latestOnFinished()
                    }
                },
                "Android",
            )
            loadUrl(KafkaSplashConfig.ASSET_URL)
        }
    }

    val stopAudioAndComplete: () -> Unit = {
        runCatching {
            webView.evaluateJavascript("if (window.__stopSplashAudio) window.__stopSplashAudio();", null)
        }
        if (!hasCompleted) {
            hasCompleted = true
            latestOnFinished()
        }
    }

    // Back button must never bypass or reopen splash unexpectedly.
    BackHandler(enabled = true) { }

    // Safety fallback timer in case WebView JS/audio stalls.
    LaunchedEffect(Unit) {
        delay(KafkaSplashConfig.FALLBACK_TIMEOUT_MS)
        stopAudioAndComplete()
    }

    DisposableEffect(webView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    webView.onPause()
                    if (!hasCompleted) {
                        runCatching {
                            webView.evaluateJavascript("if (window.__stopSplashAudio) window.__stopSplashAudio();", null)
                        }
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    webView.onResume()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                webView.evaluateJavascript("if (window.__stopSplashAudio) window.__stopSplashAudio();", null)
            }
            runCatching { webView.removeJavascriptInterface("Android") }
            runCatching { webView.stopLoading() }
            runCatching { webView.loadUrl("about:blank") }
            runCatching { (webView.parent as? ViewGroup)?.removeView(webView) }
            runCatching { webView.destroy() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KafkaSplashConfig.BgColor)
            .testTag("splash_kafka_auto_screen"),
    ) {
        AndroidView(
            factory = { webView },
            update = { view ->
                view.setBackgroundColor(KafkaSplashConfig.BG_COLOR_INT)
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("splash_kafka_auto_webview"),
        )
    }
}
