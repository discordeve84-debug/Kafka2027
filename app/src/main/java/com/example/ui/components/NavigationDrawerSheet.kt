package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.BuildConfig
import com.example.Routes
import com.example.data.local.ModelQuotaStatus
import com.example.data.local.TokenBarQuotaMath
import com.example.data.security.MenuWebViewConfig
import com.example.data.settings.AppThemeMode
import com.example.data.settings.CustomThemeStore
import com.example.data.settings.HomeThemeAssetResponder
import com.example.data.settings.ThemeStorage
import com.example.data.settings.findActivity
import com.example.ui.theme.AppMotion
import org.json.JSONObject
import kotlin.math.roundToInt

enum class DrawerDestination(val key: String, val label: String) {
    HOME("home", "Home"),
    CHAT("chat", "Chat"),
    PERSONALITY("persona", "Persona"),
    ROLEPLAY("roleplay", "Roleplay"),
    STATS("stat", "Statistik token"),
    ROLEPLAY_STATS("statrp", "Statistik token roleplay"),
    SECURITY("security", "Security"),
    THEME("theme", "Theme"),
    THEME_BUILD("themebuild", "Theme Build"),
    HERMES("hermes", "File Hermes"),
    DASHBOARD("router", "Dashboard 9Router"),
    OPENCODE("opencode", "OpenCode Web"),
    SETTINGS("settings", "Pengaturan"),
    ;

    companion object {
        fun fromMenuId(rawId: String?): DrawerDestination? {
            return when (rawId?.trim()?.lowercase()) {
                "home" -> HOME
                "chat" -> CHAT
                "persona" -> PERSONALITY
                "roleplay" -> ROLEPLAY
                "stat", "statistik" -> STATS
                "statrp", "statistik_roleplay", "statistik token roleplay" -> ROLEPLAY_STATS
                "security" -> SECURITY
                "theme" -> THEME
                "themebuild", "theme_build", "theme build" -> THEME_BUILD
                "hermes", "file" -> HERMES
                "router" -> DASHBOARD
                "opencode" -> OPENCODE
                "settings", "pengaturan" -> SETTINGS
                else -> null
            }
        }

        fun activeMenuIdForRoute(route: String?): String = when (route) {
            Routes.CHAT -> CHAT.key
            Routes.PERSONALITY -> PERSONALITY.key
            Routes.ROLEPLAY -> ROLEPLAY.key
            Routes.STATS -> STATS.key
            Routes.ROLEPLAY_STATS -> ROLEPLAY_STATS.key
            Routes.SECURITY -> SECURITY.key
            Routes.THEME -> THEME.key
            Routes.THEME_BUILD -> THEME_BUILD.key
            Routes.SETTINGS, Routes.DEBUG, Routes.GITHUB -> SETTINGS.key
            else -> HOME.key
        }
    }
}

object DrawerLayoutConfig {
    const val DRAWER_WIDTH_FRACTION = 0.84f
    const val DRAWER_MAX_WIDTH_DP = 360f
    const val DRAWER_ANIMATION_DURATION_MS = 180
    const val DRAWER_CLOSE_DURATION_MS = 160
    const val DRAWER_SCRIM_DURATION_MS = 180
    val DrawerEasing = CubicBezierEasing(0.16f, 1.0f, 0.3f, 1.0f)
    val ScrimEasing = CubicBezierEasing(0.16f, 1.0f, 0.3f, 1.0f)

    val DrawerScrimColor = Color(0xB8080208)
    val DrawerScrimAccentColor = Color(0x4DFF2FB3)
    val LoveButtonPink = Color(0xFFFF3FB8)

    fun computeDrawerWidthDp(screenWidthDp: Float): Float =
        (screenWidthDp.coerceAtLeast(1f) * DRAWER_WIDTH_FRACTION).coerceAtMost(DRAWER_MAX_WIDTH_DP)

