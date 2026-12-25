package com.example.ui.screens

import android.view.ViewGroup
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.data.local.ModelQuotaStatus
import com.example.data.local.TokenBarQuotaMath
import com.example.data.security.MenuWebViewConfig
import com.example.data.settings.AppThemeMode
import com.example.ui.components.CrimsonTextFontFamily
import com.example.ui.components.LoveMenuButton
import com.example.ui.components.MenuWebViewController
import com.example.ui.theme.AppMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

private fun buildStatsQuotaJson(
    todayUsedTokens: Long,
    dailyTokenLimit: Long,
    modelQuotaStatus: ModelQuotaStatus?,
    modelName: String,
): JSONObject {
    val state = TokenBarQuotaMath.resolveBarState(
        localUsedTokens = todayUsedTokens,
        localDailyLimit = dailyTokenLimit,
        modelQuota = modelQuotaStatus,
    )
    return JSONObject().apply {
        put("isExhausted", state.isExhausted)
        put("isModelExhausted", state.isModelQuotaExhausted)
        put("refillAtMs", state.refillAtEpochMs ?: 0L)
        put("remainingTokens", state.remainingTokens)
        put("effectiveLimit", state.effectiveLimit)
        put("providerLimit", state.providerLimitTokens ?: 0L)
        put("modelName", modelName.trim())
    }
}

@Composable
fun TokenStatsScreen(
    controller: MenuWebViewController,
    dailyTokenLimit: Long,
    usageUpdatedEvents: SharedFlow<Unit>,
    onFetchWebStats: suspend (String, Int) -> Pair<JSONObject, Long>,
    onMenuClick: () -> Unit,
    todayUsedTokens: Long = 0L,
    modelQuotaStatus: ModelQuotaStatus? = null,
    modelName: String = "",
    themeMode: AppThemeMode = AppThemeMode.NORMAL,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pageReady by remember { mutableStateOf(false) }

    val dispatchStatsRequest: (String, Int) -> Unit = remember(
        controller,
        onFetchWebStats,
        scope,
        todayUsedTokens,
        dailyTokenLimit,
        modelQuotaStatus,
        modelName,
    ) {
        { tabKey, offset ->
            scope.launch {
                val (dataJson, limit) = onFetchWebStats(tabKey, offset)
                val quotaJson = buildStatsQuotaJson(
                    todayUsedTokens = todayUsedTokens,
                    dailyTokenLimit = limit.takeIf { it > 0L } ?: dailyTokenLimit,
                    modelQuotaStatus = modelQuotaStatus,
                    modelName = modelName,
                )
                controller.evaluateJs(
                    "if(window.Stats){" +
                        "if(Stats.setLimit)Stats.setLimit($limit);" +
                        "if(Stats.setQuota)Stats.setQuota($quotaJson);" +
                        "if(Stats.setData)Stats.setData(${JSONObject.quote(tabKey)},$offset,${dataJson});" +
                        "}",
                )
            }
        }
    }

    DisposableEffect(controller, dispatchStatsRequest) {
        controller.onOpenDrawerAction = onMenuClick
        controller.onRequestStatsAction = dispatchStatsRequest
        controller.setOnPageReadyListener {
            pageReady = true
        }
        onDispose {
            controller.setOnPageReadyListener(null)
        }
    }

    // Refresh when returning to this screen or when quota / dailyTokenLimit changes
    LaunchedEffect(pageReady, dailyTokenLimit, todayUsedTokens, modelQuotaStatus, modelName) {
        if (pageReady) {
            val quotaJson = buildStatsQuotaJson(
                todayUsedTokens = todayUsedTokens,
                dailyTokenLimit = dailyTokenLimit,
                modelQuotaStatus = modelQuotaStatus,
                modelName = modelName,
            )
            controller.evaluateJs(
                "if(window.Stats){" +
                    "if(Stats.setLimit)Stats.setLimit($dailyTokenLimit);" +
                    "if(Stats.setQuota)Stats.setQuota($quotaJson);" +
                    "if(Stats.refresh)Stats.refresh();" +
                    "}",
            )
        }
    }

    // Real-time refresh when new token usage is recorded or midnight rollover happens
    LaunchedEffect(pageReady, usageUpdatedEvents) {
        if (pageReady) {
            usageUpdatedEvents.collect {
                controller.evaluateJs("if(window.Stats&&Stats.refresh){Stats.refresh();}")
            }
        }
    }

    LaunchedEffect(pageReady, themeMode) {
        if (pageReady) {
            controller.syncTheme(themeMode.id)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SettingsPalette.BgDark),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("stats_background_image"),
        ) {
            Crossfade(
                targetState = themeMode,
                animationSpec = AppMotion.tweenSpec(context, AppMotion.CROSSFADE_DURATION_MS),
                label = "stats_wallpaper_crossfade",
                modifier = Modifier.fillMaxSize(),
            ) { targetTheme ->
                val customBgFile = com.example.data.settings.CustomThemeStore.resolveActiveSlotFile(
                    context,
                    com.example.data.settings.HomeThemeAssetResponder.SLOT_BG_HOME,
                )
                val customBgStamp = customBgFile?.lastModified() ?: 0L
                val bgRequest = remember(context, customBgFile?.absolutePath, customBgStamp, targetTheme) {
                    ImageRequest.Builder(context)
                        .data(
                            customBgFile ?: com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                                targetTheme,
                                R.drawable.latar_halaman,
                            ),
                        )
                        .apply {
                            if (customBgFile != null) {
                                memoryCacheKey("custom_bg_${customBgFile.absolutePath}_$customBgStamp")
                            }
                        }
                        .size(if (targetTheme == AppThemeMode.NORMAL && customBgFile == null) Size(540, 1200) else Size(540, 960))
                        .dispatcher(Dispatchers.IO)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = bgRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color(0x5712060F), // rgba(18,6,15,.34)
                        0.45f to Color(0x8512060F), // rgba(18,6,15,.52)
                        1.00f to Color(0xB812060F), // rgba(18,6,15,.72)
                    ),
                ),
        )

        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SettingsPalette.BgDark)
                    .statusBarsPadding(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 8.dp),
                ) {
                    LoveMenuButton(
                        onClick = onMenuClick,
                        testTag = "stats_menu_button",
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "Statistik token",
                        fontFamily = CrimsonTextFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        color = SettingsPalette.TitlePink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = SettingsPalette.CardBorder,
                )
            }

            val statsTargetUrl = remember(context, themeMode) {
                MenuWebViewConfig.resolveStatsUrl(context, themeMode)
            }
            AndroidView(
                factory = { ctx ->
                    controller.obtainWebView(
                        context = ctx,
                        targetUrl = statsTargetUrl,
                    ).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    }
                },
                update = { _ ->
                    controller.ensureUrl(statsTargetUrl)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding()
                    .testTag("stats_webview"),
            )
        }
    }
}

