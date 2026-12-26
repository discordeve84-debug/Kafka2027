package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.data.home.CountdownCalculator
import com.example.data.home.CountdownRemaining
import com.example.data.home.ZodiacSign
import com.example.data.security.MenuWebViewConfig
import com.example.data.settings.AppSettings
import com.example.data.settings.LastUsedMenu
import com.example.ui.RouterStatus
import com.example.ui.components.CountdownEditSheet
import com.example.ui.components.MenuWebViewController
import com.example.ui.theme.AppMotion
import com.example.ui.theme.MagentaAccentText
import com.example.ui.theme.MagentaBorder
import com.example.ui.theme.MagentaInputBg
import com.example.ui.theme.MagentaPrimary
import com.example.ui.theme.StatusError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import kotlin.math.roundToInt

object HomeImagePreloader {
    fun preload(context: Context) {
        val loader = context.imageLoader
        val targets = listOf(
            R.drawable.drawer_bg to Size(540, 960),
            R.drawable.latar_pengaturan_tanpa_gelap to Size(540, 959),
            R.drawable.latar_halaman to Size(540, 1200),
            R.drawable.latar_bikini to Size(540, 960),
            R.drawable.latar_witch to Size(540, 960),
            R.drawable.latar_christmas to Size(540, 960),
            R.drawable.latar_dragon to Size(540, 960),
            R.drawable.latar_cow to Size(540, 960),
            R.drawable.latar_yukata to Size(540, 960),
            R.drawable.latar_wedding to Size(540, 960),
            R.drawable.latar_wedding_2 to Size(540, 960),
            R.drawable.latar_aphrodite to Size(540, 960),
            R.drawable.latar_manajer to Size(540, 960),
            R.drawable.latar_nun to Size(540, 960),
            R.drawable.latar_polisi to Size(540, 960),
            R.drawable.latar_qipao to Size(540, 960),
            R.drawable.latar_suster to Size(540, 960),
            R.drawable.latar_tomboy to Size(540, 960),
            R.drawable.latar_akademi to Size(540, 960),
            R.drawable.latar_acheron to Size(540, 960),
            R.drawable.latar_cybersoldier to Size(540, 960),
            R.drawable.latar_hachisaku to Size(540, 960),
            R.drawable.latar_imperial to Size(540, 960),
            R.drawable.latar_kafka to Size(540, 960),
            R.drawable.latar_maid to Size(540, 960),
            R.drawable.latar_medea to Size(540, 960),
            R.drawable.latar_raiden to Size(540, 960),
            R.drawable.latar_ramielle to Size(540, 960),
            R.drawable.latar_arlechino to Size(540, 960),
            R.drawable.latar_columbina to Size(540, 960),
            R.drawable.latar_pure to Size(540, 960),
            R.drawable.latar_tactical to Size(540, 960),
            R.drawable.latar_tsaritsa to Size(540, 960),
            R.drawable.latar_blackcrimson to Size(540, 960),
            R.drawable.latar_gothicnun to Size(540, 960),
            R.drawable.latar_officelady to Size(540, 960),
            R.drawable.latar_officetemp to Size(540, 960),
            R.drawable.latar_winterqueen to Size(540, 960),
            R.drawable.latar_crimson to Size(540, 960),
            R.drawable.latar_fatal to Size(540, 960),
            R.drawable.latar_nocturnal to Size(540, 960),
            R.drawable.latar_seductive to Size(540, 960),
            R.drawable.latar_shadow to Size(540, 960),
            R.drawable.latar_bunnygirl to Size(540, 960),
            R.drawable.latar_darkdevil to Size(540, 960),
            R.drawable.latar_darkfantasy to Size(540, 960),
            R.drawable.latar_darksorceress to Size(540, 960),
            R.drawable.latar_gyaru to Size(540, 960),
            R.drawable.latar_heavenlyangel to Size(540, 960),
            R.drawable.latar_medievalfantasy to Size(540, 960),
            R.drawable.latar_remielleangel to Size(540, 960),
            R.drawable.latar_royalqueen to Size(540, 960),
            R.drawable.latar_tamamo to Size(540, 960),
            R.drawable.latar_yukionna to Size(540, 960),
        )
        targets.forEach { (resId, targetSize) ->
            loader.enqueue(
                ImageRequest.Builder(context)
                    .data(resId)
                    .size(targetSize)
                    .dispatcher(Dispatchers.IO)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .build(),
            )
        }
    }
}

private val HomeBgFallback = Color(0xFF12060F)

private fun LastUsedMenu.compactChipLabel(): String = when (this) {
    LastUsedMenu.CHAT -> "Chat"
    LastUsedMenu.PERSONALITY -> "Persona"
    LastUsedMenu.ROLEPLAY -> "Roleplay"
    LastUsedMenu.STATS -> "Statistik"
    LastUsedMenu.ROLEPLAY_STATS -> "Token RP"
    LastUsedMenu.SECURITY -> "Security"
    LastUsedMenu.THEME -> "Theme"
    LastUsedMenu.HERMES -> "Hermes"
    LastUsedMenu.DASHBOARD -> "Dashboard"
    LastUsedMenu.OPENCODE -> "OpenCode"
    LastUsedMenu.SETTINGS -> "Pengaturan"
}

