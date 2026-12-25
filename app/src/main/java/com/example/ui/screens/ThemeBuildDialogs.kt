package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.settings.CustomThemeStore.StagedPreviewPack
import com.example.data.settings.HomeThemeAssetResponder
import com.example.data.settings.ThemeGenreClassifier
import com.example.data.settings.ThemeGenreClassifier.DetectionResult
import com.example.ui.theme.GlassTokens
import com.example.ui.theme.LocalAppPalette

private enum class PreviewTab(val label: String, val testTag: String) {
    HOME("Home", "preview_tab_home"),
    DRAWER("Drawer", "preview_tab_drawer"),
    ALL_MENUS("Semua Menu", "preview_tab_all"),
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ThemePreviewHtmlDialog(
    staged: StagedPreviewPack,
    onCancel: () -> Unit,
    onSaveClick: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalAppPalette.current
    var selectedTab by remember { mutableStateOf(PreviewTab.HOME) }
    var lastLoadedTab by remember { mutableStateOf<PreviewTab?>(null) }
    var lastLoadedStamp by remember { mutableStateOf<Long?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val versionStamp = staged.versionStamp
    val loadTabContent: (WebView, PreviewTab) -> Unit = { wv, tab ->
        if (lastLoadedTab != tab || lastLoadedStamp != versionStamp) {
            lastLoadedTab = tab
            lastLoadedStamp = versionStamp
            when (tab) {
                PreviewTab.HOME -> {
                    wv.loadUrl("file:///android_asset/menu/home.html?theme=normal")
                }
                PreviewTab.DRAWER -> {
                    wv.loadUrl("file:///android_asset/menu/navigation_drawer.html?theme=normal&embed=1")
                }
                PreviewTab.ALL_MENUS -> {
                    wv.loadDataWithBaseURL(
                        "https://${HomeThemeAssetResponder.HOST}/",
                        buildAllMenuPreviewHtml(versionStamp),
                        "text/html",
                        "UTF-8",
                        null,
                    )
                }
            }
        }
    }

    LaunchedEffect(selectedTab, webViewRef, versionStamp) {
        val wv = webViewRef ?: return@LaunchedEffect
        loadTabContent(wv, selectedTab)
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.dominantBg)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar with title + close
            Surface(
                color = palette.secondaryGlassStrong,
                border = BorderStroke(1.dp, palette.glassBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.theme_build_preview_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.theme_build_preview_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onCancel,
                            modifier = Modifier.testTag("theme_preview_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.btn_cancel),
                                tint = palette.textPrimary,
                            )
                        }
                    }

                    // 3 Preview Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PreviewTab.entries.forEach { tab ->
                            val isSelected = tab == selectedTab
                            Surface(
                                onClick = { selectedTab = tab },
                                shape = GlassTokens.PillShape,
                                color = if (isSelected) palette.accent else palette.secondaryGlass,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) palette.accentBright else palette.glassBorder,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag(tab.testTag),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (isSelected) Color.White else palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live HTML preview WebView (sandboxed — no Android JS bridge attached)
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = false
                        settings.allowFileAccess = true
                        settings.allowContentAccess = false
                        @Suppress("DEPRECATION")
                        settings.allowUniversalAccessFromFileURLs = false
                        @Suppress("DEPRECATION")
                        settings.allowFileAccessFromFileURLs = false
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = false
                        settings.textZoom = 100
                        settings.cacheMode = WebSettings.LOAD_NO_CACHE
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): WebResourceResponse? {
                                return HomeThemeAssetResponder.tryInterceptAsPreview(context, request)
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean {
                                val reqUri = request?.url
                                if (HomeThemeAssetResponder.isHomeThemeAssetUrl(reqUri)) return false
                                val raw = reqUri?.toString().orEmpty()
                                if (raw.startsWith("file:///android_asset/menu/")) return false
                                return true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val currentUrl = url.orEmpty()
                                val injectJs = when {
                                    currentUrl.contains("home.html") -> buildHomePreviewInjectJs(versionStamp)
                                    currentUrl.contains("navigation_drawer.html") -> buildDrawerPreviewInjectJs(versionStamp)
                                    else -> null
                                }
                                if (injectJs != null) {
                                    view?.evaluateJavascript(injectJs, null)
                                }
                            }
                        }
                        webViewRef = this
                        loadTabContent(this, selectedTab)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("theme_preview_webview"),
            )