    fun routeForDestination(destination: DrawerDestination): String? = when (destination) {
        DrawerDestination.HOME -> Routes.HOME
        DrawerDestination.CHAT -> Routes.CHAT
        DrawerDestination.PERSONALITY -> Routes.PERSONALITY
        DrawerDestination.ROLEPLAY -> Routes.ROLEPLAY
        DrawerDestination.STATS -> Routes.STATS
        DrawerDestination.ROLEPLAY_STATS -> Routes.ROLEPLAY_STATS
        DrawerDestination.SECURITY -> Routes.SECURITY
        DrawerDestination.THEME -> Routes.THEME
        DrawerDestination.THEME_BUILD -> Routes.THEME_BUILD
        DrawerDestination.SETTINGS -> Routes.SETTINGS
        DrawerDestination.HERMES,
        DrawerDestination.DASHBOARD,
        DrawerDestination.OPENCODE,
        -> null
    }
}

object DrawerWebViewCacheManager {
    private const val PREFS_NAME = "drawer_webview_cache_prefs"
    private const val KEY_LAST_VERSION = "last_drawer_version_name"

    fun clearCacheIfVersionChanged(
        context: Context,
        webView: WebView,
        currentVersionName: String = BuildConfig.VERSION_NAME,
    ): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastVersion = prefs.getString(KEY_LAST_VERSION, null)
        return if (lastVersion != currentVersionName) {
            webView.clearCache(true)
            prefs.edit().putString(KEY_LAST_VERSION, currentVersionName).apply()
            true
        } else {
            false
        }
    }

    fun getLastCachedVersion(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_VERSION, null)
}

class DrawerAndroidJsBridge(
    private val onMenuSelectedCallback: (String, String) -> Unit,
    private val onCloseDrawerCallback: () -> Unit,
    private val onThemeSelectedCallback: (String) -> Unit = {},
    private val onGetThemeCallback: () -> String = { ThemeStorage.MODE_NORMAL },
    private val onSetThemeAndExitCallback: (String) -> Boolean = { false },
    private val onQuotaCountdownElapsedCallback: () -> Unit = {},
    private val onCloseAppCallback: () -> Unit = {},
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onMenuSelected(id: String?, target: String?) {
        mainHandler.post {
            onMenuSelectedCallback(id.orEmpty(), target.orEmpty())
        }
    }

    @JavascriptInterface
    fun closeDrawer() {
        mainHandler.post {
            onCloseDrawerCallback()
        }
    }

    @JavascriptInterface
    fun onThemeSelected(mode: String?) {
        mainHandler.post {
            onThemeSelectedCallback(mode.orEmpty())
        }
    }

    @JavascriptInterface
    fun getTheme(): String = runCatching { onGetThemeCallback() }.getOrDefault(ThemeStorage.MODE_NORMAL)

    @JavascriptInterface
    fun setThemeAndExit(mode: String?): Boolean =
        runCatching { onSetThemeAndExitCallback(mode.orEmpty()) }.getOrDefault(false)

    @JavascriptInterface
    fun applyThemeAndClose(mode: String?): Boolean =
        runCatching { onSetThemeAndExitCallback(mode.orEmpty()) }.getOrDefault(false)

    @JavascriptInterface
    fun closeApp() {
        mainHandler.post {
            onCloseAppCallback()
        }
    }

    @JavascriptInterface
    fun onQuotaCountdownElapsed() {
        mainHandler.post {
            onQuotaCountdownElapsedCallback()
        }
    }
}

class DrawerWebViewController {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var webView: WebView? = null
    private var attachedBridge: DrawerAndroidJsBridge? = null
    private var loadedUrl: String? = null
    private var isPageReady: Boolean = false
    private var isInteractive: Boolean = false
    private var onPageReadyCallback: (() -> Unit)? = null
    private val pendingScripts = mutableListOf<String>()
    private var lastSyncedSafeInsets: Pair<Int, Int>? = null
    private var lastSyncedActiveMenuId: String? = null
    private var lastSyncedToken: Pair<Long, Long>? = null
    private var lastSyncedRoleplayToken: Pair<Long, Long>? = null
    private var lastSyncedQuotaJson: String? = null
    private var lastSyncedThemeId: String? = null

