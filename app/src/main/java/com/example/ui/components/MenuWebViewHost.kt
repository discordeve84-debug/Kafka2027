package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.data.security.MenuWebViewConfig
import com.example.data.settings.AppExitHelper
import com.example.data.settings.CustomThemeStore
import com.example.data.settings.HomeThemeAssetResponder
import com.example.data.settings.LoadingMediaAssetResponder
import com.example.data.settings.LoadingRawAudioPlayer
import com.example.data.settings.LoadingStorage
import com.example.data.settings.ThemeStorage
import com.example.data.settings.findActivity
import java.lang.ref.WeakReference
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class MenuAndroidJsBridge(
    private val onOpenDrawer: () -> Unit = {},
    private val onStartScan: () -> Unit = {},
    private val onScanDone: (String) -> Unit = {},
    private val onCopyText: (String) -> Unit = {},
    private val onRequestStats: (String, Int) -> Unit = { _, _ -> },
    private val onRequestRoleplayStats: (String, Int) -> Unit = { _, _ -> },
    private val onGetInstalledGithub: () -> String = { "[]" },
    private val onGetGithubInfo: () -> String = { "{}" },
    private val onOpenExternalUrl: (String) -> Unit = {},
    private val onUpdateAllGithub: () -> Unit = {},
    private val onCheckGithubUpdates: () -> Unit = {},
    private val onGoBack: () -> Unit = {},
    private val onNavigate: (String) -> Unit = {},
    private val onOpenDashboard: (String) -> Unit = {},
    private val onThemeSelected: (String) -> Unit = {},
    private val onGetTheme: () -> String = { ThemeStorage.MODE_NORMAL },
    private val onSetThemeAndExit: (String) -> Boolean = { false },
    private val onApplyThemeAndClose: (String) -> Boolean = { false },
    private val onGetCustomThemesJson: () -> String = { "[]" },
    private val onGetActiveCustomThemeSlug: () -> String = { "" },
    private val onSaveLoadingHtml: (String, String, String) -> Boolean = { _, _, _ -> false },
    private val onLoadingSelectedCallback: (String, String) -> Boolean = { _, _ -> false },
    private val onGetLoadingIdCallback: () -> String = { LoadingStorage.DEFAULT_ID },
    private val onExitAppCallback: () -> Unit = {},
    private val onStartLoadingPreviewAudioCallback: (String, Double) -> Unit = { _, _ -> },
    private val onStopLoadingPreviewAudioCallback: () -> Unit = {},
    private val onOpenLoadingPreviewCallback: (String) -> Unit = {},
    private val onCheckRouterStatus: () -> Unit = {},
    private val onEditCountdown: (Int) -> Unit = {},
    private val onOpenRecentMenu: (String) -> Unit = {},
    private val onOpenHoroscopeSettings: () -> Unit = {},
    private val onBeforeLaunchTermux: () -> Unit = {},
    private val webViewProvider: () -> WebView? = { null },
    private val hostActivityProvider: () -> Activity? = { null },
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun openDrawer() {
        mainHandler.post { onOpenDrawer() }
    }

    @JavascriptInterface
    fun startScan() {
        mainHandler.post { onStartScan() }
    }

    @JavascriptInterface
    fun scanDone(status: String) {
        mainHandler.post { onScanDone(status) }
    }

    @JavascriptInterface
    fun copyText(text: String) {
        mainHandler.post { onCopyText(text) }
    }

    @JavascriptInterface
    fun requestStats(tab: String, offset: Int) {
        mainHandler.post { onRequestStats(tab, offset) }
    }

    @JavascriptInterface
    fun requestRoleplayStats(tab: String, offset: Int) {
        mainHandler.post { onRequestRoleplayStats(tab, offset) }
    }

    @JavascriptInterface
    fun getInstalledGithub(): String = runCatching { onGetInstalledGithub() }.getOrDefault("[]")

    @JavascriptInterface
    fun getGithubInfo(): String = runCatching { onGetGithubInfo() }.getOrDefault("{}")

    @JavascriptInterface
    fun openExternalUrl(url: String) {
        mainHandler.post { onOpenExternalUrl(url) }
    }

    @JavascriptInterface
    fun updateAllGithub() {
        mainHandler.post { onUpdateAllGithub() }
    }

    @JavascriptInterface
    fun checkGithubUpdates() {
        mainHandler.post { onCheckGithubUpdates() }
    }

    @JavascriptInterface
    fun goBack() {
        mainHandler.post { onGoBack() }
    }

    @JavascriptInterface
    fun navigate(route: String) {
        mainHandler.post { onNavigate(route) }
    }

    @JavascriptInterface
    fun openDashboard(endpoint: String?) {
        mainHandler.post { onOpenDashboard(endpoint.orEmpty()) }
    }

    @JavascriptInterface
    fun onThemeSelected(mode: String?) {
        mainHandler.post { onThemeSelected(mode.orEmpty()) }
    }

    @JavascriptInterface
    fun getTheme(): String = runCatching { onGetTheme() }.getOrDefault(ThemeStorage.MODE_NORMAL)

    @JavascriptInterface
    fun setThemeAndExit(mode: String?): Boolean =
        runCatching { onSetThemeAndExit(mode.orEmpty()) }.getOrDefault(false)

    @JavascriptInterface
    fun applyThemeAndClose(mode: String?): Boolean =
        runCatching { onApplyThemeAndClose(mode.orEmpty()) }.getOrDefault(false)

    @JavascriptInterface
    fun closeApp() {
        mainHandler.post { onExitAppCallback() }
    }

    @JavascriptInterface
    fun getCustomThemesJson(): String =
        runCatching { onGetCustomThemesJson() }.getOrDefault("[]")

    @JavascriptInterface
    fun getActiveCustomThemeSlug(): String =
        runCatching { onGetActiveCustomThemeSlug() }.getOrDefault("")

    @JavascriptInterface
    fun saveLoadingHtml(id: String?, nama: String?, html: String?): Boolean =
        runCatching { onSaveLoadingHtml(id.orEmpty(), nama.orEmpty(), html.orEmpty()) }.getOrDefault(false)

    @JavascriptInterface
    fun onLoadingSelected(id: String?, nama: String?): Boolean =
        runCatching { onLoadingSelectedCallback(id.orEmpty(), nama.orEmpty()) }.getOrDefault(false)

    @JavascriptInterface
    fun getLoadingId(): String =
        runCatching { onGetLoadingIdCallback() }.getOrDefault(LoadingStorage.DEFAULT_ID)

    @JavascriptInterface
    fun exitApp() {
        mainHandler.post { onExitAppCallback() }
    }

    @JavascriptInterface
    fun startLoadingPreviewAudio(id: String?, positionSeconds: Double) {
        mainHandler.post { onStartLoadingPreviewAudioCallback(id.orEmpty(), positionSeconds) }
    }

    @JavascriptInterface
    fun stopLoadingPreviewAudio() {
        mainHandler.post { onStopLoadingPreviewAudioCallback() }
    }

    @JavascriptInterface
    fun openLoadingPreview(id: String?) {
        mainHandler.post { onOpenLoadingPreviewCallback(id.orEmpty()) }
    }

    @JavascriptInterface
    fun checkRouterStatus() {
        mainHandler.post { onCheckRouterStatus() }
    }

    @JavascriptInterface
    fun editCountdown(cardIndex: Int) {
        mainHandler.post { onEditCountdown(cardIndex) }
    }

    @JavascriptInterface
    fun openRecentMenu(menuId: String?) {
        mainHandler.post { onOpenRecentMenu(menuId.orEmpty()) }
    }

    @JavascriptInterface
    fun openHoroscopeSettings() {
        mainHandler.post { onOpenHoroscopeSettings() }
    }

    @JavascriptInterface
    fun getBridgeToken(): String {
        val act = hostActivityProvider() as? androidx.activity.ComponentActivity
            ?: webViewProvider()?.context?.findActivity() as? androidx.activity.ComponentActivity
        val ctx = act ?: webViewProvider()?.context ?: return "Kafka"
        return com.example.TermuxBridge.getToken(ctx)
    }

    @JavascriptInterface
    fun changeBridgeToken(t: String?) {
        val token = t.orEmpty()
        val act = hostActivityProvider() as? androidx.activity.ComponentActivity
            ?: webViewProvider()?.context?.findActivity() as? androidx.activity.ComponentActivity
            ?: return
        act.runOnUiThread { com.example.TermuxBridge.requestToken(act, token) }
    }

    @JavascriptInterface
    fun openTermux() {
        val act = hostActivityProvider() as? androidx.activity.ComponentActivity
            ?: webViewProvider()?.context?.findActivity() as? androidx.activity.ComponentActivity
            ?: return
        act.runOnUiThread { com.example.TermuxBridge.openTermux(act) }
    }

    @SuppressLint("MissingPermission")
    @JavascriptInterface
    fun cekLokasi() {
        val wv = webViewProvider() ?: return
        wv.post {
            val currentWv = webViewProvider() ?: return@post
            val c = currentWv.context
            fun kirim(teks: String) {
                currentWv.post {
                    currentWv.evaluateJavascript(
                        "window.setLokasi && window.setLokasi(" +
                            org.json.JSONObject.quote(teks) + ")",
                        null,
                    )
                }
            }
            val izinCoarse = Manifest.permission.ACCESS_COARSE_LOCATION
            val izinFine = Manifest.permission.ACCESS_FINE_LOCATION
            val hasCoarse = ContextCompat.checkSelfPermission(c, izinCoarse) == PackageManager.PERMISSION_GRANTED
            val hasFine = ContextCompat.checkSelfPermission(c, izinFine) == PackageManager.PERMISSION_GRANTED
            if (!hasCoarse && !hasFine) {
                val act = hostActivityProvider() ?: c.findActivity()
                act?.requestPermissions(arrayOf(izinCoarse), 2)
                kirim("Izinkan lokasi, lalu ketuk lagi")
                return@post
            }
            val lm = c.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (lm == null) {
                kirim("Lokasi tidak tersedia")
                return@post
            }
            fun tampil(l: Location?) {
                if (l == null) {
                    kirim("Lokasi tidak tersedia")
                    return
                }
                Thread {
                    val nama = try {
                        @Suppress("DEPRECATION")
                        val a = Geocoder(
                            c.applicationContext,
                            Locale.Builder().setLanguage("id").setRegion("ID").build(),
                        ).getFromLocation(l.latitude, l.longitude, 1)?.firstOrNull()
                        listOfNotNull(
                            a?.subAdminArea?.takeIf { it.isNotBlank() }
                                ?: a?.locality?.takeIf { it.isNotBlank() },
                            a?.adminArea?.takeIf { it.isNotBlank() },
                        ).distinct().joinToString(", ")
                    } catch (_: Exception) {
                        ""
                    }
                    kirim(
                        nama.ifEmpty {
                            String.format(Locale.US, "%.3f, %.3f", l.latitude, l.longitude)
                        },
                    )
                }.start()
            }

            val networkEnabled = runCatching {
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }.getOrDefault(false)
            val fusedEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && runCatching {
                lm.isProviderEnabled(LocationManager.FUSED_PROVIDER)
            }.getOrDefault(false)
            val gpsEnabled = hasFine && runCatching {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
            }.getOrDefault(false)
            val locationEnabled = runCatching {
                LocationManagerCompat.isLocationEnabled(lm)
            }.getOrDefault(networkEnabled || fusedEnabled || gpsEnabled)

            if (!locationEnabled || (!networkEnabled && !fusedEnabled && !gpsEnabled)) {
                kirim("Aktifkan lokasi HP")
                return@post
            }

            val provider = when {
                networkEnabled -> LocationManager.NETWORK_PROVIDER
                fusedEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> LocationManager.FUSED_PROVIDER
                else -> LocationManager.GPS_PROVIDER
            }

            fun fallbackLastKnown(): Location? =
                runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
                    ?: runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
                    ?: runCatching { lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER) }.getOrNull()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    lm.getCurrentLocation(provider, null, c.mainExecutor) { loc ->
                        tampil(loc ?: fallbackLastKnown())
                    }
                } catch (_: Exception) {
                    tampil(fallbackLastKnown())
                }
            } else {
                tampil(fallbackLastKnown())
            }
        }
    }

    @JavascriptInterface
    fun cekVersi9Router() {
        val wv = webViewProvider() ?: return
        Thread {
            val json = try {
                val c = URL("http://127.0.0.1:20128/api/version")
                    .openConnection() as HttpURLConnection
                c.connectTimeout = 3000
                c.readTimeout = 8000
                c.inputStream.bufferedReader().use { it.readText() }
            } catch (_: Exception) {
                ""
            }
            wv.post {
                val currentWv = webViewProvider() ?: return@post
                currentWv.evaluateJavascript(
                    "window.setRouterVersion && window.setRouterVersion(" +
                        org.json.JSONObject.quote(json) + ")",
                    null,
                )
            }
        }.start()
    }

    @JavascriptInterface
    fun updateRouter() {
        val wv = webViewProvider() ?: return
        wv.post {
            val currentWv = webViewProvider() ?: return@post
            val act = hostActivityProvider() ?: currentWv.context.findActivity()
            val c = act ?: currentWv.context
            val perm = "com.termux.permission.RUN_COMMAND"
            if (ContextCompat.checkSelfPermission(c, perm) != PackageManager.PERMISSION_GRANTED) {
                act?.requestPermissions(arrayOf(perm), 1)
                Toast.makeText(
                    c,
                    "Izinkan akses Termux terlebih dahulu, lalu ketuk panah update lagi",
                    Toast.LENGTH_LONG,
                ).show()
                return@post
            }
            onBeforeLaunchTermux()
            try {
                val run = Intent("com.termux.RUN_COMMAND")
                    .setClassName("com.termux", "com.termux.app.RunCommandService")
                    .putExtra(
                        "com.termux.RUN_COMMAND_PATH",
                        "/data/data/com.termux/files/usr/bin/bash",
                    )
                    .putExtra(
                        "com.termux.RUN_COMMAND_ARGUMENTS",
                        arrayOf("-c", "bash ~/cek-update.sh; read -p 'Tekan Enter untuk menutup'"),
                    )
                    .putExtra("com.termux.RUN_COMMAND_BACKGROUND", false)
                    .putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0")
                if (Build.VERSION.SDK_INT >= 26) {
                    c.startForegroundService(run)
                } else {
                    c.startService(run)
                }
                c.packageManager.getLaunchIntentForPackage("com.termux")
                    ?.let { launchIntent ->
                        if (c !is Activity) {
                            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        c.startActivity(launchIntent)
                    }
            } catch (e: Exception) {
                Toast.makeText(
                    c,
                    "Gagal membuka Termux: ${e.message}",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }
}

class MenuWebViewController {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val previewAudioPlayer = LoadingRawAudioPlayer()
    private var videoPosterBitmap: Bitmap? = null
    private var webView: WebView? = null
    private var attachedBridge: MenuAndroidJsBridge? = null
    private var loadedUrl: String? = null
    private var isPageReady: Boolean = false
    private var isDrawerBusy: Boolean = false
    private var onPageReadyCallback: (() -> Unit)? = null
    private val pendingScripts = mutableListOf<String>()
    private var desiredThemeId: String? = null
    private var hostActivityRef: WeakReference<android.app.Activity>? = null

    var onOpenDrawerAction: () -> Unit = {}
    var onStartScanAction: () -> Unit = {}
    var onScanDoneAction: (String) -> Unit = {}
    var onCopyTextAction: (String) -> Unit = {}
    var onRequestStatsAction: (String, Int) -> Unit = { _, _ -> }
    var onRequestRoleplayStatsAction: (String, Int) -> Unit = { _, _ -> }
    var onGetInstalledGithubProvider: () -> String = { "[]" }
    var onGetGithubInfoProvider: () -> String = { "{}" }
    var onOpenExternalUrlAction: (String) -> Unit = {}
    var onUpdateAllGithubAction: () -> Unit = {}
    var onCheckGithubUpdatesAction: () -> Unit = {}
    var onGoBackAction: () -> Unit = {}
    var onNavigateAction: (String) -> Unit = {}
    var onOpenDashboardAction: (String) -> Unit = {}
    var onThemeSelectedAction: (String) -> Unit = {}
    var onOpenLoadingPreviewAction: (String) -> Unit = {}
    var onCheckRouterStatusAction: () -> Unit = {}
    var onEditCountdownAction: (Int) -> Unit = {}
    var onOpenRecentMenuAction: (String) -> Unit = {}
    var onOpenHoroscopeSettingsAction: () -> Unit = {}
    var onBeforeLaunchTermuxAction: () -> Unit = {}

    private fun buildSyncThemeScript(modeId: String, forceReapply: Boolean = false): String {
        val quoted = org.json.JSONObject.quote(modeId)
        val baseJs = if (forceReapply) {
            "if(window.Theme&&Theme.set){Theme.set($quoted);}else if(window.setTheme){window.setTheme($quoted);}"
        } else {
            "if(window.Theme&&Theme.get&&Theme.set){if(Theme.get()!==$quoted)Theme.set($quoted);}else if(window.setTheme){window.setTheme($quoted);}"
        }
        val appCtx = webView?.context?.applicationContext ?: return baseJs
        if (CustomThemeStore.getActiveSlug(appCtx) == null) {
            return baseJs
        }
        val customSlots = listOf(
            HomeThemeAssetResponder.SLOT_BG_HOME,
            HomeThemeAssetResponder.SLOT_HERO_1,
            HomeThemeAssetResponder.SLOT_HERO_2,
            HomeThemeAssetResponder.SLOT_CARD_1,
            HomeThemeAssetResponder.SLOT_CARD_2,
            "bg-security",
            "bg-statistik",
            "bg-roleplay",
            "bg-github",
        )
        val overrideBuilder = StringBuilder("try{var _r=document.documentElement.style;")
        customSlots.forEach { slot ->
            val file = CustomThemeStore.resolveActiveSlotFile(appCtx, slot)
            if (file != null) {
                val url = "${HomeThemeAssetResponder.assetUrlFor(modeId, slot)}?v=${file.lastModified()}"
                val cssVal = org.json.JSONObject.quote("url(\"$url\")")
                overrideBuilder.append("_r.setProperty('--img-").append(slot).append("',").append(cssVal).append(");")
            }
        }
        overrideBuilder.append("}catch(e){}")
        return "$baseJs$overrideBuilder"
    }

    private fun buildSyncLoadingScript(loadingId: String, loadingName: String): String {
        val idQuoted = org.json.JSONObject.quote(loadingId)
        val nameQuoted = org.json.JSONObject.quote(loadingName)
        return "try{localStorage.setItem('aisaya_loading',$idQuoted);localStorage.setItem('aisaya_loading_nama',$nameQuoted);if(window.Theme&&Theme.loading&&Theme.loading.sync){Theme.loading.sync($idQuoted);}}catch(e){}"
    }

    fun syncLoadingPrefs(loadingId: String, loadingName: String) {
        evaluateJs(buildSyncLoadingScript(loadingId, loadingName))
    }

    fun syncCustomThemes(listJson: String, activeSlug: String) {
        val safeJson = listJson.ifBlank { "[]" }
        val slugQuoted = org.json.JSONObject.quote(activeSlug)
        evaluateJs("if(window.Theme&&Theme.setCustomThemes){Theme.setCustomThemes($safeJson,$slugQuoted);}")
    }

    fun stopLoadingPreview() {
        previewAudioPlayer.stop()
        val closePreviewScript =
            "try{var p=document.getElementById('pv'),x=document.getElementById('pv-x');if(p&&!p.hidden&&x){x.click();}}catch(e){}"
        if (Looper.myLooper() == Looper.getMainLooper()) {
            val wv = webView
            if (wv != null && isPageReady) {
                wv.evaluateJavascript(closePreviewScript, null)
            }
        } else {
            mainHandler.post {
                val wv = webView
                if (wv != null && isPageReady) {
                    wv.evaluateJavascript(closePreviewScript, null)
                }
            }
        }
    }

    fun syncTheme(modeId: String, forceReapply: Boolean = false) {
        val applyOnMain = Runnable {
            desiredThemeId = modeId
            val wv = webView ?: return@Runnable
            if (!isPageReady || isDrawerBusy) return@Runnable
            wv.evaluateJavascript(buildSyncThemeScript(modeId, forceReapply), null)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            applyOnMain.run()
        } else {
            mainHandler.post(applyOnMain)
        }
    }

    fun setOnPageReadyListener(listener: (() -> Unit)?) {
        onPageReadyCallback = listener
        if (isPageReady) {
            listener?.invoke()
        }
    }

    fun setDrawerBusy(busy: Boolean) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { setDrawerBusy(busy) }
            return
        }
        isDrawerBusy = busy
        if (!busy) {
            flushPendingScripts()
        }
    }

    fun notifyMenuOpened() {
        evaluateJs("if(window.__kafkaPlayMenuOpen){window.__kafkaPlayMenuOpen();}")
    }

    fun evaluateJs(script: String) {
        val runOnMain = Runnable {
            val wv = webView
            if (wv == null || !isPageReady || isDrawerBusy) {
                pendingScripts.add(script)
                return@Runnable
            }
            wv.post {
                if (isDrawerBusy || !isPageReady) {
                    pendingScripts.add(script)
                } else {
                    wv.evaluateJavascript(script, null)
                }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runOnMain.run()
        } else {
            mainHandler.post(runOnMain)
        }
    }

    fun ensureUrl(targetUrl: String) {
        require(MenuWebViewConfig.isAllowedBridgeUrl(targetUrl)) {
            "URL WebView menu tidak diizinkan: $targetUrl"
        }
        val wv = webView ?: return
        if (loadedUrl != targetUrl) {
            if (MenuWebViewConfig.isSameDocumentIgnoringThemeQuery(loadedUrl, targetUrl)) {
                loadedUrl = targetUrl
                MenuWebViewConfig.extractThemeParam(targetUrl)?.let(::syncTheme)
                return
            }
            isPageReady = false
            loadedUrl = targetUrl
            wv.setBackgroundColor(
                if (targetUrl.contains("/theme.html")) Color.parseColor("#12060F") else Color.TRANSPARENT,
            )
            wv.loadUrl(targetUrl)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun obtainWebView(
        context: Context,
        targetUrl: String,
    ): WebView {
        require(MenuWebViewConfig.isAllowedBridgeUrl(targetUrl)) {
            "URL WebView menu tidak diizinkan: $targetUrl"
        }

        context.findActivity()?.let { hostActivityRef = WeakReference(it) }

        val existing = webView
        if (existing != null) {
            (existing.parent as? ViewGroup)?.removeView(existing)
            if (loadedUrl != targetUrl) {
                if (MenuWebViewConfig.isSameDocumentIgnoringThemeQuery(loadedUrl, targetUrl)) {
                    loadedUrl = targetUrl
                    MenuWebViewConfig.extractThemeParam(targetUrl)?.let(::syncTheme)
                } else {
                    isPageReady = false
                    loadedUrl = targetUrl
                    existing.setBackgroundColor(
                        if (targetUrl.contains("/theme.html")) Color.parseColor("#12060F") else Color.TRANSPARENT,
                    )
                    existing.loadUrl(targetUrl)
                }
            }
            return existing
        }

        val appContext = context.applicationContext
        val closeAppCleanly: () -> Unit = {
            AppExitHelper.closeAppCleanly(
                context = appContext,
                activity = hostActivityRef?.get() ?: context.findActivity(),
                onBeforeExit = { previewAudioPlayer.stop() },
            )
        }
        val finishThemeApply: () -> Unit = {
            AppExitHelper.finishForThemeApply(
                context = appContext,
                activity = hostActivityRef?.get() ?: context.findActivity(),
                onBeforeExit = { previewAudioPlayer.stop() },
            )
        }
        val commitThemeAndClose: (String) -> Boolean = { rawMode ->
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
                    Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
                    if (ok) {
                        onThemeSelectedAction(rawMode)
                        finishThemeApply()
                    }
                }
                ok
            } else {
                val result = synchronized(LoadingStorage.writeLock) {
                    val requestedValid = ThemeStorage.isKnownModeId(rawMode)
                    val candidateMode = com.example.data.settings.AppThemeMode.fromId(rawMode)
                    val assetsOk = requestedValid && ThemeStorage.hasValidThemeAssets(appContext, candidateMode)
                    val targetMode = if (assetsOk) candidateMode else com.example.data.settings.AppThemeMode.NORMAL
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
                val (savedId, ok, message) = result
                mainHandler.post {
                    Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
                    if (ok) {
                        onThemeSelectedAction(savedId)
                        finishThemeApply()
                    }
                }
                ok
            }
        }
        val bridge = MenuAndroidJsBridge(
            onOpenDrawer = { onOpenDrawerAction() },
            onStartScan = { onStartScanAction() },
            onScanDone = { status -> onScanDoneAction(status) },
            onCopyText = { text -> onCopyTextAction(text) },
            onRequestStats = { tab, offset -> onRequestStatsAction(tab, offset) },
            onRequestRoleplayStats = { tab, offset -> onRequestRoleplayStatsAction(tab, offset) },
            onGetInstalledGithub = { onGetInstalledGithubProvider() },
            onGetGithubInfo = { onGetGithubInfoProvider() },
            onOpenExternalUrl = { url -> onOpenExternalUrlAction(url) },
            onUpdateAllGithub = { onUpdateAllGithubAction() },
            onCheckGithubUpdates = { onCheckGithubUpdatesAction() },
            onGoBack = { onGoBackAction() },
            onNavigate = { route -> onNavigateAction(route) },
            onOpenDashboard = { endpoint -> onOpenDashboardAction(endpoint) },
            onThemeSelected = { mode -> onThemeSelectedAction(mode) },
            onGetTheme = { ThemeStorage.getTheme(appContext) },
            onGetCustomThemesJson = { CustomThemeStore.toThemeListJson(appContext) },
            onGetActiveCustomThemeSlug = { CustomThemeStore.getActiveSlug(appContext).orEmpty() },
            onSetThemeAndExit = commitThemeAndClose,
            onApplyThemeAndClose = commitThemeAndClose,
            onSaveLoadingHtml = { id, nama, html ->
                LoadingStorage.saveLoadingHtml(appContext, id, nama, html)
            },
            onLoadingSelectedCallback = { id, nama ->
                LoadingStorage.saveLoadingSelection(appContext, id, nama)
            },
            onGetLoadingIdCallback = { LoadingStorage.getLoadingId(appContext) },
            onExitAppCallback = {
                closeAppCleanly()
            },
            onStartLoadingPreviewAudioCallback = { id, positionSeconds ->
                previewAudioPlayer.start(appContext, id, positionSeconds)
            },
            onStopLoadingPreviewAudioCallback = {
                previewAudioPlayer.stop()
            },
            onOpenLoadingPreviewCallback = { id ->
                previewAudioPlayer.stop()
                onOpenLoadingPreviewAction(id)
            },
            onCheckRouterStatus = { onCheckRouterStatusAction() },
            onEditCountdown = { cardIndex -> onEditCountdownAction(cardIndex) },
            onOpenRecentMenu = { menuId -> onOpenRecentMenuAction(menuId) },
            onOpenHoroscopeSettings = { onOpenHoroscopeSettingsAction() },
            onBeforeLaunchTermux = { onBeforeLaunchTermuxAction() },
            webViewProvider = { webView },
            hostActivityProvider = { hostActivityRef?.get() },
        )
        attachedBridge = bridge

        val posterBitmap = videoPosterBitmap ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.parseColor("#12060F"))
        }.also { videoPosterBitmap = it }

        val wv = WebView(context).apply {
            setBackgroundColor(
                if (targetUrl.contains("/theme.html")) Color.parseColor("#12060F") else Color.TRANSPARENT,
            )
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            setInitialScale(MenuWebViewConfig.INITIAL_SCALE)

            settings.apply {
                javaScriptEnabled = MenuWebViewConfig.JAVA_SCRIPT_ENABLED
                mediaPlaybackRequiresUserGesture = false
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

            webChromeClient = object : WebChromeClient() {
                override fun getDefaultVideoPoster(): Bitmap = posterBitmap
            }

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): WebResourceResponse? {
                    return HomeThemeAssetResponder.tryIntercept(appContext, request)
                        ?: LoadingMediaAssetResponder.tryIntercept(appContext, request)
                        ?: super.shouldInterceptRequest(view, request)
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val reqUri = request?.url
                    val reqUrl = reqUri?.toString()
                    if (LoadingMediaAssetResponder.isMediaStreamUrl(reqUri) ||
                        HomeThemeAssetResponder.isHomeThemeAssetUrl(reqUri)
                    ) {
                        return false
                    }
                    if (request?.isForMainFrame == false && reqUrl == "about:srcdoc") {
                        return false
                    }
                    return !MenuWebViewConfig.isAllowedBridgeUrl(reqUrl)
                }

                @Deprecated("Deprecated in Java")
                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                    val parsed = url?.let { runCatching { Uri.parse(it) }.getOrNull() }
                    if (LoadingMediaAssetResponder.isMediaStreamUrl(parsed) ||
                        HomeThemeAssetResponder.isHomeThemeAssetUrl(parsed)
                    ) {
                        return false
                    }
                    return !MenuWebViewConfig.isAllowedBridgeUrl(url)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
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
        wv.loadUrl(targetUrl)
        return wv
    }

    private fun flushPendingScripts() {
        val wv = webView ?: return
        val themeToApply = desiredThemeId
        if (!isPageReady || isDrawerBusy || (pendingScripts.isEmpty() && themeToApply == null)) return
        val toRun = pendingScripts.toList()
        pendingScripts.clear()
        mainHandler.post {
            val currentWv = webView ?: return@post
            if (currentWv !== wv || isDrawerBusy || !isPageReady) {
                pendingScripts.addAll(0, toRun)
                return@post
            }
            val latestTheme = desiredThemeId
            if (latestTheme != null) {
                currentWv.evaluateJavascript(buildSyncThemeScript(latestTheme), null)
            }
            toRun.forEach { script ->
                currentWv.evaluateJavascript(script, null)
            }
        }
    }

    fun destroy() {
        previewAudioPlayer.release()
        mainHandler.removeCallbacksAndMessages(null)
        pendingScripts.clear()
        desiredThemeId = null
        onPageReadyCallback = null
        isPageReady = false
        val wv = webView
        webView = null
        attachedBridge = null
        if (wv != null) {
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.removeJavascriptInterface("Android")
            wv.stopLoading()
            wv.destroy()
        }
        videoPosterBitmap?.let { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
        videoPosterBitmap = null
    }
}
