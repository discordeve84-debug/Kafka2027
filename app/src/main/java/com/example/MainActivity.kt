package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.TokenBarQuotaMath
import com.example.data.settings.AppSettings
import com.example.data.settings.CustomThemeStore
import com.example.data.settings.LastUsedMenu
import com.example.data.settings.ThemeStorage
import com.example.termux.TermuxController
import com.example.ui.AiSayaViewModel
import com.example.ui.components.DrawerDestination
import com.example.ui.components.EdgeToEdgeDrawerHost
import com.example.ui.components.HermesFilePickerSheet
import com.example.ui.components.HermesFolderSelectorSheet
import com.example.ui.components.MenuWebViewController
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DebugScreen
import com.example.ui.screens.GithubScreen
import com.example.ui.screens.HomeImagePreloader
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PersonalityScreen
import com.example.ui.screens.RoleplayScreen
import com.example.ui.screens.RoleplayTokenStatsScreen
import androidx.compose.runtime.withFrameNanos
import com.example.data.settings.LoadingStorage
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashKafkaAutoScreen
import com.example.ui.screens.ThemeBuildScreen
import com.example.ui.screens.ThemeScreen
import com.example.ui.screens.TokenStatsScreen
import com.example.ui.theme.AiSayaTheme
import com.example.ui.theme.AppMotion
import com.example.ui.theme.LocalAppPalette
import com.example.util.BrowserLauncher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val CHAT = "chat"
    const val SECURITY = "security"
    const val THEME = "theme"
    const val THEME_BUILD = "theme_build"
    const val SETTINGS = "settings"
    const val DEBUG = "debug"
    const val GITHUB = "github"
    const val STATS = "stats"
    const val ROLEPLAY_STATS = "roleplay_stats"
    const val PERSONALITY = "personality"
    const val ROLEPLAY = "roleplay"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setOnExitAnimationListener { splashViewProvider ->
            splashViewProvider.remove()
        }
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(TermuxBridge(this))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        // Read native theme & loading mode synchronously before any WebView initializes
        val initialThemeMode = ThemeStorage.getThemeMode(this)
        LoadingStorage.getLoadingId(this)
        setContent {
            AiSayaTheme(themeMode = initialThemeMode) {
                AiSayaApp()
            }
        }
    }
}

