package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.example.ui.theme.AppMotion
import com.example.ui.theme.glassEntrance
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.R
import com.example.data.location.LocationHelper
import com.example.data.settings.AppSettings
import com.example.data.settings.LocationMode
import com.example.ui.LocationUiState
import com.example.ui.SettingsDraftState
import com.example.ui.components.CrimsonTextFontFamily
import com.example.ui.components.DmSansFontFamily
import com.example.ui.components.LoveMenuButton
import com.example.ui.theme.MagentaAccentText
import com.example.ui.theme.MagentaBorder
import com.example.ui.theme.MagentaCard
import com.example.ui.theme.MagentaInputBg
import com.example.ui.theme.MagentaPrimary
import com.example.ui.theme.MagentaPrimaryBright
import com.example.ui.theme.MagentaText
import com.example.ui.theme.MagentaTextMuted
import com.example.ui.theme.StatusError

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    draft: SettingsDraftState,
    todayUsedTokens: Long,
    locationUiState: LocationUiState,
    isLocationPermissionGranted: (LocationMode) -> Boolean,
    onLocationSettingsVisible: () -> Unit,
    onSelectOffLocation: () -> Unit,
    onSelectGrantedLocationMode: (LocationMode) -> Unit,
    onLocationPermissionResult: (LocationMode, Map<String, Boolean>, Boolean) -> Unit,
    onRefreshLocationOnce: () -> Unit,
    onOpenAppSettingsForLocation: () -> Unit,
    onMenuClick: () -> Unit,
    onDailyTokenLimitChange: (String) -> Unit,
    onServerUrlChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onModelNameChange: (String) -> Unit,
    onFetchModels: () -> Unit,
    onSelectModel: (String) -> Unit,
    onDismissModelsSheet: () -> Unit,
    onPickHermesFolder: () -> Unit,
    onAutoStopOnCloseChange: (Boolean) -> Unit,
    onSaveAndTestConnection: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenOpenCodeWeb: () -> Unit,
    onOpenDebugLogs: () -> Unit,
    onOpenGithub: () -> Unit = {},
    todayRoleplayUsedTokens: Long = 0L,
    onRoleplayDailyTokenLimitChange: (String) -> Unit = {},
    modelQuotaStatus: com.example.data.local.ModelQuotaStatus? = null,
    onRefreshQuotaIfExpired: () -> Unit = {},
    onSelectHoroscope: (String) -> Unit = {},
    scrollToHoroscope: Boolean = false,
    onConsumedScrollToHoroscope: () -> Unit = {},
    isCheckingDashboard: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val horoscopeBringIntoView = remember { BringIntoViewRequester() }
    var apiKeyVisible by remember { mutableStateOf(false) }
    var pendingRationaleMode by rememberSaveable { mutableStateOf<LocationMode?>(null) }
    var pendingLauncherMode by rememberSaveable { mutableStateOf<LocationMode?>(null) }
    var showSkillDialog by rememberSaveable { mutableStateOf(false) }

    val appVersionName = remember(context) {
        BuildConfig.VERSION_NAME.takeIf { it.isNotBlank() } ?: runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "5.0.0" }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val requested = pendingLauncherMode ?: LocationMode.APPROXIMATE
        pendingLauncherMode = null
        val activity = context as? Activity
        val anyGranted = grants.values.any { it } || isLocationPermissionGranted(LocationMode.APPROXIMATE)
        val permanentlyDenied = !anyGranted && activity != null &&
            LocationHelper.requiredPermissionsFor(requested).any { perm ->
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
            }
        onLocationPermissionResult(requested, grants, permanentlyDenied)
    }

    LaunchedEffect(Unit) {
        onLocationSettingsVisible()
    }

    LaunchedEffect(scrollToHoroscope) {
        if (scrollToHoroscope) {
            kotlinx.coroutines.delay(80L)
            horoscopeBringIntoView.bringIntoView()
            onConsumedScrollToHoroscope()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onLocationSettingsVisible()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SettingsPalette.BgDark),
    ) {
        Crossfade(
            targetState = settings.themeMode,
            animationSpec = AppMotion.tweenSpec(context, AppMotion.CROSSFADE_DURATION_MS),
            label = "settings_wallpaper_crossfade",
            modifier = Modifier.fillMaxSize(),
        ) { targetTheme ->
            val customBgFile = com.example.data.settings.CustomThemeStore.resolveActiveSlotFile(
                context,
                com.example.data.settings.HomeThemeAssetResponder.SLOT_BG_HOME,
            )
            val customBgStamp = customBgFile?.lastModified() ?: 0L
            val targetIsThemed = targetTheme != com.example.data.settings.AppThemeMode.NORMAL || customBgFile != null
            // Fixed background (does not scroll): matching HTML #bg overlay per active theme
            val bgRequest = remember(context, customBgFile?.absolutePath, customBgStamp, targetTheme) {
                ImageRequest.Builder(context)
                    .data(
                        customBgFile ?: com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                            targetTheme,
                            R.drawable.drawer_bg,
                        ),
                    )
                    .apply {
                        if (customBgFile != null) {
                            memoryCacheKey("custom_bg_${customBgFile.absolutePath}_$customBgStamp")
                        }
                    }
                    .size(Size(540, 960))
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
                        .background(
                            if (targetIsThemed) {
                                Brush.verticalGradient(
                                    0.00f to Color(0x9412060F), // rgba(18,6,15,.58)
                                    0.40f to Color(0xC712060F), // rgba(18,6,15,.78)
                                    1.00f to Color(0xE012060F), // rgba(18,6,15,.88)
                                )
                            } else {
                                Brush.verticalGradient(
                                    0.00f to Color(0xA312060F),
                                    0.35f to Color(0xD612060F),
                                    1.00f to Color(0xEB12060F),
                                )
                            },
                        ),
                )
            }
        }

        // Scrollable content (Header scrolls with content and disappears upward)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            SettingsScrollingHeader(onMenuClick = onMenuClick)

            Column(
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 26.dp)
                    .glassEntrance(index = 0),
            ) {
                // 1. Kartu "Limit token hari ini"
                Spacer(modifier = Modifier.height(12.dp))
                SettingsLimitTokenCard(
                    usedTokens = todayUsedTokens,
                    limitInput = draft.dailyLimitInput,
                    onLimitInputChange = onDailyTokenLimitChange,
                    modelQuotaStatus = modelQuotaStatus,
                    modelName = draft.modelName.ifBlank { settings.modelName },
                    onCountdownExpired = onRefreshQuotaIfExpired,
                )

                // 2. Kartu "Limit token roleplay hari ini"
                Spacer(modifier = Modifier.height(12.dp))
                SettingsRoleplayLimitTokenCard(
                    usedTokens = todayRoleplayUsedTokens,
                    limitInput = draft.roleplayDailyLimitInput,
                    onLimitInputChange = onRoleplayDailyTokenLimitChange,
                    modelQuotaStatus = modelQuotaStatus,
                    modelName = draft.modelName.ifBlank { settings.modelName },
                    onCountdownExpired = onRefreshQuotaIfExpired,
                )

                // 3. Kartu ungu "Horoskop" (12 tombol zodiak)
                Spacer(modifier = Modifier.height(12.dp))
                SettingsHoroscopeCard(
                    selectedZodiacId = settings.selectedZodiacId,
                    onSelectZodiac = onSelectHoroscope,
                    modifier = Modifier.bringIntoViewRequester(horoscopeBringIntoView),
                )

                // 4. Bagian "9Router" & kolom 9Router / Hermes
                SettingsSectionHeader("9Router")
                SettingsFieldLabel("Endpoint")
                SettingsRoundedInput(
                    value = draft.serverUrl,
                    onValueChange = onServerUrlChange,
                    placeholder = AppSettings.DEFAULT_SERVER_URL,
                    keyboardType = KeyboardType.Uri,
                    testTag = "settings_url_input",
                )

                SettingsFieldLabel("API key 9Router")
                SettingsRoundedInput(
                    value = draft.apiKey,
                    onValueChange = onApiKeyChange,
                    placeholder = "Masukkan API key 9Router",
                    keyboardType = KeyboardType.Password,
                    visualTransformation = if (apiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    testTag = "settings_apikey_input",
                    trailingContent = {
                        IconButton(
                            onClick = { apiKeyVisible = !apiKeyVisible },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("settings_apikey_eye_button"),
                        ) {
                            Icon(
                                imageVector = if (apiKeyVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (apiKeyVisible) "Sembunyikan" else "Lihat",
                                tint = SettingsPalette.TextSub,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    },
                )

                SettingsFieldLabel("Nama model")
                SettingsRoundedInput(
                    value = draft.modelName,
                    onValueChange = onModelNameChange,
                    placeholder = "Masukkan nama model",
                    testTag = "settings_model_input",
                    trailingContent = {
                        IconButton(
                            onClick = onFetchModels,
                            enabled = !draft.isFetchingModels,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("settings_fetch_models_button"),
                        ) {
                            if (draft.isFetchingModels) {
                                CircularProgressIndicator(
                                    color = SettingsPalette.IconPink,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = "Ambil daftar model",
                                    tint = SettingsPalette.TextSub,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    },
                )

                SettingsFieldLabel("Folder Hermes")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SettingsPalette.InputBg)
                            .border(1.dp, SettingsPalette.CardBorder, RoundedCornerShape(16.dp))
                            .clickable(onClick = onPickHermesFolder)
                            .padding(horizontal = 14.dp),
                    ) {
                        val hasFolder = !settings.hermesTreeUri.isNullOrBlank() && settings.hermesFolderLabel.isNotBlank()
                        Text(
                            text = if (hasFolder) settings.hermesFolderLabel else "Belum dipilih",
                            fontFamily = DmSansFontFamily,
                            fontSize = 15.sp,
                            color = if (hasFolder) Color.White else SettingsPalette.TextSub,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("settings_hermes_folder_text"),
                        )
                    }

                    SettingsDarkPillButton(
                        text = if (settings.hermesTreeUri.isNullOrBlank()) "Pilih" else "Ganti",
                        onClick = onPickHermesFolder,
                        testTag = "settings_pick_hermes_button",
                        modifier = Modifier.width(86.dp),
                    )
                }

                // Token koneksi bridge (TermuxBridge)
                Spacer(modifier = Modifier.height(18.dp))
                SettingsBridgeTokenCard()

                // 4. Kartu saklar "Matikan 9Router saat keluar" (jarak atas 18dp)
                Spacer(modifier = Modifier.height(18.dp))
                SettingsAutoStopCard(
                    checked = settings.autoStopOnClose,
                    onCheckedChange = onAutoStopOnCloseChange,
                )

                // 6. Bagian "Lokasi"
                SettingsSectionHeader("Lokasi")
                Spacer(modifier = Modifier.height(8.dp))
                LocationSettingsSection(
                    selectedMode = settings.locationMode,
                    locationUiState = locationUiState,
                    onSelectMode = { targetMode ->
                        when {
                            targetMode == LocationMode.OFF -> onSelectOffLocation()
                            isLocationPermissionGranted(targetMode) -> {
                                onSelectGrantedLocationMode(targetMode)
                            }
                            else -> {
                                pendingRationaleMode = targetMode
                            }
                        }
                    },
                    onCheckLocation = onRefreshLocationOnce,
                    onOpenAppSettings = onOpenAppSettingsForLocation,
                )

                // 7. Kartu "Skill" (caveman, humanizer)
                Spacer(modifier = Modifier.height(14.dp))
                SettingsSkillCard(
                    onOpenSkill = { showSkillDialog = true },
                )

                // 8. Tombol aksi (tinggi 48dp, jarak 10dp, jarak atas 18dp)
                Spacer(modifier = Modifier.height(18.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SettingsPrimaryPillButton(
                        text = "Simpan & tes koneksi",
                        isLoading = draft.isTestingConnection,
                        onClick = onSaveAndTestConnection,
                        testTag = "settings_save_test_button",
                    )

                    SettingsDarkPillButton(
                        text = if (isCheckingDashboard) "Memeriksa endpoint" else "Dashboard 9Router",
                        enabled = !isCheckingDashboard,
                        onClick = onOpenDashboard,
                        testTag = "settings_dashboard_button",
                        leadingIcon = {
                            if (isCheckingDashboard) {
                                CircularProgressIndicator(
                                    color = SettingsPalette.InputFocusBorder,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                DashboardBarsIcon(
                                    tint = SettingsPalette.TextPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                    )

                    SettingsDarkPillButton(
                        text = "OpenCode Web",
                        onClick = onOpenOpenCodeWeb,
                        testTag = "settings_opencode_button",
                        leadingIcon = {
                            CodeSlashesIcon(
                                tint = SettingsPalette.TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                    )

                    SettingsDarkPillButton(
                        text = "Log Debug Termux",
                        onClick = onOpenDebugLogs,
                        testTag = "settings_debug_button",
                        leadingIcon = {
                            TerminalGlyphIcon(
                                tint = SettingsPalette.TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                    )

                    SettingsDarkPillButton(
                        text = "GitHub",
                        onClick = onOpenGithub,
                        testTag = "settings_github_button",
                        leadingIcon = {
                            CodeSlashesIcon(
                                tint = SettingsPalette.TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                    )
                }

                // 7. Logo & Versi dinamis dari BuildConfig / PackageInfo
                Spacer(modifier = Modifier.height(16.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_kafka),
                        contentDescription = "Logo Kafka",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("settings_logo_image"),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Versi $appVersionName",
                        fontFamily = DmSansFontFamily,
                        fontSize = 12.5.sp,
                        color = SettingsPalette.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_version_text"),
                    )
                }
            }
        }
    }

    if (showSkillDialog) {
        SkillWebViewDialog(
            themeMode = settings.themeMode,
            onDismiss = { showSkillDialog = false },
        )
    }

    val appPalette = com.example.ui.theme.LocalAppPalette.current
    if (draft.showModelsSheet) {
        ModalBottomSheet(
            onDismissRequest = onDismissModelsSheet,
            containerColor = appPalette.secondaryGlassStrong,
            contentColor = appPalette.textPrimary,
            shape = com.example.ui.theme.GlassTokens.SheetShape,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "Pilih Model 9Router",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = appPalette.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${draft.fetchedModels.size} model tersedia",
                    style = MaterialTheme.typography.bodySmall,
                    color = appPalette.textMuted,
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 360.dp),
                ) {
                    items(draft.fetchedModels) { model ->
                        val selected = model == draft.modelName
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) appPalette.bannerBg.copy(alpha = 0.72f) else appPalette.secondaryGlass,
                            border = BorderStroke(1.dp, if (selected) appPalette.accentBright else appPalette.glassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectModel(model) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = model,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = appPalette.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Aktif",
                                        tint = appPalette.accentText,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingRationaleMode?.let { modeToRequest ->
        AlertDialog(
            onDismissRequest = { pendingRationaleMode = null },
            containerColor = appPalette.secondaryGlassStrong,
            titleContentColor = appPalette.textPrimary,
            textContentColor = appPalette.textPrimary,
            title = {
                Text(
                    text = "Izin lokasi",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(
                    text = "Lokasi hanya dipakai di HP ini untuk mengetahui posisimu. Tidak dikirim ke mana pun.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MagentaText,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRationaleMode = null
                        pendingLauncherMode = modeToRequest
                        locationPermissionLauncher.launch(
                            LocationHelper.requiredPermissionsFor(modeToRequest),
                        )
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MagentaPrimaryBright),
                    modifier = Modifier.testTag("location_rationale_confirm"),
                ) {
                    Text("Lanjutkan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRationaleMode = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MagentaTextMuted),
                    modifier = Modifier.testTag("location_rationale_cancel"),
                ) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun SettingsScrollingHeader(
    onMenuClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(1f)
            .shadow(
                elevation = 14.dp,
                spotColor = Color(0xAA000000),
                ambientColor = Color(0xAA000000),
            )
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
                testTag = "settings_menu_button",
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = "Pengaturan",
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
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        fontFamily = DmSansFontFamily,
        fontSize = 15.sp,
        color = SettingsPalette.TextLabel,
        style = TextStyle(
            shadow = Shadow(
                color = Color.Black,
                offset = Offset(0f, 1.5f),
                blurRadius = 6f,
            ),
        ),
        modifier = Modifier.padding(start = 2.dp, end = 2.dp, top = 18.dp),
    )
}

@Composable
private fun SettingsFieldLabel(text: String) {
    Text(
        text = text,
        fontFamily = DmSansFontFamily,
        fontSize = 13.sp,
        color = SettingsPalette.TextLabel,
        style = TextStyle(
            shadow = Shadow(
                color = Color.Black,
                offset = Offset(0f, 1.5f),
                blurRadius = 6f,
            ),
        ),
        modifier = Modifier.padding(start = 2.dp, top = 14.dp, bottom = 6.dp),
    )
}

@Composable
private fun SettingsRoundedInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SettingsPalette.InputBg)
            .border(
                width = 1.dp,
                color = if (isFocused) SettingsPalette.InputFocusBorder else SettingsPalette.CardBorder,
                shape = RoundedCornerShape(16.dp),
            )
            .padding(start = 14.dp, end = if (trailingContent != null) 6.dp else 14.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = DmSansFontFamily,
                fontSize = 15.sp,
                color = Color.White,
            ),
            cursorBrush = SolidColor(SettingsPalette.InputFocusBorder),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            decorationBox = { innerTextField ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontFamily = DmSansFontFamily,
                            fontSize = 15.sp,
                            color = SettingsPalette.TextAxis,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
            },
            modifier = Modifier
                .weight(1f)
                .testTag(testTag),
        )
        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(4.dp))
            trailingContent()
        }
    }
}

@Composable
private fun SettingsBridgeTokenCard() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var tokenInput by remember { mutableStateOf(com.example.TermuxBridge.getToken(context)) }
    val tokenRegex = remember { Regex("^[A-Za-z0-9._-]{4,64}$") }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                tokenInput = com.example.TermuxBridge.getToken(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SettingsGlassCard(modifier = Modifier.testTag("settings_bridge_token_card")) {
        Text(
            text = "Token koneksi bridge",
            fontFamily = DmSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            color = SettingsPalette.TextPrimary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        SettingsRoundedInput(
            value = tokenInput,
            onValueChange = { next -> if (next.length <= 64) tokenInput = next },
            placeholder = "Kafka",
            testTag = "settings_bridge_token_input",
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SettingsDarkPillButton(
                text = "Ganti token",
                onClick = {
                    val trimmed = tokenInput.trim()
                    if (!tokenRegex.matches(trimmed)) {
                        android.widget.Toast.makeText(
                            context,
                            "Token 4-64 karakter: huruf, angka, titik, _ atau -",
                            android.widget.Toast.LENGTH_LONG,
                        ).show()
                        return@SettingsDarkPillButton
                    }
                    val act = context as? androidx.activity.ComponentActivity
                    if (act != null) {
                        com.example.TermuxBridge.requestToken(act, trimmed)
                    } else {
                        android.widget.Toast.makeText(
                            context,
                            "Gagal membuka Termux, cek izin aplikasi",
                            android.widget.Toast.LENGTH_LONG,
                        ).show()
                    }
                },
                testTag = "settings_bridge_token_save_button",
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xE0160914),
                border = BorderStroke(1.dp, Color(0xFF9C3A72)),
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        val act = context as? androidx.activity.ComponentActivity
                        if (act != null) {
                            com.example.TermuxBridge.openTermux(act)
                        }
                    }
                    .testTag("settings_bridge_open_termux_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = ">_",
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsAutoStopCard(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SettingsGlassCard(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onCheckedChange(!checked) },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(SettingsPalette.BadgeBg),
            ) {
                PowerGlyphIcon(
                    tint = SettingsPalette.TitlePink,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Matikan 9Router saat keluar",
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    color = SettingsPalette.TextPrimary,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Server tetap aktif di latar belakang dengan pembaruan status persisten di bar notifikasi.",
                    fontFamily = DmSansFontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = SettingsPalette.TextSubtitle,
                )
            }
            SettingsPinkSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag("settings_autostop_switch"),
            )
        }
    }
}

@Composable
private fun SettingsPinkSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val animSpec = remember(context) { AppMotion.tweenSpec<Color>(context, 200) }
    val floatSpec = remember(context) { AppMotion.tweenSpec<Float>(context, 200) }
    val trackColor by animateColorAsState(
        targetValue = if (checked) SettingsPalette.SwitchActiveTrack else SettingsPalette.SwitchInactiveTrack,
        animationSpec = animSpec,
        label = "switch_track",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) SettingsPalette.InputFocusBorder else SettingsPalette.CardBorder,
        animationSpec = animSpec,
        label = "switch_border",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color.White else SettingsPalette.TextMuted,
        animationSpec = animSpec,
        label = "switch_thumb",
    )
    val thumbOffsetPx by animateFloatAsState(
        targetValue = with(density) { (if (checked) 27.dp else 5.dp).toPx() },
        animationSpec = floatSpec,
        label = "switch_offset",
    )
    val thumbTopPx = with(density) { 7.dp.toPx() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics { role = Role.Switch }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) },
            ),
    ) {
        Box(
            modifier = Modifier
                .size(width = 54.dp, height = 32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(trackColor)
                .border(2.dp, borderColor, RoundedCornerShape(16.dp)),
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = thumbOffsetPx
                        translationY = thumbTopPx
                    }
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(thumbColor),
            )
        }
    }
}

@Composable
private fun LocationSettingsSection(
    selectedMode: LocationMode,
    locationUiState: LocationUiState,
    onSelectMode: (LocationMode) -> Unit,
    onCheckLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    val options = listOf(
        LocationMode.OFF to "aplikasi tidak memakai lokasi dan tidak meminta izin.",
        LocationMode.APPROXIMATE to "sekitar kota. Lebih privat dan hemat baterai.",
        LocationMode.PRECISE to "titik yang tepat (memakai GPS). Lebih boros baterai.",
    )
    val isActive = selectedMode != LocationMode.OFF

    SettingsGlassCard(modifier = Modifier.testTag("settings_location_card")) {
        options.forEach { (mode, description) ->
            val isSelected = selectedMode == mode
            val radioContext = LocalContext.current
            val radioBorderColor by animateColorAsState(
                targetValue = if (isSelected) SettingsPalette.InputFocusBorder else SettingsPalette.TextMuted,
                animationSpec = AppMotion.tweenSpec(radioContext, 180),
                label = "location_radio_border_${mode.id}",
            )
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .semantics { role = Role.RadioButton }
                    .clickable { onSelectMode(mode) }
                    .padding(horizontal = 2.dp, vertical = 10.dp)
                    .testTag("settings_location_mode_${mode.id}"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.5.dp,
                            color = radioBorderColor,
                            shape = CircleShape,
                        ),
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isSelected,
                        enter = fadeIn(AppMotion.tweenSpec(radioContext, 160)) +
                            scaleIn(initialScale = 0.4f, animationSpec = AppMotion.tweenSpec(radioContext, 180)),
                        exit = fadeOut(AppMotion.tweenSpec(radioContext, 120)) +
                            scaleOut(targetScale = 0.4f, animationSpec = AppMotion.tweenSpec(radioContext, 120)),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(SettingsPalette.InputFocusBorder),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mode.label,
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        color = SettingsPalette.TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = description,
                        fontFamily = DmSansFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        color = SettingsPalette.TextMuted,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val statusText = when {
            !isActive && locationUiState.isPermanentlyDenied -> "Diblokir, buka pengaturan HP"
            isActive -> "Aktif"
            else -> "Nonaktif"
        }
        val statusColor = when {
            !isActive && locationUiState.isPermanentlyDenied -> StatusError
            isActive -> SettingsPalette.LocationActive
            else -> SettingsPalette.TextAxis
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            LocationPinIcon(
                tint = statusColor,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = statusText,
                fontFamily = DmSansFontFamily,
                fontSize = 15.sp,
                color = statusColor,
                modifier = Modifier.testTag("settings_location_status_text"),
            )
        }

        if (isActive) {
            Spacer(modifier = Modifier.height(6.dp))
            val placeLine = if (locationUiState.isFetching) {
                "Lokasi: mencari…"
            } else {
                "Lokasi: ${locationUiState.placeDisplay ?: "belum diketahui"}"
            }
            Text(
                text = placeLine,
                fontFamily = DmSansFontFamily,
                fontSize = 13.5.sp,
                color = SettingsPalette.TextPrimary,
                modifier = Modifier.testTag("settings_location_place_text"),
            )
            Spacer(modifier = Modifier.height(12.dp))
        } else {
            Spacer(modifier = Modifier.height(10.dp))
        }

        val notice = locationUiState.noticeMessage
        if (!notice.isNullOrBlank()) {
            Text(
                text = notice,
                fontFamily = DmSansFontFamily,
                fontSize = 12.sp,
                color = StatusError,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .testTag("settings_location_notice_text"),
            )
        }

        if (!isActive && locationUiState.isPermanentlyDenied) {
            SettingsDarkPillButton(
                text = "Buka pengaturan HP",
                onClick = onOpenAppSettings,
                testTag = "settings_location_open_app_settings_button",
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        SettingsDarkPillButton(
            text = "Cek lokasi",
            enabled = isActive && !locationUiState.isFetching,
            onClick = onCheckLocation,
            testTag = "settings_location_check_button",
            modifier = Modifier.alpha(if (isActive) 1f else 0.45f),
            leadingIcon = if (locationUiState.isFetching) {
                {
                    CircularProgressIndicator(
                        color = SettingsPalette.InputFocusBorder,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                null
            },
        )

        Spacer(modifier = Modifier.height(11.dp))

        Text(
            text = "Lokasi hanya dipakai di HP ini dan tidak dikirim ke mana pun.",
            fontFamily = DmSansFontFamily,
            fontSize = 11.5.sp,
            color = SettingsPalette.TextAxis,
        )
    }
}

@Composable
private fun SettingsPrimaryPillButton(
    text: String,
    isLoading: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(999.dp)
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !isLoading) 0.975f else 1f,
        animationSpec = AppMotion.tweenSpec(context, AppMotion.PRESS_DURATION_MS),
        label = "settings_primary_btn_scale",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = 14.dp,
                shape = shape,
                spotColor = Color(0x88FF2F92),
                ambientColor = Color(0x55FF2F92),
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(SettingsPalette.PrimaryPink, SettingsPalette.PrimaryPinkDeep),
                ),
            )
            .border(1.5.dp, SettingsPalette.PrimaryBorder, shape)
            .clickable(
                enabled = !isLoading,
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = text,
                fontFamily = DmSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SettingsDarkPillButton(
    text: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(999.dp)
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.975f else 1f,
        animationSpec = AppMotion.tweenSpec(context, AppMotion.PRESS_DURATION_MS),
        label = "settings_dark_btn_scale",
    )
    Surface(
        shape = shape,
        color = SettingsPalette.PillBg,
        border = BorderStroke(1.5.dp, SettingsPalette.PillBorder),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
            )
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
        ) {
            if (leadingIcon != null) {
                leadingIcon()
            }
            Text(
                text = text,
                fontFamily = DmSansFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                color = SettingsPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