private val RoleplayStatsBgDark = Color(0xFF060C12)
private val RoleplayStatsBgTop = Color(0xA8060C12)
private val RoleplayStatsBgMid = Color(0xDB060C12)
private val RoleplayStatsBgBottom = Color(0xF0060C12)
private val RoleplayStatsBorder = Color(0xFF2D435A)
private val RoleplayStatsTitleBlue = Color(0xFF8CC4FF)

@Composable
fun RoleplayTokenStatsScreen(
    controller: MenuWebViewController,
    dailyTokenLimit: Long,
    usageUpdatedEvents: SharedFlow<Unit>,
    onFetchRoleplayWebStats: suspend (String, Int) -> Pair<JSONObject, Long>,
    onMenuClick: () -> Unit,
    todayUsedTokens: Long = 0L,
    modelQuotaStatus: ModelQuotaStatus? = null,
    modelName: String = "",
    themeMode: AppThemeMode = AppThemeMode.NORMAL,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pageReady by remember { mutableStateOf(false) }
    val isThemedWallpaper = themeMode != AppThemeMode.NORMAL

    val dispatchRoleplayStatsRequest: (String, Int) -> Unit =
        remember(
            controller,
            onFetchRoleplayWebStats,
            scope,
            todayUsedTokens,
            dailyTokenLimit,
            modelQuotaStatus,
            modelName,
        ) {
            { tabKey, offset ->
                scope.launch {
                    val (dataJson, limit) = onFetchRoleplayWebStats(tabKey, offset)
                    val quotaJson = buildStatsQuotaJson(
                        todayUsedTokens = todayUsedTokens,
                        dailyTokenLimit = limit.takeIf { it > 0L } ?: dailyTokenLimit,
                        modelQuotaStatus = modelQuotaStatus,
                        modelName = modelName,
                    )
                    controller.evaluateJs(
                        "if(window.Stats){" +
                            "if(Stats.setLimit)Stats.setLimit($limit);" +
                            "if(Stats.setQuota)Stats.setQuota($quotaJson);" +
                            "if(Stats.setData)Stats.setData(${JSONObject.quote(tabKey)},$offset,${dataJson});" +
                            "}",
                    )
                }
            }
        }

    DisposableEffect(controller, dispatchRoleplayStatsRequest) {
        controller.onOpenDrawerAction = onMenuClick
        controller.onRequestRoleplayStatsAction = dispatchRoleplayStatsRequest
        controller.setOnPageReadyListener {
            pageReady = true
        }
        onDispose {
            controller.setOnPageReadyListener(null)
        }
    }

    LaunchedEffect(pageReady, dailyTokenLimit, todayUsedTokens, modelQuotaStatus, modelName) {
        if (pageReady) {
            val quotaJson = buildStatsQuotaJson(
                todayUsedTokens = todayUsedTokens,
                dailyTokenLimit = dailyTokenLimit,
                modelQuotaStatus = modelQuotaStatus,
                modelName = modelName,
            )
            controller.evaluateJs(
                "if(window.Stats){" +
                    "if(Stats.setLimit)Stats.setLimit($dailyTokenLimit);" +
                    "if(Stats.setQuota)Stats.setQuota($quotaJson);" +
                    "if(Stats.refresh)Stats.refresh();" +
                    "}",
            )
        }
    }

    LaunchedEffect(pageReady, usageUpdatedEvents) {
        if (pageReady) {
            usageUpdatedEvents.collect {
                controller.evaluateJs("if(window.Stats&&Stats.refresh){Stats.refresh();}")
            }
        }
    }

    LaunchedEffect(pageReady, themeMode) {
        if (pageReady) {
            controller.syncTheme(themeMode.id)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isThemedWallpaper) SettingsPalette.BgDark else RoleplayStatsBgDark),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("roleplay_stats_background_image"),
        ) {
            Crossfade(
                targetState = themeMode,
                animationSpec = AppMotion.tweenSpec(context, AppMotion.CROSSFADE_DURATION_MS),
                label = "roleplay_stats_wallpaper_crossfade",
                modifier = Modifier.fillMaxSize(),
            ) { targetTheme ->
                val customBgFile = com.example.data.settings.CustomThemeStore.resolveActiveSlotFile(
                    context,
                    com.example.data.settings.HomeThemeAssetResponder.SLOT_BG_HOME,
                )
                val customBgStamp = customBgFile?.lastModified() ?: 0L
                val targetIsThemed = targetTheme != AppThemeMode.NORMAL || customBgFile != null
                val bgRequest = remember(context, customBgFile?.absolutePath, customBgStamp, targetTheme) {
                    ImageRequest.Builder(context)
                        .data(
                            customBgFile ?: com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                                targetTheme,
                                R.drawable.latar_halaman,
                            ),
                        )
                        .apply {
                            if (customBgFile != null) {
                                memoryCacheKey("custom_bg_${customBgFile.absolutePath}_$customBgStamp")
                            }
                        }
                        .size(if (targetIsThemed) Size(540, 960) else Size(540, 1200))
                        .dispatcher(Dispatchers.IO)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .crossfade(false)
                        .build()
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = bgRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = if (targetIsThemed) Alignment.Center else BiasAlignment(horizontalBias = 0.16f, verticalBias = -1f),
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                drawRect(
                                    brush = if (targetIsThemed) {
                                        Brush.verticalGradient(
                                            0.00f to Color(0x9412060F), // rgba(18,6,15,.58)
                                            0.40f to Color(0xC712060F), // rgba(18,6,15,.78)
                                            1.00f to Color(0xE012060F), // rgba(18,6,15,.88)
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            0.00f to RoleplayStatsBgTop,
                                            0.35f to RoleplayStatsBgMid,
                                            1.00f to RoleplayStatsBgBottom,
                                        )
                                    },
                                )
                            },
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoleplayStatsBgDark)
                    .statusBarsPadding(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 8.dp),
                ) {
                    LoveMenuButton(
                        onClick = onMenuClick,
                        testTag = "roleplay_stats_menu_button",
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "Statistik roleplay",
                        fontFamily = CrimsonTextFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        color = RoleplayStatsTitleBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = RoleplayStatsBorder,
                )
            }

            val roleplayStatsTargetUrl = remember(context, themeMode) {
                MenuWebViewConfig.resolveRoleplayStatsUrl(context, themeMode)
            }
            AndroidView(
                factory = { ctx ->
                    controller.obtainWebView(
                        context = ctx,
                        targetUrl = roleplayStatsTargetUrl,
                    ).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    }
                },
                update = { _ ->
                    controller.ensureUrl(roleplayStatsTargetUrl)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding()
                    .testTag("roleplay_stats_webview"),
            )
        }
    }
}