@Composable
fun AiSayaApp(viewModel: AiSayaViewModel = viewModel()) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val routerStatus by viewModel.routerStatus.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val chatInput by viewModel.chatInput.collectAsStateWithLifecycle()
    val pendingAttachments by viewModel.pendingAttachments.collectAsStateWithLifecycle()
    val isSending by viewModel.isSending.collectAsStateWithLifecycle()
    val sendingStatusText by viewModel.sendingStatusText.collectAsStateWithLifecycle()
    val isWebSearchEnabled by viewModel.isWebSearchEnabled.collectAsStateWithLifecycle()
    val agentList by viewModel.agentList.collectAsStateWithLifecycle()
    val agentLoading by viewModel.agentLoading.collectAsStateWithLifecycle()
    val agentError by viewModel.agentError.collectAsStateWithLifecycle()
    val agentEmptyReason by viewModel.agentEmptyReason.collectAsStateWithLifecycle()
    val agentSkippedTooLarge by viewModel.agentSkippedTooLarge.collectAsStateWithLifecycle()
    val agentSearchQuery by viewModel.agentSearchQuery.collectAsStateWithLifecycle()
    val isPreparingFile by viewModel.isPreparingFile.collectAsStateWithLifecycle()
    val lastWebScanMeta by viewModel.lastWebScanMeta.collectAsStateWithLifecycle()
    val isWebScanInterrupted by viewModel.isWebScanInterrupted.collectAsStateWithLifecycle()
    val locationUiState by viewModel.locationUiState.collectAsStateWithLifecycle()
    val hermesFiles by viewModel.hermesFiles.collectAsStateWithLifecycle()
    val hermesLoading by viewModel.hermesLoading.collectAsStateWithLifecycle()
    val hermesError by viewModel.hermesError.collectAsStateWithLifecycle()
    val hermesSearch by viewModel.hermesSearch.collectAsStateWithLifecycle()
    val folderStack by viewModel.folderStack.collectAsStateWithLifecycle()
    val settingsDraft by viewModel.settingsDraft.collectAsStateWithLifecycle()
    val isCheckingDashboard by viewModel.isCheckingDashboard.collectAsStateWithLifecycle()
    val todayUsedTokens by viewModel.todayUsedTokens.collectAsStateWithLifecycle()
    val todayRoleplayUsedTokens by viewModel.todayRoleplayUsedTokens.collectAsStateWithLifecycle()
    val modelQuotaStatus by viewModel.modelQuotaStatus.collectAsStateWithLifecycle()
    val termuxPermissionDenied by viewModel.termuxPermissionDenied.collectAsStateWithLifecycle()
    val termuxErrorMessage by viewModel.termuxErrorMessage.collectAsStateWithLifecycle()
    val termuxLogs by viewModel.termuxLogs.collectAsStateWithLifecycle()
    val isServiceRunning by viewModel.isServiceRunning.collectAsStateWithLifecycle()
    val isWatchdogActive by viewModel.isWatchdogActive.collectAsStateWithLifecycle()
    val selectedRoleplayMode by viewModel.selectedRoleplayMode.collectAsStateWithLifecycle()
    val roleplayMessages by viewModel.roleplayMessages.collectAsStateWithLifecycle()
    val roleplayInput by viewModel.roleplayInput.collectAsStateWithLifecycle()
    val isRoleplaySending by viewModel.isRoleplaySending.collectAsStateWithLifecycle()

    val folderBrowserStack by viewModel.folderBrowserStack.collectAsStateWithLifecycle()
    val folderBrowserDirs by viewModel.folderBrowserDirs.collectAsStateWithLifecycle()
    val folderBrowserLoading by viewModel.folderBrowserLoading.collectAsStateWithLifecycle()
    val folderBrowserError by viewModel.folderBrowserError.collectAsStateWithLifecycle()

    var showIntroSplash by rememberSaveable { mutableStateOf(true) }
    var keepSplashMounted by remember { mutableStateOf(showIntroSplash) }
    var allowDeferredStartup by rememberSaveable { mutableStateOf(!showIntroSplash) }
    var pendingForegroundStart by remember { mutableStateOf(false) }
    var isMenuReady by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        isMenuReady = true
    }

    var showHermesSheet by remember { mutableStateOf(false) }
    var showFolderSelectorSheet by remember { mutableStateOf(false) }
    var navigateToChatAfterAttach by remember { mutableStateOf(false) }
    var hasRequestedPermissions by rememberSaveable { mutableStateOf(false) }
    var skipNextStartForConfigChange by rememberSaveable { mutableStateOf(false) }
    var suppressNextBackgroundAutoStop by rememberSaveable { mutableStateOf(false) }

    var isDrawerOpen by rememberSaveable { mutableStateOf(false) }
    var scrollSettingsToHoroscope by rememberSaveable { mutableStateOf(false) }
    val securityWebController = remember { MenuWebViewController() }
    val themeWebController = remember { MenuWebViewController() }
    val statsWebController = remember { MenuWebViewController() }
    val roleplayStatsWebController = remember { MenuWebViewController() }
    val githubWebController = remember { MenuWebViewController() }
    val homeWebController = remember { MenuWebViewController() }
    var customThemeRevision by remember { mutableStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val refreshAllWebControllersTheme: (String, Boolean) -> Unit = { modeId, forceReapply ->
        themeWebController.syncTheme(modeId, forceReapply)
        securityWebController.syncTheme(modeId, forceReapply)
        statsWebController.syncTheme(modeId, forceReapply)
        roleplayStatsWebController.syncTheme(modeId, forceReapply)
        githubWebController.syncTheme(modeId, forceReapply)
        homeWebController.syncTheme(modeId, forceReapply)
    }

    LaunchedEffect(settings.themeMode, customThemeRevision) {
        refreshAllWebControllersTheme(settings.themeMode.id, customThemeRevision > 0)
    }

    DisposableEffect(Unit) {
        onDispose {
            securityWebController.destroy()
            themeWebController.destroy()
            statsWebController.destroy()
            roleplayStatsWebController.destroy()
            githubWebController.destroy()
            homeWebController.destroy()
        }
    }

    // Preload Home assets immediately on launch and drop splash overlay with 0ms delay when done.
    LaunchedEffect(Unit) {
        HomeImagePreloader.preload(context)
    }

    LaunchedEffect(showIntroSplash) {
        if (!showIntroSplash && keepSplashMounted) {
            keepSplashMounted = false
        }
    }

    var lastAnimatedRoute by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(currentRoute, showIntroSplash) {
        if (showIntroSplash) return@LaunchedEffect
        val prev = lastAnimatedRoute
        lastAnimatedRoute = currentRoute
        when (currentRoute) {
            Routes.HOME -> if (prev != null && prev != Routes.HOME) homeWebController.notifyMenuOpened()
            Routes.SECURITY -> securityWebController.notifyMenuOpened()
            Routes.THEME -> themeWebController.notifyMenuOpened()
            Routes.STATS -> statsWebController.notifyMenuOpened()
            Routes.ROLEPLAY_STATS -> roleplayStatsWebController.notifyMenuOpened()
            Routes.GITHUB -> githubWebController.notifyMenuOpened()
        }
    }

    // Defer drawer bitmap decode, 9Router/Termux, and Hermes indexing until video finishes and transition settles.
    LaunchedEffect(showIntroSplash, keepSplashMounted) {
        if (!showIntroSplash && !keepSplashMounted && !allowDeferredStartup) {
            Looper.myQueue().addIdleHandler {
                allowDeferredStartup = true
                false
            }
        }
    }

    BackHandler(enabled = isDrawerOpen) {
        isDrawerOpen = false
    }

    LaunchedEffect(isDrawerOpen) {
        if (isDrawerOpen) {
            viewModel.refreshDailyWindow()
        }
    }

    var activeSnackbarJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            activeSnackbarJob?.cancel()
            snackbarHostState.currentSnackbarData?.dismiss()
            activeSnackbarJob = scope.launch {
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    val runtimePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        when {
            !TermuxController.isTermuxInstalled(context) -> {
                viewModel.onTermuxNotInstalled()
            }
            TermuxController.hasRunCommandPermission(context) -> {
                viewModel.onAppForegrounded()
            }
            else -> {
                viewModel.onRunCommandPermissionDenied()
            }
        }
    }

    val runForegroundStartupChecks: () -> Unit = {
        if (!TermuxController.isTermuxInstalled(context)) {
            viewModel.onTermuxNotInstalled()
        } else if (TermuxController.hasRunCommandPermission(context)) {
            viewModel.onAppForegrounded()
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED &&
                !hasRequestedPermissions
            ) {
                hasRequestedPermissions = true
                runtimePermissionLauncher.launch(
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                )
            }
        } else if (!hasRequestedPermissions) {
            hasRequestedPermissions = true
            val toRequest = buildList {
                add(TermuxController.PERMISSION_RUN_COMMAND)
                if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            runtimePermissionLauncher.launch(toRequest.toTypedArray())
        } else {
            viewModel.onRunCommandPermissionDenied()
        }
    }

    LaunchedEffect(allowDeferredStartup, pendingForegroundStart) {
        if (allowDeferredStartup) {
            HomeImagePreloader.preload(context)
            viewModel.triggerDeferredStartupWork()
            if (pendingForegroundStart) {
                pendingForegroundStart = false
                runForegroundStartupChecks()
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    suppressNextBackgroundAutoStop = false
                    if (skipNextStartForConfigChange) {
                        skipNextStartForConfigChange = false
                        return@LifecycleEventObserver
                    }
                    if (!allowDeferredStartup) {
                        pendingForegroundStart = true
                    } else {
                        runForegroundStartupChecks()
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    pendingForegroundStart = false
                    if ((context as? Activity)?.isChangingConfigurations == true) {
                        skipNextStartForConfigChange = true
                    } else {
                        viewModel.onAppBackgrounded(suppressAutoStop = suppressNextBackgroundAutoStop)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val hermesTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            } catch (_: Throwable) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                } catch (_: Throwable) {
                    // Best effort; some providers don't support persistable grants
                }
            }
            viewModel.onHermesFolderSelected(uri)
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        when (route) {
            Routes.CHAT -> viewModel.recordLastUsedMenu(LastUsedMenu.CHAT)
            Routes.PERSONALITY -> viewModel.recordLastUsedMenu(LastUsedMenu.PERSONALITY)
            Routes.ROLEPLAY -> viewModel.recordLastUsedMenu(LastUsedMenu.ROLEPLAY)
            Routes.STATS -> {
                viewModel.refreshDailyWindow()
                viewModel.recordLastUsedMenu(LastUsedMenu.STATS)
            }
            Routes.ROLEPLAY_STATS -> {
                viewModel.refreshDailyWindow()
                viewModel.recordLastUsedMenu(LastUsedMenu.ROLEPLAY_STATS)
            }
            Routes.SECURITY -> viewModel.recordLastUsedMenu(LastUsedMenu.SECURITY)
            Routes.THEME -> viewModel.recordLastUsedMenu(LastUsedMenu.THEME)
            Routes.SETTINGS -> {
                viewModel.syncSettingsDraftFromStored()
                viewModel.recordLastUsedMenu(LastUsedMenu.SETTINGS)
            }
        }
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val openDrawer: () -> Unit = {
        if (!showIntroSplash) {
            isDrawerOpen = true
        }
    }

    val openBrowserUrl: (String, String) -> Unit = { url, fallbackError ->
        suppressNextBackgroundAutoStop = true
        BrowserLauncher.openUrl(context, url).onFailure { err ->
            suppressNextBackgroundAutoStop = false
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(err.message ?: fallbackError)
            }
        }
    }

    val launchHermesSystemPicker: (Uri?) -> Unit = { initialUri ->
        suppressNextBackgroundAutoStop = true
        try {
            hermesTreeLauncher.launch(initialUri)
        } catch (_: Throwable) {
            // Fallback without initial URI if provider rejects hint
            hermesTreeLauncher.launch(null)
        }
    }

    val openHermesFolderSelector: () -> Unit = {
        viewModel.openHermesFolderSelector()
        showFolderSelectorSheet = true
    }

    val openHermesSheet: (Boolean) -> Unit = { goToChatOnPick ->
        viewModel.recordLastUsedMenu(LastUsedMenu.HERMES)
        navigateToChatAfterAttach = goToChatOnPick
        viewModel.openHermesFolderListing()
        showHermesSheet = true
    }

    LaunchedEffect(Unit) {
        viewModel.openUrlEvents.collect { url ->
            if (snackbarHostState.currentSnackbarData?.visuals?.message == "Memeriksa endpoint") {
                activeSnackbarJob?.cancel()
                snackbarHostState.currentSnackbarData?.dismiss()
            }
            openBrowserUrl(url, "Tidak dapat membuka Dashboard 9Router")
        }
    }

    val openDashboard: (String) -> Unit = { endpoint ->
        viewModel.openDashboard(endpoint)
    }

    val openOpenCodeWeb: () -> Unit = {
        viewModel.recordLastUsedMenu(LastUsedMenu.OPENCODE)
        openBrowserUrl(AppSettings.OPENCODE_URL, "Tidak dapat membuka OpenCode Web")
    }

    val openLastUsedMenu: (LastUsedMenu) -> Unit = { menu ->
        when (menu) {
            LastUsedMenu.CHAT -> navigateToTab(Routes.CHAT)
            LastUsedMenu.PERSONALITY -> navigateToTab(Routes.PERSONALITY)
            LastUsedMenu.ROLEPLAY -> navigateToTab(Routes.ROLEPLAY)
            LastUsedMenu.STATS -> navigateToTab(Routes.STATS)
            LastUsedMenu.ROLEPLAY_STATS -> navigateToTab(Routes.ROLEPLAY_STATS)
            LastUsedMenu.SECURITY -> navigateToTab(Routes.SECURITY)
            LastUsedMenu.THEME -> navigateToTab(Routes.THEME)
            LastUsedMenu.HERMES -> openHermesSheet(true)
            LastUsedMenu.DASHBOARD -> openDashboard(settings.serverUrl)
            LastUsedMenu.OPENCODE -> openOpenCodeWeb()
            LastUsedMenu.SETTINGS -> navigateToTab(Routes.SETTINGS)
        }
    }

    val activeDrawerMenuId = if (showHermesSheet) {
        DrawerDestination.HERMES.key
    } else {
        DrawerDestination.activeMenuIdForRoute(currentRoute)
    }

    AiSayaTheme(themeMode = settings.themeMode) {
        val appPalette = LocalAppPalette.current
        EdgeToEdgeDrawerHost(
            isOpen = isDrawerOpen,
            allowPreload = true,
            activeMenuId = activeDrawerMenuId,
            usedTokens = todayUsedTokens,
            roleplayUsedTokens = todayRoleplayUsedTokens,
            dailyTokenLimit = settings.dailyTokenLimit,
            roleplayDailyTokenLimit = settings.roleplayDailyTokenLimit,
            modelQuotaStatus = modelQuotaStatus,
            onQuotaCountdownElapsed = { viewModel.refreshQuotaIfExpired() },
            themeMode = settings.themeMode,
            customThemeRevision = customThemeRevision,
            onCloseDrawer = { isDrawerOpen = false },
            onSelectDestination = { destination ->
                isDrawerOpen = false
                when (destination) {
                    DrawerDestination.HOME -> navigateToTab(Routes.HOME)
                    DrawerDestination.CHAT -> navigateToTab(Routes.CHAT)
                    DrawerDestination.PERSONALITY -> navigateToTab(Routes.PERSONALITY)
                    DrawerDestination.ROLEPLAY -> navigateToTab(Routes.ROLEPLAY)
                    DrawerDestination.STATS -> navigateToTab(Routes.STATS)
                    DrawerDestination.ROLEPLAY_STATS -> navigateToTab(Routes.ROLEPLAY_STATS)
                    DrawerDestination.SECURITY -> navigateToTab(Routes.SECURITY)
                    DrawerDestination.THEME -> navigateToTab(Routes.THEME)
                    DrawerDestination.THEME_BUILD -> navigateToTab(Routes.THEME_BUILD)
                    DrawerDestination.HERMES -> openHermesSheet(true)
                    DrawerDestination.DASHBOARD -> openDashboard(settings.serverUrl)
                    DrawerDestination.OPENCODE -> openOpenCodeWeb()
                    DrawerDestination.SETTINGS -> navigateToTab(Routes.SETTINGS)
                }
            },
            onDrawerBusyChanged = { busy ->
                securityWebController.setDrawerBusy(busy)
                themeWebController.setDrawerBusy(busy)
                statsWebController.setDrawerBusy(busy)
                roleplayStatsWebController.setDrawerBusy(busy)
                githubWebController.setDrawerBusy(busy)
                homeWebController.setDrawerBusy(busy)
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            Scaffold(
                containerColor = appPalette.dominantBg,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = appPalette.secondaryGlassStrong,
                            contentColor = appPalette.textPrimary,
                            actionColor = appPalette.accentText,
                            shape = RoundedCornerShape(16.dp),
                        )
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(appPalette.dominantBg)
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        enterTransition = { AppMotion.menuEnterTransition(context) },
                        exitTransition = { AppMotion.menuExitTransition(context) },
                        popEnterTransition = { AppMotion.menuPopEnterTransition(context) },
                        popExitTransition = { AppMotion.menuPopExitTransition(context) },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                settings = settings,
                                routerStatus = routerStatus,
                                termuxPermissionDenied = termuxPermissionDenied,
                                termuxErrorMessage = termuxErrorMessage,
                                homeController = homeWebController,
                                onMenuClick = openDrawer,
                                onOpenAppInfo = {
                                    suppressNextBackgroundAutoStop = true
                                    if (!TermuxController.openAppInfoSettings(context)) {
                                        suppressNextBackgroundAutoStop = false
                                        scope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar("Tidak dapat membuka Info Aplikasi")
                                        }
                                    }
                                },
                                onCheckStatus = { viewModel.checkRouterStatus() },
                                onOpenLastUsedMenu = openLastUsedMenu,
                                onOpenHoroscopeSettings = {
                                    scrollSettingsToHoroscope = true
                                    navigateToTab(Routes.SETTINGS)
                                },
                                onSaveCountdown = { cardIndex, name, year, month, day, hour, minute, repeatYearly ->
                                    viewModel.saveCountdown(cardIndex, name, year, month, day, hour, minute, repeatYearly)
                                },
                                onBeforeLaunchTermux = {
                                    suppressNextBackgroundAutoStop = true
                                },
                                pauseBackgroundUpdates = isDrawerOpen || showIntroSplash,
                            )
                        }

                    composable(Routes.CHAT) {
                        ChatScreen(
                            modelName = settings.modelName,
                            kafkaExpressionId = settings.kafkaExpressionId,
                            personalityTrait = settings.personalityTrait,
                            speechStyle = settings.personalitySpeechStyle,
                            themeMode = settings.themeMode,
                            routerStatus = routerStatus,
                            messages = messages,
                            sessions = sessions,
                            activeSessionId = activeSessionId,
                            inputText = chatInput,
                            pendingAttachments = pendingAttachments,
                            isSending = isSending,
                            sendingStatusText = sendingStatusText,
                            isWebSearchEnabled = isWebSearchEnabled,
                            activeAgentDocumentId = settings.activeAgentDocumentId,
                            activeAgentName = settings.activeAgentName.takeIf { !settings.activeAgentDocumentId.isNullOrBlank() },
                            agents = agentList,
                            agentsLoading = agentLoading,
                            agentsError = agentError,
                            agentsEmptyReason = agentEmptyReason,
                            agentsSkippedTooLarge = agentSkippedTooLarge,
                            agentSearchQuery = agentSearchQuery,
                            hasHermesFolderConfigured = !settings.hermesTreeUri.isNullOrBlank(),
                            isPreparingFile = isPreparingFile,
                            isDailyLimitExhausted = TokenBarQuotaMath.resolveBarState(
                                localUsedTokens = todayUsedTokens,
                                localDailyLimit = settings.dailyTokenLimit,
                                modelQuota = modelQuotaStatus,
                            ).isExhausted,
                            onCheckStatus = { viewModel.checkRouterStatus() },
                            onMenuClick = openDrawer,
                            onOpenPersonality = { navigateToTab(Routes.PERSONALITY) },
                            onNewChat = { viewModel.startNewChat() },
                            onSelectSession = { viewModel.selectSession(it) },
                            onDeleteSession = { viewModel.deleteSession(it) },
                            onInputChange = { viewModel.updateChatInput(it) },
                            onToggleWebSearch = { viewModel.toggleWebSearch() },
                            onOpenAgentPicker = { viewModel.openAgentPicker() },
                            onAgentSearchChange = { viewModel.updateAgentSearch(it) },
                            onReloadAgents = {
                                viewModel.reloadAgents(notifyOnSkipped = true, validateActiveAgent = true)
                            },
                            onSelectAgent = { viewModel.selectAgent(it) },
                            onPickHermesFolder = openHermesFolderSelector,
                            onOpenFilePicker = { openHermesSheet(false) },
                            onRemoveAttachment = { viewModel.removePendingAttachment(it) },
                            onSend = { viewModel.sendMessage() },
                            onCancelSend = { viewModel.cancelSending() },
                            onOpenSourceUrl = { url ->
                                openBrowserUrl(url, "Tidak dapat membuka tautan sumber")
                            },
                            onShowMessage = { msg ->
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(msg)
                                }
                            },
                            chatAnalysisProfile = settings.chatAnalysisProfile,
                            onToggleChatAnalysisProfile = { viewModel.toggleChatAnalysisProfile() },
                        )
                    }

                    composable(Routes.SECURITY) {
                        SecurityScreen(
                            controller = securityWebController,
                            themeMode = settings.themeMode,
                            lastScanMeta = lastWebScanMeta,
                            isScanInterrupted = isWebScanInterrupted,
                            onMenuClick = openDrawer,
                            onStartScan = {
                                viewModel.startWebSecurityScan(
                                    emitJs = { script -> securityWebController.evaluateJs(script) },
                                )
                            },
                            onScanDone = { status -> viewModel.recordWebScanDone(status) },
                            onLeaveScreen = { viewModel.cancelWebSecurityScanOnLeave() },
                            onClearInterrupted = { viewModel.clearWebScanInterrupted() },
                            onShowMessage = { msg ->
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(msg)
                                }
                            },
                        )
                    }

                    composable(Routes.THEME) {
                        ThemeScreen(
                            controller = themeWebController,
                            themeMode = settings.themeMode,
                            customThemeRevision = customThemeRevision,
                            onMenuClick = openDrawer,
                            onBackClick = { navController.popBackStack() },
                            onThemeSelected = { mode ->
                                if (CustomThemeStore.isCustomModeId(mode)) {
                                    val slug = CustomThemeStore.extractCustomSlug(mode)
                                    if (slug != null && CustomThemeStore.setActiveSlug(context, slug)) {
                                        customThemeRevision++
                                        refreshAllWebControllersTheme(settings.themeMode.id, true)
                                    }
                                } else {
                                    CustomThemeStore.clearActiveCustomTheme(context)
                                    customThemeRevision++
                                    viewModel.setThemeModeById(mode)
                                }
                            },
                        )
                    }

                    composable(Routes.THEME_BUILD) {
                        ThemeBuildScreen(
                            themeMode = settings.themeMode,
                            onMenuClick = openDrawer,
                            onBackClick = { navController.popBackStack() },
                            onCustomThemeChanged = {
                                customThemeRevision++
                                refreshAllWebControllersTheme(settings.themeMode.id, true)
                            },
                            serverUrl = settings.serverUrl,
                            apiKey = settings.apiKey,
                            modelName = settings.modelName,
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            draft = settingsDraft,
                            todayUsedTokens = todayUsedTokens,
                            locationUiState = locationUiState,
                            isLocationPermissionGranted = { mode ->
                                viewModel.isLocationPermissionGrantedFor(mode)
                            },
                            onLocationSettingsVisible = { viewModel.onSettingsLocationScreenOpened() },
                            onSelectOffLocation = { viewModel.selectOffLocationMode() },
                            onSelectGrantedLocationMode = { mode ->
                                viewModel.selectLocationModeWithExistingPermission(mode)
                            },
                            onLocationPermissionResult = { requestedMode, grants, permanentlyDenied ->
                                viewModel.onLocationPermissionResult(requestedMode, grants, permanentlyDenied)
                            },
                            onRefreshLocationOnce = { viewModel.refreshLocationOnce() },
                            onOpenAppSettingsForLocation = {
                                suppressNextBackgroundAutoStop = true
                                if (!TermuxController.openAppInfoSettings(context)) {
                                    suppressNextBackgroundAutoStop = false
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar("Tidak dapat membuka Info Aplikasi")
                                    }
                                }
                            },
                            onMenuClick = openDrawer,
                            onDailyTokenLimitChange = { viewModel.updateDraftDailyTokenLimit(it) },
                            onServerUrlChange = { viewModel.updateDraftServerUrl(it) },
                            onApiKeyChange = { viewModel.updateDraftApiKey(it) },
                            onModelNameChange = { viewModel.updateDraftModelName(it) },
                            onFetchModels = { viewModel.fetchModelsForSettings() },
                            onSelectModel = { viewModel.selectModelFromSheet(it) },
                            onDismissModelsSheet = { viewModel.dismissModelsSheet() },
                            onPickHermesFolder = openHermesFolderSelector,
                            onAutoStopOnCloseChange = { viewModel.setAutoStopOnClose(it) },
                            onSaveAndTestConnection = { viewModel.saveAndTestSettings() },
                            onOpenDashboard = { openDashboard(settingsDraft.serverUrl) },
                            onOpenOpenCodeWeb = openOpenCodeWeb,
                            onOpenDebugLogs = { navController.navigate(Routes.DEBUG) },
                            onOpenGithub = { navController.navigate(Routes.GITHUB) },
                            todayRoleplayUsedTokens = todayRoleplayUsedTokens,
                            onRoleplayDailyTokenLimitChange = { viewModel.updateDraftRoleplayDailyTokenLimit(it) },
                            modelQuotaStatus = modelQuotaStatus,
                            onRefreshQuotaIfExpired = { viewModel.refreshQuotaIfExpired() },
                            onSelectHoroscope = { viewModel.selectHoroscope(it) },
                            scrollToHoroscope = scrollSettingsToHoroscope,
                            onConsumedScrollToHoroscope = { scrollSettingsToHoroscope = false },
                            isCheckingDashboard = isCheckingDashboard,
                        )
                    }

                    composable(Routes.STATS) {
                        TokenStatsScreen(
                            controller = statsWebController,
                            themeMode = settings.themeMode,
                            dailyTokenLimit = settings.dailyTokenLimit,
                            todayUsedTokens = todayUsedTokens,
                            modelQuotaStatus = modelQuotaStatus,
                            modelName = settings.modelName,
                            usageUpdatedEvents = viewModel.usageUpdatedEvents,
                            onFetchWebStats = { tab, offset ->
                                viewModel.buildWebStatsPayload(tab, offset)
                            },
                            onMenuClick = openDrawer,
                        )
                    }

                    composable(Routes.ROLEPLAY_STATS) {
                        RoleplayTokenStatsScreen(
                            controller = roleplayStatsWebController,
                            themeMode = settings.themeMode,
                            dailyTokenLimit = settings.roleplayDailyTokenLimit,
                            todayUsedTokens = todayRoleplayUsedTokens,
                            modelQuotaStatus = modelQuotaStatus,
                            modelName = settings.modelName,
                            usageUpdatedEvents = viewModel.usageUpdatedEvents,
                            onFetchRoleplayWebStats = { tab, offset ->
                                viewModel.buildRoleplayWebStatsPayload(tab, offset)
                            },
                            onMenuClick = openDrawer,
                        )
                    }

                    composable(Routes.DEBUG) {
                        DebugScreen(
                            routerStatus = routerStatus,
                            logs = termuxLogs,
                            isTermuxInstalled = TermuxController.isTermuxInstalled(context),
                            hasRunCommandPermission = TermuxController.hasRunCommandPermission(context),
                            isServiceRunning = isServiceRunning,
                            isWatchdogActive = isWatchdogActive,
                            themeMode = settings.themeMode,
                            onBackClick = { navController.popBackStack() },
                            onRestartTermux = { viewModel.triggerManualRestart() },
                            onCheckStatus = { viewModel.checkRouterStatus() },
                            onClearLogs = { viewModel.clearTermuxLogs() },
                            onOpenAppInfo = {
                                if (!TermuxController.openAppInfoSettings(context)) {
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar("Tidak dapat membuka Info Aplikasi")
                                    }
                                }
                            },
                            onShowMessage = { msg ->
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(msg)
                                }
                            },
                        )
                    }

                    composable(Routes.GITHUB) {
                        GithubScreen(
                            controller = githubWebController,
                            themeMode = settings.themeMode,
                            onBackClick = { navController.popBackStack() },
                            onFetchInstalledGithubJson = { viewModel.getInstalledGithubJson() },
                            onFetchGithubInfoJson = { viewModel.getGithubInfoJson() },
                            onUpdateAllGithub = {
                                viewModel.updateAllGithub(
                                    emitJs = { script -> githubWebController.evaluateJs(script) },
                                )
                            },
                            onCheckGithubUpdates = {
                                viewModel.checkGithubUpdates(
                                    emitJs = { script -> githubWebController.evaluateJs(script) },
                                )
                            },
                            onOpenExternalGithubUrl = { url ->
                                openBrowserUrl(url, "Tidak dapat membuka tautan GitHub")
                            },
                            onShowMessage = { msg ->
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(msg)
                                }
                            },
                        )
                    }

                    composable(Routes.PERSONALITY) {
                        PersonalityScreen(
                            activeTrait = settings.personalityTrait,
                            activeSpeechStyle = settings.personalitySpeechStyle,
                            kafkaExpressionId = settings.kafkaExpressionId,
                            themeMode = settings.themeMode,
                            onApplyPersonality = { trait, style ->
                                viewModel.applyPersonality(trait, style)
                            },
                            onResetToNeutral = { viewModel.resetPersonalityToNeutral() },
                            onMenuClick = openDrawer,
                            modifier = Modifier.statusBarsPadding(),
                        )
                    }

                    composable(Routes.ROLEPLAY) {
                        RoleplayScreen(
                            selectedMode = selectedRoleplayMode,
                            messages = roleplayMessages,
                            inputText = roleplayInput,
                            isSending = isRoleplaySending,
                            routerStatus = routerStatus,
                            themeMode = settings.themeMode,
                            onMenuClick = openDrawer,
                            onOpenSettings = { navigateToTab(Routes.SETTINGS) },
                            onSelectMode = { mode -> viewModel.selectRoleplayMode(mode) },
                            onBackToModes = { viewModel.exitRoleplayMode() },
                            onResetChat = { viewModel.resetRoleplayChat() },
                            onInputChange = { viewModel.updateRoleplayInput(it) },
                            onSendMessage = { viewModel.sendRoleplayMessage() },
                            onCancelSend = { viewModel.cancelRoleplaySend() },
                            onShowMessage = { msg ->
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(msg)
                                }
                            },
                            roleplayProfileEnabled = settings.roleplayProfileEnabled,
                            roleplayWritingProfile = settings.roleplayWritingProfile,
                            onUpdateRoleplayProfile = { enabled, profile ->
                                viewModel.updateRoleplayWritingProfile(enabled, profile)
                            },
                        )
                    }
                }

                if (keepSplashMounted) {
                    SplashKafkaAutoScreen(
                        onFinished = {
                            showIntroSplash = false
                            keepSplashMounted = false
                        },
                    )
                }
            }
    }
    }

    if (showHermesSheet) {
        HermesFilePickerSheet(
            files = hermesFiles,
            breadcrumbs = folderStack,
            searchQuery = hermesSearch,
            isLoading = hermesLoading,
            errorMessage = hermesError,
            hasFolderConfigured = !settings.hermesTreeUri.isNullOrBlank(),
            onSearchChange = { viewModel.updateHermesSearch(it) },
            onRefresh = { viewModel.reloadCurrentHermesDirectory() },
            onBreadcrumbClick = { viewModel.navigateBreadcrumb(it) },
            onFileClick = { item ->
                if (item.isDirectory) {
                    viewModel.enterSubfolder(item)
                } else {
                    viewModel.attachHermesFile(item) {
                        showHermesSheet = false
                        if (navigateToChatAfterAttach) {
                            navigateToTab(Routes.CHAT)
                        }
                    }
                }
            },
            onPickFolderClick = openHermesFolderSelector,
            onDismiss = { showHermesSheet = false },
        )
    }

    if (showFolderSelectorSheet) {
        HermesFolderSelectorSheet(
            currentTreeUri = settings.hermesTreeUri,
            currentFolderLabel = settings.hermesFolderLabel,
            browserStack = folderBrowserStack,
            browserDirs = folderBrowserDirs,
            browserLoading = folderBrowserLoading,
            browserError = folderBrowserError,
            onLaunchSystemPicker = launchHermesSystemPicker,
            onEnterBrowserDir = { viewModel.enterBrowserSubdirectory(it) },
            onBrowserBreadcrumbClick = { viewModel.navigateBrowserBreadcrumb(it) },
            onRefreshBrowser = { viewModel.reloadFolderBrowser() },
            onConfirmBrowserFolder = {
                viewModel.confirmBrowserFolderAsHermes {
                    showFolderSelectorSheet = false
                }
            },
            onDismiss = { showFolderSelectorSheet = false },
        )
    }
    }
}
