package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.example.BuildConfig
import com.example.R
import com.example.data.settings.AppThemeMode
import com.example.termux.TermuxLogEntry
import com.example.termux.TermuxLogLevel
import com.example.termux.TermuxLogger
import com.example.ui.RouterStatus
import com.example.ui.components.DarkOutlinedPillButton
import com.example.ui.components.GothicAtmosphereBackdrop
import com.example.ui.components.LiveConnectionIndicator
import com.example.ui.components.MagentaPillButton
import com.example.ui.components.WingOrnamentMode
import com.example.ui.theme.AppMotion
import com.example.ui.theme.glassEntrance
import kotlinx.coroutines.Dispatchers
import com.example.ui.theme.MagentaAccentText
import com.example.ui.theme.MagentaBannerBg
import com.example.ui.theme.MagentaBg
import com.example.ui.theme.MagentaBorder
import com.example.ui.theme.MagentaCard
import com.example.ui.theme.MagentaChipBg
import com.example.ui.theme.MagentaInputBg
import com.example.ui.theme.MagentaOutlineButtonBorder
import com.example.ui.theme.MagentaPrimary
import com.example.ui.theme.MagentaPrimaryBright
import com.example.ui.theme.MagentaText
import com.example.ui.theme.MagentaTextMuted
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusWarning

private enum class DebugLogFilter(val label: String) {
    ALL("Semua"),
    ERRORS("Error/Warn"),
    TERMUX("Termux/Izin"),
    WATCHDOG("Watchdog"),
}