    var onMenuSelectedAction: (String, String) -> Unit = { _, _ -> }
    var onCloseDrawerAction: () -> Unit = {}
    var onThemeSelectedAction: (String) -> Unit = {}
    var onQuotaCountdownElapsedAction: () -> Unit = {}

    fun setInteractive(interactive: Boolean) {
        val wasInteractive = isInteractive
        isInteractive = interactive
        val wv = webView ?: return
        wv.isEnabled = interactive
        wv.isFocusable = interactive
        wv.isFocusableInTouchMode = interactive
        wv.importantForAccessibility = if (interactive) {
            View.IMPORTANT_FOR_ACCESSIBILITY_YES
        } else {
            View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
        if (!wasInteractive && interactive) {
            wv.invalidate()
        }
    }

    fun setOnPageReadyListener(listener: (() -> Unit)?) {
        onPageReadyCallback = listener
        if (isPageReady) {
            listener?.invoke()
        }
    }

    fun evaluateJs(script: String) {
        val runOnMain = Runnable {
            val wv = webView
            if (wv == null || !isPageReady) {
                pendingScripts.add(script)
                return@Runnable
            }
            wv.evaluateJavascript(script, null)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runOnMain.run()
        } else {
            mainHandler.post(runOnMain)
        }
    }

    private fun resetSyncedCache() {
        lastSyncedSafeInsets = null
        lastSyncedActiveMenuId = null
        lastSyncedToken = null
        lastSyncedRoleplayToken = null
        lastSyncedQuotaJson = null
        lastSyncedThemeId = null
    }

    fun syncSafeInsets(topDp: Int, bottomDp: Int) {
        val key = topDp to bottomDp
        if (lastSyncedSafeInsets == key) return
        lastSyncedSafeInsets = key
        evaluateJs("if(window.setSafeInsets){window.setSafeInsets($topDp,$bottomDp);}")
    }

    fun syncToken(usedTokens: Long, dailyTokenLimit: Long) {
        val safeUsed = usedTokens.coerceAtLeast(0L)
        val safeLimit = dailyTokenLimit.coerceAtLeast(0L)
        val key = safeUsed to safeLimit
        if (lastSyncedToken == key) return
        lastSyncedToken = key
        evaluateJs("if(window.Drawer&&Drawer.setToken){Drawer.setToken($safeUsed,$safeLimit);}")
    }

    fun syncRoleplayToken(usedTokens: Long, dailyTokenLimit: Long) {
        val safeUsed = usedTokens.coerceAtLeast(0L)
        val safeLimit = dailyTokenLimit.coerceAtLeast(0L)
        val key = safeUsed to safeLimit
        if (lastSyncedRoleplayToken == key) return
        lastSyncedRoleplayToken = key
        evaluateJs("if(window.Drawer&&Drawer.setRoleplayToken){Drawer.setRoleplayToken($safeUsed,$safeLimit);}")
    }

    fun syncQuotaState(
        usedTokens: Long,
        dailyTokenLimit: Long,
        roleplayUsedTokens: Long,
        roleplayDailyTokenLimit: Long,
        modelQuotaStatus: ModelQuotaStatus?,
    ) {
        val regState = TokenBarQuotaMath.resolveBarState(
            localUsedTokens = usedTokens,
            localDailyLimit = dailyTokenLimit,
            modelQuota = modelQuotaStatus,
        )
        val rpState = TokenBarQuotaMath.resolveBarState(
            localUsedTokens = roleplayUsedTokens,
            localDailyLimit = roleplayDailyTokenLimit,
            modelQuota = modelQuotaStatus,
        )
        val json = JSONObject().apply {
            put("regPercent", regState.remainingPercent)
            put("regExhausted", regState.isExhausted)
            put("regRefillAtMs", regState.refillAtEpochMs ?: 0L)
            put("rpPercent", rpState.remainingPercent)
            put("rpExhausted", rpState.isExhausted)
            put("rpRefillAtMs", rpState.refillAtEpochMs ?: 0L)
        }.toString()
        if (lastSyncedQuotaJson == json) return
        lastSyncedQuotaJson = json
        evaluateJs("if(window.Drawer&&Drawer.setQuotaState){Drawer.setQuotaState($json);}")
    }

    fun syncActiveMenu(menuId: String) {
        if (lastSyncedActiveMenuId == menuId) return
        lastSyncedActiveMenuId = menuId
        evaluateJs("if(window.setActiveMenu){window.setActiveMenu(${JSONObject.quote(menuId)});}")
    }

    fun notifyDrawerOpened() {
        evaluateJs("if(window.Drawer&&Drawer.playOpenAnim){Drawer.playOpenAnim();}")
    }

    fun syncTheme(modeId: String, forceReapply: Boolean = false) {
        lastSyncedThemeId = modeId
        val quoted = JSONObject.quote(modeId)
        val appCtx = webView?.context?.applicationContext
        val customDrawerFile = appCtx?.let {
            CustomThemeStore.resolveActiveSlotFile(it, HomeThemeAssetResponder.SLOT_DRAWER)
        }
        val baseJs = if (forceReapply) {
            "if(window.Theme&&Theme.set){Theme.set($quoted);}else if(window.setTheme){window.setTheme($quoted);}"
        } else {
            "if(window.Theme&&Theme.get&&Theme.set){if(Theme.get()!==$quoted)Theme.set($quoted);}else if(window.setTheme){window.setTheme($quoted);}"
        }
        val overrideJs = if (customDrawerFile != null) {
            val url = "${HomeThemeAssetResponder.assetUrlFor(modeId, HomeThemeAssetResponder.SLOT_DRAWER)}?v=${customDrawerFile.lastModified()}"
            val cssVal = JSONObject.quote("url(\"$url\")")
            "try{document.documentElement.style.setProperty('--img-drawer',$cssVal);}catch(e){}"
        } else {
            ""
        }
        evaluateJs("$baseJs$overrideJs")
    }

    fun preload(
        context: Context,
        versionName: String = BuildConfig.VERSION_NAME,
        themeMode: AppThemeMode = ThemeStorage.getThemeMode(context),
    ) {
        if (webView == null) {
            obtainWebView(context = context, versionName = versionName, themeMode = themeMode)
        }
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    fun obtainWebView(
        context: Context,
        versionName: String = BuildConfig.VERSION_NAME,
        themeMode: AppThemeMode = ThemeStorage.getThemeMode(context),
    ): WebView {
        val targetUrl = MenuWebViewConfig.resolveDrawerUrl(context, versionName, themeMode)
        require(MenuWebViewConfig.isAllowedBridgeUrl(targetUrl)) {
            "URL WebView drawer tidak diizinkan: $targetUrl"
        }

        val existing = webView
        if (existing != null) {
            (existing.parent as? ViewGroup)?.removeView(existing)
            if (loadedUrl != targetUrl) {
                if (MenuWebViewConfig.isSameDocumentIgnoringThemeQuery(loadedUrl, targetUrl)) {
                    loadedUrl = targetUrl
                    syncTheme(themeMode.id)
                } else {
                    isPageReady = false
                    loadedUrl = targetUrl
                    resetSyncedCache()
                    DrawerWebViewCacheManager.clearCacheIfVersionChanged(context, existing, versionName)
                    existing.loadUrl(targetUrl)
                }
            }
            return existing
        }

        val appContext = context.applicationContext
        val hostActivity = context.findActivity()
        val bridge = DrawerAndroidJsBridge(
            onMenuSelectedCallback = { id, target ->
                val dest = DrawerDestination.fromMenuId(id)
                if (dest != null && DrawerLayoutConfig.routeForDestination(dest) != null) {
                    lastSyncedActiveMenuId = dest.key
                }
                onMenuSelectedAction(id, target)
            },
            onCloseDrawerCallback = { onCloseDrawerAction() },
            onThemeSelectedCallback = { mode ->
                lastSyncedThemeId = mode
                onThemeSelectedAction(mode)
            },
            onGetThemeCallback = { ThemeStorage.getTheme(appContext) },
            onSetThemeAndExitCallback = { rawMode ->
                if (CustomThemeStore.isCustomModeId(rawMode)) {
                    val slug = CustomThemeStore.extractCustomSlug(rawMode)
                    val packName = slug?.let { CustomThemeStore.getPackName(appContext, it) }
                    val ok = slug != null && packName != null && CustomThemeStore.setActiveSlug(appContext, slug)
                    val message = if (ok) {
                        "Tema $packName disimpan"
                    } else {
                        "Paket tema tidak ditemukan"
                    }
                    mainHandler.post {
                        android.widget.Toast.makeText(appContext, message, android.widget.Toast.LENGTH_SHORT).show()
                        if (ok) {
                            onThemeSelectedAction(rawMode)
                            com.example.data.settings.AppExitHelper.finishForThemeApply(
                                context = appContext,
                                activity = hostActivity ?: context.findActivity(),
                            )
                        }
                    }
                    ok
                } else {
                    val result = synchronized(com.example.data.settings.LoadingStorage.writeLock) {
                        val requestedValid = ThemeStorage.isKnownModeId(rawMode)
                        val candidateMode = AppThemeMode.fromId(rawMode)
                        val assetsOk = requestedValid && ThemeStorage.hasValidThemeAssets(appContext, candidateMode)
                        val targetMode = if (assetsOk) candidateMode else AppThemeMode.NORMAL
                        val (savedId, committed) = ThemeStorage.setThemeCommitStrict(appContext, targetMode.id)
                        if (!assetsOk) {
                            Triple(savedId, false, "File tema tidak ditemukan, memakai tema Normal")
                        } else if (!committed) {
                            ThemeStorage.setThemeCommitStrict(appContext, ThemeStorage.MODE_NORMAL)
                            Triple(ThemeStorage.MODE_NORMAL, false, "Gagal menyimpan tema, memakai tema Normal")
                        } else {
                            CustomThemeStore.clearActiveCustomTheme(appContext)
                            Triple(savedId, true, "Tema ${candidateMode.label} disimpan")
                        }
                    }
                    val (cleanMode, ok, message) = result
                    mainHandler.post {
                        android.widget.Toast.makeText(appContext, message, android.widget.Toast.LENGTH_SHORT).show()
                        lastSyncedThemeId = cleanMode
                        onThemeSelectedAction(cleanMode)
                        if (ok) {
                            com.example.data.settings.AppExitHelper.finishForThemeApply(
                                context = appContext,
                                activity = hostActivity ?: context.findActivity(),
                            )
                        }
                    }
                    ok
                }
            },
            onQuotaCountdownElapsedCallback = { onQuotaCountdownElapsedAction() },
            onCloseAppCallback = {
                com.example.data.settings.AppExitHelper.closeAppCleanly(
                    context = appContext,
                    activity = hostActivity ?: context.findActivity(),
                )
            },
        )
        attachedBridge = bridge

        val wv = WebView(context).apply {
            setBackgroundColor(AndroidColor.parseColor("#12060F"))
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            clipToOutline = true
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            isNestedScrollingEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            setInitialScale(MenuWebViewConfig.INITIAL_SCALE)
            setOnTouchListener { _, _ -> !isInteractive }

            settings.apply {
                javaScriptEnabled = MenuWebViewConfig.JAVA_SCRIPT_ENABLED
                allowFileAccess = MenuWebViewConfig.ALLOW_FILE_ACCESS
                domStorageEnabled = MenuWebViewConfig.DOM_STORAGE_ENABLED
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = MenuWebViewConfig.ALLOW_UNIVERSAL_ACCESS_FROM_FILE_URLS
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = MenuWebViewConfig.ALLOW_FILE_ACCESS_FROM_FILE_URLS
                setSupportZoom(MenuWebViewConfig.SUPPORT_ZOOM)
                builtInZoomControls = MenuWebViewConfig.BUILT_IN_ZOOM_CONTROLS
                displayZoomControls = false
                useWideViewPort = MenuWebViewConfig.USE_WIDE_VIEW_PORT
                loadWithOverviewMode = MenuWebViewConfig.LOAD_WITH_OVERVIEW_MODE
                textZoom = MenuWebViewConfig.TEXT_ZOOM
                cacheMode = android.webkit.WebSettings.LOAD_NO_CACHE
            }

            addJavascriptInterface(bridge, "Android")

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): WebResourceResponse? {
                    return HomeThemeAssetResponder.tryIntercept(appContext, request)
                        ?: super.shouldInterceptRequest(view, request)
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val reqUri = request?.url
                    if (HomeThemeAssetResponder.isHomeThemeAssetUrl(reqUri)) {
                        return false
                    }
                    val reqUrl = reqUri?.toString()
                    return !MenuWebViewConfig.isAllowedBridgeUrl(reqUrl)
                }

                @Deprecated("Deprecated in Java")
                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                    val parsed = url?.let { runCatching { Uri.parse(it) }.getOrNull() }
                    if (HomeThemeAssetResponder.isHomeThemeAssetUrl(parsed)) {
                        return false
                    }
                    return !MenuWebViewConfig.isAllowedBridgeUrl(url)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    view?.scrollTo(0, 0)
                    if (MenuWebViewConfig.isAllowedBridgeUrl(url)) {
                        isPageReady = true
                        flushPendingScripts()
                        onPageReadyCallback?.invoke()
                    }
                }
            }
        }

