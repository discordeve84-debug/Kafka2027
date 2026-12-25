package com.example.ui

import android.Manifest
import android.app.Application
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.agent.AgentLoadOutcome
import com.example.data.agent.AgentProfile
import com.example.data.agent.AgentRepository
import com.example.data.chat.ChatAnalysisProfile
import com.example.data.chat.ResponseTextSanitizer
import com.example.data.chat.bersihkanDanRapikanBalasan
import com.example.data.files.HermesFileCategory
import com.example.data.files.HermesFileItem
import com.example.data.files.HermesFileRepository
import com.example.data.files.PrepareAttachmentOutcome
import com.example.data.files.PreparedAttachment
import com.example.data.github.GithubRepository
import com.example.data.local.AppDatabase
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatRepository
import com.example.data.local.ChatSessionEntity
import com.example.data.local.MessageAttachmentBadge
import com.example.data.local.ModelQuotaStatus
import com.example.data.local.ModelQuotaTracker
import com.example.data.local.RoleplayMessageEntity
import com.example.data.local.RoleplayRepository
import com.example.data.local.StatsPeriodTab
import com.example.data.local.TokenStatsCalculator
import com.example.data.local.TokenStatsSummary
import com.example.data.local.TokenUsageRepository
import com.example.data.location.LocationFetchError
import com.example.data.location.LocationFetchResult
import com.example.data.location.LocationHelper
import android.widget.Toast
import com.example.data.network.DashboardEndpointProbeResult
import com.example.data.network.NineRouterApiClient
import com.example.data.network.OutgoingChatMessage
import com.example.data.personality.PersonalityPromptBuilder
import com.example.data.personality.PersonalityTrait
import com.example.data.personality.SpeechStyle
import com.example.data.roleplay.RoleplayMode
import com.example.data.roleplay.RoleplayPromptBuilder
import com.example.data.roleplay.RoleplayWritingProfile
import com.example.data.security.LastSecurityScanMeta
import com.example.data.security.ScanCardStatus
import com.example.data.security.SecurityCheckId
import com.example.data.security.SecurityHistoryRepository
import com.example.data.security.SecurityScanner
import com.example.data.security.SecurityScreenPhase
import com.example.data.security.SecurityUiState
import org.json.JSONObject
import com.example.data.settings.AppSettings
import com.example.data.settings.HomeImageMode
import com.example.data.settings.LastUsedMenu
import com.example.data.settings.LocationMode
import com.example.data.settings.SettingsRepository
import com.example.service.BackgroundRouterStatus
import com.example.service.TermuxAiService
import com.example.service.TermuxServiceState
import com.example.termux.TermuxController
import com.example.termux.TermuxLogEntry
import com.example.termux.TermuxLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

sealed class RouterStatus {
    data object Checking : RouterStatus()
    data object Starting : RouterStatus()
    data class Connected(val modelCount: Int) : RouterStatus()
    data class Disconnected(val reason: String) : RouterStatus()
}

data class FolderBreadcrumb(
    val documentId: String?,
    val title: String,
)

data class PendingAttachmentUi(
    val file: HermesFileItem,
    val prepared: PreparedAttachment,
    val isAutoAttached: Boolean = false,
)

data class SettingsDraftState(
    val serverUrl: String = AppSettings.DEFAULT_SERVER_URL,
    val apiKey: String = "",
    val modelName: String = AppSettings.DEFAULT_MODEL_NAME,
    val dailyLimitInput: String = AppSettings.DEFAULT_DAILY_TOKEN_LIMIT.toString(),
    val roleplayDailyLimitInput: String = AppSettings.DEFAULT_DAILY_TOKEN_LIMIT.toString(),
    val isTestingConnection: Boolean = false,
    val isFetchingModels: Boolean = false,
    val fetchedModels: List<String> = emptyList(),
    val showModelsSheet: Boolean = false,
    val testFeedback: String? = null,
    val testSuccess: Boolean? = null,
)