private fun countdownValueAndUnit(rem: CountdownRemaining): Pair<String, String> = when {
    rem.isReached && rem.isPast -> "Sudah lewat" to ""
    rem.isReached -> "Hari ini" to ""
    else -> rem.days.toString() to "hari"
}

@Composable
fun HomeScreen(
    settings: AppSettings,
    routerStatus: RouterStatus,
    termuxPermissionDenied: Boolean,
    termuxErrorMessage: String?,
    onMenuClick: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onCheckStatus: () -> Unit,
    onOpenLastUsedMenu: (LastUsedMenu) -> Unit,
    onOpenHoroscopeSettings: () -> Unit = {},
    onSaveCountdown: (
        cardIndex: Int,
        name: String,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        repeatYearly: Boolean,
    ) -> Unit,
    onBeforeLaunchTermux: () -> Unit = {},
    modifier: Modifier = Modifier,
    pauseBackgroundUpdates: Boolean = false,
    homeController: MenuWebViewController = remember { MenuWebViewController() },
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var editingCardIndex by remember { mutableStateOf<Int?>(null) }
    var pageReady by remember(homeController) { mutableStateOf(false) }
    var isStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    val currentOnMenuClick by rememberUpdatedState(onMenuClick)
    val currentOnCheckStatus by rememberUpdatedState(onCheckStatus)
    val currentOnOpenLastUsedMenu by rememberUpdatedState(onOpenLastUsedMenu)
    val currentOnOpenHoroscopeSettings by rememberUpdatedState(onOpenHoroscopeSettings)
    val currentOnBeforeLaunchTermux by rememberUpdatedState(onBeforeLaunchTermux)

    DisposableEffect(homeController, lifecycleOwner) {
        homeController.onOpenDrawerAction = { currentOnMenuClick() }
        homeController.onCheckRouterStatusAction = { currentOnCheckStatus() }
        homeController.onEditCountdownAction = { idx ->
            editingCardIndex = idx.coerceIn(0, 1)
        }
        homeController.onOpenRecentMenuAction = { id ->
            LastUsedMenu.fromIdOrNull(id)?.let { currentOnOpenLastUsedMenu(it) }
        }
        homeController.onOpenHoroscopeSettingsAction = { currentOnOpenHoroscopeSettings() }
        homeController.onBeforeLaunchTermuxAction = { currentOnBeforeLaunchTermux() }
        homeController.setOnPageReadyListener {
            pageReady = true
        }

        val observer = LifecycleEventObserver { _, event ->
            isStarted = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            if (event == Lifecycle.Event.ON_RESUME && pageReady) {
                val hasLocationPerm =
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                        ) == PackageManager.PERMISSION_GRANTED
                if (hasLocationPerm) {
                    homeController.evaluateJs(
                        "if(window.HomeSync&&HomeSync.refreshLocationIfGranted){HomeSync.refreshLocationIfGranted();}",
                    )
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            homeController.setOnPageReadyListener(null)
            homeController.onOpenDrawerAction = {}
            homeController.onCheckRouterStatusAction = {}
            homeController.onEditCountdownAction = {}
            homeController.onOpenRecentMenuAction = {}
            homeController.onOpenHoroscopeSettingsAction = {}
            homeController.onBeforeLaunchTermuxAction = {}
        }
    }

    val targetUrl = remember(context, settings.themeMode) {
        MenuWebViewConfig.resolveHomeUrl(context, settings.themeMode)
    }

    val systemBarsPadding = WindowInsets.systemBars.asPaddingValues()
    val safeTopDp = systemBarsPadding.calculateTopPadding().value.roundToInt().coerceAtLeast(0)
    val safeBottomDp = systemBarsPadding.calculateBottomPadding().value.roundToInt().coerceAtLeast(0)

    LaunchedEffect(homeController, pageReady, safeTopDp, safeBottomDp) {
        if (pageReady) {
            homeController.evaluateJs(
                "if(window.HomeSync&&HomeSync.setSafeInsets){HomeSync.setSafeInsets($safeTopDp,$safeBottomDp);}",
            )
        }
    }

    LaunchedEffect(homeController, pageReady, settings.themeMode) {
        if (pageReady) {
            homeController.syncTheme(settings.themeMode.id)
        }
    }

    val effectivePaused = pauseBackgroundUpdates || !isStarted || AppMotion.isReduceMotionEnabled(context)
    LaunchedEffect(homeController, pageReady, effectivePaused) {
        if (pageReady) {
            homeController.evaluateJs(
                "if(window.HomeSync&&HomeSync.setPaused){HomeSync.setPaused($effectivePaused);}",
            )
        }
    }

    val routerStatusId = when (routerStatus) {
        is RouterStatus.Connected -> "connected"
        RouterStatus.Checking -> "checking"
        RouterStatus.Starting -> "starting"
        is RouterStatus.Disconnected -> "disconnected"
    }
    LaunchedEffect(homeController, pageReady, routerStatusId) {
        if (pageReady) {
            val quoted = JSONObject.quote(routerStatusId)
            homeController.evaluateJs(
                "if(window.HomeSync&&HomeSync.setRouterStatus){HomeSync.setRouterStatus($quoted);}",
            )
        }
    }

    var nowDateTime by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(lifecycleOwner, isStarted, pauseBackgroundUpdates) {
        if (pauseBackgroundUpdates || !isStarted) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                nowDateTime = LocalDateTime.now()
                delay(60_000L)
            }
        }
    }

    val remaining1 = remember(settings.countdown1, nowDateTime) {
        CountdownCalculator.calculateRemaining(settings.countdown1, nowDateTime)
    }
    val remaining2 = remember(settings.countdown2, nowDateTime) {
        CountdownCalculator.calculateRemaining(settings.countdown2, nowDateTime)
    }
    LaunchedEffect(homeController, pageReady, settings.countdown1, settings.countdown2, remaining1, remaining2) {
        if (pageReady) {
            val (val1, unit1) = countdownValueAndUnit(remaining1)
            val (val2, unit2) = countdownValueAndUnit(remaining2)
            homeController.evaluateJs(
                "if(window.HomeSync&&HomeSync.setCountdowns){HomeSync.setCountdowns(" +
                    "${JSONObject.quote(settings.countdown1.name)}," +
                    "${JSONObject.quote(val1)}," +
                    "${JSONObject.quote(unit1)}," +
                    "${JSONObject.quote(settings.countdown2.name)}," +
                    "${JSONObject.quote(val2)}," +
                    "${JSONObject.quote(unit2)}" +
                    ");}",
            )
        }
    }

    val recentMenus = remember(settings.recentMenus) {
        (settings.recentMenus + LastUsedMenu.DEFAULT_RECENT_MENUS).distinct().take(3)
    }
    LaunchedEffect(homeController, pageReady, recentMenus) {
        if (pageReady) {
            val array = JSONArray()
            recentMenus.forEach { menu ->
                array.put(
                    JSONObject().apply {
                        put("id", menu.id)
                        put("label", menu.displayName)
                        put("chipLabel", menu.compactChipLabel())
                    },
                )
            }
            val arg = JSONObject.quote(array.toString())
            homeController.evaluateJs(
                "if(window.HomeSync&&HomeSync.setRecentMenus){HomeSync.setRecentMenus($arg);}",
            )
        }
    }

    val zodiacId = remember(settings.selectedZodiacId) {
        ZodiacSign.fromIdOrNull(settings.selectedZodiacId)?.id ?: ZodiacSign.LEO.id
    }
    LaunchedEffect(homeController, pageReady, zodiacId) {
        if (pageReady) {
            val quoted = JSONObject.quote(zodiacId)
            homeController.evaluateJs(
                "if(window.HomeSync&&HomeSync.setHoroscope){HomeSync.setHoroscope($quoted);}",
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HomeBgFallback),
    ) {
        AndroidView(
            factory = { ctx ->
                homeController.obtainWebView(
                    context = ctx,
                    targetUrl = targetUrl,
                ).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    contentDescription = "Halaman utama Kafka"
                }
            },
            update = { wv ->
                wv.contentDescription = "Halaman utama Kafka"
                homeController.ensureUrl(targetUrl)
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_webview"),
        )

        AnimatedVisibility(
            visible = termuxPermissionDenied || !termuxErrorMessage.isNullOrBlank(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MagentaInputBg.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, if (termuxPermissionDenied) MagentaPrimary else MagentaBorder),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    if (termuxPermissionDenied) {
                        Text(
                            text = "Izin Termux (RUN_COMMAND) ditolak",
                            style = MaterialTheme.typography.labelMedium,
                            color = StatusError,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.Center) {
                            Surface(
                                shape = CircleShape,
                                color = MagentaInputBg,
                                border = BorderStroke(1.dp, MagentaPrimary),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenAppInfo)
                                    .testTag("home_app_info_button"),
                            ) {
                                Text(
                                    text = "Buka Info Aplikasi",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = MagentaAccentText,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            }
                        }
                    } else if (!termuxErrorMessage.isNullOrBlank()) {
                        Text(
                            text = termuxErrorMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = MagentaAccentText,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }

    val activeCardIndex = editingCardIndex
    if (activeCardIndex != null) {
        val currentConfig = if (activeCardIndex == 0) settings.countdown1 else settings.countdown2
        CountdownEditSheet(
            initialConfig = currentConfig,
            onDismiss = { editingCardIndex = null },
            onSave = { name, year, month, day, hour, minute, repeatYearly ->
                onSaveCountdown(activeCardIndex, name, year, month, day, hour, minute, repeatYearly)
                editingCardIndex = null
            },
        )
    }
}