        webView = wv
        loadedUrl = targetUrl
        isPageReady = false
        resetSyncedCache()
        setInteractive(isInteractive)
        DrawerWebViewCacheManager.clearCacheIfVersionChanged(context, wv, versionName)
        wv.loadUrl(targetUrl)
        return wv
    }

    private fun flushPendingScripts() {
        val wv = webView ?: return
        if (!isPageReady || pendingScripts.isEmpty()) return
        val toRun = pendingScripts.toList()
        pendingScripts.clear()
        wv.post {
            if (!isPageReady) {
                pendingScripts.addAll(0, toRun)
                return@post
            }
            toRun.forEach { script ->
                wv.evaluateJavascript(script, null)
            }
        }
    }

    fun destroy() {
        mainHandler.removeCallbacksAndMessages(null)
        pendingScripts.clear()
        isPageReady = false
        onPageReadyCallback = null
        resetSyncedCache()
        val wv = webView
        webView = null
        attachedBridge = null
        if (wv != null) {
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.setOnTouchListener(null)
            wv.removeJavascriptInterface("Android")
            wv.stopLoading()
            wv.destroy()
        }
    }
}

private const val HEART_SVG_PATH =
    "M12 20.5s-7.5-4.6-9.3-9.3C1.6 8 3.4 5 6.6 5c2 0 3.5 1.1 5.4 3.2C13.9 6.1 15.4 5 17.4 5c3.2 0 5 3 3.9 6.2-1.8 4.7-9.3 9.3-9.3 9.3z"

