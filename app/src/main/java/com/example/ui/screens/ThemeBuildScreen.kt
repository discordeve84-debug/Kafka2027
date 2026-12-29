package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.data.settings.AppThemeMode
import com.example.data.settings.CustomThemeStore
import com.example.data.settings.CustomThemeStore.CustomThemePack
import com.example.data.settings.CustomThemeStore.ImportResult
import com.example.data.settings.CustomThemeStore.Slot
import com.example.data.settings.CustomThemeStore.StageResult
import com.example.data.settings.CustomThemeStore.StagedPreviewPack
import com.example.data.settings.ThemeStorage
import com.example.ui.components.LoveMenuButton
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassTokens
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.glassEntrance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ThemeBuildScreen(
    themeMode: AppThemeMode,
    onMenuClick: () -> Unit,
    onBackClick: () -> Unit,
    onCustomThemeChanged: () -> Unit,
    serverUrl: String = "",
    apiKey: String = "",
    modelName: String = "",
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackClick)

    val context = LocalContext.current
    val palette = LocalAppPalette.current
    val scope = rememberCoroutineScope()

    var packs by remember { mutableStateOf(CustomThemeStore.listPacks(context)) }
    var activeSlug by remember { mutableStateOf(CustomThemeStore.getActiveSlug(context)) }
    var isWorking by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    var stagedPreview by remember { mutableStateOf<StagedPreviewPack?>(null) }
    var showPreviewDialog by remember { mutableStateOf(false) }
    var showSaveSheet by remember { mutableStateOf(false) }
    var isSavingPack by remember { mutableStateOf(false) }
    var savePackError by remember { mutableStateOf<String?>(null) }

    val cancelStagedFlow: () -> Unit = {
        showPreviewDialog = false
        showSaveSheet = false
        savePackError = null
        stagedPreview = null
        scope.launch(Dispatchers.IO) {
            CustomThemeStore.clearStagedPreview(context)
        }
    }

    // Background follows the active theme's "Semua menu" image (exact drawer_bg.webp for Normal)
    val activeCustomBg = CustomThemeStore.resolveActiveSlotFile(context, CustomThemeStore.Slot.ALL.slotKey)
    val activeCustomBgStamp = activeCustomBg?.lastModified() ?: 0L
    val bundledBgRes = remember(themeMode) {
        ThemeStorage.wallpaperOrDefault(themeMode, R.drawable.drawer_bg)
    }
    val bgRequest = remember(context, activeCustomBg?.absolutePath, activeCustomBgStamp, bundledBgRes) {
        ImageRequest.Builder(context)
            .data(activeCustomBg ?: bundledBgRes)
            .apply {
                if (activeCustomBg != null) {
                    memoryCacheKey("custom_bg_${activeCustomBg.absolutePath}_$activeCustomBgStamp")
                }
            }
            .size(Size(540, 960))
            .dispatcher(Dispatchers.IO)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .crossfade(true)
            .build()
    }

    val zipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isWorking = true
        feedbackMessage = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                CustomThemeStore.stageFromZipUri(context, uri)
            }
            isWorking = false
            when (result) {
                is StageResult.Success -> {
                    stagedPreview = result.staged
                    showSaveSheet = false
                    savePackError = null
                    showPreviewDialog = true
                }
                is StageResult.Failure -> {
                    feedbackIsError = true
                    feedbackMessage = result.details.formatDetails()
                }
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        isWorking = true
        feedbackMessage = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                CustomThemeStore.stageFromImageUris(context, uris)
            }
            isWorking = false
            when (result) {
                is StageResult.Success -> {
                    stagedPreview = result.staged
                    showSaveSheet = false
                    savePackError = null
                    showPreviewDialog = true
                }
                is StageResult.Failure -> {
                    feedbackIsError = true
                    feedbackMessage = result.details.formatDetails()
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.dominantBg),
    ) {
        AsyncImage(
            model = bgRequest,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.48f),
                            palette.dominantBg.copy(alpha = 0.72f),
                            palette.dominantBg.copy(alpha = 0.88f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar matching Kafka glass header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LoveMenuButton(
                    onClick = onMenuClick,
                    testTag = "theme_build_menu_button",
                )
                Text(
                    text = stringResource(R.string.theme_build_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = GlassTokens.PillShape,
                    color = palette.secondaryGlassStrong,
                    border = BorderStroke(1.dp, palette.glassBorder),
                ) {
                    Text(
                        text = "${packs.size} tema",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .weight(1f)
                    .testTag("theme_build_list"),
            ) {
                // Creator card
                item(key = "creator") {
                    GlassCard(
                        strong = true,
                        emphasized = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassEntrance(index = 0),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.theme_build_creator_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = stringResource(R.string.theme_build_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = {
                                        zipPicker.launch(
                                            arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"),
                                        )
                                    },
                                    enabled = !isWorking,
                                    shape = GlassTokens.PillShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.textPrimary,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("theme_build_zip_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FolderZip,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.theme_build_pick_zip),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        imagePicker.launch(arrayOf("image/png", "image/jpeg", "image/webp"))
                                    },
                                    enabled = !isWorking,
                                    shape = GlassTokens.PillShape,
                                    border = BorderStroke(1.dp, palette.glassBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("theme_build_images_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Image,
                                        contentDescription = null,
                                        tint = palette.accentText,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.theme_build_pick_images),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            AnimatedVisibility(visible = isWorking) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(
                                        color = palette.accentBright,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.theme_build_processing),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted,
                                    )
                                }
                            }

                            val msg = feedbackMessage
                            if (msg != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (feedbackIsError) {
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.30f)
                                    } else {
                                        palette.accent.copy(alpha = 0.18f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (feedbackIsError) {
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                                        } else {
                                            palette.accentBright.copy(alpha = 0.55f)
                                        },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("theme_build_feedback"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Icon(
                                            imageVector = if (feedbackIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = if (feedbackIsError) MaterialTheme.colorScheme.error else palette.accentBright,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Active custom theme reset button when a custom pack is applied
                if (activeSlug != null) {
                    item(key = "active_reset") {
                        OutlinedButton(
                            onClick = {
                                CustomThemeStore.clearActiveCustomTheme(context)
                                activeSlug = null
                                feedbackIsError = false
                                feedbackMessage = "Kembali memakai tema bawaan (${themeMode.label})."
                                onCustomThemeChanged()
                            },
                            shape = GlassTokens.PillShape,
                            border = BorderStroke(1.dp, palette.accentBright.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("theme_build_reset_active"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = null,
                                tint = palette.accentText,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.theme_build_reset_to_builtin),
                                color = palette.textPrimary,
                            )
                        }
                    }
                }

                // Saved packs header
                item(key = "saved_header") {
                    Text(
                        text = stringResource(R.string.theme_build_saved_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                if (packs.isEmpty()) {
                    item(key = "empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = palette.accentText,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = stringResource(R.string.theme_build_empty_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.theme_build_empty_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                )
                            }
                        }
                    }
                } else {
                    items(packs, key = { it.slug }) { pack ->
                        CustomThemePackCard(
                            pack = pack,
                            isActive = pack.slug == activeSlug,
                            onApply = {
                                if (CustomThemeStore.setActiveSlug(context, pack.slug)) {
                                    activeSlug = pack.slug
                                    feedbackIsError = false
                                    feedbackMessage = "Tema \"${pack.name}\" sedang dipakai."
                                    onCustomThemeChanged()
                                }
                            },
                            onDelete = {
                                CustomThemeStore.deletePack(context, pack.slug)
                                packs = CustomThemeStore.listPacks(context)
                                activeSlug = CustomThemeStore.getActiveSlug(context)
                                feedbackIsError = false
                                feedbackMessage = "Tema \"${pack.name}\" dihapus."
                                onCustomThemeChanged()
                            },
                        )
                    }
                }

                // 6 required filenames reference card
                item(key = "checklist") {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.theme_build_checklist_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.accentText,
                            )
                            Slot.entries.forEach { slot ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = slot.expectedFileName,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.textPrimary,
                                        )
                                        Text(
                                            text = slot.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = slot.recommendedSize,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accentText,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    val currentStaged = stagedPreview
    if (showPreviewDialog && currentStaged != null) {
        ThemePreviewHtmlDialog(
            staged = currentStaged,
            onCancel = cancelStagedFlow,
            onSaveClick = {
                showPreviewDialog = false
                savePackError = null
                showSaveSheet = true
            },
        )
    }

    if (showSaveSheet && currentStaged != null) {
        SaveThemeSheet(
            staged = currentStaged,
            serverUrl = serverUrl,
            apiKey = apiKey,
            modelName = modelName,
            isSaving = isSavingPack,
            saveError = savePackError,
            onCancel = cancelStagedFlow,
            onConfirmSave = { name, genre, cardSheetUri ->
                isSavingPack = true
                savePackError = null
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        CustomThemeStore.commitStagedPack(context, name, genre, cardSheetUri)
                    }
                    isSavingPack = false
                    when (result) {
                        is ImportResult.Success -> {
                            CustomThemeStore.setActiveSlug(context, result.pack.slug)
                            packs = CustomThemeStore.listPacks(context)
                            activeSlug = CustomThemeStore.getActiveSlug(context)
                            showSaveSheet = false
                            stagedPreview = null
                            feedbackIsError = false
                            feedbackMessage = "Tema \"${result.pack.name}\" (Genre: ${result.pack.genre}) berhasil disimpan ke Menu Theme dan langsung dipakai."
                            onCustomThemeChanged()
                        }
                        is ImportResult.Failure -> {
                            savePackError = result.formatDetails()
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun CustomThemePackCard(
    pack: CustomThemePack,
    isActive: Boolean,
    onApply: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalAppPalette.current
    GlassCard(
        emphasized = isActive,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theme_build_pack_${pack.slug}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = pack.cardSheetFile,
                contentDescription = pack.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(84.dp)
                    .aspectRatio(3f / 2f)
                    .clip(RoundedCornerShape(10.dp)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = pack.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    shape = GlassTokens.PillShape,
                    color = palette.accent.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, palette.accentBright.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = pack.genre,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.accentText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = if (isActive) "Sedang dipakai" else "Tersimpan di Menu Theme",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) palette.accentBright else palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Button(
                onClick = onApply,
                enabled = !isActive,
                shape = GlassTokens.PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.textPrimary,
                    disabledContainerColor = palette.accent.copy(alpha = 0.25f),
                    disabledContentColor = palette.textMuted,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("theme_build_apply_${pack.slug}"),
            ) {
                Text(if (isActive) "Aktif" else "Pakai")
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("theme_build_delete_${pack.slug}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus ${pack.name}",
                    tint = palette.textMuted,
                )
            }
        }
    }
}
