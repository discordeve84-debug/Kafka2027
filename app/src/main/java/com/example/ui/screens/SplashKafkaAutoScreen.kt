package com.example.ui.screens

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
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
import java.util.concurrent.atomic.AtomicBoolean

object KafkaSplashConfig {
    const val ASSET_URL = "file:///android_asset/splash-launch.html"
    const val BG_COLOR_INT = 0xFF12040F.toInt()
    val BgColor = Color(0xFF12040F)
    const val FALLBACK_TIMEOUT_MS = 6_500L
}

private class SplashKafkaJsBridge(
    private val completed: AtomicBoolean,
    private val onDone: () -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onSplashDone() {
        if (completed.compareAndSet(false, true)) {
            mainHandler.postAtFrontOfQueue { onDone() }
        }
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

    val completedFlag = remember { AtomicBoolean(false) }
    var isDestroyed by remember { mutableStateOf(false) }
    var timersPaused by remember { mutableStateOf(false) }

    val finishOnce: () -> Unit = {
        if (completedFlag.compareAndSet(false, true)) {
            latestOnFinished()
        }
    }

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

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    if (request?.isForMainFrame == true) {
                        finishOnce()
                    }
                }
            }
            addJavascriptInterface(
                SplashKafkaJsBridge(
                    completed = completedFlag,
                    onDone = { latestOnFinished() },
                ),
                "Android",
            )
            loadUrl(KafkaSplashConfig.ASSET_URL)
        }
    }

    // Back button must never bypass or reopen splash unexpectedly.
    BackHandler(enabled = true) { }

    // Safety fallback timer (12s) in case HTML fails to call splashSelesai().
    LaunchedEffect(Unit) {
        delay(KafkaSplashConfig.FALLBACK_TIMEOUT_MS)
        finishOnce()
    }

    DisposableEffect(webView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP,
                -> {
                    if (!isDestroyed) {
                        runCatching {
                            webView.evaluateJavascript(
                                "var b=document.getElementById('bgm');if(b){b.pause();}",
                                null,
                            )
                        }
                        webView.onPause()
                        if (!timersPaused) {
                            webView.pauseTimers()
                            timersPaused = true
                        }
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (!isDestroyed && !completedFlag.get()) {
                        if (timersPaused) {
                            webView.resumeTimers()
                            timersPaused = false
                        }
                        webView.onResume()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            isDestroyed = true
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (timersPaused) {
                runCatching { webView.resumeTimers() }
                timersPaused = false
            }
            runCatching {
                webView.evaluateJavascript(
                    "var b=document.getElementById('bgm');if(b){b.pause();b.src='';}",
                    null,
                )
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