private val parsedHeartNodes by lazy {
    PathParser().parsePathString(HEART_SVG_PATH).toNodes()
}

@Composable
fun LoveMenuButton(
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    contentDescription: String = "Buka menu",
) {
    val context = LocalContext.current
    val heartColor = DrawerLayoutConfig.LoveButtonPink
    val basePath = remember {
        Path().apply { parsedHeartNodes.toPath(this) }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = AppMotion.tweenSpec(context, AppMotion.PRESS_DURATION_MS),
        label = "love_menu_scale",
    )
    IconButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(heartColor.copy(alpha = 0.12f)),
        ) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val sx = size.width / 24f
                val sy = size.height / 24f
                drawIntoCanvas { canvas ->
                    canvas.save()
                    canvas.scale(sx, sy)
                    val strokePx = (2.dp.toPx() / sx).coerceAtLeast(1.6f)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val glowPaint = Paint().apply {
                            isAntiAlias = true
                            style = PaintingStyle.Stroke
                            strokeWidth = strokePx * 1.45f
                            strokeCap = StrokeCap.Round
                            strokeJoin = StrokeJoin.Round
                            color = heartColor.copy(alpha = 0.65f)
                            asFrameworkPaint().maskFilter = BlurMaskFilter(
                                (4.dp.toPx() / sx).coerceAtLeast(1.5f),
                                BlurMaskFilter.Blur.NORMAL,
                            )
                        }
                        canvas.drawPath(basePath, glowPaint)
                    } else {
                        drawPath(
                            path = basePath,
                            color = heartColor.copy(alpha = 0.30f),
                            style = Stroke(
                                width = strokePx * 2.1f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                    drawPath(
                        path = basePath,
                        color = heartColor,
                        style = Stroke(
                            width = strokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                    canvas.restore()
                }
            }
        }
    }
}