            // Bottom action bar
            Surface(
                color = palette.secondaryGlassStrong,
                border = BorderStroke(1.dp, palette.glassBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = GlassTokens.PillShape,
                        border = BorderStroke(1.dp, palette.glassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("theme_preview_cancel_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.theme_build_preview_cancel),
                            color = palette.textPrimary,
                            maxLines = 1,
                        )
                    }

                    Button(
                        onClick = onSaveClick,
                        shape = GlassTokens.PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("theme_preview_save_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.theme_build_preview_save),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveThemeSheet(
    staged: StagedPreviewPack,
    serverUrl: String,
    apiKey: String,
    modelName: String,
    isSaving: Boolean,
    saveError: String?,
    onCancel: () -> Unit,
    onConfirmSave: (name: String, genre: String, cardSheetUri: Uri) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalAppPalette.current

    var themeName by remember(staged.versionStamp) { mutableStateOf(staged.suggestedName) }
    var cardSheetUri by remember(staged.versionStamp) { mutableStateOf<Uri?>(null) }
    var selectedGenre by remember(staged.versionStamp) { mutableStateOf<String?>(null) }
    var detectionReason by remember(staged.versionStamp) { mutableStateOf<String?>(null) }
    var detectionError by remember(staged.versionStamp) { mutableStateOf<String?>(null) }
    var isDetecting by remember(staged.versionStamp) { mutableStateOf(false) }
    var detectAttempt by remember(staged.versionStamp) { mutableIntStateOf(0) }
    var genreMenuExpanded by remember { mutableStateOf(false) }

    val cardPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            cardSheetUri = uri
            selectedGenre = null
            detectionReason = null
            detectionError = null
            detectAttempt++
        }
    }

    LaunchedEffect(cardSheetUri, detectAttempt) {
        val uri = cardSheetUri ?: return@LaunchedEffect
        isDetecting = true
        detectionError = null
        detectionReason = null
        val result = ThemeGenreClassifier.detectGenreFromCardSheet(
            context = context,
            cardSheetUri = uri,
            serverUrl = serverUrl,
            apiKey = apiKey,
            modelName = modelName,
        )
        isDetecting = false
        when (result) {
            is DetectionResult.Success -> {
                selectedGenre = result.detection.genre
                detectionReason = result.detection.reason
                detectionError = null
            }
            is DetectionResult.Error -> {
                detectionError = result.message
            }
        }
    }

    val canSave = themeName.isNotBlank() &&
        cardSheetUri != null &&
        selectedGenre != null &&
        !isDetecting &&
        !isSaving

    Dialog(
        onDismissRequest = { if (!isSaving) onCancel() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isSaving,
            dismissOnClickOutside = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.secondaryGlassStrong,
                border = BorderStroke(1.2.dp, palette.glassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.theme_build_save_title),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = stringResource(R.string.theme_build_save_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                            )
                        }
                        IconButton(
                            onClick = onCancel,
                            enabled = !isSaving,
                            modifier = Modifier.testTag("save_theme_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.btn_cancel),
                                tint = palette.textPrimary,
                            )
                        }
                    }

                    // 1. Card Model Sheet Picker (3:2)
                    Text(
                        text = stringResource(R.string.theme_build_card_sheet_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accentText,
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.dominantBg.copy(alpha = 0.7f),
                        border = BorderStroke(
                            1.2.dp,
                            if (cardSheetUri != null) palette.accentBright.copy(alpha = 0.7f) else palette.glassBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(3f / 2f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !isSaving) {
                                cardPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            }
                            .testTag("save_theme_card_picker"),
                    ) {
                        if (cardSheetUri != null) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = cardSheetUri,
                                    contentDescription = stringResource(R.string.theme_build_card_sheet_label),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Surface(
                                    shape = GlassTokens.PillShape,
                                    color = Color.Black.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.theme_build_change_card),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = palette.accentText,
                                    modifier = Modifier.size(36.dp),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.theme_build_pick_card_sheet),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.theme_build_pick_card_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                )
                            }
                        }
                    }

                    // 2. Nama Theme
                    OutlinedTextField(
                        value = themeName,
                        onValueChange = { themeName = it },
                        enabled = !isSaving,
                        singleLine = true,
                        label = { Text(stringResource(R.string.theme_build_name_label)) },
                        placeholder = { Text(stringResource(R.string.theme_build_name_hint)) },
                        colors = GlassTokens.textFieldColors(palette),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_theme_name_input"),
                    )

