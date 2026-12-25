package com.example.ui.screens

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.security.MenuWebViewConfig
import com.example.data.settings.AppThemeMode
import com.example.data.settings.CustomThemeStore
import com.example.data.settings.LoadingStorage
import com.example.ui.components.MenuWebViewController

@Composable
fun ThemeScreen(
    controller: MenuWebViewController,
    themeMode: AppThemeMode,
    onMenuClick: () -> Unit,
    onBackClick: () -> Unit,
    onThemeSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    customThemeRevision: Int = 0,
) {
    BackHandler(onBack = onBackClick)

    var pageReady by remember(controller) { mutableStateOf(false) }
    var previewLoadingId by remember(controller) { mutableStateOf<String?>(null) }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    DisposableEffect(controller, lifecycleOwner) {
        controller.onOpenDrawerAction = onMenuClick
        controller.onGoBackAction = onBackClick
        controller.onThemeSelectedAction = onThemeSelected
        controller.onOpenLoadingPreviewAction = { rawId ->
            previewLoadingId = LoadingStorage.normalizeIdOrNull(rawId) ?: LoadingStorage.ID_NORMAL
        }
        controller.setOnPageReadyListener {
            pageReady = true
        }
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                controller.stopLoadingPreview()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            previewLoadingId = null
            controller.onOpenLoadingPreviewAction = {}
            controller.stopLoadingPreview()
            controller.setOnPageReadyListener(null)
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(pageReady, themeMode, customThemeRevision) {
        if (pageReady) {
            controller.syncTheme(themeMode.id, forceReapply = customThemeRevision > 0)
            controller.syncCustomThemes(
                listJson = CustomThemeStore.toThemeListJson(context),
                activeSlug = CustomThemeStore.getActiveSlug(context).orEmpty(),
            )
        }
    }

    LaunchedEffect(pageReady) {
        if (pageReady) {
            controller.syncLoadingPrefs(
                loadingId = LoadingStorage.getLoadingId(context),
                loadingName = LoadingStorage.getLoadingName(context),
            )
        }
    }
    val targetUrl = remember(context, themeMode) {
        MenuWebViewConfig.resolveThemeUrl(context, themeMode)
    }

    val appPalette = com.example.ui.theme.LocalAppPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(appPalette.dominantBg),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            AndroidView(
                factory = { ctx ->
                    controller.obtainWebView(
                        context = ctx,
                        targetUrl = targetUrl,
                    ).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    }
                },
                update = { _ ->
                    controller.ensureUrl(targetUrl)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("theme_webview"),
            )
        }

        val activePreviewId = previewLoadingId
        if (activePreviewId != null) {
            LoadingPreviewWebOverlay(
                loadingId = activePreviewId,
                onClose = { previewLoadingId = null },
            )
        }
    }
}