@Composable
fun EdgeToEdgeDrawerHost(
    isOpen: Boolean,
    allowPreload: Boolean,
    activeMenuId: String,
    usedTokens: Long,
    dailyTokenLimit: Long,
    onCloseDrawer: () -> Unit,
    onSelectDestination: (DrawerDestination) -> Unit,
    modifier: Modifier = Modifier,
    themeMode: AppThemeMode = AppThemeMode.NORMAL,
    customThemeRevision: Int = 0,
    onThemeSelected: (String) -> Unit = {},
    roleplayUsedTokens: Long = 0L,
    roleplayDailyTokenLimit: Long = dailyTokenLimit,
    modelQuotaStatus: ModelQuotaStatus? = null,
    onQuotaCountdownElapsed: () -> Unit = {},
    onDrawerBusyChanged: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val drawerController = remember { DrawerWebViewController() }
    var pageReady by remember { mutableStateOf(false) }
    var hasMountedWebView by remember { mutableStateOf(allowPreload || isOpen) }

    val currentOnClose by rememberUpdatedState(onCloseDrawer)
    val currentOnSelect by rememberUpdatedState(onSelectDestination)
    val currentOnThemeSelected by rememberUpdatedState(onThemeSelected)
    val currentOnQuotaElapsed by rememberUpdatedState(onQuotaCountdownElapsed)

    DisposableEffect(drawerController) {
        drawerController.onCloseDrawerAction = { currentOnClose() }
        drawerController.onThemeSelectedAction = { mode -> currentOnThemeSelected(mode) }
        drawerController.onQuotaCountdownElapsedAction = { currentOnQuotaElapsed() }
        drawerController.onMenuSelectedAction = { id, _ ->
            DrawerDestination.fromMenuId(id)?.let { destination ->
                currentOnSelect(destination)
            }
        }
        drawerController.setOnPageReadyListener {
            pageReady = true
        }
        onDispose {
            drawerController.setOnPageReadyListener(null)
            drawerController.destroy()
        }
    }

    LaunchedEffect(allowPreload, isOpen) {
        if ((allowPreload || isOpen) && !hasMountedWebView) {
            hasMountedWebView = true
        }
    }

    LaunchedEffect(isOpen, pageReady) {
        if (isOpen && pageReady) {
            drawerController.notifyDrawerOpened()
        }
    }

    val systemBarsPadding = WindowInsets.systemBars.asPaddingValues()
    val safeTopDp = systemBarsPadding.calculateTopPadding().value.roundToInt().coerceAtLeast(0)
    val safeBottomDp = systemBarsPadding.calculateBottomPadding().value.roundToInt().coerceAtLeast(0)

    LaunchedEffect(pageReady, safeTopDp, safeBottomDp) {
        if (pageReady) {
            drawerController.syncSafeInsets(safeTopDp, safeBottomDp)
        }
    }

    LaunchedEffect(pageReady, activeMenuId) {
        if (pageReady) {
            drawerController.syncActiveMenu(activeMenuId)
        }
    }

    LaunchedEffect(pageReady, themeMode, customThemeRevision) {
        if (pageReady) {
            drawerController.syncTheme(themeMode.id, forceReapply = customThemeRevision > 0)
        }
    }

    LaunchedEffect(
        pageReady,
        usedTokens,
        roleplayUsedTokens,
        dailyTokenLimit,
        roleplayDailyTokenLimit,
        modelQuotaStatus,
    ) {
        if (pageReady) {
            drawerController.syncToken(usedTokens, dailyTokenLimit)
            drawerController.syncRoleplayToken(roleplayUsedTokens, roleplayDailyTokenLimit)
            drawerController.syncQuotaState(
                usedTokens = usedTokens,
                dailyTokenLimit = dailyTokenLimit,
                roleplayUsedTokens = roleplayUsedTokens,
                roleplayDailyTokenLimit = roleplayDailyTokenLimit,
                modelQuotaStatus = modelQuotaStatus,
            )
        }
    }

    val drawerWidth = remember(configuration.screenWidthDp) {
        DrawerLayoutConfig.computeDrawerWidthDp(configuration.screenWidthDp.toFloat()).dp
    }
    val drawerWidthPx = with(density) { drawerWidth.toPx() }

    val drawerDurationMs = remember(context, isOpen) {
        val base = if (isOpen) {
            DrawerLayoutConfig.DRAWER_ANIMATION_DURATION_MS
        } else {
            DrawerLayoutConfig.DRAWER_CLOSE_DURATION_MS
        }
        AppMotion.durationMs(context, base)
    }
    val scrimDurationMs = remember(context) {
        AppMotion.durationMs(context, DrawerLayoutConfig.DRAWER_SCRIM_DURATION_MS)
    }
    val drawerProgressState = animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = tween(
            durationMillis = drawerDurationMs,
            easing = DrawerLayoutConfig.DrawerEasing,
        ),
        label = "drawer_progress",
    )
    val scrimAlphaState = animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = tween(
            durationMillis = scrimDurationMs,
            easing = DrawerLayoutConfig.ScrimEasing,
        ),
        label = "drawer_scrim_alpha",
    )

    val isDrawerBusy by remember {
        derivedStateOf { isOpen || drawerProgressState.value > 0.001f || scrimAlphaState.value > 0.001f }
    }
    LaunchedEffect(isDrawerBusy) {
        drawerController.setInteractive(isDrawerBusy)
        onDrawerBusyChanged(isDrawerBusy)
    }

    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        content()

        if (isDrawerBusy) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = scrimAlphaState.value }
                    .background(
                        Brush.radialGradient(
                            0f to DrawerLayoutConfig.DrawerScrimAccentColor,
                            0.75f to DrawerLayoutConfig.DrawerScrimColor,
                            center = Offset.Zero,
                            radius = (drawerWidthPx * 2.2f).coerceAtLeast(1f),
                        ),
                    )
                    .pointerInput(isOpen) {
                        detectTapGestures {
                            if (isOpen) currentOnClose()
                        }
                    }
                    .testTag("drawer_scrim"),
            )
        }

        if (hasMountedWebView) {
            // Keep edge-to-edge WebView permanently mounted off-screen once preloaded so opening
            // animates solely via GPU translationX without window re-attach or decode lag.
            Box(
                modifier = Modifier
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val progress = drawerProgressState.value
                        translationX = if (isDrawerBusy || progress > 0.001f) {
                            -drawerWidthPx * (1f - progress)
                        } else {
                            -drawerWidthPx - 16f
                        }
                    }
                    .clipToBounds()
                    .testTag("neon_drawer_sheet"),
            ) {
                AndroidView(
                    factory = { ctx ->
                        drawerController.obtainWebView(
                            context = ctx,
                            versionName = BuildConfig.VERSION_NAME,
                            themeMode = themeMode,
                        ).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                    },
                    update = {
                        drawerController.setInteractive(isDrawerBusy)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("drawer_webview"),
                )
            }
        }
    }
}