                    // 3. Genre (Auto-detected from Card Model Sheet — NEVER "Kustom")
                    Text(
                        text = stringResource(R.string.theme_build_genre_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accentText,
                    )

                    AnimatedVisibility(visible = cardSheetUri == null) {
                        Text(
                            text = stringResource(R.string.theme_build_genre_waiting_card),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                        )
                    }

                    AnimatedVisibility(visible = isDetecting) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, palette.accentBright.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_theme_genre_loading"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = palette.accentBright,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = stringResource(R.string.theme_build_genre_detecting),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary,
                                )
                            }
                        }
                    }

                    val reason = detectionReason
                    if (!isDetecting && reason != null && selectedGenre != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, palette.accentBright.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_theme_genre_result"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.accentBright,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(
                                            R.string.theme_build_genre_detected_fmt,
                                            selectedGenre.orEmpty(),
                                        ),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted,
                                    )
                                }
                            }
                        }
                    }

                    val err = detectionError
                    if (!isDetecting && err != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_theme_genre_error"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { detectAttempt++ },
                                    shape = GlassTokens.PillShape,
                                    border = BorderStroke(1.dp, palette.glassBorder),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("save_theme_retry_genre"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = palette.accentText,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.theme_build_retry_detect),
                                        color = palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }

                    // Dropdown to review or manually adjust within the 19 real genres (no "Kustom")
                    ExposedDropdownMenuBox(
                        expanded = genreMenuExpanded,
                        onExpandedChange = {
                            if (!isSaving && !isDetecting) genreMenuExpanded = !genreMenuExpanded
                        },
                    ) {
                        OutlinedTextField(
                            value = selectedGenre.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            enabled = !isSaving && !isDetecting,
                            label = { Text(stringResource(R.string.theme_build_genre_dropdown_label)) },
                            placeholder = { Text(stringResource(R.string.theme_build_genre_dropdown_hint)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = genreMenuExpanded)
                            },
                            colors = GlassTokens.textFieldColors(palette),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("save_theme_genre_dropdown"),
                        )
                        ExposedDropdownMenu(
                            expanded = genreMenuExpanded,
                            onDismissRequest = { genreMenuExpanded = false },
                            modifier = Modifier.background(palette.dominantBg),
                        ) {
                            ThemeGenreClassifier.SUPPORTED_GENRES.forEach { genre ->
                                val picked = genre == selectedGenre
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = genre,
                                            color = if (picked) palette.accentBright else palette.textPrimary,
                                            fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    trailingIcon = if (picked) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = palette.accentBright,
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        selectedGenre = genre
                                        detectionReason = null
                                        genreMenuExpanded = false
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }

                    if (saveError != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = saveError,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            enabled = !isSaving,
                            shape = GlassTokens.PillShape,
                            border = BorderStroke(1.dp, palette.glassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("save_theme_cancel_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.btn_cancel),
                                color = palette.textPrimary,
                                maxLines = 1,
                            )
                        }
                        Button(
                            onClick = {
                                val uri = cardSheetUri ?: return@Button
                                val genre = selectedGenre ?: return@Button
                                onConfirmSave(themeName.trim(), genre, uri)
                            },
                            enabled = canSave,
                            shape = GlassTokens.PillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = Color.White,
                                disabledContainerColor = palette.accent.copy(alpha = 0.30f),
                                disabledContentColor = palette.textMuted,
                            ),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .testTag("save_theme_confirm_button"),
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = stringResource(R.string.theme_build_save_confirm),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildHomePreviewInjectJs(versionStamp: Long): String {
    val bgHome = HomeThemeAssetResponder.previewSlotUrlFor(HomeThemeAssetResponder.SLOT_BG_HOME, versionStamp)
    val hero1 = HomeThemeAssetResponder.previewSlotUrlFor(HomeThemeAssetResponder.SLOT_HERO_1, versionStamp)
    val hero2 = HomeThemeAssetResponder.previewSlotUrlFor(HomeThemeAssetResponder.SLOT_HERO_2, versionStamp)
    val card1 = HomeThemeAssetResponder.previewSlotUrlFor(HomeThemeAssetResponder.SLOT_CARD_1, versionStamp)
    val card2 = HomeThemeAssetResponder.previewSlotUrlFor(HomeThemeAssetResponder.SLOT_CARD_2, versionStamp)
    return """
        (function(){
          try{
            var r=document.documentElement.style;
            r.setProperty('--img-bg-home','url("$bgHome")');
            r.setProperty('--img-home-hero-1','url("$hero1")');
            r.setProperty('--img-home-hero-2','url("$hero2")');
            r.setProperty('--img-home-card-1','url("$card1")');
            r.setProperty('--img-home-card-2','url("$card2")');
            if(document.documentElement.setAttribute){
              document.documentElement.setAttribute('data-theme','normal');
            }
          }catch(e){}
        })();
    """.trimIndent()
}

private fun buildDrawerPreviewInjectJs(versionStamp: Long): String {
    val drawerBg = HomeThemeAssetResponder.previewSlotUrlFor(HomeThemeAssetResponder.SLOT_DRAWER, versionStamp)
    return """
        (function(){
          try{
            document.documentElement.classList.add('emb');
            document.documentElement.style.setProperty('--img-drawer','url("$drawerBg")');
          }catch(e){}
        })();
    """.trimIndent()
}

private fun buildAllMenuPreviewHtml(versionStamp: Long): String {
    val bgHome = HomeThemeAssetResponder.previewSlotUrlFor(HomeThemeAssetResponder.SLOT_BG_HOME, versionStamp)
    return """
<!doctype html>
<html lang="id">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<style>
*{box-sizing:border-box;margin:0;padding:0;-webkit-tap-highlight-color:transparent}
html,body{height:100%;font-family:system-ui,-apple-system,sans-serif;color:#fff5f9;background:#120c18;overflow-y:auto}
.pane{min-height:100%;background-size:cover;background-position:center top;background-repeat:no-repeat;background-image:url('$bgHome')}
.scrim{min-height:100%;padding:16px 14px 28px;background:linear-gradient(180deg,rgba(14,10,18,.38),rgba(14,10,18,.68) 48%,rgba(14,10,18,.88))}
.top{display:flex;align-items:center;gap:10px;padding:10px 14px;border-radius:999px;background:rgba(28,18,32,.64);border:1px solid rgba(255,255,255,.22);backdrop-filter:blur(12px);margin-bottom:14px}
.dot{width:34px;height:34px;border-radius:50%;background:linear-gradient(180deg,#ff5fc4,#9e154e);border:1.5px solid rgba(255,255,255,.5);display:flex;align-items:center;justify-content:center;font-weight:700;font-size:15px}
.top b{font-size:16px;letter-spacing:.3px}
.pill{margin-left:auto;font-size:11px;font-weight:700;padding:4px 10px;border-radius:999px;background:rgba(214,36,110,.3);border:1px solid rgba(255,95,196,.55);color:#ffd2ec}
.glass{border-radius:16px;background:rgba(28,18,32,.62);border:1px solid rgba(255,255,255,.22);backdrop-filter:blur(12px);padding:14px;margin-top:10px}
.menu-grid{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-top:12px}
.m-card{padding:16px 12px;border-radius:16px;background:rgba(28,18,32,.62);border:1px solid rgba(255,255,255,.22);backdrop-filter:blur(12px)}
.m-card b{display:block;font-size:14px;margin-bottom:4px}
.m-card small{font-size:11.5px;color:#dcc8d6}
</style>
</head>
<body>
  <section class="pane">
    <div class="scrim">
      <div class="top"><span class="dot">&#9829;</span><b>Semua Menu</b><span class="pill">Pratinjau</span></div>
      <div class="glass">
        <b style="font-size:15px">Background Global Semua Menu</b>
        <div style="font-size:12.5px;color:#e6d4e0;margin-top:4px">Gambar ini dipakai sebagai latar di Chat, Pengaturan, Roleplay, Statistik, Keamanan, Kepribadian, GitHub, Debug, dan Theme Build.</div>
      </div>
      <div class="menu-grid">
        <div class="m-card"><b>Chat</b><small>Latar kaca transparan</small></div>
        <div class="m-card"><b>Roleplay</b><small>Kartu cerita &amp; profil</small></div>
        <div class="m-card"><b>Pengaturan</b><small>Endpoint &amp; model</small></div>
        <div class="m-card"><b>Statistik</b><small>Pemakaian token</small></div>
        <div class="m-card"><b>Keamanan</b><small>Pemindai perangkat</small></div>
        <div class="m-card"><b>GitHub</b><small>Status &amp; pembaruan</small></div>
      </div>
    </div>
  </section>
</body>
</html>
    """.trimIndent()
}