@Composable
fun DebugScreen(
    routerStatus: RouterStatus,
    logs: List<TermuxLogEntry>,
    isTermuxInstalled: Boolean,
    hasRunCommandPermission: Boolean,
    isServiceRunning: Boolean,
    isWatchdogActive: Boolean,
    onBackClick: () -> Unit,
    onRestartTermux: () -> Unit,
    onCheckStatus: () -> Unit,
    onClearLogs: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onShowMessage: (String) -> Unit,
    themeMode: AppThemeMode = AppThemeMode.NORMAL,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackClick)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedFilter by remember { mutableStateOf(DebugLogFilter.ALL) }
    val filteredLogs = remember(logs, selectedFilter) {
        val base = when (selectedFilter) {
            DebugLogFilter.ALL -> logs
            DebugLogFilter.ERRORS -> logs.filter {
                it.level == TermuxLogLevel.ERROR || it.level == TermuxLogLevel.WARN
            }
            DebugLogFilter.TERMUX -> logs.filter {
                it.tag.equals("Termux", ignoreCase = true) ||
                    it.tag.equals("Izin", ignoreCase = true) ||
                    it.tag.equals("Service", ignoreCase = true)
            }
            DebugLogFilter.WATCHDOG -> logs.filter {
                it.tag.equals("Watchdog", ignoreCase = true) ||
                    it.tag.equals("9Router", ignoreCase = true)
            }
        }
        base.asReversed()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MagentaBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Crossfade(
            targetState = themeMode,
            animationSpec = AppMotion.tweenSpec(context, AppMotion.CROSSFADE_DURATION_MS),
            label = "debug_wallpaper_crossfade",
            modifier = Modifier.fillMaxSize(),
        ) { targetTheme ->
            val customBgFile = com.example.data.settings.CustomThemeStore.resolveActiveSlotFile(
                context,
                com.example.data.settings.HomeThemeAssetResponder.SLOT_BG_HOME,
            )
            val customBgStamp = customBgFile?.lastModified() ?: 0L
            val targetThemedRes = com.example.data.settings.ThemeStorage.themedWallpaperOrNull(targetTheme)
            if (customBgFile != null || targetThemedRes != null) {
                val bgRequest = remember(context, customBgFile?.absolutePath, customBgStamp, targetThemedRes) {
                    ImageRequest.Builder(context)
                        .data(customBgFile ?: targetThemedRes)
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
                        alignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("debug_background_image"),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color(0x9412060F),
                                    0.40f to Color(0xC712060F),
                                    1.00f to Color(0xE012060F),
                                ),
                            ),
                    )
                }
            } else {
                GothicAtmosphereBackdrop(
                    wingMode = WingOrnamentMode.TOP_RIGHT_ONLY,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("debug_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali ke Pengaturan",
                        tint = MagentaText,
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Log Debug Termux",
                        style = MaterialTheme.typography.titleLarge,
                        color = MagentaText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Versi ${BuildConfig.VERSION_NAME} • ${logs.size} catatan aktivitas",
                        style = MaterialTheme.typography.labelSmall,
                        color = MagentaTextMuted,
                        modifier = Modifier.testTag("debug_version_text"),
                    )
                }
                LiveConnectionIndicator(
                    status = routerStatus,
                    compact = true,
                    onClick = onCheckStatus,
                    testTag = "debug_status_indicator",
                )
                IconButton(
                    onClick = {
                        val exported = TermuxLogger.exportAllText()
                        if (exported.isBlank()) {
                            onShowMessage("Belum ada log untuk disalin")
                        } else {
                            clipboard.setText(AnnotatedString(exported))
                            onShowMessage("Log debug disalin")
                        }
                    },
                    modifier = Modifier.testTag("debug_copy_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Salin semua log",
                        tint = MagentaAccentText,
                    )
                }
                IconButton(
                    onClick = onClearLogs,
                    modifier = Modifier.testTag("debug_clear_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Bersihkan log",
                        tint = MagentaTextMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Diagnostic status card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MagentaCard.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .glassEntrance(index = 1),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StatusKeyChip(
                            label = "Termux",
                            value = if (isTermuxInstalled) "Terpasang" else "Tidak ada",
                            isOk = isTermuxInstalled,
                            modifier = Modifier.weight(1f),
                        )
                        StatusKeyChip(
                            label = "Izin RUN_COMMAND",
                            value = if (hasRunCommandPermission) "Diizinkan" else "Ditolak",
                            isOk = hasRunCommandPermission,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StatusKeyChip(
                            label = "Layanan Latar",
                            value = if (isServiceRunning) "Aktif" else "Berhenti",
                            isOk = isServiceRunning,
                            modifier = Modifier.weight(1f),
                        )
                        StatusKeyChip(
                            label = "Watchdog",
                            value = if (isWatchdogActive) "Memantau" else "Siaga",
                            isOk = isWatchdogActive,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        MagentaPillButton(
                            text = "Restart AI (2)",
                            onClick = onRestartTermux,
                            icon = Icons.Rounded.PlayArrow,
                            testTag = "debug_restart_button",
                            modifier = Modifier.weight(1f),
                        )
                        DarkOutlinedPillButton(
                            text = if (hasRunCommandPermission) "Cek 9Router" else "Info Aplikasi",
                            onClick = {
                                if (hasRunCommandPermission) onCheckStatus() else onOpenAppInfo()
                            },
                            icon = Icons.Rounded.Refresh,
                            testTag = "debug_check_button",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Filter row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(DebugLogFilter.entries) { filter ->
                    val selected = filter == selectedFilter
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MagentaBannerBg else MagentaInputBg,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MagentaPrimaryBright else MagentaOutlineButtonBorder,
                        ),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { selectedFilter = filter }
                            .testTag("debug_filter_${filter.name.lowercase()}"),
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) MagentaText else MagentaTextMuted,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Log list
            if (filteredLogs.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = null,
                            tint = MagentaAccentText,
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            text = "Belum ada catatan log untuk filter ini",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MagentaTextMuted,
                        )
                    }
                }
            } else {
                SelectionContainer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("debug_log_list"),
                    ) {
                        items(filteredLogs, key = { it.id }) { entry ->
                            DebugLogRow(entry = entry)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusKeyChip(
    label: String,
    value: String,
    isOk: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MagentaInputBg,
        border = BorderStroke(1.dp, if (isOk) StatusGreen.copy(alpha = 0.4f) else MagentaBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MagentaTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isOk) StatusGreen else StatusError),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MagentaText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DebugLogRow(entry: TermuxLogEntry) {
    val levelColor = when (entry.level) {
        TermuxLogLevel.SUCCESS -> StatusGreen
        TermuxLogLevel.WARN -> StatusWarning
        TermuxLogLevel.ERROR -> StatusError
        TermuxLogLevel.INFO -> MagentaPrimaryBright
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MagentaCard.copy(alpha = 0.38f),
        border = BorderStroke(1.dp, levelColor.copy(alpha = 0.45f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .glassEntrance(index = 0),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = levelColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = entry.level.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                        color = levelColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MagentaChipBg,
                ) {
                    Text(
                        text = entry.tag,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MagentaAccentText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = entry.formattedTime(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                    ),
                    color = MagentaTextMuted,
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = entry.message,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                ),
                color = MagentaText,
            )
        }
    }
}