data class LocationUiState(
    val placeDisplay: String? = null,
    val noticeMessage: String? = null,
    val isFetching: Boolean = false,
    val isPermanentlyDenied: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AiSayaViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val locationHelper = LocationHelper(application)
    private val database = AppDatabase.getInstance(application)
    private val chatRepository = ChatRepository(database.chatDao())
    private val roleplayRepository = RoleplayRepository(database.roleplayDao())
    private val tokenUsageRepository = TokenUsageRepository(database.tokenUsageDao())
    private val hermesRepository = HermesFileRepository(application)
    private val githubRepository = GithubRepository(application)
    private val agentRepository = AgentRepository(application, hermesRepository)
    private val apiClient = NineRouterApiClient()
    private val modelQuotaTracker = ModelQuotaTracker(application)
    val modelQuotaStatus: StateFlow<ModelQuotaStatus> = modelQuotaTracker.quotaState
    private val securityHistoryRepository = SecurityHistoryRepository(application)
    private val securityScanner = SecurityScanner(
        context = application,
        settingsRepository = settingsRepository,
        apiClient = apiClient,
    )

    private val initialThemeMode =
        settingsRepository.readThemeModeSync() ?: com.example.data.settings.AppThemeMode.NORMAL
    private val themeSaveMutex = Mutex()
    private val _immediateThemeMode =
        MutableStateFlow<com.example.data.settings.AppThemeMode?>(initialThemeMode)

    private val storedSettings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            AppSettings(themeMode = initialThemeMode),
        )

    val settings: StateFlow<AppSettings> = combine(
        storedSettings,
        _immediateThemeMode,
    ) { stored, immediate ->
        if (immediate != null && stored.themeMode != immediate) {
            stored.copy(themeMode = immediate)
        } else {
            stored
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings(themeMode = initialThemeMode))

    private val _todayBounds = MutableStateFlow(TokenStatsCalculator.todayBoundsMillis())
    val todayUsedTokens: StateFlow<Long> = _todayBounds
        .flatMapLatest { (startMs, endMs) ->
            tokenUsageRepository.observeTotalTokensInRange(startMs, endMs)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    val todayRoleplayUsedTokens: StateFlow<Long> = _todayBounds
        .flatMapLatest { (startMs, endMs) ->
            tokenUsageRepository.observeTotalRoleplayTokensInRange(startMs, endMs)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    private val _statsTab = MutableStateFlow(StatsPeriodTab.HARIAN)
    val statsTab: StateFlow<StatsPeriodTab> = _statsTab.asStateFlow()

    private val _statsPeriodOffset = MutableStateFlow(0)
    val statsPeriodOffset: StateFlow<Int> = _statsPeriodOffset.asStateFlow()

    val statsSummary: StateFlow<TokenStatsSummary> = combine(
        _statsTab,
        _statsPeriodOffset,
        _todayBounds,
        tokenUsageRepository.observeAllUsage(),
    ) { tab, offset, _, allEntries ->
        val range = TokenStatsCalculator.computePeriodRange(tab = tab, offset = offset)
        TokenStatsCalculator.calculateStats(
            tab = tab,
            entries = allEntries,
            range = range,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        TokenStatsCalculator.calculateStats(
            tab = StatsPeriodTab.HARIAN,
            entries = emptyList(),
            range = TokenStatsCalculator.computePeriodRange(StatsPeriodTab.HARIAN, 0),
        ),
    )

    val sessions: StateFlow<List<ChatSessionEntity>> = chatRepository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeSessionId = MutableStateFlow(-1L)
    val activeSessionId: StateFlow<Long> = _activeSessionId.asStateFlow()

    val messages: StateFlow<List<ChatMessageEntity>> = _activeSessionId
        .flatMapLatest { id ->
            if (id > 0L) chatRepository.observeMessages(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _routerStatus = MutableStateFlow<RouterStatus>(RouterStatus.Checking)
    val routerStatus: StateFlow<RouterStatus> = _routerStatus.asStateFlow()

    private val _chatInput = MutableStateFlow("")
    val chatInput: StateFlow<String> = _chatInput.asStateFlow()

    private val _pendingAttachments = MutableStateFlow<List<PendingAttachmentUi>>(emptyList())
    val pendingAttachments: StateFlow<List<PendingAttachmentUi>> = _pendingAttachments.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _sendingStatusText = MutableStateFlow("Menunggu jawaban…")
    val sendingStatusText: StateFlow<String> = _sendingStatusText.asStateFlow()

    private val _isWebSearchEnabled = MutableStateFlow(false)
    val isWebSearchEnabled: StateFlow<Boolean> = _isWebSearchEnabled.asStateFlow()

    private val _isPreparingFile = MutableStateFlow(false)
    val isPreparingFile: StateFlow<Boolean> = _isPreparingFile.asStateFlow()

    // Roleplay state
    private val _selectedRoleplayMode = MutableStateFlow<RoleplayMode?>(null)
    val selectedRoleplayMode: StateFlow<RoleplayMode?> = _selectedRoleplayMode.asStateFlow()

    val roleplayMessages: StateFlow<List<RoleplayMessageEntity>> = _selectedRoleplayMode
        .flatMapLatest { mode ->
            if (mode != null) roleplayRepository.observeMessages(mode) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _roleplayInput = MutableStateFlow("")
    val roleplayInput: StateFlow<String> = _roleplayInput.asStateFlow()

    private val _isRoleplaySending = MutableStateFlow(false)
    val isRoleplaySending: StateFlow<Boolean> = _isRoleplaySending.asStateFlow()

    // Hermes picker state
    private val _hermesFiles = MutableStateFlow<List<HermesFileItem>>(emptyList())
    val hermesFiles: StateFlow<List<HermesFileItem>> = _hermesFiles.asStateFlow()

    private val _hermesLoading = MutableStateFlow(false)
    val hermesLoading: StateFlow<Boolean> = _hermesLoading.asStateFlow()

    private val _hermesError = MutableStateFlow<String?>(null)
    val hermesError: StateFlow<String?> = _hermesError.asStateFlow()

    private val _hermesSearch = MutableStateFlow("")
    val hermesSearch: StateFlow<String> = _hermesSearch.asStateFlow()

    private val _folderStack = MutableStateFlow<List<FolderBreadcrumb>>(
        listOf(FolderBreadcrumb(null, "Hermes")),
    )
    val folderStack: StateFlow<List<FolderBreadcrumb>> = _folderStack.asStateFlow()

    // In-app Termux subfolder browser state for HermesFolderSelectorSheet
    private val _folderBrowserStack = MutableStateFlow<List<FolderBreadcrumb>>(emptyList())
    val folderBrowserStack: StateFlow<List<FolderBreadcrumb>> = _folderBrowserStack.asStateFlow()

    private val _folderBrowserDirs = MutableStateFlow<List<HermesFileItem>>(emptyList())
    val folderBrowserDirs: StateFlow<List<HermesFileItem>> = _folderBrowserDirs.asStateFlow()

    private val _folderBrowserLoading = MutableStateFlow(false)
    val folderBrowserLoading: StateFlow<Boolean> = _folderBrowserLoading.asStateFlow()

    private val _folderBrowserError = MutableStateFlow<String?>(null)
    val folderBrowserError: StateFlow<String?> = _folderBrowserError.asStateFlow()

    // Agency Agents state
    private val _agentList = MutableStateFlow<List<AgentProfile>>(emptyList())
    val agentList: StateFlow<List<AgentProfile>> = _agentList.asStateFlow()

    private val _agentLoading = MutableStateFlow(false)
    val agentLoading: StateFlow<Boolean> = _agentLoading.asStateFlow()

    private val _agentError = MutableStateFlow<String?>(null)
    val agentError: StateFlow<String?> = _agentError.asStateFlow()

    private val _agentEmptyReason = MutableStateFlow<String?>(null)
    val agentEmptyReason: StateFlow<String?> = _agentEmptyReason.asStateFlow()

    private val _agentSkippedTooLarge = MutableStateFlow<List<String>>(emptyList())
    val agentSkippedTooLarge: StateFlow<List<String>> = _agentSkippedTooLarge.asStateFlow()

    private val _agentSearchQuery = MutableStateFlow("")
    val agentSearchQuery: StateFlow<String> = _agentSearchQuery.asStateFlow()

    private val _settingsDraft = MutableStateFlow(SettingsDraftState())
    val settingsDraft: StateFlow<SettingsDraftState> = _settingsDraft.asStateFlow()

    private val _termuxPermissionDenied = MutableStateFlow(false)
    val termuxPermissionDenied: StateFlow<Boolean> = _termuxPermissionDenied.asStateFlow()

    private val _termuxErrorMessage = MutableStateFlow<String?>(null)
    val termuxErrorMessage: StateFlow<String?> = _termuxErrorMessage.asStateFlow()

    private val _isWatchdogActive = MutableStateFlow(false)
    val isWatchdogActive: StateFlow<Boolean> = _isWatchdogActive.asStateFlow()

    val termuxLogs: StateFlow<List<TermuxLogEntry>> = TermuxLogger.logs
    val isServiceRunning: StateFlow<Boolean> = TermuxServiceState.isRunning

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _openUrlEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val openUrlEvents: SharedFlow<String> = _openUrlEvents.asSharedFlow()

    private val _isCheckingDashboard = MutableStateFlow(false)
    val isCheckingDashboard: StateFlow<Boolean> = _isCheckingDashboard.asStateFlow()

    private val _usageUpdatedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val usageUpdatedEvents: SharedFlow<Unit> = _usageUpdatedEvents.asSharedFlow()

    val lastWebScanMeta: StateFlow<LastSecurityScanMeta?> = securityHistoryRepository.lastWebScanFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _isWebScanInterrupted = MutableStateFlow(false)
    val isWebScanInterrupted: StateFlow<Boolean> = _isWebScanInterrupted.asStateFlow()

    private val _securityUiState = MutableStateFlow(SecurityUiState())
    val securityUiState: StateFlow<SecurityUiState> = combine(
        _securityUiState,
        securityHistoryRepository.historyFlow,
    ) { state, history ->
        state.copy(history = history)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SecurityUiState())

    private val _locationUiState = MutableStateFlow(LocationUiState())
    val locationUiState: StateFlow<LocationUiState> = _locationUiState.asStateFlow()

    private var indexedFilesCache: List<HermesFileItem> = emptyList()
    private val dismissedAutoFileIds = mutableSetOf<String>()
    private val warnedUnsupportedAutoNames = mutableSetOf<String>()
    private var activeSendJob: Job? = null
    private var activeRoleplaySendJob: Job? = null
    private var activeSecurityScanJob: Job? = null
    private var activeWebSecurityScanJob: Job? = null
    private var locationFetchJob: Job? = null
    private var autoMatchJob: Job? = null
    private var statusPollingJob: Job? = null
    private var serverUrlSaveJob: Job? = null
    private var apiKeySaveJob: Job? = null
    private var modelNameSaveJob: Job? = null
    private var isAppInForeground: Boolean = true
    private var stoppedByUser: Boolean = false
    private var lastStartCommandAtMs: Long = 0L

    private var hasTriggeredDeferredStartup: Boolean = false

    init {
        apiClient.onQuotaSignalListener = { signal ->
            modelQuotaTracker.recordNetworkSignal(signal)
        }
        viewModelScope.launch {
            settings
                .map { Triple(it.serverUrl, it.apiKey, it.modelName) }
                .distinctUntilChanged()
                .collectLatest { (url, key, model) ->
                    modelQuotaTracker.selectScope(url, key, model)
                    apiClient.probeQuotaStatus(url, key, model)
                }
        }
        viewModelScope.launch {
            modelQuotaStatus.collectLatest { quota ->
                val resetAt = quota.refillAtEpochMs
                if (quota.isExhausted && resetAt != null) {
                    while (isActive) {
                        val remainingMs = resetAt - System.currentTimeMillis()
                        if (remainingMs <= 0L) {
                            if (modelQuotaTracker.expireIfRefilled()) {
                                _usageUpdatedEvents.tryEmit(Unit)
                            }
                            val cur = settings.value
                            apiClient.probeQuotaStatus(cur.serverUrl, cur.apiKey, cur.modelName)
                            break
                        }
                        delay(remainingMs.coerceAtMost(15_000L) + 50L)
                    }
                }
            }
        }
        viewModelScope.launch {
            TermuxServiceState.stopEvents.collect {
                stoppedByUser = true
                statusPollingJob?.cancel()
                statusPollingJob = null
                _isWatchdogActive.value = false
                _routerStatus.value = RouterStatus.Disconnected("Layanan AI dimatikan")
            }
        }
        viewModelScope.launch {
            TermuxServiceState.backgroundStatus.collect { bgStatus ->
                if (!isAppInForeground) {
                    _routerStatus.value = bgStatus.toRouterStatus()
                }
            }
        }
        viewModelScope.launch {
            while (isActive) {
                val waitMs = TokenStatsCalculator.millisUntilNextMidnight()
                delay(waitMs)
                refreshDailyWindow()
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            settingsRepository.migrateCountdownsOnceIfNeeded()
            runCatching { tokenUsageRepository.pruneOlderThan13Months() }
            val initial = settingsRepository.settingsFlow.first()
            modelQuotaTracker.selectScope(initial.serverUrl, initial.apiKey, initial.modelName)
            _settingsDraft.update {
                it.copy(
                    serverUrl = initial.serverUrl,
                    apiKey = initial.apiKey,
                    modelName = initial.modelName,
                    dailyLimitInput = initial.dailyTokenLimit.toString(),
                    roleplayDailyLimitInput = initial.roleplayDailyTokenLimit.toString(),
                )
            }
            val sessionId = if (initial.activeSessionId > 0L) {
                initial.activeSessionId
            } else {
                chatRepository.getOrCreateLatestSession(initial.modelName)
            }
            _activeSessionId.value = sessionId
            settingsRepository.saveActiveSessionId(sessionId)
        }
    }

    fun refreshQuotaIfExpired() {
        val expired = modelQuotaTracker.expireIfRefilled()
        if (expired) {
            _usageUpdatedEvents.tryEmit(Unit)
        }
        val cur = settings.value
        viewModelScope.launch {
            apiClient.probeQuotaStatus(cur.serverUrl, cur.apiKey, cur.modelName)
        }
    }

    fun triggerDeferredStartupWork() {
        if (hasTriggeredDeferredStartup) return
        hasTriggeredDeferredStartup = true
        viewModelScope.launch(Dispatchers.IO) {
            val initial = settingsRepository.settingsFlow.first()
            if (!initial.hermesTreeUri.isNullOrBlank()) {
                refreshHermesIndex(initial.hermesTreeUri, initial.hermesRootDocumentId)
            }
        }
    }

    fun refreshDailyWindow() {
        val latest = TokenStatsCalculator.todayBoundsMillis()
        if (_todayBounds.value != latest) {
            _todayBounds.value = latest
            _usageUpdatedEvents.tryEmit(Unit)
        }
    }

    suspend fun buildWebStatsPayload(tabKey: String, offset: Int): Pair<JSONObject, Long> =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val tab = StatsPeriodTab.fromWebKey(tabKey)
            val curRange = TokenStatsCalculator.computePeriodRange(tab = tab, offset = offset, nowMs = nowMs)
            val prevRange = TokenStatsCalculator.computePeriodRange(tab = tab, offset = offset - 1, nowMs = nowMs)
            val queryStart = minOf(prevRange.startMs, curRange.startMs)
            val queryEnd = maxOf(prevRange.endMs, curRange.endMs)
            val entries = tokenUsageRepository.getUsageInRange(queryStart, queryEnd)
            val webData = TokenStatsCalculator.calculateWebStatsData(
                tabKey = tab.webKey,
                offset = offset,
                entries = entries,
                nowMs = nowMs,
            )
            val limit = runCatching { settingsRepository.settingsFlow.first().dailyTokenLimit }
                .getOrDefault(settings.value.dailyTokenLimit)
            webData.toJsonObject() to limit
        }

    suspend fun buildRoleplayWebStatsPayload(tabKey: String, offset: Int): Pair<JSONObject, Long> =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val tab = StatsPeriodTab.fromWebKey(tabKey)
            val curRange = TokenStatsCalculator.computePeriodRange(tab = tab, offset = offset, nowMs = nowMs)
            val prevRange = TokenStatsCalculator.computePeriodRange(tab = tab, offset = offset - 1, nowMs = nowMs)
            val queryStart = minOf(prevRange.startMs, curRange.startMs)
            val queryEnd = maxOf(prevRange.endMs, curRange.endMs)
            val entries = tokenUsageRepository.getRoleplayUsageInRange(queryStart, queryEnd)
            val webData = TokenStatsCalculator.calculateWebStatsData(
                tabKey = tab.webKey,
                offset = offset,
                entries = entries,
                nowMs = nowMs,
            )
            val limit = runCatching { settingsRepository.settingsFlow.first().roleplayDailyTokenLimit }
                .getOrDefault(settings.value.roleplayDailyTokenLimit)
            webData.toJsonObject() to limit
        }

    fun selectStatsTab(tab: StatsPeriodTab) {
        if (_statsTab.value != tab) {
            _statsTab.value = tab
            _statsPeriodOffset.value = 0
        }
        refreshDailyWindow()
    }

    fun previousStatsPeriod() {
        _statsPeriodOffset.update { it - 1 }
    }

    fun nextStatsPeriod() {
        _statsPeriodOffset.update { current -> if (current < 0) current + 1 else 0 }
    }

    fun onAppForegrounded() {
        val appContext = getApplication<Application>()
        refreshDailyWindow()
        isAppInForeground = true
        TermuxServiceState.setAppInForeground(true)
        stoppedByUser = false
        _termuxPermissionDenied.value = false
        _termuxErrorMessage.value = null

        TermuxLogger.info("App", "Aplikasi di depan; menyalakan layanan 9Router via Termux.")
        if (_routerStatus.value !is RouterStatus.Connected) {
            updateRouterStatus(RouterStatus.Starting)
        }
        when (val result = TermuxController.sendStartCommand(appContext)) {
            TermuxController.CommandResult.Sent -> {
                lastStartCommandAtMs = System.currentTimeMillis()
                TermuxAiService.start(appContext)
                startPeriodicWatchdog()
            }
            TermuxController.CommandResult.TermuxNotInstalled -> {
                onTermuxNotInstalled()
            }
            TermuxController.CommandResult.PermissionDenied -> {
                onRunCommandPermissionDenied()
            }
            is TermuxController.CommandResult.Failed -> {
                _termuxErrorMessage.value = result.message
                checkRouterStatus()
            }
        }
    }

    fun onAppBackgrounded(suppressAutoStop: Boolean = false) {
        val appContext = getApplication<Application>()
        isAppInForeground = false
        TermuxServiceState.setAppInForeground(false)
        statusPollingJob?.cancel()
        statusPollingJob = null
        _isWatchdogActive.value = false

        if (!suppressAutoStop && settings.value.autoStopOnClose) {
            stoppedByUser = true
            if (TermuxServiceState.isRunning.value) {
                TermuxAiService.stop(appContext)
            } else {
                TermuxController.sendStopCommand(appContext)
            }
            updateRouterStatus(RouterStatus.Disconnected("Dimatikan otomatis saat aplikasi ditutup"))
            TermuxLogger.info("App", "Opsi matikan otomatis aktif: mematikan 9Router & layanan latar.")
        } else {
            TermuxAiService.syncNotificationStatus(appContext, _routerStatus.value.toBackgroundStatus())
            TermuxLogger.info("App", "Aplikasi pindah ke latar belakang; notifikasi status persisten aktif.")
        }
    }

    fun onRunCommandPermissionDenied() {
        statusPollingJob?.cancel()
        statusPollingJob = null
        _isWatchdogActive.value = false
        _termuxPermissionDenied.value = true
        _termuxErrorMessage.value = null
        TermuxLogger.warn("Izin", "Menampilkan panduan Info Aplikasi karena RUN_COMMAND ditolak.")
        checkRouterStatus()
    }

    fun onTermuxNotInstalled() {
        statusPollingJob?.cancel()
        statusPollingJob = null
        _isWatchdogActive.value = false
        _termuxPermissionDenied.value = false
        _termuxErrorMessage.value = "Termux (com.termux) belum terpasang di perangkat"
        checkRouterStatus()
    }

    fun clearTermuxLogs() {
        TermuxLogger.clear()
        TermuxLogger.info("Debug", "Log debug dibersihkan.")
    }

    fun triggerManualRestart() {
        val appContext = getApplication<Application>()
        stoppedByUser = false
        if (!TermuxController.isTermuxInstalled(appContext)) {
            onTermuxNotInstalled()
            return
        }
        if (!TermuxController.hasRunCommandPermission(appContext)) {
            onRunCommandPermissionDenied()
            return
        }
        TermuxLogger.info("Debug", "Restart manual dipicu dari layar Debug.")
        onAppForegrounded()
    }

    private fun startPeriodicWatchdog() {
        statusPollingJob?.cancel()
        val appContext = getApplication<Application>()
        _isWatchdogActive.value = true

        statusPollingJob = viewModelScope.launch {
            var startupFastPolls = 0
            try {
                while (isActive && isAppInForeground && !stoppedByUser) {
                    val current = settings.value
                    val previousStatus = _routerStatus.value
                    val result = apiClient.fetchModels(current.serverUrl, current.apiKey)

                    if (result.isSuccess) {
                        val models = result.getOrDefault(emptyList())
                        if (previousStatus !is RouterStatus.Connected) {
                            TermuxLogger.success(
                                "9Router",
                                "Terhubung ke 9Router (${models.size} model tersedia).",
                            )
                        }
                        startupFastPolls = 0
                        updateRouterStatus(RouterStatus.Connected(models.size))
                        apiClient.probeQuotaStatus(current.serverUrl, current.apiKey, current.modelName)

                        if (
                            TermuxController.isTermuxInstalled(appContext) &&
                            TermuxController.hasRunCommandPermission(appContext) &&
                            !TermuxServiceState.isRunning.value
                        ) {
                            TermuxLogger.warn(
                                "Watchdog",
                                "Foreground service terdeteksi berhenti saat aplikasi terbuka; memulai ulang.",
                            )
                            TermuxAiService.start(appContext)
                        }
                        delay(15_000L)
                    } else {
                        val errReason = result.exceptionOrNull()?.message ?: "Tidak ada respons"
                        val now = System.currentTimeMillis()
                        if (previousStatus is RouterStatus.Connected) {
                            TermuxLogger.error(
                                "Watchdog",
                                "Server 9Router tiba-tiba mati ($errReason) saat aplikasi terbuka.",
                            )
                        }

                        val cooldownElapsed = (now - lastStartCommandAtMs) >= 15_000L
                        val shouldRestart = (previousStatus is RouterStatus.Connected || cooldownElapsed) &&
                            TermuxController.isTermuxInstalled(appContext) &&
                            TermuxController.hasRunCommandPermission(appContext)

                        if (shouldRestart && (previousStatus is RouterStatus.Connected || !TermuxServiceState.isRunning.value || cooldownElapsed)) {
                            if (previousStatus is RouterStatus.Connected) {
                                TermuxLogger.info(
                                    "Watchdog",
                                    "Melakukan restart otomatis Termux AI (perintah 2) dan foreground service.",
                                )
                            } else {
                                TermuxLogger.info(
                                    "Watchdog",
                                    "9Router belum merespons ($errReason); mengirim ulang perintah menyalakan (2).",
                                )
                            }
                            lastStartCommandAtMs = now
                            TermuxAiService.start(appContext)
                            TermuxController.sendStartCommand(appContext)
                        } else if (startupFastPolls == 0 || startupFastPolls >= 12) {
                            TermuxLogger.info(
                                "9Router",
                                "Menunggu 9Router siap ($errReason); cek ulang dalam 5 detik.",
                            )
                        }

                        updateRouterStatus(RouterStatus.Starting)
                        val pollDelayMs = if (previousStatus !is RouterStatus.Connected && startupFastPolls < 12) {
                            startupFastPolls += 1
                            1_000L
                        } else {
                            5_000L
                        }
                        delay(pollDelayMs)
                    }
                }
            } finally {
                _isWatchdogActive.value = false
            }
        }
    }

    fun checkRouterStatus(
        customUrl: String? = null,
        customKey: String? = null,
    ) {
        viewModelScope.launch {
            val current = settings.value
            val url = customUrl ?: current.serverUrl
            val key = customKey ?: current.apiKey
            val alreadyConnected = _routerStatus.value is RouterStatus.Connected
            if (!alreadyConnected) {
                updateRouterStatus(RouterStatus.Checking)
            }
            val result = apiClient.fetchModels(url, key)
            result.fold(
                onSuccess = { models ->
                    if (!alreadyConnected) {
                        TermuxLogger.success("9Router", "Cek manual berhasil (${models.size} model).")
                    }
                    updateRouterStatus(RouterStatus.Connected(models.size))
                },
                onFailure = { err ->
                    val msg = err.message ?: "Tidak dapat terhubung ke 9Router"
                    TermuxLogger.warn("9Router", "Cek koneksi gagal: $msg")
                    updateRouterStatus(RouterStatus.Disconnected(msg))
                },
            )
        }
    }

    private fun updateRouterStatus(status: RouterStatus) {
        _routerStatus.value = status
        TermuxAiService.syncNotificationStatus(getApplication(), status.toBackgroundStatus())
    }

    private fun RouterStatus.toBackgroundStatus(): BackgroundRouterStatus = when (this) {
        RouterStatus.Checking -> BackgroundRouterStatus.Checking
        RouterStatus.Starting -> BackgroundRouterStatus.Starting
        is RouterStatus.Connected -> BackgroundRouterStatus.Connected(modelCount)
        is RouterStatus.Disconnected -> BackgroundRouterStatus.Disconnected(reason)
    }

    private fun BackgroundRouterStatus.toRouterStatus(): RouterStatus = when (this) {
        BackgroundRouterStatus.Checking -> RouterStatus.Checking
        BackgroundRouterStatus.Starting -> RouterStatus.Starting
        is BackgroundRouterStatus.Connected -> RouterStatus.Connected(modelCount)
        is BackgroundRouterStatus.Disconnected -> RouterStatus.Disconnected(reason)
    }

    fun refreshHermesIndex(
        treeUriString: String? = settings.value.hermesTreeUri,
        rootDocumentId: String? = settings.value.hermesRootDocumentId,
    ) {
        if (treeUriString.isNullOrBlank()) {
            indexedFilesCache = emptyList()
            return
        }
        viewModelScope.launch {
            indexedFilesCache = hermesRepository.indexAllReadableFiles(treeUriString, rootDocumentId)
        }
    }

    fun openHermesFolderListing() {
        val label = settings.value.hermesFolderLabel.ifBlank { "Hermes" }
        _folderStack.value = listOf(FolderBreadcrumb(null, label))
        _hermesSearch.value = ""
        reloadCurrentHermesDirectory()
    }

    fun reloadCurrentHermesDirectory() {
        val currentSettings = settings.value
        val treeUri = currentSettings.hermesTreeUri
        if (treeUri.isNullOrBlank()) {
            _hermesFiles.value = emptyList()
            _hermesError.value = "Folder Hermes belum dipilih. Pilih folder di Pengaturan atau tekan Pilih Folder."
            return
        }
        val rootDocId = currentSettings.hermesRootDocumentId
        val currentFolder = _folderStack.value.lastOrNull()?.documentId
        viewModelScope.launch {
            _hermesLoading.value = true
            _hermesError.value = null
            val res = hermesRepository.listChildren(treeUri, currentFolder, rootDocId)
            res.fold(
                onSuccess = { list ->
                    _hermesFiles.value = list
                    if (currentFolder == null) {
                        // Also refresh flat index in background for auto-mentions
                        indexedFilesCache = hermesRepository.indexAllReadableFiles(treeUri, rootDocId)
                    }
                },
                onFailure = { err ->
                    _hermesFiles.value = emptyList()
                    _hermesError.value = err.message ?: "Gagal membaca Folder Hermes"
                },
            )
            _hermesLoading.value = false
        }
    }

    fun enterSubfolder(folder: HermesFileItem) {
        _folderStack.update { it + FolderBreadcrumb(folder.documentId, folder.name) }
        _hermesSearch.value = ""
        reloadCurrentHermesDirectory()
    }

    fun navigateBreadcrumb(index: Int) {
        _folderStack.update { stack ->
            if (index in stack.indices) stack.take(index + 1) else stack
        }
        _hermesSearch.value = ""
        reloadCurrentHermesDirectory()
    }

    fun updateHermesSearch(query: String) {
        _hermesSearch.value = query
    }

    fun onHermesFolderSelected(uri: Uri) {
        val label = HermesFileRepository.extractFolderLabel(uri)
        viewModelScope.launch {
            settingsRepository.saveHermesFolder(uri.toString(), label, rootDocumentId = null)
            _folderStack.value = listOf(FolderBreadcrumb(null, label))
            reloadCurrentHermesDirectory()
            refreshHermesIndex(uri.toString(), rootDocumentId = null)
            openHermesFolderSelector(overrideTreeUri = uri.toString())
            reloadAgents(notifyOnSkipped = false, validateActiveAgent = true)
            _snackbarEvents.tryEmit("Folder Hermes dipilih: $label")
        }
    }

    fun openHermesFolderSelector(overrideTreeUri: String? = null) {
        val treeUri = overrideTreeUri ?: settings.value.hermesTreeUri
        if (treeUri.isNullOrBlank()) {
            _folderBrowserStack.value = emptyList()
            _folderBrowserDirs.value = emptyList()
            _folderBrowserError.value = null
            return
        }
        val parsedUri = Uri.parse(treeUri)
        val rootDocId = try {
            DocumentsContract.getTreeDocumentId(parsedUri)
        } catch (_: Throwable) {
            null
        }
        val rootLabel = HermesFileRepository.extractFolderLabel(parsedUri, null)
        _folderBrowserStack.value = listOf(FolderBreadcrumb(rootDocId, rootLabel))
        reloadFolderBrowser(treeUri)
    }

    fun reloadFolderBrowser(overrideTreeUri: String? = null) {
        val treeUri = overrideTreeUri ?: settings.value.hermesTreeUri
        if (treeUri.isNullOrBlank()) {
            _folderBrowserDirs.value = emptyList()
            return
        }
        val currentDocId = _folderBrowserStack.value.lastOrNull()?.documentId
        viewModelScope.launch {
            _folderBrowserLoading.value = true
            _folderBrowserError.value = null
            val res = hermesRepository.listChildren(treeUri, currentDocId, null)
            res.fold(
                onSuccess = { list ->
                    _folderBrowserDirs.value = list.filter { it.isDirectory }
                },
                onFailure = { err ->
                    _folderBrowserDirs.value = emptyList()
                    _folderBrowserError.value = err.message ?: "Gagal membaca subfolder"
                },
            )
            _folderBrowserLoading.value = false
        }
    }

    fun enterBrowserSubdirectory(dir: HermesFileItem) {
        _folderBrowserStack.update { it + FolderBreadcrumb(dir.documentId, dir.name) }
        reloadFolderBrowser()
    }

    fun navigateBrowserBreadcrumb(index: Int) {
        _folderBrowserStack.update { stack ->
            if (index in stack.indices) stack.take(index + 1) else stack
        }
        reloadFolderBrowser()
    }

    fun confirmBrowserFolderAsHermes(onDone: (() -> Unit)? = null) {
        val treeUri = settings.value.hermesTreeUri ?: return
        val selected = _folderBrowserStack.value.lastOrNull()
        val treeRootId = try {
            DocumentsContract.getTreeDocumentId(Uri.parse(treeUri))
        } catch (_: Throwable) {
            null
        }
        val effectiveRootId = selected?.documentId?.takeIf { it.isNotBlank() && it != treeRootId }
        val label = HermesFileRepository.extractFolderLabel(Uri.parse(treeUri), effectiveRootId)
        viewModelScope.launch {
            settingsRepository.saveHermesFolder(treeUri, label, effectiveRootId)
            _folderStack.value = listOf(FolderBreadcrumb(null, label))
            reloadCurrentHermesDirectory()
            refreshHermesIndex(treeUri, effectiveRootId)
            reloadAgents(notifyOnSkipped = false, validateActiveAgent = true)
            _snackbarEvents.tryEmit("Folder Hermes diatur ke: $label")
            onDone?.invoke()
        }
    }

    // Agency Agents actions
    fun openAgentPicker() {
        _agentSearchQuery.value = ""
        reloadAgents(notifyOnSkipped = true, validateActiveAgent = true)
    }

    fun updateAgentSearch(query: String) {
        _agentSearchQuery.value = query
    }

    fun reloadAgents(
        notifyOnSkipped: Boolean = true,
        validateActiveAgent: Boolean = true,
    ) {
        val currentSettings = settings.value
        viewModelScope.launch {
            _agentLoading.value = true
            _agentError.value = null
            _agentEmptyReason.value = null
            _agentSkippedTooLarge.value = emptyList()

            when (val outcome = agentRepository.loadAgents(currentSettings.hermesTreeUri, currentSettings.hermesRootDocumentId)) {
                is AgentLoadOutcome.Loaded -> {
                    _agentList.value = outcome.agents
                    _agentSkippedTooLarge.value = outcome.skippedTooLargeNames
                    if (notifyOnSkipped && outcome.skippedTooLargeNames.isNotEmpty()) {
                        val preview = outcome.skippedTooLargeNames.take(3).joinToString(", ")
                        val extra = if (outcome.skippedTooLargeNames.size > 3) " (+${outcome.skippedTooLargeNames.size - 3} lainnya)" else ""
                        _snackbarEvents.tryEmit("Melewati file agent > 60 KB: $preview$extra")
                    }
                    if (validateActiveAgent && !currentSettings.activeAgentDocumentId.isNullOrBlank()) {
                        val stillExists = outcome.agents.any { it.documentId == currentSettings.activeAgentDocumentId }
                        if (!stillExists) {
                            val missingName = currentSettings.activeAgentName.ifBlank { "aktif" }
                            settingsRepository.saveActiveAgent(null, null)
                            _snackbarEvents.tryEmit("File agent \"$missingName\" sudah hilang. Kembali ke Tanpa agent.")
                        }
                    }
                }
                is AgentLoadOutcome.NoHermesFolder -> {
                    _agentList.value = emptyList()
                    _agentEmptyReason.value = outcome.reason
                }
                is AgentLoadOutcome.EmptyOrMissingAgentsFolder -> {
                    _agentList.value = emptyList()
                    _agentEmptyReason.value = outcome.reason
                    _agentSkippedTooLarge.value = outcome.skippedTooLargeNames
                    if (notifyOnSkipped && outcome.skippedTooLargeNames.isNotEmpty()) {
                        val preview = outcome.skippedTooLargeNames.take(3).joinToString(", ")
                        _snackbarEvents.tryEmit("Melewati file agent > 60 KB: $preview")
                    }
                    if (validateActiveAgent && !currentSettings.activeAgentDocumentId.isNullOrBlank()) {
                        val missingName = currentSettings.activeAgentName.ifBlank { "aktif" }
                        settingsRepository.saveActiveAgent(null, null)
                        _snackbarEvents.tryEmit("File agent \"$missingName\" sudah hilang. Kembali ke Tanpa agent.")
                    }
                }
                is AgentLoadOutcome.Error -> {
                    _agentList.value = emptyList()
                    _agentError.value = outcome.message
                }
            }
            _agentLoading.value = false
        }
    }

    fun selectAgent(agent: AgentProfile?) {
        viewModelScope.launch {
            if (agent == null) {
                settingsRepository.saveActiveAgent(null, null)
                _snackbarEvents.tryEmit("Tanpa agent dipilih")
            } else {
                settingsRepository.saveActiveAgent(agent.documentId, agent.name)
                _snackbarEvents.tryEmit("Agent aktif: ${agent.name}")
            }
        }
    }

    fun attachHermesFile(item: HermesFileItem, onAttached: (() -> Unit)? = null) {
        if (item.isDirectory) {
            enterSubfolder(item)
            return
        }
        if (item.category == HermesFileCategory.UNSUPPORTED) {
            _snackbarEvents.tryEmit("Jenis file belum didukung")
            return
        }
        if (_pendingAttachments.value.any { it.file.documentId == item.documentId }) {
            onAttached?.invoke()
            return
        }
        viewModelScope.launch {
            _isPreparingFile.value = true
            when (val outcome = hermesRepository.prepareAttachment(item)) {
                is PrepareAttachmentOutcome.Success -> {
                    _pendingAttachments.update { list ->
                        if (list.any { it.file.documentId == item.documentId }) list
                        else list + PendingAttachmentUi(item, outcome.attachment, isAutoAttached = false)
                    }
                    outcome.attachment.notice?.let { _snackbarEvents.tryEmit(it) }
                    onAttached?.invoke()
                }
                is PrepareAttachmentOutcome.Unsupported -> {
                    _snackbarEvents.tryEmit(outcome.message)
                }
                is PrepareAttachmentOutcome.Error -> {
                    _snackbarEvents.tryEmit(outcome.message)
                }
            }
            _isPreparingFile.value = false
        }
    }

    fun removePendingAttachment(documentId: String) {
        val removed = _pendingAttachments.value.firstOrNull { it.file.documentId == documentId }
        if (removed?.isAutoAttached == true) {
            dismissedAutoFileIds.add(documentId)
        }
        _pendingAttachments.update { list -> list.filterNot { it.file.documentId == documentId } }
    }

    fun updateChatInput(newText: String) {
        _chatInput.value = newText
        if (newText.isBlank()) {
            dismissedAutoFileIds.clear()
            warnedUnsupportedAutoNames.clear()
        }
        scheduleAutoAttachCheck(newText)
    }

    private fun scheduleAutoAttachCheck(text: String) {
        val currentSettings = settings.value
        val treeUri = currentSettings.hermesTreeUri
        if (treeUri.isNullOrBlank() || text.isBlank()) return

        autoMatchJob?.cancel()
        autoMatchJob = viewModelScope.launch {
            if (indexedFilesCache.isEmpty()) {
                indexedFilesCache = hermesRepository.indexAllReadableFiles(
                    treeUri,
                    currentSettings.hermesRootDocumentId,
                )
            }
            detectAndAttachMentionedFiles(text)
        }
    }

    private suspend fun detectAndAttachMentionedFiles(text: String) {
        if (indexedFilesCache.isEmpty() || text.isBlank()) return
        val candidates = indexedFilesCache
            .filter { !it.isDirectory }
            .sortedByDescending { it.name.length }

        for (file in candidates) {
            if (file.documentId in dismissedAutoFileIds) continue
            if (_pendingAttachments.value.any { it.file.documentId == file.documentId }) continue

            val pattern = Regex(
                "(?<![A-Za-z0-9_.-])${Regex.escape(file.name)}(?![A-Za-z0-9_.-])",
                RegexOption.IGNORE_CASE,
            )
            if (pattern.containsMatchIn(text)) {
                if (file.category == HermesFileCategory.UNSUPPORTED) {
                    if (warnedUnsupportedAutoNames.add(file.name.lowercase())) {
                        _snackbarEvents.tryEmit("${file.name}: Jenis file belum didukung")
                    }
                    continue
                }
                when (val outcome = hermesRepository.prepareAttachment(file)) {
                    is PrepareAttachmentOutcome.Success -> {
                        _pendingAttachments.update { current ->
                            if (current.any { it.file.documentId == file.documentId }) current
                            else current + PendingAttachmentUi(file, outcome.attachment, isAutoAttached = true)
                        }
                        outcome.attachment.notice?.let { _snackbarEvents.tryEmit(it) }
                    }
                    is PrepareAttachmentOutcome.Unsupported -> {
                        if (warnedUnsupportedAutoNames.add(file.name.lowercase())) {
                            _snackbarEvents.tryEmit(outcome.message)
                        }
                    }
                    is PrepareAttachmentOutcome.Error -> {
                        _snackbarEvents.tryEmit(outcome.message)
                    }
                }
            }
        }
    }

    fun toggleWebSearch() {
        _isWebSearchEnabled.update { !it }
    }

    fun toggleChatAnalysisProfile() {
        val next = if (settings.value.chatAnalysisProfile == ChatAnalysisProfile.HYDROGEN_ANALYTICAL) {
            ChatAnalysisProfile.STANDARD
        } else {
            ChatAnalysisProfile.HYDROGEN_ANALYTICAL
        }
        viewModelScope.launch {
            settingsRepository.saveChatAnalysisProfile(next)
            TermuxLogger.info("Chat", "Mode Chat: ${next.title}")
            _snackbarEvents.tryEmit(
                if (next == ChatAnalysisProfile.HYDROGEN_ANALYTICAL) {
                    "Mode Analitis (Hydrogen) aktif untuk Chat"
                } else {
                    "Mode Standar aktif untuk Chat"
                },
            )
        }
    }

    fun sendMessage() {
        val rawText = _chatInput.value.trim()
        val currentAttachments = _pendingAttachments.value
        if (rawText.isBlank() && currentAttachments.isEmpty()) return
        if (_isSending.value) return

        val useWebSearch = _isWebSearchEnabled.value

        activeSendJob = viewModelScope.launch {
            _isSending.value = true
            _sendingStatusText.value = if (useWebSearch) "Mencari di web…" else "Menunggu jawaban…"
            try {
                // Ensure any mentioned file in the message is attached before sending
                val preSettings = settings.value
                val treeUri = preSettings.hermesTreeUri
                if (!treeUri.isNullOrBlank() && rawText.isNotBlank()) {
                    if (indexedFilesCache.isEmpty()) {
                        indexedFilesCache = hermesRepository.indexAllReadableFiles(
                            treeUri,
                            preSettings.hermesRootDocumentId,
                        )
                    }
                    detectAndAttachMentionedFiles(rawText)
                }

                val finalAttachments = _pendingAttachments.value
                val currentSettings = settings.value
                var sessionId = _activeSessionId.value
                if (sessionId <= 0L) {
                    sessionId = chatRepository.createSession(modelName = currentSettings.modelName)
                    _activeSessionId.value = sessionId
                    settingsRepository.saveActiveSessionId(sessionId)
                }

                val existingMessages = chatRepository.getMessagesForSession(sessionId)
                val isFirstUserMessage = existingMessages.none { it.role == "user" }

                val badges = finalAttachments.map { att ->
                    val type = when (att.file.category) {
                        HermesFileCategory.IMAGE -> "image"
                        HermesFileCategory.PDF -> "pdf"
                        else -> "text"
                    }
                    MessageAttachmentBadge(
                        name = att.file.name,
                        type = type,
                        note = att.prepared.notice,
                    )
                }

                val displayUserText = rawText.ifBlank {
                    "Mengirim ${finalAttachments.size} lampiran"
                }

                // Clear input and pending chips immediately once accepted
                _chatInput.value = ""
                _pendingAttachments.value = emptyList()
                dismissedAutoFileIds.clear()
                warnedUnsupportedAutoNames.clear()

                chatRepository.addMessage(
                    sessionId = sessionId,
                    role = "user",
                    content = displayUserText,
                    attachments = badges,
                    modelName = currentSettings.modelName,
                    updateTitleIfFirst = isFirstUserMessage,
                )

                var webContextOutgoing: OutgoingChatMessage? = null
                var sourceBadges: List<MessageAttachmentBadge> = emptyList()

                if (useWebSearch) {
                    val searchQuery = rawText.ifBlank {
                        finalAttachments.joinToString(" ") { it.file.name }
                    }
                    val searchRes = apiClient.searchWeb(
                        baseUrl = currentSettings.serverUrl,
                        apiKey = currentSettings.apiKey,
                        query = searchQuery,
                        maxResults = 5,
                    )
                    if (searchRes.isFailure) {
                        val err = searchRes.exceptionOrNull()
                        if (err is NineRouterApiClient.CancellationSignalException) {
                            _snackbarEvents.tryEmit("Pengiriman dibatalkan")
                        } else {
                            chatRepository.addMessage(
                                sessionId = sessionId,
                                role = "error",
                                content = err?.message ?: "Pencarian web gagal",
                                modelName = currentSettings.modelName,
                            )
                        }
                        return@launch
                    }
                    val results = searchRes.getOrDefault(emptyList())
                    webContextOutgoing = OutgoingChatMessage(
                        role = "system",
                        text = NineRouterApiClient.formatWebSearchContextMessage(
                            query = searchQuery,
                            results = results,
                        ),
                    )
                    sourceBadges = results.map { item ->
                        MessageAttachmentBadge(
                            name = item.title,
                            type = ChatRepository.TYPE_WEB_SOURCE,
                            note = item.url,
                        )
                    }
                }

                _sendingStatusText.value = "Menunggu jawaban…"

                // Build OpenAI message history (exclude previous error bubbles)
                val historyOutgoing = existingMessages
                    .filter { it.role == "user" || it.role == "assistant" }
                    .map { entity ->
                        OutgoingChatMessage(role = entity.role, text = entity.content)
                    }
                val rawOutgoingMessages = buildList {
                    addAll(historyOutgoing)
                    if (webContextOutgoing != null) {
                        add(webContextOutgoing)
                    }
                    add(
                        OutgoingChatMessage(
                            role = "user",
                            text = rawText,
                            attachments = finalAttachments.map { it.prepared },
                        ),
                    )
                }

                // Read latest saved persona & agent right before sending so changes apply immediately
                val latestSettings = settingsRepository.settingsFlow.first()
                var activeAgentInstructions: String? = null
                val savedAgentDocId = latestSettings.activeAgentDocumentId
                if (!savedAgentDocId.isNullOrBlank()) {
                    val freshAgent = agentRepository.loadAgentByDocumentId(
                        treeUriString = latestSettings.hermesTreeUri,
                        documentId = savedAgentDocId,
                    )
                    if (freshAgent == null) {
                        val missingName = latestSettings.activeAgentName.ifBlank { "terpilih" }
                        settingsRepository.saveActiveAgent(null, null)
                        _snackbarEvents.tryEmit(
                            "File agent \"$missingName\" sudah hilang. Kembali ke Tanpa agent.",
                        )
                    } else {
                        activeAgentInstructions = freshAgent.instructions
                        if (freshAgent.name != latestSettings.activeAgentName) {
                            settingsRepository.saveActiveAgent(freshAgent.documentId, freshAgent.name)
                        }
                    }
                }

                val outgoingMessages = PersonalityPromptBuilder.applyToMessages(
                    trait = latestSettings.personalityTrait,
                    speechStyle = latestSettings.personalitySpeechStyle,
                    messages = rawOutgoingMessages,
                    agentInstructions = activeAgentInstructions,
                    analysisProfile = latestSettings.chatAnalysisProfile,
                )

                val result = apiClient.sendChatCompletion(
                    baseUrl = currentSettings.serverUrl,
                    apiKey = currentSettings.apiKey,
                    model = currentSettings.modelName,
                    messages = outgoingMessages,
                    maxTokens = ResponseTextSanitizer.CHAT_DEFAULT_MAX_TOKENS,
                )

                result.fold(
                    onSuccess = { completion ->
                        val cleanReply = bersihkanDanRapikanBalasan(
                            rawText = completion.text,
                            finishReason = completion.finishReason,
                        ).ifBlank { completion.text.trim() }
                        chatRepository.addMessage(
                            sessionId = sessionId,
                            role = "assistant",
                            content = cleanReply,
                            attachments = sourceBadges,
                            modelName = currentSettings.modelName,
                        )
                        refreshDailyWindow()
                        tokenUsageRepository.recordUsage(
                            model = currentSettings.modelName,
                            promptTokens = completion.usage.promptTokens,
                            completionTokens = completion.usage.completionTokens,
                            totalTokens = completion.usage.totalTokens,
                            isEstimated = completion.usage.isEstimated,
                        )
                        runCatching { tokenUsageRepository.pruneOlderThan13Months() }
                        _usageUpdatedEvents.tryEmit(Unit)
                    },
                    onFailure = { error ->
                        if (error is NineRouterApiClient.CancellationSignalException) {
                            _snackbarEvents.tryEmit("Pengiriman dibatalkan")
                        } else {
                            val errMsg = error.message ?: "Gagal mendapat jawaban dari server"
                            chatRepository.addMessage(
                                sessionId = sessionId,
                                role = "error",
                                content = errMsg,
                                modelName = currentSettings.modelName,
                            )
                        }
                    },
                )
            } finally {
                _isSending.value = false
                _sendingStatusText.value = "Menunggu jawaban…"
                activeSendJob = null
            }
        }
    }

    fun cancelSending() {
        apiClient.cancelActiveChat()
        activeSendJob?.cancel()
        activeSendJob = null
        _isSending.value = false
        _sendingStatusText.value = "Menunggu jawaban…"
    }

    fun startNewChat() {
        if (_isSending.value) cancelSending()
        viewModelScope.launch {
            val newId = chatRepository.createSession(modelName = settings.value.modelName)
            _activeSessionId.value = newId
            settingsRepository.saveActiveSessionId(newId)
            _pendingAttachments.value = emptyList()
            _chatInput.value = ""
        }
    }

    fun selectSession(sessionId: Long) {
        if (_isSending.value) cancelSending()
        viewModelScope.launch {
            _activeSessionId.value = sessionId
            settingsRepository.saveActiveSessionId(sessionId)
            _pendingAttachments.value = emptyList()
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            chatRepository.deleteSession(sessionId)
            if (_activeSessionId.value == sessionId) {
                val nextId = chatRepository.getOrCreateLatestSession(settings.value.modelName)
                _activeSessionId.value = nextId
                settingsRepository.saveActiveSessionId(nextId)
            }
        }
    }

    // Roleplay actions
    fun selectRoleplayMode(mode: RoleplayMode) {
        if (_isRoleplaySending.value) {
            cancelRoleplaySend()
        }
        _selectedRoleplayMode.value = mode
        _roleplayInput.value = ""
        viewModelScope.launch {
            roleplayRepository.ensureInitialized(mode)
        }
    }

    fun exitRoleplayMode() {
        if (_isRoleplaySending.value) {
            cancelRoleplaySend()
        }
        _selectedRoleplayMode.value = null
    }

    fun updateRoleplayInput(text: String) {
        _roleplayInput.value = text
    }

    fun resetRoleplayChat() {
        val mode = _selectedRoleplayMode.value ?: return
        if (_isRoleplaySending.value) {
            cancelRoleplaySend()
        }
        viewModelScope.launch {
            roleplayRepository.resetMode(mode)
            _roleplayInput.value = ""
            _snackbarEvents.tryEmit("Roleplay ${mode.title} direset")
        }
    }

    fun cancelRoleplaySend() {
        apiClient.cancelActiveChat()
        activeRoleplaySendJob?.cancel()
        activeRoleplaySendJob = null
        _isRoleplaySending.value = false
    }

    fun updateRoleplayWritingProfile(
        enabled: Boolean,
        profile: RoleplayWritingProfile,
    ) {
        viewModelScope.launch {
            settingsRepository.saveRoleplayProfileConfig(enabled = enabled, profile = profile)
            val effective = if (enabled && profile != RoleplayWritingProfile.STANDARD) {
                profile
            } else {
                RoleplayWritingProfile.STANDARD
            }
            TermuxLogger.info("Roleplay", "Profil penulisan Roleplay: ${effective.title}")
            _snackbarEvents.tryEmit(
                if (effective == RoleplayWritingProfile.STANDARD) {
                    "Profil Roleplay: Standar"
                } else {
                    "Profil Roleplay aktif: ${effective.shortLabel}"
                },
            )
        }
    }

    fun sendRoleplayMessage() {
        val mode = _selectedRoleplayMode.value ?: return
        val rawText = _roleplayInput.value.trim()
        if (rawText.isBlank() || _isRoleplaySending.value) return

        activeRoleplaySendJob = viewModelScope.launch {
            _isRoleplaySending.value = true
            try {
                val currentSettings = settings.value
                roleplayRepository.ensureInitialized(mode)
                val existing = roleplayRepository.getMessages(mode)

                _roleplayInput.value = ""
                roleplayRepository.addMessage(
                    mode = mode,
                    role = "user",
                    content = rawText,
                )

                val historyOutgoing = existing
                    .filter { it.role == "user" || it.role == "assistant" }
                    .map { entity -> OutgoingChatMessage(role = entity.role, text = entity.content) } +
                    OutgoingChatMessage(role = "user", text = rawText)

                val outgoingMessages = RoleplayPromptBuilder.applyToMessages(
                    mode = mode,
                    history = historyOutgoing,
                    profile = currentSettings.effectiveRoleplayProfile(),
                )

                val result = apiClient.sendChatCompletion(
                    baseUrl = currentSettings.serverUrl,
                    apiKey = currentSettings.apiKey,
                    model = currentSettings.modelName,
                    messages = outgoingMessages,
                    maxTokens = ResponseTextSanitizer.ROLEPLAY_DEFAULT_MAX_TOKENS,
                )

                result.fold(
                    onSuccess = { completion ->
                        val cleanReply = bersihkanDanRapikanBalasan(
                            rawText = completion.text,
                            finishReason = completion.finishReason,
                        ).ifBlank { completion.text.trim() }
                        roleplayRepository.addMessage(
                            mode = mode,
                            role = "assistant",
                            content = cleanReply,
                        )
                        refreshDailyWindow()
                        tokenUsageRepository.recordUsage(
                            model = currentSettings.modelName,
                            promptTokens = completion.usage.promptTokens,
                            completionTokens = completion.usage.completionTokens,
                            totalTokens = completion.usage.totalTokens,
                            isEstimated = completion.usage.isEstimated,
                            source = com.example.data.local.TokenUsageEntity.SOURCE_ROLEPLAY,
                            roleplayMode = mode.title,
                        )
                        runCatching { tokenUsageRepository.pruneOlderThan13Months() }
                        _usageUpdatedEvents.tryEmit(Unit)
                    },
                    onFailure = { error ->
                        if (error is NineRouterApiClient.CancellationSignalException) {
                            _snackbarEvents.tryEmit("Pengiriman dibatalkan")
                        } else {
                            roleplayRepository.addMessage(
                                mode = mode,
                                role = "error",
                                content = error.message ?: "Gagal mendapat balasan dari 9Router",
                            )
                        }
                    },
                )
            } finally {
                _isRoleplaySending.value = false
                activeRoleplaySendJob = null
            }
        }
    }

    // Settings actions
    fun syncSettingsDraftFromStored() {
        refreshDailyWindow()
        val current = settings.value
        _settingsDraft.update {
            it.copy(
                serverUrl = current.serverUrl,
                apiKey = current.apiKey,
                modelName = current.modelName,
                dailyLimitInput = current.dailyTokenLimit.toString(),
                roleplayDailyLimitInput = current.roleplayDailyTokenLimit.toString(),
                testFeedback = null,
                testSuccess = null,
            )
        }
    }

    fun updateDraftDailyTokenLimit(rawValue: String) {
        val digitsOnly = rawValue.filter { it.isDigit() }.take(12)
        _settingsDraft.update { it.copy(dailyLimitInput = digitsOnly) }
        val parsed = digitsOnly.toLongOrNull()
        if (parsed != null && parsed > 0L) {
            viewModelScope.launch {
                settingsRepository.saveDailyTokenLimit(parsed)
            }
        }
    }

    fun updateDraftRoleplayDailyTokenLimit(rawValue: String) {
        val digitsOnly = rawValue.filter { it.isDigit() }.take(12)
        _settingsDraft.update { it.copy(roleplayDailyLimitInput = digitsOnly) }
        val parsed = digitsOnly.toLongOrNull()
        if (parsed != null && parsed > 0L) {
            viewModelScope.launch {
                settingsRepository.saveRoleplayDailyTokenLimit(parsed)
            }
        }
    }

    fun recordLastUsedMenu(menu: LastUsedMenu) {
        viewModelScope.launch {
            settingsRepository.saveLastUsedMenu(menu)
        }
    }

    fun selectHoroscope(signId: String) {
        val sign = com.example.data.home.ZodiacSign.fromIdOrNull(signId) ?: return
        viewModelScope.launch {
            settingsRepository.saveHoroscopeSign(sign.id)
            _snackbarEvents.tryEmit("Horoskop: ${sign.displayName}")
        }
    }

    fun setThemeMode(mode: com.example.data.settings.AppThemeMode) {
        _immediateThemeMode.value = mode
        settingsRepository.writeThemeModeSync(mode)
        viewModelScope.launch {
            themeSaveMutex.withLock {
                val target = _immediateThemeMode.value ?: mode
                settingsRepository.saveThemeMode(target)
                withTimeoutOrNull(2000L) {
                    storedSettings.first { it.themeMode == target }
                }
                _immediateThemeMode.compareAndSet(target, null)
            }
        }
    }

    fun setThemeModeById(rawId: String?) {
        setThemeMode(com.example.data.settings.AppThemeMode.fromId(rawId))
    }

    fun updateDraftServerUrl(value: String) {
        _settingsDraft.update { it.copy(serverUrl = value, testFeedback = null) }
        serverUrlSaveJob?.cancel()
        serverUrlSaveJob = viewModelScope.launch {
            delay(250L)
            settingsRepository.saveServerUrl(value)
        }
    }

    fun updateDraftApiKey(value: String) {
        _settingsDraft.update { it.copy(apiKey = value, testFeedback = null) }
        apiKeySaveJob?.cancel()
        apiKeySaveJob = viewModelScope.launch {
            delay(250L)
            settingsRepository.saveApiKey(value)
        }
    }

    fun updateDraftModelName(value: String) {
        _settingsDraft.update { it.copy(modelName = value, testFeedback = null) }
        modelNameSaveJob?.cancel()
        modelNameSaveJob = viewModelScope.launch {
            delay(250L)
            settingsRepository.saveModelName(value)
        }
    }

    fun openDashboard(endpoint: String) {
        if (_isCheckingDashboard.value) return
        val parsed = NineRouterApiClient.parseAndNormalizeEndpoint(endpoint)
        if (parsed == null) {
            _snackbarEvents.tryEmit(ENDPOINT_INVALID_MESSAGE)
            return
        }

        val currentDraft = _settingsDraft.value
        val trimmedInput = endpoint.trim()
        val apiKey = if (currentDraft.serverUrl.trim() == trimmedInput) {
            currentDraft.apiKey
        } else {
            settings.value.apiKey
        }

        if (currentDraft.serverUrl.trim() == trimmedInput && currentDraft.serverUrl != parsed.endpoint) {
            _settingsDraft.update { it.copy(serverUrl = parsed.endpoint) }
        }
        if (settings.value.serverUrl != parsed.endpoint) {
            serverUrlSaveJob?.cancel()
            viewModelScope.launch {
                settingsRepository.saveServerUrl(parsed.endpoint)
            }
        }

        _isCheckingDashboard.value = true
        _snackbarEvents.tryEmit("Memeriksa endpoint")

        viewModelScope.launch {
            try {
                when (val probe = apiClient.probeEndpointForDashboard(parsed.endpoint, apiKey)) {
                    DashboardEndpointProbeResult.Ok -> {
                        recordLastUsedMenu(LastUsedMenu.DASHBOARD)
                        _openUrlEvents.tryEmit(parsed.dashboardUrl)
                    }
                    is DashboardEndpointProbeResult.Unauthorized -> {
                        recordLastUsedMenu(LastUsedMenu.DASHBOARD)
                        val msg = "API key ditolak, periksa API key"
                        _snackbarEvents.tryEmit(msg)
                        Toast.makeText(getApplication(), msg, Toast.LENGTH_LONG).show()
                        _openUrlEvents.tryEmit(parsed.dashboardUrl)
                    }
                    is DashboardEndpointProbeResult.WrongEndpoint -> {
                        _snackbarEvents.tryEmit("Endpoint salah (HTTP ${probe.httpCode})")
                    }
                    DashboardEndpointProbeResult.Unreachable -> {
                        _snackbarEvents.tryEmit("9Router tidak merespons di ${parsed.endpoint}")
                    }
                }
            } finally {
                _isCheckingDashboard.value = false
            }
        }
    }

    fun fetchModelsForSettings() {
        val draft = _settingsDraft.value
        val rawEndpoint = draft.serverUrl.trim().ifBlank { AppSettings.DEFAULT_SERVER_URL }
        val parsed = NineRouterApiClient.parseAndNormalizeEndpoint(rawEndpoint)
        if (parsed == null) {
            _settingsDraft.update {
                it.copy(
                    isFetchingModels = false,
                    testSuccess = false,
                    testFeedback = ENDPOINT_INVALID_MESSAGE,
                )
            }
            _snackbarEvents.tryEmit(ENDPOINT_INVALID_MESSAGE)
            return
        }
        val normalizedUrl = parsed.endpoint
        if (draft.serverUrl != normalizedUrl) {
            _settingsDraft.update { it.copy(serverUrl = normalizedUrl) }
        }
        viewModelScope.launch {
            serverUrlSaveJob?.cancel()
            settingsRepository.saveServerUrl(normalizedUrl)
            _settingsDraft.update { it.copy(isFetchingModels = true, testFeedback = null) }
            val result = apiClient.fetchModels(normalizedUrl, draft.apiKey)
            result.fold(
                onSuccess = { models ->
                    if (models.isEmpty()) {
                        val msg = "Server terhubung, tetapi daftar model kosong."
                        _settingsDraft.update {
                            it.copy(
                                isFetchingModels = false,
                                testSuccess = false,
                                testFeedback = msg,
                            )
                        }
                        _snackbarEvents.tryEmit(msg)
                    } else {
                        _settingsDraft.update {
                            it.copy(
                                isFetchingModels = false,
                                fetchedModels = models,
                                showModelsSheet = true,
                            )
                        }
                    }
                },
                onFailure = { err ->
                    val msg = err.message ?: "Gagal mengambil daftar model"
                    _settingsDraft.update {
                        it.copy(
                            isFetchingModels = false,
                            testSuccess = false,
                            testFeedback = msg,
                        )
                    }
                    _snackbarEvents.tryEmit(msg)
                },
            )
        }
    }

    fun dismissModelsSheet() {
        _settingsDraft.update { it.copy(showModelsSheet = false) }
    }

    fun selectModelFromSheet(model: String) {
        _settingsDraft.update { it.copy(modelName = model, showModelsSheet = false) }
        viewModelScope.launch {
            settingsRepository.saveModelName(model)
        }
    }

    fun saveAndTestSettings() {
        val draft = _settingsDraft.value
        val parsedLimit = draft.dailyLimitInput.toLongOrNull()?.takeIf { it > 0L }
            ?: settings.value.dailyTokenLimit
        val parsedRoleplayLimit = draft.roleplayDailyLimitInput.toLongOrNull()?.takeIf { it > 0L }
            ?: settings.value.roleplayDailyTokenLimit
        val rawEndpoint = draft.serverUrl.trim().ifBlank { AppSettings.DEFAULT_SERVER_URL }
        val parsedEndpoint = NineRouterApiClient.parseAndNormalizeEndpoint(rawEndpoint)
        if (parsedEndpoint == null) {
            _settingsDraft.update {
                it.copy(
                    dailyLimitInput = parsedLimit.toString(),
                    roleplayDailyLimitInput = parsedRoleplayLimit.toString(),
                    isTestingConnection = false,
                    testSuccess = false,
                    testFeedback = ENDPOINT_INVALID_MESSAGE,
                )
            }
            _snackbarEvents.tryEmit(ENDPOINT_INVALID_MESSAGE)
            return
        }
        val normalizedUrl = parsedEndpoint.endpoint
        viewModelScope.launch {
            serverUrlSaveJob?.cancel()
            _settingsDraft.update {
                it.copy(
                    serverUrl = normalizedUrl,
                    dailyLimitInput = parsedLimit.toString(),
                    roleplayDailyLimitInput = parsedRoleplayLimit.toString(),
                    isTestingConnection = true,
                    testFeedback = null,
                )
            }
            settingsRepository.saveDailyTokenLimit(parsedLimit)
            settingsRepository.saveRoleplayDailyTokenLimit(parsedRoleplayLimit)
            settingsRepository.saveConnectionSettings(
                serverUrl = normalizedUrl,
                apiKey = draft.apiKey,
                modelName = draft.modelName,
            )

            val result = apiClient.fetchModels(normalizedUrl, draft.apiKey)
            result.fold(
                onSuccess = { models ->
                    apiClient.probeQuotaStatus(normalizedUrl, draft.apiKey, draft.modelName)
                    val successMsg = "Tersimpan & terhubung ke 9Router (${models.size} model tersedia)."
                    updateRouterStatus(RouterStatus.Connected(models.size))
                    _settingsDraft.update {
                        it.copy(
                            isTestingConnection = false,
                            fetchedModels = models,
                            testSuccess = true,
                            testFeedback = successMsg,
                        )
                    }
                    _snackbarEvents.tryEmit(successMsg)
                },
                onFailure = { err ->
                    val msg = err.message ?: "Tidak dapat terhubung ke 9Router"
                    updateRouterStatus(RouterStatus.Disconnected(msg))
                    _settingsDraft.update {
                        it.copy(
                            isTestingConnection = false,
                            testSuccess = false,
                            testFeedback = "$msg\nBuka Termux, ketik ai, pilih 1 atau 2.",
                        )
                    }
                    _snackbarEvents.tryEmit("Pengaturan disimpan, koneksi gagal: $msg")
                },
            )
        }
    }

    fun setAutoStopOnClose(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoStopOnClose(enabled)
            TermuxLogger.info(
                "Pengaturan",
                if (enabled) {
                    "Matikan 9Router saat keluar diaktifkan."
                } else {
                    "Matikan 9Router saat keluar dinonaktifkan (notifikasi status persisten aktif)."
                },
            )
        }
    }

    fun setHomeImagePreset(mode: HomeImageMode) {
        viewModelScope.launch {
            settingsRepository.setHomeImagePreset(mode)
        }
    }

    fun setKafkaExpression(expressionId: String) {
        viewModelScope.launch {
            settingsRepository.setKafkaExpression(expressionId)
            _snackbarEvents.tryEmit("Ekspresi avatar Kafka diperbarui")
        }
    }

    fun saveCountdown(
        cardIndex: Int,
        name: String,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        repeatYearly: Boolean,
    ) {
        viewModelScope.launch {
            settingsRepository.saveCountdown(
                cardIndex = cardIndex,
                name = name,
                year = year,
                month = month,
                day = day,
                hour = hour,
                minute = minute,
                repeatYearly = repeatYearly,
            )
            _snackbarEvents.tryEmit("Hitung mundur disimpan")
        }
    }

    fun applyPersonality(
        trait: PersonalityTrait,
        speechStyle: SpeechStyle,
    ) {
        viewModelScope.launch {
            settingsRepository.savePersonality(
                trait = trait,
                speechStyle = speechStyle,
            )
            val savedSummary = if (trait == PersonalityTrait.NORMAL) {
                "Netral"
            } else {
                "${trait.displayName} • ${speechStyle.label}"
            }
            TermuxLogger.info("Persona", "Persona disimpan: $savedSummary")
            _snackbarEvents.tryEmit(
                if (trait == PersonalityTrait.NORMAL) {
                    "Persona kembali ke netral"
                } else {
                    "Persona aktif: ${trait.displayName} • ${speechStyle.label}"
                },
            )
        }
    }

    fun resetPersonalityToNeutral() {
        viewModelScope.launch {
            settingsRepository.savePersonality(
                trait = PersonalityTrait.NORMAL,
                speechStyle = SpeechStyle.MANUSIA,
            )
            TermuxLogger.info("Persona", "Persona disimpan: Netral")
            _snackbarEvents.tryEmit("Persona kembali ke netral")
        }
    }

    fun setCustomHomeImage(uri: Uri) {
        viewModelScope.launch {
            val savedPath = settingsRepository.saveCustomHomeImageFromUri(uri)
            if (savedPath != null) {
                _snackbarEvents.tryEmit("Gambar karakter diperbarui")
            } else {
                _snackbarEvents.tryEmit("Gagal memuat gambar dari galeri")
            }
        }
    }

    // Security Scanner Actions
    fun startSecurityScan() {
        activeSecurityScanJob?.cancel()
        val serverUrl = settings.value.serverUrl
        _securityUiState.update { current ->
            current.copy(
                phase = SecurityScreenPhase.SCANNING,
                progressPercent = 0,
                currentStepLabel = "Menyiapkan pemeriksaan…",
                cardStates = SecurityCheckId.entries.associateWith { ScanCardStatus.WAITING },
                latestResult = null,
            )
        }

        activeSecurityScanJob = viewModelScope.launch {
            try {
                val record = securityScanner.runFullScan(
                    configuredServerUrl = serverUrl,
                    onStepStarted = { checkId, percent ->
                        _securityUiState.update { state ->
                            val updatedCards = state.cardStates.toMutableMap().apply {
                                put(checkId, ScanCardStatus.CHECKING)
                            }
                            state.copy(
                                progressPercent = percent,
                                currentStepLabel = "Memeriksa ${checkId.title.lowercase()}",
                                cardStates = updatedCards,
                            )
                        }
                    },
                    onStepCompleted = { checkId, _, percent ->
                        _securityUiState.update { state ->
                            val updatedCards = state.cardStates.toMutableMap().apply {
                                put(checkId, ScanCardStatus.DONE)
                            }
                            state.copy(
                                progressPercent = percent,
                                cardStates = updatedCards,
                            )
                        }
                    },
                )
                securityHistoryRepository.saveScanRecord(record)
                _securityUiState.update { state ->
                    state.copy(
                        phase = SecurityScreenPhase.RESULT,
                        progressPercent = 100,
                        currentStepLabel = record.overallTitle,
                        latestResult = record,
                    )
                }
            } catch (_: CancellationException) {
                _securityUiState.update { state ->
                    state.copy(
                        phase = SecurityScreenPhase.READY,
                        progressPercent = 0,
                        currentStepLabel = "",
                        cardStates = SecurityCheckId.entries.associateWith { ScanCardStatus.WAITING },
                    )
                }
            } finally {
                activeSecurityScanJob = null
            }
        }
    }

    fun cancelSecurityScan() {
        activeSecurityScanJob?.cancel()
        activeSecurityScanJob = null
        _securityUiState.update { state ->
            state.copy(
                phase = SecurityScreenPhase.READY,
                progressPercent = 0,
                currentStepLabel = "",
                cardStates = SecurityCheckId.entries.associateWith { ScanCardStatus.WAITING },
            )
        }
        _snackbarEvents.tryEmit("Pemindaian dibatalkan")
    }

    fun startWebSecurityScan(
        emitJs: (String) -> Unit,
        onCompleted: () -> Unit = {},
    ) {
        activeWebSecurityScanJob?.cancel()
        _isWebScanInterrupted.value = false
        activeWebSecurityScanJob = viewModelScope.launch {
            try {
                val outcomes = securityScanner.runHtmlSecurityScan(
                    onStart = {
                        // Note: security.html already invokes begin() on button click,
                        // calling begin() ensures clean reset when triggered repeatedly.
                        emitJs("if(window.Security&&Security.begin){Security.begin();}")
                    },
                    onCheckRunning = { category, progress, label ->
                        val kJs = JSONObject.quote(category.key)
                        val lJs = JSONObject.quote(label)
                        emitJs(
                            "if(window.Security){if(Security.update)Security.update($kJs,'run',$lJs);" +
                                "if(Security.progress)Security.progress($progress,$lJs);}",
                        )
                    },
                    onCheckComplete = { outcome, progress ->
                        val kJs = JSONObject.quote(outcome.key.key)
                        val objJson = outcome.toJsonObject().toString()
                        val doneLabel = JSONObject.quote("Selesai: ${outcome.key.title}")
                        emitJs(
                            "if(window.Security){if(Security.setCheck)Security.setCheck($kJs,$objJson);" +
                                "if(Security.progress)Security.progress($progress,$doneLabel);}",
                        )
                    },
                )
                val worst = when {
                    outcomes.any { it.status == "bahaya" } -> "bahaya"
                    outcomes.any { it.status == "waspada" } -> "waspada"
                    else -> "aman"
                }
                securityHistoryRepository.saveLastWebScan(worst)
                emitJs("if(window.Security&&Security.finish){Security.finish();}")
                onCompleted()
            } catch (_: CancellationException) {
                // Handled by cancelWebSecurityScanOnLeave
            } finally {
                activeWebSecurityScanJob = null
            }
        }
    }

    fun recordWebScanDone(status: String) {
        viewModelScope.launch {
            securityHistoryRepository.saveLastWebScan(status)
        }
    }

    fun cancelWebSecurityScanOnLeave() {
        val job = activeWebSecurityScanJob
        if (job != null && job.isActive) {
            job.cancel()
            activeWebSecurityScanJob = null
            _isWebScanInterrupted.value = true
        }
    }

    fun clearWebScanInterrupted() {
        _isWebScanInterrupted.value = false
    }

    // Location actions (privacy-first: only mode persisted, place kept in memory, never logged)
    fun isLocationPermissionGrantedFor(mode: LocationMode): Boolean =
        locationHelper.isGranted(mode)

    fun onSettingsLocationScreenOpened() {
        viewModelScope.launch {
            val currentMode = settingsRepository.settingsFlow.first().locationMode
            if (currentMode == LocationMode.OFF) {
                locationFetchJob?.cancel()
                if (locationHelper.hasAnyLocationPermission()) {
                    _locationUiState.update {
                        it.copy(
                            placeDisplay = null,
                            isFetching = false,
                            isPermanentlyDenied = false,
                        )
                    }
                } else {
                    _locationUiState.update {
                        it.copy(placeDisplay = null, isFetching = false)
                    }
                }
                return@launch
            }

            if (!locationHelper.hasAnyLocationPermission()) {
                locationFetchJob?.cancel()
                settingsRepository.saveLocationMode(LocationMode.OFF)
                _locationUiState.value = LocationUiState(
                    placeDisplay = null,
                    noticeMessage = "Izin lokasi ditolak",
                    isFetching = false,
                    isPermanentlyDenied = false,
                )
                return@launch
            }

            if (currentMode == LocationMode.PRECISE && !locationHelper.hasFinePermission()) {
                settingsRepository.saveLocationMode(LocationMode.APPROXIMATE)
                _locationUiState.update {
                    it.copy(
                        noticeMessage = "Android hanya memberi lokasi perkiraan",
                        isPermanentlyDenied = false,
                    )
                }
                fetchLocationOnceInternal(LocationMode.APPROXIMATE, keepNotice = true)
                return@launch
            }

            _locationUiState.update { it.copy(isPermanentlyDenied = false) }
            fetchLocationOnceInternal(currentMode, keepNotice = false)
        }
    }

    fun selectOffLocationMode() {
        locationFetchJob?.cancel()
        viewModelScope.launch {
            settingsRepository.saveLocationMode(LocationMode.OFF)
            _locationUiState.value = LocationUiState(
                placeDisplay = null,
                noticeMessage = null,
                isFetching = false,
                isPermanentlyDenied = false,
            )
        }
    }

    fun selectLocationModeWithExistingPermission(mode: LocationMode) {
        if (mode == LocationMode.OFF) {
            selectOffLocationMode()
            return
        }
        viewModelScope.launch {
            settingsRepository.saveLocationMode(mode)
            _locationUiState.update {
                it.copy(noticeMessage = null, isPermanentlyDenied = false)
            }
            fetchLocationOnceInternal(mode, keepNotice = false)
        }
    }

    fun onLocationPermissionResult(
        requestedMode: LocationMode,
        grants: Map<String, Boolean>,
        permanentlyDenied: Boolean,
    ) {
        viewModelScope.launch {
            val coarseGranted = locationHelper.hasCoarsePermission() ||
                grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            val fineGranted = locationHelper.hasFinePermission() ||
                grants[Manifest.permission.ACCESS_FINE_LOCATION] == true

            val effectiveMode = LocationHelper.resolveEffectiveModeAfterPermissionResult(
                requestedMode = requestedMode,
                coarseGranted = coarseGranted,
                fineGranted = fineGranted,
            )

            when {
                effectiveMode == null -> {
                    locationFetchJob?.cancel()
                    settingsRepository.saveLocationMode(LocationMode.OFF)
                    _locationUiState.value = LocationUiState(
                        placeDisplay = null,
                        noticeMessage = "Izin lokasi ditolak",
                        isFetching = false,
                        isPermanentlyDenied = permanentlyDenied,
                    )
                    _snackbarEvents.tryEmit("Izin lokasi ditolak")
                }
                requestedMode == LocationMode.PRECISE && effectiveMode == LocationMode.APPROXIMATE -> {
                    settingsRepository.saveLocationMode(LocationMode.APPROXIMATE)
                    _locationUiState.update {
                        it.copy(
                            noticeMessage = "Android hanya memberi lokasi perkiraan",
                            isPermanentlyDenied = false,
                        )
                    }
                    _snackbarEvents.tryEmit("Android hanya memberi lokasi perkiraan")
                    fetchLocationOnceInternal(LocationMode.APPROXIMATE, keepNotice = true)
                }
                else -> {
                    settingsRepository.saveLocationMode(effectiveMode)
                    _locationUiState.update {
                        it.copy(noticeMessage = null, isPermanentlyDenied = false)
                    }
                    fetchLocationOnceInternal(effectiveMode, keepNotice = false)
                }
            }
        }
    }

    fun refreshLocationOnce() {
        val currentMode = settings.value.locationMode
        if (currentMode == LocationMode.OFF) return

        viewModelScope.launch {
            if (!locationHelper.hasAnyLocationPermission()) {
                settingsRepository.saveLocationMode(LocationMode.OFF)
                _locationUiState.value = LocationUiState(
                    placeDisplay = null,
                    noticeMessage = "Izin lokasi ditolak",
                    isFetching = false,
                    isPermanentlyDenied = false,
                )
                return@launch
            }
            if (currentMode == LocationMode.PRECISE && !locationHelper.hasFinePermission()) {
                settingsRepository.saveLocationMode(LocationMode.APPROXIMATE)
                _locationUiState.update {
                    it.copy(
                        noticeMessage = "Android hanya memberi lokasi perkiraan",
                        isPermanentlyDenied = false,
                    )
                }
                fetchLocationOnceInternal(LocationMode.APPROXIMATE, keepNotice = true)
                return@launch
            }
            fetchLocationOnceInternal(currentMode, keepNotice = false)
        }
    }

    private fun fetchLocationOnceInternal(
        mode: LocationMode,
        keepNotice: Boolean,
    ) {
        locationFetchJob?.cancel()
        locationFetchJob = viewModelScope.launch {
            _locationUiState.update {
                it.copy(
                    isFetching = true,
                    noticeMessage = if (keepNotice) it.noticeMessage else null,
                )
            }
            try {
                when (val result = locationHelper.getLocationOnce(mode)) {
                    is LocationFetchResult.Success -> {
                        val snapshot = result.snapshot
                        if (snapshot.downgradedFromPrecise) {
                            settingsRepository.saveLocationMode(LocationMode.APPROXIMATE)
                        }
                        _locationUiState.update { prev ->
                            LocationUiState(
                                placeDisplay = snapshot.displayPlaceOrCoordinates(),
                                noticeMessage = if (snapshot.downgradedFromPrecise) {
                                    "Android hanya memberi lokasi perkiraan"
                                } else if (keepNotice) {
                                    prev.noticeMessage
                                } else {
                                    null
                                },
                                isFetching = false,
                                isPermanentlyDenied = false,
                            )
                        }
                    }
                    is LocationFetchResult.Error -> {
                        if (result.reason == LocationFetchError.PERMISSION_DENIED) {
                            settingsRepository.saveLocationMode(LocationMode.OFF)
                            _locationUiState.value = LocationUiState(
                                placeDisplay = null,
                                noticeMessage = result.message,
                                isFetching = false,
                                isPermanentlyDenied = false,
                            )
                        } else {
                            _locationUiState.update {
                                it.copy(
                                    placeDisplay = null,
                                    noticeMessage = result.message,
                                    isFetching = false,
                                )
                            }
                        }
                        if (result.reason != LocationFetchError.MODE_OFF) {
                            _snackbarEvents.tryEmit(result.message)
                        }
                    }
                }
            } catch (_: Throwable) {
                _locationUiState.update {
                    it.copy(
                        placeDisplay = null,
                        noticeMessage = LocationHelper.TIMEOUT_ERROR_MESSAGE,
                        isFetching = false,
                    )
                }
            }
        }
    }

    suspend fun getInstalledGithubJson(): String {
        val current = settings.value
        val repos = githubRepository.scanInstalledRepos(
            hermesTreeUri = current.hermesTreeUri,
            hermesRootDocumentId = current.hermesRootDocumentId,
        )
        return GithubRepository.toJsonArrayString(repos)
    }

    suspend fun getGithubInfoJson(): String {
        val current = settings.value
        val repos = githubRepository.scanInstalledRepos(
            hermesTreeUri = current.hermesTreeUri,
            hermesRootDocumentId = current.hermesRootDocumentId,
        )
        return githubRepository.getGithubInfoJson(repos)
    }

    fun checkGithubUpdates(emitJs: (String) -> Unit) {
        runGithubGitAction(isUpdateAll = false, emitJs = emitJs)
    }

    fun updateAllGithub(emitJs: (String) -> Unit) {
        runGithubGitAction(isUpdateAll = true, emitJs = emitJs)
    }

    private fun runGithubGitAction(
        isUpdateAll: Boolean,
        emitJs: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val current = settings.value
            val initialRepos = githubRepository.scanInstalledRepos(
                hermesTreeUri = current.hermesTreeUri,
                hermesRootDocumentId = current.hermesRootDocumentId,
            )
            val termuxRepos = initialRepos.filter { !it.termuxPath.isNullOrBlank() }
            val hasNonLocalRepos = initialRepos.any { !it.isLocal }

            var anySent = false
            var denied = false
            var missingTermux = false
            for (repo in termuxRepos) {
                val path = repo.termuxPath ?: continue
                val args = if (isUpdateAll) {
                    arrayOf("-C", path, "pull", "--ff-only")
                } else {
                    arrayOf("-C", path, "fetch", "--prune", "--tags")
                }
                when (
                    TermuxController.sendGitCommand(
                        context = getApplication(),
                        args = args,
                        workdir = path,
                        actionLabel = if (isUpdateAll) "git pull ${repo.nama}" else "git fetch ${repo.nama}",
                    )
                ) {
                    TermuxController.CommandResult.Sent -> anySent = true
                    TermuxController.CommandResult.PermissionDenied -> denied = true
                    TermuxController.CommandResult.TermuxNotInstalled -> missingTermux = true
                    is TermuxController.CommandResult.Failed -> Unit
                }
            }

            val nonLocalCheckedOk = if (hasNonLocalRepos) {
                githubRepository.checkNonLocalGithubUpdates()
            } else {
                false
            }

            if (anySent) {
                delay(if (isUpdateAll) 1500L else 1200L)
            }

            val refreshedRepos = githubRepository.scanInstalledRepos(
                hermesTreeUri = current.hermesTreeUri,
                hermesRootDocumentId = current.hermesRootDocumentId,
            )
            val reposJson = GithubRepository.toJsonArrayString(refreshedRepos)
            val infoJson = githubRepository.getGithubInfoJson(refreshedRepos)
            emitJs("if(window.GitHubList&&GitHubList.set){GitHubList.set($reposJson,$infoJson);}")

            when {
                missingTermux && !hasNonLocalRepos -> _snackbarEvents.tryEmit("Termux belum terpasang")
                denied && !hasNonLocalRepos -> _snackbarEvents.tryEmit("Izin Termux RUN_COMMAND ditolak")
                anySent && hasNonLocalRepos && isUpdateAll ->
                    _snackbarEvents.tryEmit("Repo lokal diperbarui via Termux; repo di apk diperiksa ke GitHub")
                anySent && hasNonLocalRepos ->
                    _snackbarEvents.tryEmit("Pemeriksaan pembaruan GitHub (lokal & apk) selesai")
                anySent && isUpdateAll -> _snackbarEvents.tryEmit("Perintah pembaruan GitHub dikirim ke Termux")
                anySent -> _snackbarEvents.tryEmit("Pemeriksaan pembaruan GitHub selesai")
                hasNonLocalRepos && isUpdateAll -> {
                    val msg = if (nonLocalCheckedOk) {
                        "Repo di apk diperbarui lewat build APK; status GitHub terbaru diperiksa"
                    } else {
                        "Gagal memeriksa status GitHub untuk repo di apk"
                    }
                    _snackbarEvents.tryEmit(msg)
                }
                hasNonLocalRepos -> {
                    val msg = if (nonLocalCheckedOk) {
                        "Pemeriksaan pembaruan GitHub selesai"
                    } else {
                        "Gagal memeriksa pembaruan GitHub (cek koneksi)"
                    }
                    _snackbarEvents.tryEmit(msg)
                }
                refreshedRepos.isEmpty() -> _snackbarEvents.tryEmit("Belum ada repositori GitHub terpasang")
                else -> _snackbarEvents.tryEmit("Daftar repo dimuat ulang")
            }
        }
    }

    companion object {
        const val ENDPOINT_INVALID_MESSAGE =
            "Endpoint tidak valid. Contoh: http://127.0.0.1:20128/v1"
    }
}
